// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.faction.social.Serfs;
import java.util.EnumSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La gente de los reinos y los monstruos: se atacan entre ellos, y adentro de una ciudad no nace ninguno, tampoco un dragon. */
@EventBusSubscriber(modid = "tcorigenes")
public final class KingdomEvents {
    /** Las formas de aparecer solo; los que trae un jugador, un spawner o un mapa siguen igual. */
    private static final Set<MobSpawnType> ON_ITS_OWN = EnumSet.of(MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION, MobSpawnType.PATROL,
            MobSpawnType.REINFORCEMENT, MobSpawnType.JOCKEY);
    /** Las invocaciones de Iron's Spells no son OwnableEntity: se reconocen por su interfaz. */
    private static final ClassValue<Boolean> SUMMON = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (Class<?> i : c.getInterfaces()) {
                    if (i.getSimpleName().equals("IMagicSummon")) {
                        return true;
                    }
                }
            }
            return false;
        }
    };

    /** Los que el juego no cuenta como monstruos pero tampoco van en una ciudad: dragones y lo de Mowzie. */
    private static final TagKey<EntityType<?>> INTRUDERS = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("tcorigenes", "kingdom_intruders"));
    /** Puesta en los que ya pasaron por aca. Uno que se carga sin ella es de antes de que esto existiera. */
    private static final String SEEN = "pa_visto";
    private static final int OUTSKIRTS = 20;
    /** Los dragones vuelan: tampoco se quedan los que nacen por los alrededores. */
    private static final int SKIES = 96;
    private static final Queue<Entity> ARRIVED = new ConcurrentLinkedQueue<>();

    private KingdomEvents() {
    }

    private static boolean isIntruder(Mob mob) {
        return mob instanceof Enemy || mob.getType().is(INTRUDERS) || isVillager(mob);
    }

    /** Los de una aldea comun que quedo debajo de la ciudad: el reino le paso por encima a las casas y la gente quedaba suelta por las calles. Con el que ya comercio alguien, no se toca. */
    private static boolean isVillager(Mob mob) {
        return mob instanceof Villager villager ? villager.getVillagerXp() == 0 && !Serfs.isSerf(villager) : mob instanceof IronGolem golem && !golem.isPlayerCreated();
    }

    /** De nadie: ni domado, ni con nombre, ni atado, ni montura de un vecino. */
    private static boolean isWild(Mob mob) {
        return !mob.hasCustomName() && !mob.isLeashed() && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && !RacialAbilities.isServant(mob)
                && !SUMMON.get(mob.getClass()) && !mob.getType().builtInRegistryHolder().key().location().getNamespace().equals("tcorigenes")
                && mob.getPassengers().stream().noneMatch(FactionNpcEntity.class::isInstance);
    }

    /** Nacio junto con el terreno (ver KingdomIntrudersMixin): eso no dispara ningun evento de aparicion. */
    public static void onTerrainBorn(Entity born) {
        born.getSelfAndPassengers().forEach(e -> {
            if (e instanceof Mob mob && isIntruder(mob) || e instanceof HangingEntity) {
                ARRIVED.add(e);
            }
        });
    }

    @SubscribeEvent
    public static void onArrival(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity() instanceof HangingEntity) {
            ARRIVED.add(event.getEntity());
        }
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob && isIntruder(mob) && !mob.getPersistentData().getBoolean(SEEN)) {
            if (event.loadedFromDisk()) {
                ARRIVED.add(mob); // buscar la ciudad carga chunks: despues, en el tick
            } else {
                mob.getPersistentData().putBoolean(SEEN, true);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        for (Entity one = event.phase == TickEvent.Phase.END ? ARRIVED.poll() : null; one != null; one = ARRIVED.poll()) {
            if (one instanceof HangingEntity hanging && !one.isRemoved() && one.level() instanceof ServerLevel level) {
                // el cuadro o el marco de una construccion de otro mod que quedo debajo de la ciudad: sin su pared flota
                if (!hanging.survives() && KingdomPiece.isInCity(level, hanging.blockPosition(), OUTSKIRTS)) {
                    hanging.discard();
                }
            } else if (one instanceof Mob mob && !mob.isRemoved() && mob.level() instanceof ServerLevel level) {
                BlockPos at = mob.blockPosition();
                if (isWild(mob) && (KingdomPiece.isInCity(level, at, OUTSKIRTS) || mob.getType().is(INTRUDERS) && Repairs.isNear(level, at, SKIES))) {
                    mob.discard();
                } else {
                    mob.getPersistentData().putBoolean(SEEN, true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ARRIVED.clear();
    }

    /**
     * Monstruo de los que pelean con la gente de los reinos. Afuera quedan los creepers (vuelan media ciudad), los neutrales mientras nadie los
     * moleste (endermans, piglins zombis) y todo lo que tenga dueño.
     */
    public static boolean isMonster(LivingEntity mob) {
        return mob instanceof Enemy && !(mob instanceof Creeper) && !(mob instanceof NeutralMob) && !RacialAbilities.isServant(mob)
                && !SUMMON.get(mob.getClass()) && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && isMonster(mob)) {
            // se vuelve a mirar al elegir blanco: a un monstruo lo pueden corromper despues de nacer
            mob.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(mob, FactionNpcEntity.class, 10, true, false, npc -> !npc.isBaby() && isMonster(mob)));
        }
    }

    /** El animal que monta uno de los suyos (o el propio), si no es justo a quien persigue. */
    private static boolean isOurMount(FactionNpcEntity npc, Entity animal) {
        return npc.getTarget() != animal && animal.getPassengers().stream().anyMatch(rider -> rider == npc || rider instanceof FactionNpcEntity other && other != npc.getTarget() && npc.isAlliedTo(other));
    }

    /** Nadie lastima sin querer al animal en el que va montado un compañero: ni de un barrido, ni de un flechazo, ni con un hechizo. */
    @SubscribeEvent
    public static void onMountAttacked(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof FactionNpcEntity npc && isOurMount(npc, event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Las flechas de un arquero pasan de largo a los de su bando y a sus monturas. */
    @SubscribeEvent
    public static void onArrow(ProjectileImpactEvent event) {
        if (event.getProjectile().getOwner() instanceof FactionNpcEntity archer && event.getRayTraceResult() instanceof EntityHitResult hit
                && (archer.isAlliedTo(hit.getEntity()) || isOurMount(archer, hit.getEntity()))) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    /** El gigante rocoso recibe 5% menos de todo, igual que los jugadores de esa raza. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity npc && NpcRaces.of(npc) == Race.STONE_GIANT) {
            event.setAmount(event.getAmount() * 0.95F);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity npc && NpcRaces.of(npc) == Race.ANGEL) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        if (isIntruder(mob) && ON_ITS_OWN.contains(event.getSpawnType()) && event.getLevel() instanceof ServerLevel level
                && KingdomPiece.isInCity(level, BlockPos.containing(event.getX(), event.getY(), event.getZ()), 8)) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }
}
