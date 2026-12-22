// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Caronte, el primer guardian. Pelea en dos partes: primero sobre su barca, dando vueltas a la isla (lo que se golpea es la barca), y cuando se la
 * rompen flota en la lava y hay que perseguirlo navegando con la misma barca, que queda para el jugador.
 * Se mueve solo, sin la IA ni la fisica del juego: es un barco de 24 bloques en un lago de lava.
 */
public class CaronteEntity extends Monster implements GeoEntity {
    public static final int DORMIDO = 0, NAVEGA = 1, EMBISTE = 2, VARADO = 3, DERIVA = 4;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(CaronteEntity.class, EntityDataSerializers.INT);

    private static final double BOAT_HEALTH = 60_000.0, OWN_HEALTH = 90_000.0;
    /** Ningun golpe saca mas que esto de su vida: hay armas en el pack que lo matarian de una. */
    private static final float MAX_HIT = 0.03F;
    /** Caronte va parado atras del centro de la barca. */
    private static final double STERN = 4.9;
    private static final double SURFACE = HellShape.LAKE + 0.9, AFLOAT = HellShape.LAKE, BEACHED = HellShape.LAKE + 2;
    /** Angulo alrededor de la isla (0 = norte). Al sur esta el muelle: no pasa. */
    private static final double LIMIT = 2.45;
    private static final double SIGHT = 95.0;
    private static final int RAM_WARNING = 34, STRANDED = 130, GLIDE = 50, DIVE = 44, GEYSER = 28;

    private static final RawAnimation NAVEGAR = RawAnimation.begin().thenLoop("animation.caronte.navegar");
    private static final RawAnimation FLOTAR = RawAnimation.begin().thenLoop("animation.caronte.flotar");
    private static final RawAnimation EMBESTIR = RawAnimation.begin().thenLoop("animation.caronte.embestir");
    private static final RawAnimation ENCALLADO = RawAnimation.begin().thenLoop("animation.caronte.varado");
    private static final RawAnimation MUERTE = RawAnimation.begin().thenPlayAndHold("animation.caronte.muerte");

    private enum Attack { NONE, REMAZO, ALMAS, MAREA, GEISERES }

    private static final class Soul {
        private Vec3 pos, speed;
        private int life = 130;

        private Soul(Vec3 pos, Vec3 speed) {
            this.pos = pos;
            this.speed = speed;
        }
    }

    private static final class Wave {
        private final Vec3 center;
        private final Set<UUID> hit = new HashSet<>();
        private double radius = 5.0;

        private Wave(Vec3 center) {
            this.center = center;
        }
    }

    private static final class Geyser {
        private final Vec3 pos;
        private int age;

