// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Lo que comparten los guardianes del Infierno: la barra, con quien pelean, empezar de nuevo si no queda nadie, y el premio de cada jugador.
 * Se mueven solos, sin la IA ni la fisica del juego: son enormes y cada uno tiene su arena, siempre plana y siempre igual.
 */
public abstract class Guardian extends Monster implements GeoEntity {
    public static final int DORMIDO = 0;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
    private static final Map<String, RawAnimation> LOOPS = new HashMap<>();

    private static final class Wave {
        private final Vec3 center;
        private final Set<UUID> hit = new HashSet<>();
        private double radius = 5.0;

        private Wave(Vec3 center) {
            this.center = center;
        }
    }

    protected final ServerBossEvent bar;
    protected final Map<UUID, Vec3> lastSeen = new HashMap<>();
    /** El golpe que esta dando, con el nombre de su animacion; vacio si no hay ninguno. */
    protected String attack = "";
    protected int attackTick, cooldown = 60, stateTick;
    /** Hacia donde mira. Aparte porque el control de mirada del juego endereza la cabeza en cada tick. */
    protected float facing;
    private final HellEvents.Post post;
    private final List<Wave> waves = new ArrayList<>();
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int alone;
    private double pace;

    protected Guardian(EntityType<? extends Guardian> type, Level level, HellEvents.Post post, BossEvent.BossBarColor color) {
        super(type, level);
        this.post = post;
        this.bar = new ServerBossEvent(Component.translatable("tcorigenes.hell.bar." + post.name()), color, BossEvent.BossBarOverlay.NOTCHED_10);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.xpReward = 1500;
    }

    protected static AttributeSupplier.Builder attributes(double health, double damage) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.FOLLOW_RANGE, 95.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Un tick de pelea. target es el jugador mas cercano, o null. */
    protected abstract void fight(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target);

    /** 0 en el centro de su arena, 1 en el borde. */
    protected abstract double edge(double x, double z);

    /** Altura a la que pisan los jugadores. */
    protected abstract double ground();

    /** La animacion que se repite segun lo que este haciendo (se elige en el cliente). */
    protected abstract String pose();

    /** Los golpes: animaciones que se disparan desde el servidor. */
    protected abstract List<String> moves();

