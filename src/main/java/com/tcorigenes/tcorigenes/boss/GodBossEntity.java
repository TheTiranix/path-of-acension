// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tcorigenes.tcorigenes.hell.MazoItem;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import static java.util.Map.entry;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Los dioses como jefes (huevo de aparicion en el creativo): vuelan y tienen barra de jefe. Cada uno lleva su pelea, con etapas, en un GodFight, y usa modelos de Blockbench
 * con animaciones (GeckoLib, ver GodGeoRenderer); en la ultima etapa son gigantes. Tempo todavia no: persigue, pega, se teletransporta al lado y ciega, y es de cubos
 * (ver GodModelData).
 */
public class GodBossEntity extends Monster implements GeoEntity {
    /** Lo que se ve de una pelea con etapas: cual va, la postura (una animacion del modelo de esa etapa) y hasta donde llega el rayo, desde los pies; cero si no hay. */
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(GodBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> POSE = SynchedEntityData.defineId(GodBossEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Vector3f> BEAM = SynchedEntityData.defineId(GodBossEntity.class, EntityDataSerializers.VECTOR3);
    /** A quien tiene los ojos clavados: su id; en negativo, sin agacharse. Cero, a nadie. */
    private static final EntityDataAccessor<Integer> WATCHED = SynchedEntityData.defineId(GodBossEntity.class, EntityDataSerializers.INT);
    private static final String STAGE_KEY = "pa_etapa";
    /** La vida de cada barra. */
    private static final Map<String, double[]> BARS = Map.of("pater", new double[] {130.0E6, 150.0E6, 200.0E6}, "deiros", new double[] {130.0E6, 150.0E6, 200.0E6},
            "meidris", new double[] {130.0E6, 130.0E6, 160.0E6}, "filis", new double[] {130.0E6, 130.0E6, 160.0E6}, "luna", new double[] {130.0E6, 130.0E6, 160.0E6},
            "nythros", new double[] {110.0E6, 110.0E6, 130.0E6});
    /** El tope de vida del juego (y el que le deja AttributeFix, un millon) no alcanza. */
    private static final double CEILING = 1.0E9;
    /** Los golpes de cada modelo: los dispara el servidor (play) y vuelve solo a la postura. */
    private static final Map<String, String[]> ACTS = Map.ofEntries(
            entry("deiros", new String[] {"tajo", "golpe", "garra", "orbe", "rugido", "aliento", "pasada"}), entry("deiros_final", new String[] {"rayo", "plumas", "espadazo", "grito"}),
            entry("nythros", new String[] {"tajo", "lanzar", "golpe", "esfumar", "aparecer"}), entry("nythros_final", new String[] {"mirada", "latigazo", "devorar"}),
            entry("pater", new String[] {"combo", "giro", "lluvia", "juicio", "aplastar", "arrojar", "atrapar"}), entry("pater_final", new String[] {"tijera", "lluvia", "supernova", "cometas"}),
            entry("meidris", new String[] {"disparo", "lluvia", "raices", "golpe", "salto"}), entry("meidris_final", new String[] {"zarpazo", "raices", "flechazo", "hojas"}),
            entry("luna", new String[] {"corte", "lanzar", "marea", "garras"}), entry("luna_final", new String[] {"zarpazo", "rayo", "lluvia", "medialunas"}),
            entry("filis", new String[] {"palma", "lanzar", "manos", "curar"}), entry("filis_final", new String[] {"aplauso", "grito", "manos", "cardo", "ruedas"}));
    private static final String FINAL = "_final";
    /** La forma final de todos es absurdamente enorme: tantas veces el tamaño del modelo, unos 64 bloques de alto. */
    private static final float GIANT = 4.0F;
    /** Y se mueve a este ritmo: algo de ese tamaño a velocidad normal parece de juguete. */
    private static final double PACE = 2.0 / 3.0;
    private static final double SIGHT = 64.0, GIANT_SIGHT = 160.0;
    /** Los que estan en algun mundo, del servidor o del cliente (ver addGiants). */
    private static final List<GodBossEntity> PRESENT = new CopyOnWriteArrayList<>();
    private static final Map<String, RawAnimation> POSES = new ConcurrentHashMap<>();

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent;
    private final String god;
    private int abilityCooldown = 100;
    /** null en los que todavia no tienen pelea propia. Solo la usa el servidor. */
    @Nullable
    private final GodFight fight;
    /** La muerte que no se discute (/kill): no la frenan las etapas. */
    private boolean condemned;
    /** Solo en el cliente: cuanto lleva girada la mirada hacia abajo y al costado, cuanto esta agachado, y cuando se calculo (ver client.boss.Gaze). */
    public final float[] gaze = new float[4];

    /** Dioses que se dibujan con GodGeoRenderer en vez del modelo de cubos. */
    public static boolean usesGeoModel(String god) {
        return !"tempo".equals(god);
    }

    public GodBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        this.god = key == null ? "pater" : key.getPath().replace("god_", "");
        this.bossEvent = new ServerBossEvent(title(), colorOf(this.god), BossEvent.BossBarOverlay.NOTCHED_10);
        this.fight = switch (this.god) {
            case "deiros" -> new DeirosFight(this);
            case "nythros" -> new NythrosFight(this);
            case "pater" -> new PaterFight(this);
            case "meidris" -> new MeidrisFight(this);
            case "luna" -> new LunaFight(this);
            case "filis" -> new FilisFight(this);
            default -> null;
        };
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 1000;
        this.setNoGravity(true);
        this.setPersistenceRequired();
        if (this.fight != null) {
            raiseCeiling();
            stage(0);
        }
    }

    private static void raiseCeiling() {
        if (Attributes.MAX_HEALTH instanceof RangedAttribute health && health.getMaxValue() < CEILING) {
            ObfuscationReflectionHelper.setPrivateValue(RangedAttribute.class, health, CEILING, "f_22308_"); // maxValue
        }
    }

    private static BossEvent.BossBarColor colorOf(String god) {
        return switch (god) {
            case "pater" -> BossEvent.BossBarColor.WHITE;
            case "deiros" -> BossEvent.BossBarColor.RED;
            case "meidris" -> BossEvent.BossBarColor.YELLOW;
            case "filis" -> BossEvent.BossBarColor.GREEN;
            case "luna" -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PURPLE;
        };
    }

    public String god() {
        return this.god;
    }

    // ------------------------------------------------------------------ las peleas con etapas
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STAGE, 0);
        this.entityData.define(POSE, "");
        this.entityData.define(BEAM, new Vector3f());
        this.entityData.define(WATCHED, 0);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    void stage(int stage) {
        this.entityData.set(STAGE, stage);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(last() ? GIANT_SIGHT : SIGHT);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BARS.get(this.god)[Math.min(stage, GodFight.LAST)]);
        super.setHealth(getMaxHealth());
        this.bossEvent.setName(title());
    }

    /** Cada etapa tiene su nombre; de ahi sabe la barra cual dibujar (GodBars). */
    private Component title() {
        return Component.translatable("entity.tcorigenes.god_" + this.god + (stage() == 0 ? "" : "." + stage()));
    }

    public String pose() {
        return this.entityData.get(POSE);
    }

    void pose(String pose) {
        this.entityData.set(POSE, pose);
    }

    void play(String act) {
        triggerAnim("cuerpo", act);
    }

    public Vec3 beam() {
        return new Vec3(this.entityData.get(BEAM));
    }

    void beam(Vec3 to) {
        this.entityData.set(BEAM, to.toVector3f());
    }

    void watch(@Nullable LivingEntity who, boolean bows) {
        this.entityData.set(WATCHED, who == null ? 0 : bows ? who.getId() : -who.getId());
    }

    @Nullable
    public Entity watched() {
        int id = this.entityData.get(WATCHED);
        return id == 0 ? null : level().getEntity(Math.abs(id));
    }

    /** Se agacha para verlo de cerca: no cuando esta pegando. */
    public boolean bows() {
        return this.entityData.get(WATCHED) > 0;
    }

    /** En la ultima etapa. */
    public boolean last() {
        return this.fight != null && stage() >= GodFight.LAST;
    }

    /** Cuantas veces el tamaño de su modelo. */
    public float size() {
        return last() ? GIANT : 1.0F;
    }

    /**
     * El juego busca entidades solo en las secciones de 16 bloques que toca la busqueda, por donde tienen los pies: a un gigante no lo encontraban ni la espada al
     * costado ni la flecha a la cabeza. Agrega a lo encontrado los gigantes que tocan esa caja (GiantsMixin).
     */
    public static <T extends Entity> void addGiants(Level level, AABB box, EntityTypeTest<Entity, T> type, Predicate<? super T> filter, List<? super T> found) {
        for (GodBossEntity god : PRESENT) {
            if (god.last() && god.level() == level && god.getBoundingBox().intersects(box) && !found.contains(god)) {
                T giant = type.tryCast(god);
                if (giant != null && filter.test(giant)) {
                    found.add(giant);
                }
            }
        }
    }

    /** Si hay un dios en su forma verdadera a menos de esa distancia (de su cuerpo, no de sus pies). */
    public static boolean isTrueFormNear(Entity who, double distance) {
        for (GodBossEntity god : PRESENT) {
            if (god.last() && god.isAlive() && god.level() == who.level() && god.getBoundingBox().distanceToSqr(who.position()) < distance * distance) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        PRESENT.add(this);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        PRESENT.remove(this);
    }

    /** Desde esa altura ve a todos. */
    @Override
    public boolean hasLineOfSight(Entity other) {
        return last() || super.hasLineOfSight(other);
    }

    /** El agua no le hace nada, y revisar los 50 mil bloques que ocupa, en cada tick, se nota. */
    @Override
    protected boolean updateInWaterStateAndDoFluidPushing() {
        return !last() && super.updateInWaterStateAndDoFluidPushing();
    }

    /** El modelo que le toca: en la ultima etapa es otro. */
    public String look() {
        return last() ? this.god + FINAL : this.god;
    }

    boolean isFoe(LivingEntity other) {
        return other == getTarget() || other instanceof Player player && !player.isCreative() && !player.isSpectator() || other instanceof Mob mob && mob.getTarget() == this;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STAGE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return last() ? EntityDimensions.fixed(7.0F * GIANT, 16.0F * GIANT) : super.getDimensions(pose);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(STAGE_KEY, stage());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        if (this.fight != null) {
            stage(Math.min(tag.getInt(STAGE_KEY), GodFight.LAST)); // antes que la vida: cada etapa tiene la suya
        }
        super.readAdditionalSaveData(tag);
    }

    /** Un golpe no se puede saltear una etapa: con la barra vacia no muere, pasa a la siguiente. */
    @Override
    public void setHealth(float health) {
        if (this.fight == null || this.condemned || level().isClientSide || last() || health > 0.0F) { // en la ultima no hay siguiente: un golpe de mas (vida negativa) lo mata
            super.setHealth(health);
            return;
        }
        super.setHealth(1.0F);
        this.fight.advance();
    }

    @Override
    public void kill() {
        this.condemned = true;
        super.kill();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.fight != null && !level().isClientSide && !isInvulnerableTo(source) && this.fight.dodges(source)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.fight != null && source.getEntity() instanceof LivingEntity attacker) {
            this.fight.hurtBy(attacker);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.fight != null) {
            this.yBodyRot = this.yHeadRot = getYRot();
        }
        if (level().isClientSide && "nythros".equals(this.god) && isAlive()) {
            for (int i = 0; i < (last() ? 30 : 3); i++) {
                level().addParticle(ParticleTypes.PORTAL, getRandomX(1.4), getRandomY(), getRandomZ(1.4), (this.random.nextDouble() - 0.5) * 2.0, -this.random.nextDouble(), (this.random.nextDouble() - 0.5) * 2.0);
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (this.fight == null) {
            super.travel(input);
        }
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() { // con pelea propia, el cuerpo apunta a donde dice el servidor
                if (GodBossEntity.this.fight == null) {
                    super.clientTick();
                }
            }
        };
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.fight != null && !level().isClientSide) {
            if (this.fight.dying() > 20) {
                pose("muerte");
            }
            beam(Vec3.ZERO);
        }
    }

    @Override
    protected void tickDeath() {
        if (this.fight == null) {
            super.tickDeath();
        } else if (++this.deathTime >= this.fight.dying() && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, EntityEvent.POOF);
            remove(RemovalReason.KILLED);
        }
    }

    public Deity deity() {
        return Deity.valueOf(this.god.toUpperCase(Locale.ROOT));
    }

    // ---- animaciones (solo los dioses con modelo de Blockbench)
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (this.fight == null) {
            return;
        }
        AnimationController<GodBossEntity> body = new AnimationController<>(this, "cuerpo", 4, state -> pose().isEmpty() ? PlayState.STOP : state.setAndContinue(
                POSES.computeIfAbsent("animation." + look() + "." + pose(), name -> RawAnimation.begin().thenPlay(name)))); // si se repite o se queda, lo dice cada animacion
        body.setAnimationSpeedHandler(god -> god.last() ? PACE : 1.0);
        for (String look : new String[] {this.god, this.god + FINAL}) {
            for (String act : ACTS.get(look)) {
                body.triggerableAnim(act, RawAnimation.begin().thenPlay("animation." + look + "." + act));
            }
        }
        controllers.add(body);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    /** Los modelos son mucho mas anchos que el hitbox: no dejar de dibujarlos cuando solo se ven las alas. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return beam().equals(Vec3.ZERO) ? this.getBoundingBox().inflate(8.0 * size(), 4.0 * size(), 8.0 * size()) : this.getBoundingBox().inflate(130.0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 5_000_000.0) // la de Tempo; los demas, la de cada barra (BARS)
                .add(Attributes.ATTACK_DAMAGE, 500.0)
                .add(Attributes.ARMOR, 30.0)
                .add(Attributes.FOLLOW_RANGE, SIGHT)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.5);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new ChaseGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 48.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Vuela hacia su blanco y lo golpea cuando lo tiene a mano. */
    private static final class ChaseGoal extends Goal {
        private final GodBossEntity boss;
        private int attackDelay;

        ChaseGoal(GodBossEntity boss) {
            this.boss = boss;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return boss.fight == null && boss.getTarget() != null && boss.getTarget().isAlive();
        }

        /** Por defecto un objetivo corre un tick si y uno no, y en el tick que no corre el control de vuelo frena al dios. */
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = boss.getTarget();
            if (target == null) {
                return;
            }
            boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double reach = boss.getBbWidth() * 0.5 + target.getBbWidth() + 2.5;
            if (boss.distanceToSqr(target) > reach * reach) {
                boss.getMoveControl().setWantedPosition(target.getX(), target.getY() + 2.0, target.getZ(), 1.0);
            }
            if (--attackDelay <= 0 && boss.distanceToSqr(target) <= (reach + 1.5) * (reach + 1.5)) {
                attackDelay = 48;
                boss.swing(InteractionHand.MAIN_HAND);
                boss.doHurtTarget(target);
            }
        }
    }

    /** El juego les da 0.02 fijo a los mobs en el aire (0.4 m/s aca: nunca alcanzaban a nadie). Asi van a unos 5 m/s: mas que caminar, menos que correr. */
    @Override
    protected float getFlyingSpeed() {
        return 0.045F;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            return;
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        LivingEntity target = this.getTarget();
        this.setAggressive(target != null);
        if (this.fight != null) {
            if (isAlive()) { // muerto sigue teniendo ticks: le cambiaria la postura a mitad de su muerte
                this.fight.tick((ServerLevel) level(), target);
            }
            return;
        }
        if (target == null) {
            this.noPhysics = false;
            // sin blanco flota a poca altura del suelo
            if (this.level().getBlockState(this.blockPosition().below(3)).isAir()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.01, 0.0));
            }
            return;
        }
        if (--this.abilityCooldown <= 0 && this.distanceToSqr(target) < 40.0 * 40.0) {
            this.abilityCooldown = 90 + this.random.nextInt(60);
            useAbility(target);
        }
    }

    private void useAbility(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (MazoItem.sentenced(this)) {
            return;
        }
        Vec3 spot = target.position().add((this.random.nextDouble() - 0.5) * 12, 3.0, (this.random.nextDouble() - 0.5) * 12);
        this.teleportTo(spot.x, spot.y, spot.z);
        for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(10.0), p -> p.isAlive() && !p.isCreative())) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
        }
        level.playSound(null, this.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    // ---- barra de jefe
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // ---- es un dios: no despawnea, no lo empuja nada y no recibe daño de caida, fuego ni ahogo
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.fight != null && this.fight.changing() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }
}