        private Geyser(Vec3 pos) {
            this.pos = pos;
        }
    }

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("tcorigenes.hell.bar.boat"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private final List<Soul> souls = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Geyser> geysers = new ArrayList<>();
    private final Map<UUID, Vec3> lastSeen = new HashMap<>();
    private final Set<UUID> rammed = new HashSet<>();

    private double angle, speed, away = 7.0;
    private int heading = 1;
    private Attack attack = Attack.NONE;
    private int attackTick, cooldown = 60, attacksDone, stateTick, alone, dive;
    private Vec3 ramFrom = Vec3.ZERO, ramTo = Vec3.ZERO, glideFrom;
    private double ramDone;
    /** Hacia donde mira el. Aparte porque el control de mirada del juego endereza la cabeza en cada tick. */
    private float facing;

    public CaronteEntity(EntityType<? extends CaronteEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.xpReward = 1500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, BOAT_HEALTH).add(Attributes.ATTACK_DAMAGE, 90.0).add(Attributes.FOLLOW_RANGE, SIGHT)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STATE, DORMIDO);
    }

    public int state() {
        return this.entityData.get(STATE);
    }

    public boolean onBoat() {
        return state() != DERIVA;
    }

    private void state(int state) {
        this.entityData.set(STATE, state);
        this.stateTick = 0;
    }

    // ------------------------------------------------------------------ animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "cuerpo", 8, state -> state.setAndContinue(isDeadOrDying() ? MUERTE : switch (state()) {
            case EMBISTE -> EMBESTIR;
            case VARADO -> ENCALLADO;
            case DERIVA -> FLOTAR;
            default -> NAVEGAR;
        })));
        AnimationController<CaronteEntity> attacks = new AnimationController<>(this, "ataque", 4, state -> PlayState.STOP);
        for (String name : List.of("remazo", "almas", "marea")) {
            attacks.triggerableAnim(name, RawAnimation.begin().thenPlay("animation.caronte." + name));
        }
        controllers.add(attacks);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    // ------------------------------------------------------------------ cuerpo

    /** La barca es larga: la caja se ajusta a hacia donde apunta. Sin barca queda solo el. */
    @Override
    protected AABB makeBoundingBox() {
        if (this.entityData == null || !onBoat()) { // el constructor de Entity la pide antes de que existan los datos
            return AABB.ofSize(position().add(0.0, 5.0, 0.0), 4.0, 10.5, 4.0);
        }
        double yaw = Math.toRadians(getYRot()), sin = Math.abs(Math.sin(yaw)), cos = Math.abs(Math.cos(yaw));
        return AABB.ofSize(position().add(0.0, 4.0, 0.0), sin * 17.0 + cos * 6.0, 8.0, cos * 17.0 + sin * 6.0);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(12.0);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() { // el cuerpo es la barca: apunta a donde navega
            }
        };
    }

    @Override
    public void travel(Vec3 input) {
    }

    @Override
    protected void pushEntities() {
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
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == Difficulty.PEACEFUL) {
            discard();
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL) || dive > 0 || super.isInvulnerableTo(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return onBoat() ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (state() == DORMIDO && source.getEntity() instanceof ServerPlayer) {
                wake();
            }
            amount = Math.min(state() == VARADO ? amount * 1.5F : amount, getMaxHealth() * MAX_HIT);
        }
        return super.hurt(source, amount);
    }

    /** La primera vez no muere el: se rompe la barca. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && onBoat()) {
            breakBoat();
            return;
        }
        if (level() instanceof ServerLevel level) {
            for (ServerPlayer player : fighters()) {
                HellEvents.beat(player, HellEvents.CARONTE);
                player.sendSystemMessage(Component.translatable("tcorigenes.hell.caronte.death"));
            }
            sound(SoundEvents.TOTEM_USE, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 5.0, getZ(), 160, 2.0, 4.0, 2.0, 0.12);
        }
        super.die(source);
    }

    /** Se hunde despacio, con el farol en alto. */
    @Override
    protected void tickDeath() {
        if (++this.deathTime < 80) {
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.LAVA, getX(), SURFACE, getZ(), 6, 1.5, 0.2, 1.5, 0.0);
            }
        } else if (!level().isClientSide && !isRemoved()) {
            remove(Entity.RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ cada tick

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && !isRemoved()) {
            setDeltaMovement(Vec3.ZERO);
            if (isDeadOrDying()) {
                bar.setProgress(0.0F);
            } else {
                think(level);
            }
        }
        this.yBodyRot = getYRot();
        setBoundingBox(makeBoundingBox());
    }

    private List<ServerPlayer> fighters() {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            if (player.isAlive() && !player.isSpectator() && HellEvents.nearFerry(player, SIGHT)) {
                out.add(player);
            }
        }
        return out;
    }

    private ServerPlayer target(List<ServerPlayer> fighters) {
        ServerPlayer best = null;
        for (ServerPlayer player : fighters) {
            if (!player.isCreative() && (best == null || player.distanceToSqr(this) < best.distanceToSqr(this))) {
                best = player;
            }
        }
        return best;
    }

    private void think(ServerLevel level) {
        stateTick++;
        List<ServerPlayer> fighters = fighters();
        ServerPlayer target = target(fighters);
        if (tickCount % 20 == 0) {
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (state() == DORMIDO || !fighters.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            if (state() != DORMIDO) {
                fighters.forEach(bar::addPlayer);
            }
            if (state() == DERIVA) {
                fighters.forEach(this::giveBoat); // tambien para el que llego tarde
            }
        }
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        alone = fighters.isEmpty() ? alone + 1 : 0;
        if (alone > 200) { // todos muertos o se fueron: la proxima vez empieza de nuevo
            discard();
            return;
        }
        switch (state()) {
            case DORMIDO -> {
                sail(0.0);
                if (fighters.stream().anyMatch(p -> isle(p.getX(), p.getZ()) < 1.0 && Math.abs(p.getY() - BEACHED) < 12.0)) {
                    wake();
                }
            }
            case NAVEGA -> {
                sail(attack == Attack.NONE ? 0.36 : 0.14);
                if (target != null) {
                    chooseAttack(target);
                }
            }
            case EMBISTE -> ram(level, fighters);
            case VARADO -> {
                if (stateTick > STRANDED) {
                    glideFrom = position();
                    angle = nearestAngle(getX(), getZ());
                    state(NAVEGA);
                    sound(SoundEvents.TRIDENT_RIPTIDE_2, 2.0F, 0.6F);
                }
            }
            default -> drift(level, target);
        }
        if (attack != Attack.NONE) {
            attackTick++;
            runAttack(level, target, fighters);
        }
        tickSouls(level, fighters);
        tickWaves(level, fighters);
        tickGeysers(level, fighters);
        for (ServerPlayer player : fighters) {
            lastSeen.put(player.getUUID(), player.position());
        }
        if (target != null) { // el cuerpo mira al jugador aunque la barca vaya para otro lado
            Vec3 ferryman = ferryman();
            facing = Mth.approachDegrees(facing, yaw(target.getX() - ferryman.x, target.getZ() - ferryman.z), 9.0F);
        } else {
            facing = Mth.approachDegrees(facing, getYRot(), 4.0F);
        }
        setYHeadRot(facing);
    }

    // ------------------------------------------------------------------ moverse

    /** Cuanto falta para el borde de la isla: 0 en el centro, 1 en la orilla. */
    static double isle(double x, double z) {
        return Math.hypot(x / HellShape.ISLE_X, (z - HellShape.FERRY_Z) / HellShape.ISLE_Z);
    }

    private static Vec3 ring(double angle, double away) {
        return new Vec3(Math.sin(angle) * (HellShape.ISLE_X + away), AFLOAT, HellShape.FERRY_Z - Math.cos(angle) * (HellShape.ISLE_Z + away));
    }

    private static double nearestAngle(double x, double z) {
        return Mth.clamp(Math.atan2(x / HellShape.ISLE_X, (HellShape.FERRY_Z - z) / HellShape.ISLE_Z), -LIMIT, LIMIT);
    }

    /** El angulo del jugador. Del lado del muelle vale el extremo que le quede mas cerca a la barca, para que no dude entre los dos. */
    private double side(ServerPlayer target) {
        double at = Math.atan2(target.getX() / HellShape.ISLE_X, (HellShape.FERRY_Z - target.getZ()) / HellShape.ISLE_Z);
        return Math.abs(at) > LIMIT ? Math.copySign(LIMIT, angle) : at;
    }

    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private Vec3 forward() {
        double yaw = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    /** Donde esta parado el, sobre la barca o sin ella. */
    private Vec3 ferryman() {
        return onBoat() ? position().subtract(forward().scale(STERN)) : position();
    }

    /** Avanza por el anillo de lava que rodea la isla. */
    private void step(double wanted) {
        speed = Mth.lerp(0.06, speed, wanted * heading);
        double pace = Math.hypot(Math.cos(angle) * (HellShape.ISLE_X + away), Math.sin(angle) * (HellShape.ISLE_Z + away));
        angle += speed / Math.max(8.0, pace);
        if (Math.abs(angle) > LIMIT) {
            angle = Mth.clamp(angle, -LIMIT, LIMIT);
            heading = angle > 0 ? -1 : 1;
        }
    }

    private void sail(double wanted) {
        ServerPlayer target = target(fighters());
        if (target != null) { // va y viene por el lado donde esta el jugador
            double off = angle - side(target);
            if (Math.abs(off) > 0.85) {
                heading = off > 0 ? -1 : 1;
                wanted *= 1.7; // esta lejos: se apura
            }
        }
        away = Mth.lerp(0.05, away, attack == Attack.REMAZO ? 3.6 : 7.0);
        step(wanted);
        Vec3 to = ring(angle, away);
        if (glideFrom != null) { // vuelve de la isla al agua, marcha atras
            double t = Math.min(1.0, stateTick / (double) GLIDE), k = t * t * (3 - 2 * t);
            to = glideFrom.lerp(to, k);
            if (t >= 1.0) {
                glideFrom = null;
            }
        }
        Vec3 tangent = ring(angle + 0.02 * heading, away).subtract(ring(angle, away));
        setYRot(Mth.approachDegrees(getYRot(), yaw(tangent.x, tangent.z), 2.6F));
        setPos(to);
        if (tickCount % 3 == 0 && level() instanceof ServerLevel level) {
            Vec3 bow = to.add(forward().scale(10.0));
            level.sendParticles(ParticleTypes.LAVA, bow.x, SURFACE, bow.z, 2, 1.5, 0.1, 1.5, 0.0);
        }
    }

    private void wake() {
        state(NAVEGA);
        cooldown = 70;
        sound(SoundEvents.WITHER_SPAWN, 2.0F, 0.6F);
        for (ServerPlayer player : fighters()) {
            player.sendSystemMessage(Component.translatable("tcorigenes.hell.caronte.wake"));
        }
    }

    // ------------------------------------------------------------------ primera parte: la embestida

    private void startRam(ServerPlayer target) {
        double x = target.getX(), z = target.getZ();
        double edge = isle(x, z);
        if (edge > 0.65) { // que termine siempre arriba de la isla
            x *= 0.65 / edge;
            z = HellShape.FERRY_Z + (z - HellShape.FERRY_Z) * 0.65 / edge;
        }
        ramFrom = position();
        ramTo = new Vec3(x, BEACHED, z);
        ramDone = 0.0;
        rammed.clear();
        attack = Attack.NONE;
        state(EMBISTE);
        sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
    }

    private void ram(ServerLevel level, List<ServerPlayer> fighters) {
        Vec3 path = new Vec3(ramTo.x - ramFrom.x, 0.0, ramTo.z - ramFrom.z);
        double length = path.length();
        Vec3 way = path.scale(1.0 / Math.max(0.01, length));
        setYRot(Mth.approachDegrees(getYRot(), yaw(way.x, way.z), stateTick < RAM_WARNING ? 7.0F : 20.0F));
        if (stateTick < RAM_WARNING) {
            setPos(ramFrom.subtract(way.scale(stateTick * 0.09))); // toma carrera
            if (stateTick % 3 == 0) {
                for (double d = 6.0; d < length + 12.0; d += 2.0) { // el camino que va a hacer, a lo ancho de la barca
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3 mark = ramFrom.add(way.scale(d)).add(-way.z * 3.4 * side, 0.0, way.x * 3.4 * side);
                        particle(level, ParticleTypes.SOUL_FIRE_FLAME, mark.x, BEACHED + 0.2, mark.z);
                    }
                }
            }
            return;
        }
        double start = RAM_WARNING * 0.09;
        ramDone += Math.min(1.5, 0.35 + (stateTick - RAM_WARNING) * 0.12);
        double done = Math.min(ramDone, length + start);
        Vec3 at = ramFrom.add(way.scale(done - start));
        setPos(at.x, Mth.lerp(Math.min(1.0, done / 10.0), AFLOAT, BEACHED), at.z);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, BEACHED + 0.5, at.z, 6, 3.0, 0.4, 3.0, 0.02);
        for (ServerPlayer player : fighters) {
            Vec3 to = player.position().subtract(at);
            double along = to.x * way.x + to.z * way.z, side = -to.x * way.z + to.z * way.x;
            if (Math.abs(along) < 12.5 && Math.abs(side) < 4.2 && to.y > -3.0 && to.y < 7.0 && rammed.add(player.getUUID())) {
                strike(player, 1.45F, new Vec3(-way.z * Math.signum(side), 0.0, way.x * Math.signum(side)), 1.7);
            }
        }
        if (done >= length + start) {
            state(VARADO);
            cooldown = 40;
            sound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
            sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 3.0F, 0.6F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), at.x, BEACHED + 0.5, at.z, 200, 5.0, 0.5, 5.0, 0.3);
        }
    }

    // ------------------------------------------------------------------ ataques

    private void chooseAttack(ServerPlayer target) {
        if (attack != Attack.NONE || glideFrom != null || --cooldown > 0) {
            return;
        }
        attacksDone++;
        if (onBoat() && attacksDone % 4 == 3 && isle(target.getX(), target.getZ()) < 1.1) { // la oportunidad de pegarle de cerca nunca tarda
            startRam(target);
            return;
        }
        double distance = ferryman().distanceTo(target.position());
        if (distance < (onBoat() ? 15.0 : 9.0) && random.nextInt(3) > 0) {
            begin(Attack.REMAZO, "remazo");
        } else if (random.nextBoolean()) {
            begin(Attack.ALMAS, "almas");
        } else if (onBoat()) {
            begin(Attack.MAREA, "marea");
        } else {
            begin(Attack.GEISERES, "marea");
        }
    }

    private void begin(Attack next, String animation) {
        attack = next;
        attackTick = 0;
        triggerAnim("ataque", animation);
    }

    private void end(int rest) {
        attack = Attack.NONE;
        cooldown = rest + random.nextInt(25);
    }

    private void runAttack(ServerLevel level, ServerPlayer target, List<ServerPlayer> fighters) {
        Vec3 from = ferryman();
        switch (attack) {
            case REMAZO -> {
                if (attackTick == 9) {
                    sound(SoundEvents.TRIDENT_RIPTIDE_1, 2.5F, 0.5F);
                } else if (attackTick == 14) {
                    double middle = Math.toRadians(facing);
                    for (int i = -6; i <= 6; i++) { // el arco del remo
                        double a = middle + i * 0.17;
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, from.x - Math.sin(a) * 9.5, BEACHED + 1.2, from.z + Math.cos(a) * 9.5, 1, 0.3, 0.3, 0.3, 0.0);
                    }
                    for (ServerPlayer player : fighters) {
                        Vec3 to = player.position().subtract(from);
                        double off = Mth.wrapDegrees(yaw(to.x, to.z) - facing);
                        if (Math.hypot(to.x, to.z) < 13.0 && Math.abs(to.y) < 9.0 && Math.abs(off) < 75.0) {
                            strike(player, 1.0F, new Vec3(to.x, 0.0, to.z).normalize(), 1.5);
                        }
                    }
                } else if (attackTick >= 26) {
                    end(28);
                }
            }
            case ALMAS -> {
                if (attackTick >= 10 && attackTick <= 34 && attackTick % 4 == 0) {
                    Vec3 lamp = from.add(0.0, 9.5, 0.0);
                    souls.add(new Soul(lamp, new Vec3(random.nextGaussian() * 0.25, 0.35, random.nextGaussian() * 0.25)));
                    level.playSound(null, BlockPos.containing(lamp), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 4.0F, 0.7F + random.nextFloat() * 0.4F);
                } else if (attackTick > 40) {
                    end(40);
                }
            }
            case MAREA -> {
                if (attackTick == 18) {
                    waves.add(new Wave(new Vec3(from.x, BEACHED, from.z)));
                    sound(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.5F);
                } else if (attackTick >= 34) {
                    end(36);
                }
            }
            case GEISERES -> {
                if (attackTick == 18) {
                    sound(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.5F);
                    for (ServerPlayer player : fighters) {
                        Vec3 pace = player.position().subtract(lastSeen.getOrDefault(player.getUUID(), player.position()));
                        for (int i = 0; i < 4; i++) { // adonde va a estar, no adonde esta
                            Vec3 spot = player.position().add(pace.scale(GEYSER * i / 3.0)).add(random.nextGaussian() * i, 0.0, random.nextGaussian() * i);
                            geysers.add(new Geyser(new Vec3(spot.x, SURFACE, spot.z)));
                        }
                    }
                } else if (attackTick >= 34) {
                    end(30);
                }
            }
            default -> {
            }
        }
    }

    private void strike(ServerPlayer player, float force, Vec3 push, double strength) {
        if (player.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * force) && !player.isPassenger()) {
            player.setDeltaMovement(push.x * strength, 0.45, push.z * strength);
            player.hurtMarked = true;
        }
    }

    /** Las almas buscan al jugador pero doblan despacio y se deshacen contra lo solido: las costillas de la isla cubren. */
    private void tickSouls(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Soul> it = souls.iterator(); it.hasNext(); ) {
            Soul soul = it.next();
            ServerPlayer near = null;
            for (ServerPlayer player : fighters) {
                if (!player.isCreative() && (near == null || player.distanceToSqr(soul.pos) < near.distanceToSqr(soul.pos))) {
                    near = player;
                }
            }
            if (near != null) {
                Vec3 want = near.position().add(0.0, 1.0, 0.0).subtract(soul.pos).normalize().scale(0.52);
                soul.speed = soul.speed.lerp(want, soul.life > 115 ? 0.02 : 0.075);
            }
            soul.pos = soul.pos.add(soul.speed);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, soul.pos.x, soul.pos.y, soul.pos.z, 3, 0.12, 0.12, 0.12, 0.005);
            level.sendParticles(ParticleTypes.SOUL, soul.pos.x, soul.pos.y, soul.pos.z, 1, 0.1, 0.1, 0.1, 0.01);
            boolean over = --soul.life <= 0 || !level.getBlockState(BlockPos.containing(soul.pos)).getCollisionShape(level, BlockPos.containing(soul.pos)).isEmpty();
            for (ServerPlayer player : fighters) {
                if (!over && player.getBoundingBox().inflate(0.45).contains(soul.pos)) {
                    strike(player, 0.5F, soul.speed.normalize(), 0.35);
                    over = true;
                }
            }
            if (over) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, soul.pos.x, soul.pos.y, soul.pos.z, 8, 0.3, 0.3, 0.3, 0.05);
                it.remove();
            }
        }
    }

    /** Un anillo de fuego que barre la isla al ras: se salta. */
    private void tickWaves(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            Wave wave = it.next();
            wave.radius += 0.62;
            int points = (int) (wave.radius * 4.2);
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points, x = wave.center.x + Math.cos(a) * wave.radius, z = wave.center.z + Math.sin(a) * wave.radius;
                if (isle(x, z) < 1.02 && (i + tickCount) % 2 == 0) {
                    particle(level, ParticleTypes.FLAME, x, BEACHED + 0.25, z);
                }
            }
            for (ServerPlayer player : fighters) {
                double off = Math.hypot(player.getX() - wave.center.x, player.getZ() - wave.center.z) - wave.radius;
                if (Math.abs(off) < 0.9 && player.getY() < BEACHED + 0.7 && player.getY() > BEACHED - 2.0 && wave.hit.add(player.getUUID())) {
                    strike(player, 0.8F, player.position().subtract(wave.center).multiply(1.0, 0.0, 1.0).normalize(), 0.7);
                    player.setSecondsOnFire(4);
                }
            }
            if (wave.radius > 95.0) {
                it.remove();
            }
        }
    }

    private void tickGeysers(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Geyser> it = geysers.iterator(); it.hasNext(); ) {
            Geyser geyser = it.next();
            if (++geyser.age < GEYSER) {
                if (geyser.age % 2 == 0) {
                    double a = geyser.age * 0.7;
                    particle(level, ParticleTypes.SOUL_FIRE_FLAME, geyser.pos.x + Math.cos(a) * 2.6, geyser.pos.y + 0.2, geyser.pos.z + Math.sin(a) * 2.6);
                    particle(level, ParticleTypes.SOUL_FIRE_FLAME, geyser.pos.x - Math.cos(a) * 2.6, geyser.pos.y + 0.2, geyser.pos.z - Math.sin(a) * 2.6);
                    level.sendParticles(ParticleTypes.LAVA, geyser.pos.x, geyser.pos.y, geyser.pos.z, 1, 1.0, 0.1, 1.0, 0.0);
                }
                continue;
            }
            level.sendParticles(ParticleTypes.FLAME, geyser.pos.x, geyser.pos.y + 4.0, geyser.pos.z, 90, 0.9, 3.0, 0.9, 0.05);
            level.sendParticles(ParticleTypes.LAVA, geyser.pos.x, geyser.pos.y + 1.0, geyser.pos.z, 25, 0.8, 1.0, 0.8, 0.0);
            level.playSound(null, BlockPos.containing(geyser.pos), SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
            for (ServerPlayer player : fighters) {
                if (Math.hypot(player.getX() - geyser.pos.x, player.getZ() - geyser.pos.z) < 2.9 && player.getY() < geyser.pos.y + 8.0) {
                    strike(player, 0.85F, new Vec3(0.0, 0.0, 0.0), 0.0);
                }
            }
            it.remove();
        }
    }

    // ------------------------------------------------------------------ segunda parte: el solo, sobre la lava

    private void breakBoat() {
        ServerLevel level = (ServerLevel) level();
        Vec3 way = forward(), at = position(), own = ferryman();
        for (int i = -5; i <= 5; i++) {
            Vec3 plank = at.add(way.scale(i * 2.2));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CRIMSON_PLANKS.defaultBlockState()), plank.x, plank.y + 2.0, plank.z, 45, 1.8, 1.2, 1.8, 0.35);
            level.sendParticles(ParticleTypes.EXPLOSION, plank.x, plank.y + 2.0, plank.z, 1, 0.5, 0.5, 0.5, 0.0);
        }
        sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 4.0F, 0.5F);
        sound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.7F);
        sound(SoundEvents.WITHER_AMBIENT, 3.0F, 0.5F);
        souls.clear();
        waves.clear();
        attack = Attack.NONE;
        glideFrom = null;
        cooldown = 90;
        state(DERIVA);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(OWN_HEALTH);
        setHealth(getMaxHealth());
        angle = nearestAngle(own.x, own.z);
        away = 10.0;
        glideFrom = own; // si quedo varado en la isla, primero vuelve a la lava
        setPos(own.x, SURFACE, own.z);
        bar.setName(Component.translatable("tcorigenes.hell.bar.caronte"));
        bar.setColor(BossEvent.BossBarColor.RED);
        for (ServerPlayer player : fighters()) {
            giveBoat(player);
            player.sendSystemMessage(Component.translatable("tcorigenes.hell.caronte.boat"));
        }
    }

    private void giveBoat(ServerPlayer player) {
        if (HellEvents.beaten(player, HellEvents.CARONTE) || player.getInventory().contains(ModItems.BARCA_DE_CARONTE.get().getDefaultInstance())) {
            return;
        }
        if (!player.getInventory().add(ModItems.BARCA_DE_CARONTE.get().getDefaultInstance())) {
            player.displayClientMessage(Component.translatable("tcorigenes.hell.no_room"), true); // se la vuelve a ofrecer cuando haga lugar
        }
    }

    private void drift(ServerLevel level, ServerPlayer target) {
        double lift = 0.0;
        if (dive > 0) { // se hunde y sale en otra parte del lago
            dive--;
            lift = -Math.sin(Math.PI * dive / DIVE) * 14.0;
            if (dive == DIVE / 2) {
                double next = angle + (random.nextBoolean() ? 1 : -1) * (1.3 + random.nextDouble());
                angle = Math.abs(next) > LIMIT ? Mth.clamp(2 * angle - next, -LIMIT, LIMIT) : next;
            }
            level.sendParticles(ParticleTypes.LAVA, getX(), SURFACE, getZ(), 5, 2.0, 0.2, 2.0, 0.0);
        } else if (target != null) {
            double off = angle - side(target), distance = position().distanceTo(target.position());
            if (distance < 16.0) { // se escapa del que lo persigue
                heading = off >= 0 ? 1 : -1;
            }
            boolean cornered = Math.abs(angle) > LIMIT - 0.05 && distance < 12.0;
            if (attack == Attack.NONE && (cornered || stateTick % 340 == 339)) {
                dive = DIVE;
                sound(SoundEvents.LAVA_EXTINGUISH, 3.0F, 0.5F);
            }
            if (glideFrom == null) {
                step(attack != Attack.NONE ? 0.1 : distance < 16.0 ? 0.36 : 0.16);
            }
            chooseAttack(target);
        }
        away = 11.0 + 4.0 * Math.sin(stateTick * 0.021);
        Vec3 to = ring(angle, away);
        if (glideFrom != null) {
            double t = Math.min(1.0, stateTick / (double) GLIDE);
            to = glideFrom.lerp(to, t * t * (3 - 2 * t));
            if (t >= 1.0) {
                glideFrom = null;
            }
        }
        setPos(to.x, SURFACE - 0.4 + lift, to.z);
        setYRot(facing);
        if (tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), SURFACE + 0.2, getZ(), 5, 1.4, 0.1, 1.4, 0.01);
        }
    }

    // ------------------------------------------------------------------ ayudas

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, blockPosition().above(4), sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** Una sola, quieta y visible desde lejos: sirve para marcar el suelo. */
    private static void particle(ServerLevel level, ParticleOptions type, double x, double y, double z) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    /** Lo crea HellEvents donde navega cuando nadie lo molesta. */
    static void spawn(ServerLevel level, EntityType<CaronteEntity> type) {
        Vec3 at = ring(0.0, 7.0);
        if (!level.isPositionEntityTicking(BlockPos.containing(at))) { // todavia no cargo: se crearia otro cada segundo porque el juego no lo ve
            return;
        }
        CaronteEntity caronte = type.create(level);
        if (caronte != null) {
            caronte.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
            level.addFreshEntity(caronte);
        }
    }
}