    // ------------------------------------------------------------------ estado y animaciones

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STATE, DORMIDO);
    }

    public int state() {
        return this.entityData.get(STATE);
    }

    protected void state(int state) {
        this.entityData.set(STATE, state);
        this.stateTick = 0;
    }

    private static RawAnimation loop(String name) {
        return LOOPS.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop("animation." + key));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // uno solo para todo: con otro para los golpes, el cuerpo pegaba un salto al terminar cada uno
        AnimationController<Guardian> body = new AnimationController<>(this, "cuerpo", 4, state -> state.setAndContinue(loop(post.name() + "." + pose())));
        for (String name : moves()) {
            body.triggerableAnim(name, RawAnimation.begin().thenPlay("animation." + post.name() + "." + name));
        }
        body.setAnimationSpeedHandler(guardian -> guardian.isDeadOrDying() ? 1.0 : guardian.tempo());
        controllers.add(body.triggerableAnim("muerte", RawAnimation.begin().thenPlayAndHold("animation." + post.name() + ".muerte")));
    }

    /** A que velocidad van sus animaciones. */
    protected double tempo() {
        return 1.0;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    /** Bloques por tick, suavizado (solo en el cliente, para elegir la animacion). */
    protected double pace() {
        return pace;
    }

    // ------------------------------------------------------------------ cuerpo

    /** Caja alargada hacia donde apunta: el juego solo tiene cajas cuadradas y estos son mucho mas largos que anchos. */
    protected AABB oriented(double length, double width, double height) {
        double yaw = Math.toRadians(getYRot()), sin = Math.abs(Math.sin(yaw)), cos = Math.abs(Math.cos(yaw));
        return AABB.ofSize(position().add(0.0, height / 2, 0.0), sin * length + cos * width, height, cos * length + sin * width);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(12.0);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() { // el cuerpo apunta a donde dice el servidor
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
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    /** Cansado, encallado o caido: recibe la mitad mas. */
    protected boolean exposed() {
        return false;
    }

    protected void wake() {
        cooldown = 70;
        sound(SoundEvents.WITHER_SPAWN, 2.0F, 0.6F);
        say("wake");
    }

    /** Una frase suya a todos los que pelean. */
    protected void say(String line) {
        for (ServerPlayer player : fighters()) {
            player.sendSystemMessage(Component.translatable("tcorigenes.hell." + post.name() + "." + line));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (state() == DORMIDO && source.getEntity() instanceof ServerPlayer) {
                wake();
            }
            amount *= exposed() ? 1.5F : 1.0F;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            say("death");
            for (ServerPlayer player : fighters()) {
                HellEvents.beat(player, post);
            }
            triggerAnim("cuerpo", "muerte");
            sound(SoundEvents.TOTEM_USE, 2.0F, 0.5F);
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 5.0, getZ(), 160, 2.0, 4.0, 2.0, 0.12);
        }
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (++this.deathTime >= 90 && !level().isClientSide && !isRemoved()) {
            remove(RemovalReason.KILLED);
        }
    }

    /** Al irse lejos o a otra dimension el jefe se descarga sin pasar por remove, y la barra quedaba pegada en la pantalla. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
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
        pace = Mth.lerp(0.25, pace, Math.hypot(getX() - xo, getZ() - zo));
    }

    protected List<ServerPlayer> fighters() {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            if (player.isAlive() && !player.isSpectator() && post.near(player)) {
                out.add(player);
            }
        }
        return out;
    }

    protected ServerPlayer target(List<ServerPlayer> fighters) {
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
        if (tickCount % 20 == 0) {
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (state() == DORMIDO || !fighters.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            if (state() != DORMIDO) {
                fighters.forEach(bar::addPlayer);
            }
        }
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        alone = fighters.isEmpty() ? alone + 1 : 0;
        if (alone > 200) { // todos muertos o se fueron: la proxima vez empieza de nuevo
            discard();
            return;
        }
        if (!attack.isEmpty()) {
            attackTick++;
        }
        fight(level, fighters, target(fighters));
        tickWaves(level, fighters);
        for (ServerPlayer player : fighters) {
            lastSeen.put(player.getUUID(), player.position());
        }
        setYHeadRot(facing);
    }

    // ------------------------------------------------------------------ ayudas para pelear

    protected static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    protected static Vec3 way(double yaw) {
        return new Vec3(-Math.sin(Math.toRadians(yaw)), 0.0, Math.cos(Math.toRadians(yaw)));
    }

    /** Grados entre hacia donde mira y ese punto. */
    protected double off(Vec3 to) {
        return Math.abs(Mth.wrapDegrees(yaw(to.x - getX(), to.z - getZ()) - facing));
    }

    protected double flat(Vec3 to) {
        return Math.hypot(to.x - getX(), to.z - getZ());
    }

    protected void turn(Vec3 to, float most) {
        facing = Mth.wrapDegrees(Mth.approachDegrees(facing, yaw(to.x - getX(), to.z - getZ()), most));
        setYRot(facing);
    }

    /** El punto mas cercano que todavia queda adentro de la arena. */
    protected Vec3 keep(Vec3 to, double limit) {
        double edge = edge(to.x, to.z);
        return edge <= limit ? to : post.at().add((to.x - post.at().x) * limit / edge, to.y - post.at().y, (to.z - post.at().z) * limit / edge);
    }

    /** Donde va a estar el jugador dentro de unos ticks. */
    protected Vec3 ahead(ServerPlayer player, double ticks) {
        Vec3 step = player.position().subtract(lastSeen.getOrDefault(player.getUUID(), player.position()));
        return step.lengthSqr() > 4.0 ? player.position() : player.position().add(step.scale(ticks)); // un salto grande es un teletransporte, no una carrera
    }

    protected void begin(String move) {
        attack = move;
        attackTick = 0;
        triggerAnim("cuerpo", move);
    }

    protected void end(int rest) {
        attack = "";
        cooldown = rest + random.nextInt(25);
    }

    protected void strike(ServerPlayer player, double force, Vec3 push, double strength) {
        if (player.hurt(damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * force)) && !player.isPassenger()) {
            player.setDeltaMovement(push.x * strength, 0.45, push.z * strength);
            player.hurtMarked = true;
        }
    }

    /** Golpea a los que esten a menos de reach del punto, y a menos de arc grados de su frente. Devuelve si le dio a alguien. */
    protected boolean sweep(List<ServerPlayer> fighters, Vec3 from, double reach, double arc, double force, double strength) {
        boolean any = false;
        for (ServerPlayer player : fighters) {
            Vec3 to = player.position().subtract(from);
            if (Math.hypot(to.x, to.z) < reach && Math.abs(to.y) < 9.0 && (arc >= 180.0 || off(player.position()) < arc)) {
                strike(player, force, new Vec3(to.x, 0.0, to.z).normalize(), strength);
                any = true;
            }
        }
        return any;
    }

    /** Un anillo de fuego que barre la arena al ras: se salta. */
    protected void wave(Vec3 center) {
        waves.add(new Wave(new Vec3(center.x, ground(), center.z)));
        sound(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.5F);
    }

    protected void clearWaves() {
        waves.clear();
    }

    private void tickWaves(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            Wave wave = it.next();
            wave.radius += 0.62;
            int points = (int) (wave.radius * 4.2);
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points, x = wave.center.x + Math.cos(a) * wave.radius, z = wave.center.z + Math.sin(a) * wave.radius;
                if (edge(x, z) < 1.02 && (i + tickCount) % 2 == 0) {
                    particle(level, ParticleTypes.FLAME, x, wave.center.y + 0.25, z);
                }
            }
            for (ServerPlayer player : fighters) {
                double off = Math.hypot(player.getX() - wave.center.x, player.getZ() - wave.center.z) - wave.radius;
                if (Math.abs(off) < 0.9 && player.getY() < wave.center.y + 0.7 && player.getY() > wave.center.y - 2.0 && wave.hit.add(player.getUUID())) {
                    strike(player, 0.8, player.position().subtract(wave.center).multiply(1.0, 0.0, 1.0).normalize(), 0.7);
                    player.setSecondsOnFire(4);
                }
            }
            if (wave.radius > 95.0) {
                it.remove();
            }
        }
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, blockPosition().above(4), sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** Una sola, quieta y visible desde lejos: sirve para marcar el suelo. */
    protected static void particle(ServerLevel level, ParticleOptions type, double x, double y, double z) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Un circulo de fuego azul en el piso: donde va a caer algo. */
    protected static void circle(ServerLevel level, double x, double y, double z, double radius) {
        int points = (int) (radius * 5);
        for (int i = 0; i < points; i++) {
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(Math.PI * 2 * i / points) * radius, y + 0.2, z + Math.sin(Math.PI * 2 * i / points) * radius);
        }
    }

    protected static boolean isPlayerNear(Player player, Vec3 at, double radius, double height) {
        return Math.hypot(player.getX() - at.x, player.getZ() - at.z) < radius && player.getY() < at.y + height && player.getY() > at.y - 3.0;
    }
}
