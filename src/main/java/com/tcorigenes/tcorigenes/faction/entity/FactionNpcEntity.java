// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import com.tcorigenes.tcorigenes.faction.social.Taming;
import com.tcorigenes.tcorigenes.faction.social.Market;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.resources.ResourceLocation;
import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.faction.Faction;
import com.tcorigenes.tcorigenes.faction.GuardGear;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.KingdomEvents;
import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.faction.social.Introductions;
import com.tcorigenes.tcorigenes.faction.social.Crimes;
import com.tcorigenes.tcorigenes.faction.social.Dialogue;
import com.tcorigenes.tcorigenes.faction.social.Mind;
import com.tcorigenes.tcorigenes.faction.social.Voices;
import com.tudominio.elementaldamage.ModAttributes;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Habitante de un reino (ver Kingdom): civil o guardia, hombre o mujer y de alguna de las razas que viven ahi. No es un
 * Villager de vanilla: entidad y modelos propios. Los civiles pasean y solo se defienden; los guardias atacan a la vista
 * a los monstruos y a quienes su reino no soporta.
 */
public class FactionNpcEntity extends PathfinderMob implements Merchant {
    /** En que pasa el rato (ver PastimeGoal). */
    public enum Pastime { NONE, PRAY, WARM, READ, HORROR }

