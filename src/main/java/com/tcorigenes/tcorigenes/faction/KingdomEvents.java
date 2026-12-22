// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.event.GeneralDamageRules;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La gente de los reinos y los monstruos: se atacan entre ellos, y adentro de una ciudad no nace ninguno. */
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

    private KingdomEvents() {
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
            mob.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(mob, FactionNpcEntity.class, 10, true, false, npc -> isMonster(mob)));
        }
    }

    /** Las flechas de un arquero pasan de largo a los de su bando. */
    @SubscribeEvent
    public static void onArrow(ProjectileImpactEvent event) {
        if (event.getProjectile().getOwner() instanceof FactionNpcEntity archer && event.getRayTraceResult() instanceof EntityHitResult hit
                && archer.isAlliedTo(hit.getEntity())) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    /** El gigante rocoso recibe 5% menos de todo y el demonio ignora parte de la armadura, igual que los jugadores de esas razas. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity npc && NpcRaces.of(npc) == Race.STONE_GIANT) {
            event.setAmount(event.getAmount() * 0.95F);
        }
        if (event.getSource().getEntity() instanceof FactionNpcEntity npc && NpcRaces.of(npc) == Race.DEMONIO) {
            GeneralDamageRules.pierceArmor(event);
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
        if (mob instanceof Enemy && ON_ITS_OWN.contains(event.getSpawnType()) && event.getLevel() instanceof ServerLevel level
                && KingdomPiece.isInCity(level, BlockPos.containing(event.getX(), event.getY(), event.getZ()))) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }
}