    private static final EntityDataAccessor<Integer> KINGDOM =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PEOPLE =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GUARD =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FEMALE =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> JOB =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TREATING =
            SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PASTIME = SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.INT);
    /** Persiguiendo (x1.1) un civil va apenas mas rapido que un jugador caminando, y un guardia (+0.04) que uno corriendo. */
    private static final double PACE = 0.3;
    /** Lo que queda de paso una montura con un habitante arriba: algo mas que un guardia a pie. */
    private static final double RIDE = 0.35;
    private static final UUID RIDER = UUID.fromString("0f3a1f52-93b1-4a53-8b5c-3f1c7d0a9b14");
    /** Un vecino tiene 20 de vida y un guardia 30, antes de la raza, el talento y el nivel. */
    private static final double GUARD_HEALTH = 10.0D;
    private static final UUID GUARD_BONUS = UUID.fromString("5b0c1b0e-6f0e-4a35-9d0a-0f4d5a1c7e21");
    /** Hasta donde se aleja de su puesto la gente de una ciudad. */
    private static final int HOME_RANGE = 26;
    /** Hasta donde sale a pelear el que cuida una avanzada. */
    private static final double SALLY = 46.0;
    /** El arquero se queda en su tronera. */
    private static final int POST_RANGE = 2;
    /** El centinela, alrededor de su cofre. */
    private static final int ROUND_RANGE = 12;
    /** Version del equipo: 1 trae escudos y segundas armas. */
    private static final int GEAR = 3;

    /** Nombres al azar (pedido de alejandr0: sin relacion con la faccion, y con dos guiños puntuales adentro). Los de mujer terminan en a. */
    private static final List<String> CAMEOS = List.of("Roberto Carlos", "Marley", "Felipe Pettinato");
    private static final List<String> NAMES = List.of("Ramona", "Herminio", "Casimira", "Facundo", "Aurelia", "Bartolo", "Delfina", "Eustaquio", "Fermina", "Godofredo", "Higinia",
            "Ireneo", "Josefa", "Leocadio", "Macaria", "Nemesio", "Olegaria", "Prudencio", "Remigia", "Segismundo", "Tiburcia", "Ubaldo", "Venancia", "Wenceslao", "Ximena",
            "Anacleto", "Baltazar", "Eulalia", "Fortunato", "Gregoria", "Hilario", "Jacinta", "Laureano", "Melchora", "Norberto", "Petrona", "Rufino", "Saturnina", "Teodoro", "Zulema");
    /** Dos con el mismo apellido en una ciudad son parientes (ver Mind.kin). */
    private static final List<String> SURNAMES = List.of("Quispe", "Basualdo", "Ledesma", "Achaval", "Montenegro", "Yupanqui", "Roldan", "Villagra", "Sarmiento", "Cardozo", "Paz",
            "Quiroga", "Benitez", "Funes", "Sosa", "Aranda", "Vera", "Godoy", "Ontiveros", "Chaparro", "Manrique", "Escalante", "Bracamonte", "Zarate", "Maldonado", "Figueroa",
            "Rivadeneira", "Ibarra", "Luna", "Peralta");

    private final Mind mind = new Mind(this);
    /** El gigante va agachado: por donde pasa no entra parado. */
    private static final EntityDataAccessor<Boolean> STOOPED = SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHILD = SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> NUMBER = SynchedEntityData.defineId(FactionNpcEntity.class, EntityDataSerializers.INT);
    /** Uno de cada tres vecinos es un chico: queda en uno de cada cinco de toda la ciudad, con los guardias. */
    public static final float CHILDREN = 0.32F;
    /** Tres cuartos de un adulto, como el modelo (tools/npc_models/kids.py). */
    private static final float CHILD_SIZE = 0.72F;
    private static final EntityDimensions GIANT = EntityDimensions.scalable(0.7F, 2.45F);
    private final Reflexes reflexes = new Reflexes(this);
    PlayGoal play;
    /** Solo para dibujarlo: 0 parado, 1 agachado. */
    private float stoop;
    private float stoopBefore;
    /** Sin jugadores cerca. */
    private boolean far;
    /** Nacio con los cupos de la v0.4.139 o ya paso por el recorte (ver isSurplus). */
    private boolean counted;
    /** De los que se pelean por la tierra (ver War): guarnicion de una avanzada, tropa o patrulla. Los de las ciudades no van a la guerra. */
    private boolean soldier;
    /** Adonde lo mandaron, o null. */
    @Nullable
    private BlockPos orders;
    private List<BlockPos> gates = List.of();
    @Nullable
    private BlockPos fort;
    /** Ticks que lleva en una escalera de mano sin subir ni bajar, y a que altura. */
    private static final int HANGING = 50;
    private int hanging;
    private BlockPos lookedAt;
    private boolean lookout;
    private double hungAt;
    @Nullable
    private BlockPos post;
    /** La batalla se trabo: va por el que quede, este donde este (ver War). */
    private boolean hunting;
    /** Cuantas miradas seguidas lleva sin ver a su blanco. */
    private int unseen;
    /** Lo último que dijo y hasta cuándo sigue sonando. */
    @Nullable
    public Voices voice;
    public int voiceUntil;
    @Nullable
    private BlockPos bed;
    /** El puesto del mercado que atiende, o null (ver StallGoal), a quien le esta vendiendo y lo que tiene hoy. */
    @Nullable
    private BlockPos stall;
    @Nullable
    private Player buyer;
    private MerchantOffers goods = new MerchantOffers();
    private long goodsDay = -1;
    /** Su animal, cuando se bajo, y hasta cuando camina. */
    @Nullable
    private UUID mount;
    private int onFoot;
    /** Anda de paso: se va cuando no queda ningun jugador cerca. */
    private boolean roams;

    public FactionNpcEntity(EntityType<? extends FactionNpcEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, PACE)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(ModAttributes.DODGE_CHANCE.get())
                .add(ModAttributes.RESIST_LIGHT.get())
                .add(ModAttributes.RESIST_FIRE.get());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(KINGDOM, Kingdom.PATER_1.ordinal());
        this.entityData.define(PEOPLE, 0);
        this.entityData.define(GUARD, false);
        this.entityData.define(FEMALE, false);
        this.entityData.define(JOB, Job.CITIZEN.ordinal());
        this.entityData.define(TREATING, false);
        this.entityData.define(PASTIME, 0);
        this.entityData.define(STOOPED, false);
        this.entityData.define(CHILD, false);
        this.entityData.define(NUMBER, 0);
    }

    /** El que lo distingue hasta que se sabe su nombre (ver social.Introductions). */
    public int getNumber() {
        return this.entityData.get(NUMBER);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new GiveWayGoal(this));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new HealGoal(this));
        this.goalSelector.addGoal(0, new CoverGoal(this));
        this.goalSelector.addGoal(0, new BreachGoal(this));
        this.goalSelector.addGoal(0, new ParkourGoal(this));
        this.goalSelector.addGoal(0, new ManCrossbowGoal(this));
        this.goalSelector.addGoal(0, new StormGoal(this));
        this.goalSelector.addGoal(1, new CastGoal(this));
        this.goalSelector.addGoal(1, new InspectGoal(this));
        this.goalSelector.addGoal(1, new AlertGoal(this));
        this.goalSelector.addGoal(1, new SeekCareGoal(this));
        this.goalSelector.addGoal(1, new ShootFromPostGoal(this));
        this.goalSelector.addGoal(1, new MountGoal(this));
        this.goalSelector.addGoal(1, new FightGoal());
        this.goalSelector.addGoal(1, new CallForHelpGoal(this));
        this.goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 10.0F, 1.0D, 1.25D, player -> mind().dreads((Player) player)));
        this.goalSelector.addGoal(2, new FollowFriendGoal(this));
        this.goalSelector.addGoal(2, new SleepGoal(this));
        this.goalSelector.addGoal(2, new RebuildGoal(this));
        this.goalSelector.addGoal(2, new MarchGoal(this));
        this.goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.7D));
        WaterAvoidingRandomStrollGoal stroll = new WaterAvoidingRandomStrollGoal(this, 0.62D) {
            @Override
            public boolean canUse() {
                return !isArcher() && super.canUse();
            }
        };
        stroll.setInterval(260); // son muchos: buscar caminos es lo que mas pesa
        play = new PlayGoal(this);
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.3D) {
            @Override
            public boolean canUse() {
                return isBaby() && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, play);
        this.goalSelector.addGoal(3, new PatrolGoal(this));
        this.goalSelector.addGoal(3, new StallGoal(this));
        this.goalSelector.addGoal(3, new PastimeGoal(this));
        this.goalSelector.addGoal(3, new ChatterGoal(this));
        this.goalSelector.addGoal(3, stroll);
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(0, new HuntCriminalGoal(this));
        this.targetSelector.addGoal(1, new DefendFriendGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                // de lo que hace un jugador se ocupa Crimes: el miedoso corre en vez de devolver el golpe
                return !(getLastHurtByMob() instanceof Player) && super.canUse();
            }

            @Override
            protected void alertOther(Mob other, LivingEntity attacker) {
                // si le pegan a alguien acuden los guardias de su reino, no todo el pueblo
                if (((FactionNpcEntity) other).isGuard() && isAlliedTo(other)) {
                    super.alertOther(other, attacker);
                }
            }
        }.setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, this::isEnemy) {
            @Override
            public boolean canUse() {
                this.targetConditions.range(getFollowDistance());
                return isGuard() && super.canUse();
            }

            @Override
            protected AABB getTargetSearchArea(double range) {
                // desde una torre lo de abajo queda a mas de los 4 bloques de alto que mira el de vanilla
                return isArcher() ? getBoundingBox().inflate(range) : super.getTargetSearchArea(range);
            }
        });
    }

    /** Cuerpo a cuerpo: todos menos los arqueros y los magos. */
    private final class FightGoal extends MeleeAttackGoal {
        private FightGoal() {
            super(FactionNpcEntity.this, 1.1D, true);
        }

        @Override
        public boolean canUse() {
            // hay monturas de otros mods que nunca devuelven un camino
            return !isArcher() && job() != Job.MAGE && (super.canUse() || isPassenger() && getTarget() != null && canContinueToUse());
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            return super.getAttackReachSqr(target) + (isPassenger() || target.isPassenger() ? 7.0 : 0.0);
        }

        /** Como el de vanilla: Better Mob Combat lo cortaria apenas llega al blanco, y tarda un segundo en volver a arrancar. */
        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && isWithinRestriction(target.blockPosition())
                    && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target);
        }

        @Override
        public void tick() {
            if (getTarget() != null && distanceToSqr(getTarget()) < 16.0) {
                lookAt(getTarget(), 40.0F, 40.0F); // el golpe de ese mod sale hacia donde apunta el cuerpo, no la cabeza
            } else if (getTarget() != null && isPassenger() && getNavigation().isDone()) {
                getMoveControl().setWantedPosition(getTarget().getX(), getTarget().getY(), getTarget().getZ(), 1.1);
            }
            // un tick de mas o de menos cada diez: 10% mas rapido o mas lento segun la raza
            double haste = tickCount % 10 == 0 ? NpcRaces.haste(FactionNpcEntity.this) : 1.0;
            if (haste >= 1.0) {
                super.tick();
            }
            if (haste > 1.0) {
                super.tick();
            }
        }
    }

    private boolean isEnemy(LivingEntity target) {
        if (target instanceof FactionNpcEntity other) {
            return getKingdom().hates(other.getKingdom(), other.getPeople()) || soldier && other.soldier && getKingdom().isAtWar(other.getKingdom());
        }
        return target instanceof ServerPlayer player ? getKingdom().hates(player)
                : getKingdom().hates(target.getType()) || KingdomEvents.isMonster(target) && !(target instanceof Mob mob && mob.getTarget() instanceof Player prey && !mind.helps(prey));
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        // el que quedo corrompido por un Siervo de la Luna ya no es de los suyos: si pega, le devuelven
        return entity instanceof FactionNpcEntity other && other.getKingdom() == getKingdom()
                && RacialAbilities.isServant(this) == RacialAbilities.isServant(other) || super.isAlliedTo(entity);
    }

    public Kingdom getKingdom() {
        return Kingdom.byOrdinalSafe(this.entityData.get(KINGDOM));
    }

    public Kingdom.People getPeople() {
        return Kingdom.People.values()[Math.floorMod(this.entityData.get(PEOPLE), Kingdom.People.values().length)];
    }

    public boolean isGuard() {
        return this.entityData.get(GUARD);
    }

    public Job job() {
        return Job.values()[Math.floorMod(this.entityData.get(JOB), Job.values().length)];
    }

    /** Guardia de torre: es el que lleva arco. */
    public boolean isArcher() {
        return isGuard() && getMainHandItem().getItem() instanceof BowItem;
    }

    public boolean isFemale() {
        return this.entityData.get(FEMALE);
    }

    /** Le da identidad: raza al azar entre las del reino, nombre y, si es guardia, su equipo y mas aguante. Una sola vez, al nacer. */
    public void settle(Kingdom kingdom, boolean guard, RandomSource random) {
        settle(kingdom, guard ? Job.GUARD : Job.CITIZEN, random);
    }

    public void settle(Kingdom kingdom, Job job, RandomSource random) {
        settle(kingdom, job, random, false);
    }

    public void settle(Kingdom kingdom, Job job, RandomSource random, boolean child) {
        this.entityData.set(CHILD, child);
        boolean guard = job != Job.CITIZEN && job != Job.HEALER && job != Job.BUILDER;
        counted = true;
        this.entityData.set(KINGDOM, kingdom.ordinal());
        this.entityData.set(PEOPLE, kingdom.randomPeople(random).ordinal());
        this.entityData.set(GUARD, guard);
        boolean man = random.nextFloat() < 0.8F;
        String name;
        do {
            name = !child && random.nextInt(50) == 0 ? CAMEOS.get(random.nextInt(CAMEOS.size())) : NAMES.get(random.nextInt(NAMES.size())) + " " + SURNAMES.get(random.nextInt(SURNAMES.size()));
        } while (guard && isFeminine(name) == man); // entre los guardias, cuatro de cada cinco son hombres
        this.entityData.set(FEMALE, isFeminine(name));
        setCustomName(Component.literal(name));
        if (guard) {
            bonus(Attributes.MAX_HEALTH, GUARD_BONUS, GUARD_HEALTH);
            bonus(Attributes.MOVEMENT_SPEED, GUARD_BONUS, 0.04D);
            if (job != Job.MAGE) {
                GuardGear.equip(this);
            }
        }
        employ(job);
        NpcRaces.apply(this);
        NpcRaces.applyTalent(this);
        setHealth(getMaxHealth());
    }

    private static boolean isFeminine(String name) {
        return name.split(" ")[0].endsWith("a");
    }

    /** Forge lo pregunta en cada tick aunque no este en el agua, y buscar el encantamiento en seis piezas cuesta mas que todo lo demas de respirar. */
    @Override
    protected int decreaseAirSupply(int air) {
        return air - 1;
    }

    /** Le da el oficio y lo que lleva en la mano. */
    private void employ(Job job) {
        this.entityData.set(JOB, job.ordinal());
        if (job == Job.HEALER) {
            setItemSlot(EquipmentSlot.MAINHAND, PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.HEALING));
        } else if (job == Job.MAGE) {
            GuardGear.giveStaff(this);
        } else if (job == Job.BUILDER) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(List.of(Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL).get(Math.floorMod(getUUID().hashCode() >>> 3, 3))));
        }
        if (job == Job.HEALER || job == Job.BUILDER) {
            setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    /** Lo pone de arquero: arco en la mano y vista larga. Va despues de settle. */
    public void arm() {
        GuardGear.giveBow(this);
        bonus(Attributes.FOLLOW_RANGE, GUARD_BONUS, job() == Job.GUNNER ? 32.0D : 16.0D);
    }

    private void bonus(Attribute attribute, UUID id, double amount) {
        getAttribute(attribute).addPermanentModifier(new AttributeModifier(id, "kingdom", amount, AttributeModifier.Operation.ADDITION));
    }

    private int range() {
        return isArcher() ? POST_RANGE : job() == Job.SENTRY || job() == Job.WATCH ? ROUND_RANGE : HOME_RANGE;
    }

    /** La cama a la que va o en la que esta acostado, o null. */
    @Nullable
    public BlockPos bed() {
        return bed;
    }

    void takeBed(@Nullable BlockPos bed) {
        this.bed = bed;
        if (bed != null && level() instanceof ServerLevel server) {
            Repairs.reserve(server, bed, this);
        }
    }

    /** Un medico curando a alguien: el cliente le mueve los brazos. */
    public boolean isTreating() {
        return this.entityData.get(TREATING);
    }

    public Pastime pastime() {
        return Pastime.values()[Math.floorMod(this.entityData.get(PASTIME), Pastime.values().length)];
    }

    public void pass(Pastime pastime) {
        this.entityData.set(PASTIME, pastime.ordinal());
    }

    void setTreating(boolean treating) {
        this.entityData.set(TREATING, treating);
    }

    public void enlist() {
        soldier = true;
    }

    public boolean isSoldier() {
        return soldier;
    }

    public void setOrders(@Nullable BlockPos to) {
        orders = to;
    }

    /** Pelea en esa avanzada, que tiene esos portones (los puntos son del lado de afuera): la toma o la defiende. */
    public void fightAt(BlockPos fort, List<BlockPos> gates, boolean storm) {
        this.fort = fort;
        this.gates = gates;
        orders = storm ? fort : null;
    }

    public void stopFighting() {
        hunting = false;
        fort = null;
        post = null;
        setOrders(null);
    }

    /**
     * Lo corrompio un Siervo de la Luna: deja de ser guardia, soldado o vecino. Le quedan las metas de pelear; contra quien, lo deciden las ordenes del dueño
     * (ver RacialAbilities). Con las de antes seguia buscando al criminal, que solia ser su propio dueño, y no obedecia.
     */
    public void serve() {
        soldier = false;
        roams = false;
        stopFighting();
        clearRestriction();
        keepOnly(goalSelector, goal -> goal instanceof FloatGoal || goal instanceof CastGoal || goal instanceof ShootFromPostGoal || goal instanceof MeleeAttackGoal
                || goal instanceof OpenDoorGoal || goal instanceof WaterAvoidingRandomStrollGoal || goal instanceof LookAtPlayerGoal || goal instanceof RandomLookAroundGoal);
        keepOnly(targetSelector, goal -> goal instanceof HurtByTargetGoal);
    }

    /** De a una: removeAllGoals no frena la que esta andando, y se queda para siempre con el movimiento o el blanco tomado. */
    private static void keepOnly(GoalSelector selector, Predicate<Goal> keep) {
        selector.getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(keep.negate()).toList().forEach(selector::removeGoal);
    }

    /** Con todos escondidos nadie ganaria nunca: los que quedan dejan de cuidar su lugar y se buscan. */
    public void hunt(boolean on) {
        hunting = on;
    }

    public boolean isHunting() {
        return hunting;
    }

    /** Anda de paso, sin avanzada propia. */
    public boolean isRoaming() {
        return roams;
    }

    /** Su puesto esta en alto, en una torre o en el adarve: mientras la pelea no se trabe no baja de ahi. */
    boolean isLookout() {
        if (!hasRestriction() || hunting || orders != null) {
            return false;
        }
        BlockPos home = getRestrictCenter();
        if (!home.equals(lookedAt)) {
            lookedAt = home;
            lookout = false;
            for (int down = 2; down <= 3; down++) {
                lookout |= level().getBlockState(home.below(down)).getCollisionShape(level(), home.below(down)).isEmpty();
            }
        }
        return lookout;
    }

    /** El porton que va a cuidar mientras no tenga con quien pelear, o null. */
    public void guard(@Nullable BlockPos gate) {
        post = gate;
    }

    @Nullable
    BlockPos post() {
        return post;
    }

    List<BlockPos> gates() {
        return gates;
    }

    /** De que lado del cerco de la avanzada esta alguien. */
    public boolean isInFort(Entity who) {
        return fort != null && Math.hypot(who.getX() - fort.getX() - 0.5, who.getZ() - fort.getZ() - 0.5) < KingdomPiece.FORT;
    }

    /**
     * Si vale la pena pelear con ese. Con un blanco al que no puede llegar (un arquero arriba del muro, uno del otro lado del cerco) se quedaba parado: el que
     * ataca sigue hacia adentro y el que defiende va al porton.
     */
    private boolean isWorthFighting(LivingEntity target) {
        if (!soldier || roams || hunting) {
            return true;
        }
        double far = distanceTo(target);
        if (isArcher()) {
            return unseen < 4 && (orders == null || far < 26.0);
        }
        if (fort == null) {
            return !hasRestriction() || getRestrictCenter().distSqr(target.blockPosition()) < SALLY * SALLY;
        }
        if (isInFort(this) && isInFort(target)) {
            return true;
        }
        if (job() == Job.MAGE) {
            return far < 26.0 && getSensing().hasLineOfSight(target);
        }
        return far < 16.0 && Math.abs(target.getY() - getY()) < 3.0 && (isInFort(this) == isInFort(target) || getSensing().hasLineOfSight(target));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && isWorthFighting(target);
    }

    @Nullable
    public BlockPos orders() {
        return orders;
    }

    public void roam() {
        roams = true;
    }

    /** Una patrulla que llega sigue para otro lado, y si se quedo sola se va. */
    private void wander() {
        if (level().getNearestPlayer(this, 130.0) == null) {
            if (getVehicle() instanceof Mob mount) {
                mount.discard();
            }
            discard();
        } else if (orders != null && getTarget() == null && orders.closerToCenterThan(position(), 14.0)) {
            double a = random.nextDouble() * Math.PI * 2;
            orders = orders.offset((int) (Math.cos(a) * 60), 0, (int) (Math.sin(a) * 60));
        }
    }

    /** Lo deja viviendo en una ciudad: no desaparece y no se va lejos de su puesto. */
    public void setHome(BlockPos home) {
        setPersistenceRequired();
        restrictTo(home, range());
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                         @Nullable SpawnGroupData spawnGroupData, @Nullable CompoundTag dataTag) {
        // a Primal Caves nadie se va a vivir: solo se ve algun guardia explorando
        boolean caves = level.getBiome(this.blockPosition()).unwrapKey().map(key -> key.location().getNamespace().equals("alexscaves")).orElse(false);
        settle(Kingdom.fromBiome(level.getBiome(this.blockPosition())), caves ? Job.GUARD : Job.CITIZEN, this.random, !caves && this.random.nextFloat() < CHILDREN);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData, dataTag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kingdom", getKingdom().id());
        tag.putInt("People", getPeople().ordinal());
        tag.putBoolean("Guard", isGuard());
        tag.putBoolean("Female", isFemale());
        tag.putBoolean("Child", isBaby());
        tag.putInt("Number", getNumber());
        tag.putString("Job", job().name());
        tag.putInt("Gear", GEAR);
        tag.putBoolean("Counted", counted);
        tag.putBoolean("Soldier", soldier);
        tag.putBoolean("Roams", roams || orders != null); // si el mundo se cierra en medio de una batalla, los que atacaban quedan de paso
        tag.put("Mind", mind.save());
        if (mount != null) {
            tag.putUUID("Mount", mount);
        }
        if (hasRestriction()) {
            tag.putLong("Home", getRestrictCenter().asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(NUMBER, tag.getInt("Number"));
        Kingdom kingdom = Kingdom.byId(tag.getString("Kingdom").equals("tempo") ? "pater_1" : tag.getString("Kingdom")); // ese ya no tiene gente
        if (kingdom == null) {
            // guardado de antes de los reinos: solo tenia la faccion y el nombre
            kingdom = Kingdom.of(Faction.byOrdinalSafe(tag.getInt("Faction")));
            this.entityData.set(FEMALE, hasCustomName() && getCustomName().getString().split(" ")[0].endsWith("a"));
        } else {
            this.entityData.set(FEMALE, tag.getBoolean("Female"));
        }
        this.entityData.set(KINGDOM, kingdom.ordinal());
        this.entityData.set(PEOPLE, tag.getInt("People"));
        this.entityData.set(GUARD, tag.getBoolean("Guard"));
        if (tag.contains("Job")) {
            this.entityData.set(JOB, Job.valueOf(tag.getString("Job")).ordinal());
        } else if (isGuard()) {
            this.entityData.set(JOB, Job.GUARD.ordinal());
        } else {
            // de antes de los oficios: en las ciudades ya hechas uno de cada cinco vecinos pasa a ser constructor y uno de cada ocho, medico
            int roll = Math.floorMod(getUUID().hashCode() >>> 4, 40);
            employ(roll < 8 ? Job.BUILDER : roll < 13 ? Job.HEALER : Job.CITIZEN);
        }
        // de antes de que hubiera chicos: en las ciudades ya hechas pasa a serlo uno de cada tres vecinos, de los que nunca hablaron con nadie
        this.entityData.set(CHILD, tag.contains("Child") ? tag.getBoolean("Child") : kingdom != null && job() == Job.CITIZEN && !RacialAbilities.isServant(this) && mind.isStranger(tag.getCompound("Mind"))
                && Math.floorMod(getUUID().hashCode() >>> 6, 100) < CHILDREN * 100);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(PACE);
        if (isGuard()) { // los de antes tenian 40
            getAttribute(Attributes.MAX_HEALTH).removePermanentModifier(GUARD_BONUS);
            bonus(Attributes.MAX_HEALTH, GUARD_BONUS, GUARD_HEALTH);
        }
        NpcRaces.apply(this);
        NpcRaces.applyTalent(this);
        if (getOffhandItem().hasTag() && getOffhandItem().getTag().contains(BreachGoal.TOOL)) {
            setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY); // se guardo mientras rompia una pared
        }
        if (isGuard() && job() != Job.MAGE && getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            // guardia de antes del equipo real: tenia la proteccion como un numero suelto
            getAttribute(Attributes.ARMOR).removeModifier(GUARD_BONUS);
            GuardGear.equip(this);
        }
        if (isGuard() && job() != Job.MAGE && tag.getInt("Gear") < GEAR) {
            GuardGear.equip(this);
            if (job() == Job.ARCHER || job() == Job.GUNNER) {
                GuardGear.giveBow(this);
            }
        }
        if (tag.contains("Home")) {
            restrictTo(BlockPos.of(tag.getLong("Home")), range());
        }
        mind.load(tag.getCompound("Mind"));
        mount = tag.hasUUID("Mount") ? tag.getUUID("Mount") : null;
        counted = tag.getBoolean("Counted");
        soldier = tag.getBoolean("Soldier");
        roams = tag.getBoolean("Roams");
    }

    // ------------------------------------------------------------------ trato con los jugadores (ver faction.social)

    public Mind mind() {
        return mind;
    }

    /** Click derecho: hablar. Con una rienda o una etiqueta en la mano hace lo de siempre. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.getItemInHand(hand).is(Items.LEAD) || player.getItemInHand(hand).is(Items.NAME_TAG)) {
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer talker) {
            if (isSleeping()) {
                stopSleeping();
            }
            Dialogue.open(talker, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new CityNavigation(this, level);
    }

    /** En una escalera de mano la altura la manda el proximo paso del camino: el de vanilla no sube si no se choca con algo. */
    private void climb() {
        if (!onClimbable() || onGround()) {
            hanging = 0;
            hungAt = getY();
            return;
        }
        CityNavigation navigation = (CityNavigation) getNavigation();
        if (Math.abs(getY() - hungAt) > 1.0) {
            hungAt = getY();
            hanging = 0;
        } else if (++hanging > HANGING && !isSleeping()) { // ni sube ni baja: que no se quede ahi
            hanging = 0;
            navigation.letGo();
        }
        Path path = navigation.getPath();
        fallDistance = 0.0F;
        if (path == null || path.isDone()) {
            if (navigation.isLettingGo()) {
                setDeltaMovement(0.0, -0.15, 0.0);
                setJumping(false);
                getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
            }
            return;
        }
        Node next = path.getNextNode();
        // para salir de la escalera hay que pasar apenas el borde del piso, y sostenerse mientras camina hacia el costado
        boolean aside = next.x != getBlockX() || next.z != getBlockZ();
        double up = next.y + (aside ? 0.12 : 0.0) - getY();
        setDeltaMovement(getDeltaMovement().x, up > 0.05 ? Math.min(0.2, up + 0.08) : up < -0.1 ? -0.15 : aside ? 0.08 : getDeltaMovement().y, getDeltaMovement().z);
    }

    @Override
    protected void blockUsingShield(LivingEntity attacker) {
        super.blockUsingShield(attacker);
        if (attacker.getMainHandItem().canDisableShield(getUseItem(), this, attacker)) {
            reflexes.shatter();
        }
    }

    /** Su animal lo espera donde lo dejo. Queda marcado como de el: otro no se lo lleva sin robarlo (social.Taming). */
    @Override
    public void stopRiding() {
        if (getVehicle() instanceof Mob animal && !level().isClientSide()) {
            animal.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(RIDER);
            animal.restrictTo(animal.blockPosition(), 5);
            Taming.own(animal, getKingdom());
            mount = animal.getUUID();
            onFoot = 600 + random.nextInt(1200);
        }
        super.stopRiding();
    }

    /** El animal que dejo cerca, si sigue ahi, solo y siendo suyo. */
    @Nullable
    Mob mount() {
        return mount != null && level() instanceof ServerLevel server && server.getEntity(mount) instanceof Mob animal && animal.isAlive() && !animal.isVehicle() && Taming.isOwned(animal)
                && distanceToSqr(animal) < 1024.0 ? animal : null;
    }

    boolean isRested() {
        return onFoot <= 0;
    }

    /** Cada tanto se baja a caminar un rato, sin irse lejos del animal. */
    private void stretch() {
        onFoot -= 10;
        if (getVehicle() instanceof Mob && getTarget() == null && !soldier && !roams && !mind.isAlarmed() && random.nextInt(180) == 0 && level().getNearestPlayer(this, 64.0) != null) {
            stopRiding();
        }
    }

    // ------------------------------------------------------------------ el mercado (ver social.Market)

    @Nullable
    public BlockPos stall() {
        return stall;
    }

    void attend(@Nullable BlockPos spot) {
        stall = spot;
        if (spot == null) {
            buyer = null;
        }
    }

    /** Ya esta parado atras del mostrador. */
    public boolean isSelling() {
        return stall != null && distanceToSqr(Vec3.atBottomCenterOf(stall)) < 0.6;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        buyer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return buyer;
    }

    @Override
    public MerchantOffers getOffers() {
        long today = level().getDayTime() / 24000;
        if (goodsDay != today) {
            goodsDay = today;
            goods = Market.today(this, today);
        }
        return goods;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(getNotifyTradeSound(), 0.6F, 1.1F);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.CHAIN_PLACE; // el ruido de las monedas
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide();
    }

    public void useDoors(boolean use) {
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(use);
        }
    }

    /** Persiguiendo a un criminal se aleja de su puesto. */
    @Override
    public boolean isWithinRestriction(BlockPos pos) {
        return super.isWithinRestriction(pos) || soldier && !isArcher() && getTarget() != null && (hunting || getRestrictCenter().distSqr(pos) < SALLY * SALLY)
                || getTarget() instanceof Player player && mind.isAfter(player)
                && (mind.isAlarmed() || getRestrictCenter().distSqr(pos) < HuntCriminalGoal.FARTHEST * HuntCriminalGoal.FARTHEST);
    }

    // ------------------------------------------------------------------ montado (ver Mounts)

    /** Maneja cualquier animal en el que este subido, aunque ese animal solo obedezca a jugadores. */
    @Nullable
    @Override
    public Entity getControlledVehicle() {
        return getVehicle() instanceof Mob mount ? mount : super.getControlledVehicle();
    }

    /** Lejos de todos y sin nada que hacer alcanza con uno de cada cuatro ticks: una ciudad grande tiene casi doscientos. */
    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (!counted) {
                counted = true;
                if (isSurplus()) {
                    discard();
                    return;
                }
            }
            if (getNumber() == 0) {
                this.entityData.set(NUMBER, Introductions.nextNumber((ServerLevel) level(), this));
            }
            if ((tickCount + getId()) % 20 == 0) {
                far = level().getNearestPlayer(this, 48.0) == null;
            }
            // con la cuenta del servidor, como Mob.serverAiStep: con tickCount a la mitad le tocaban siempre los ticks en los que no se empieza ninguna tarea
            if (far && (level().getServer().getTickCount() + getId()) % 4 != 0 && isIdle()) {
                return;
            }
        }
        super.tick();
    }

    /**
     * Las ciudades de antes tenian el doble de gente y dos guardias por vecino: las ya generadas quedan con la misma proporcion que las nuevas. Se quedan
     * los que tuvieron trato con un jugador y los que van montados.
     */
    private boolean isSurplus() {
        int keep = switch (job()) {
            case GUARD -> 22;
            case ARCHER -> 33;
            case MAGE, BUILDER, HEALER -> 40;
            default -> 100;
        };
        return hasRestriction() && !isPassenger() && !mind.isAcquainted() && Math.floorMod(getUUID().hashCode() >>> 7, 100) >= keep;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        if (isGuard() && byPlayer) {
            GuardGear.drop(this);
        }
        if (byPlayer && !isBaby() && level().dimension() == Level.END) {
            pockets(looting);
        }
    }

    /** Lo que llevan encima los que viven en el End, que no es poco. */
    private void pockets(int looting) {
        LootTable table = level().getServer().getLootData().getLootTable(ResourceLocation.fromNamespaceAndPath("tcorigenes", "entities/end_dweller"));
        table.getRandomItems(new LootParams.Builder((ServerLevel) level()).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this)
                .withLuck(looting).create(LootContextParamSets.GIFT)).forEach(this::spawnAtLocation);
    }

    /** Un guardia no lastima a otro de los suyos sin querer, le pegue como le pegue: un barrido, un virote o un hechizo. A un vecino si. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isBaby() && source.getEntity() instanceof LivingEntity by) { // a un chico nadie lo lastima: grita y sale corriendo
            if (!level().isClientSide() && by != this) {
                setLastHurtByMob(by);
                Crimes.scare(this, by);
            }
            return false;
        }
        return !(isGuard() && source.getEntity() instanceof FactionNpcEntity by && by != this && by.isGuard() && by.getTarget() != this && isAlliedTo(by)) && super.hurt(source, amount);
    }

    /** El que le esta tirando flechas ahora mismo, o null. */
    @Nullable
    LivingEntity shooter() {
        return reflexes.shooter();
    }

    boolean isCovering() {
        return reflexes.isCovering();
    }

    // ------------------------------------------------------------------ los chicos

    /** Es un chico: no pelea, no tiene oficio, no acompaña a nadie y nadie lo puede lastimar ni corromper. */
    @Override
    public boolean isBaby() {
        return this.entityData.get(CHILD);
    }

    @Override
    public float getScale() {
        return isBaby() ? CHILD_SIZE : 1.0F;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(isBaby() ? null : target);
    }

    // ------------------------------------------------------------------ la altura de los gigantes

    /** Parado choca con lo que tenga a la altura de la cabeza. En paz se agacha para pasar por una puerta; peleando no: la rompe (BreachGoal). */
    private void stoop() {
        boolean low = isSleeping() || !hasRoom(position());
        Path way = getNavigation().getPath();
        for (int i = 0; !low && getTarget() == null && way != null && i < 3 && way.getNextNodeIndex() + i < way.getNodeCount(); i++) {
            low = !hasRoom(Vec3.atBottomCenterOf(way.getNodePos(way.getNextNodeIndex() + i)));
        }
        entityData.set(STOOPED, low);
    }

    private boolean hasRoom(Vec3 at) {
        return level().noCollision(this, GIANT.makeBoundingBox(at.add(0.0, 0.02, 0.0)).deflate(0.06, 0.0, 0.06));
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return pose != Pose.SLEEPING && !isBaby() && getPeople() == Kingdom.People.GIANT && !entityData.get(STOOPED) ? GIANT : super.getDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STOOPED.equals(key) || PEOPLE.equals(key) || CHILD.equals(key)) {
            refreshDimensions();
        }
    }

    public float stoop(float partialTick) {
        return Mth.lerp(partialTick, stoopBefore, stoop);
    }

    private boolean isIdle() {
        return isAlive() && onGround() && !isPassenger() && !isVehicle() && hurtTime == 0 && !isOnFire() && getTarget() == null && mind.leader() == null
                && getNavigation().isDone() && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4;
    }

    /** Directo de las listas: Better Mob Combat busca los datos del arma en cada consulta de Mob, y se consulta decenas de veces por tick. */
    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ((List<ItemStack>) (slot.isArmor() ? getArmorSlots() : getHandSlots())).get(slot.getIndex());
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide()) {
            climb();
            reflexes.tick();
            if (tickCount % 3 == 0 && getPeople() == Kingdom.People.GIANT && !isBaby()) {
                stoop();
            }
        } else {
            stoopBefore = stoop;
            stoop += ((entityData.get(STOOPED) ? 1.0F : 0.0F) - stoop) * 0.3F;
        }
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (!RacialAbilities.isServant(this)) {
            mind.tick();
        }
        if (tickCount % 10 == 0) {
            stretch();
        }
        if (roams && tickCount % 100 == 0) {
            wander();
        }
        if (soldier && tickCount % 10 == 0) {
            unseen = getTarget() == null || getSensing().hasLineOfSight(getTarget()) ? 0 : unseen + 1;
            if (getTarget() != null && !isWorthFighting(getTarget())) {
                setTarget(null);
                unseen = 0;
            }
        }
        if (getVehicle() instanceof Mob mount) {
            AttributeInstance pace = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (pace != null && pace.getModifier(RIDER) == null) {
                pace.addTransientModifier(new AttributeModifier(RIDER, "rider", RIDE - pace.getBaseValue(), AttributeModifier.Operation.ADDITION));
                if (mount instanceof Camel camel) { // decide por su cuenta aunque lleve jinete: pasea y se sienta en medio de una pelea
                    camel.getBrain().removeAllBehaviors();
                    camel.standUpInstantly();
                }
            }
            if (mount.getControllingPassenger() != this) {
                // las monturas de otros mods solo obedecen a un jugador: sin objetivos propios (menos flotar) no se escapan ni pasean por su cuenta.
                // shortcut: si el jinete muere quedan quietas hasta que se recargue el chunk
                mount.goalSelector.removeAllGoals(goal -> !(goal instanceof FloatGoal));
                mount.targetSelector.removeAllGoals(goal -> true);
            }
        }
        if (NpcRaces.of(this) == Race.ANGEL && !onGround() && getDeltaMovement().y < -0.08) {
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.7, 1.0)); // planea, como los jugadores angel
        }
    }

    /**
     * Quieto en el piso o acostado, uno de cada cuatro ticks: ver con que bloques choca al caer es lo que mas pesa de una ciudad en calma. Si le sacan el piso
     * empieza a caer a lo sumo tres ticks despues; si algo lo empuja ya no esta quieto.
     */
    @Override
    public void travel(Vec3 input) {
        if (!level().isClientSide() && (tickCount + getId()) % 4 != 0 && isStill(input)) {
            return;
        }
        super.travel(input);
    }

    private boolean isStill(Vec3 input) {
        Vec3 speed = getDeltaMovement();
        return (onGround() || isSleeping()) && input.lengthSqr() < 1.0E-7 && speed.horizontalDistanceSqr() < 1.0E-7 && speed.y <= 0.0 && speed.y > -0.1
                && hurtTime == 0 && !isPassenger() && !isVehicle() && !isInWater() && !isInLava();
    }

    @Override
    public boolean removeWhenFarAway(double distanceSq) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        // La gente de Deiros vive en el Nether y los demonios de cualquier reino tampoco sienten el fuego.
        return getKingdom().faction == Faction.DEIROS || getPeople() == Kingdom.People.DEMON || super.fireImmune();
    }
}
