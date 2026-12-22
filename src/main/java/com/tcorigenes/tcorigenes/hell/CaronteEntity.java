// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Caronte, el primer guardian. Pelea en dos partes: primero sobre su barca, dando vueltas a la isla (lo que se golpea es la barca), y cuando se la
 * rompen flota en la lava y hay que perseguirlo navegando con la misma barca, que queda para el jugador.
 * Se mueve solo, sin la IA ni la fisica del juego: es un barco de 24 bloques en un lago de lava.
 */
public class CaronteEntity extends Guardian {
    public static final int NAVEGA = 1, EMBISTE = 2, VARADO = 3, DERIVA = 4;

    private static final double BOAT_HEALTH = 60_000.0, OWN_HEALTH = 90_000.0;
    /** Caronte va parado atras del centro de la barca. */
    private static final double STERN = 4.9;
    private static final double SURFACE = HellShape.LAKE + 0.9, AFLOAT = HellShape.LAKE + 0.4, BEACHED = HellShape.LAKE + 2;
    /** Angulo alrededor de la isla (0 = norte). Al sur esta el muelle: no pasa. */
    private static final double LIMIT = 2.45;
    private static final int RAM_WARNING = 34, STRANDED = 130, GLIDE = 50, DIVE = 44, GEYSER = 28;

    private static final class Soul {
        private Vec3 pos, speed;
        private int life = 130;

        private Soul(Vec3 pos, Vec3 speed) {
            this.pos = pos;
            this.speed = speed;
        }
    }

    private static final class Geyser {
        private final Vec3 pos;
        private int age;

        private Geyser(Vec3 pos) {
            this.pos = pos;
        }
    }

    private final List<Soul> souls = new ArrayList<>();
    private final List<Geyser> geysers = new ArrayList<>();
    private final Set<UUID> rammed = new HashSet<>(), given = new HashSet<>();

    private double angle, speed, away = 7.0;
    private int heading = 1;
    private int attacksDone, dive;
    private Vec3 ramFrom = Vec3.ZERO, ramTo = Vec3.ZERO, glideFrom;
    private double ramDone;
    /** Solo para dibujarlo: hacia donde se desliza, visto desde el, y cuanto hace que se separo de la barca (0 a 1). */
    private Vec3 lean = Vec3.ZERO, leanOld = Vec3.ZERO;
    private float apart, apartOld;

    public CaronteEntity(EntityType<? extends CaronteEntity> type, Level level) {
        super(type, level, HellEvents.CARONTE, BossEvent.BossBarColor.YELLOW);
        bar.setName(Component.translatable("tcorigenes.hell.bar.boat"));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(BOAT_HEALTH, 90.0);
    }

    public boolean onBoat() {
        return state() != DERIVA;
    }

    @Override
    protected double edge(double x, double z) {
        return isle(x, z);
    }

    @Override
    protected double ground() {
        return BEACHED;
    }

    @Override
    protected boolean exposed() {
        return state() == VARADO;
    }

    @Override
    protected List<String> moves() {
        return List.of("remazo", "almas", "marea", "remazo_lava", "almas_lava", "geiseres", "romper", "hundirse");
    }

    @Override
    protected String pose() {
        return switch (state()) {
            case EMBISTE -> "embestir";
            case VARADO -> "varado";
            case DERIVA -> lean.horizontalDistance() > 0.22 ? "huir" : "flotar";
            default -> "navegar";
        };
    }

    public Vec3 lean(float partialTick) {
        return leanOld.lerp(lean, partialTick);
    }

    public float apart(float partialTick) {
        return Mth.lerp(partialTick, apartOld, apart);
    }

    // ------------------------------------------------------------------ cuerpo

    /** La barca es larga: la caja se ajusta a hacia donde apunta. Sin barca queda solo el. */
    @Override
    protected AABB makeBoundingBox() {
        if (this.entityData == null || !onBoat()) { // el constructor de Entity la pide antes de que existan los datos
            return AABB.ofSize(position().add(0.0, 5.0, 0.0), 4.0, 10.5, 4.0);
        }
        return oriented(17.0, 6.0, 8.0);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return dive > 0 || super.isInvulnerableTo(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return onBoat() ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.WITHER_SKELETON_HURT;
    }

    /** La primera vez no muere el: se rompe la barca. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && onBoat()) {
            breakBoat();
            return;
        }
        super.die(source);
    }

    /** Se hunde despacio, con el farol en alto. */
    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (level() instanceof ServerLevel level && !isRemoved()) {
            level.sendParticles(ParticleTypes.LAVA, getX(), SURFACE, getZ(), 6, 1.5, 0.2, 1.5, 0.0);
        }
    }

    // ------------------------------------------------------------------ cada tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            leanOld = lean;
            Vec3 step = new Vec3(getX() - xo, 0.0, getZ() - zo);
            lean = lean.lerp(step.lengthSqr() > 1.0 ? Vec3.ZERO : step.yRot((float) Math.toRadians(getYRot())), 0.15); // al zambullirse aparece lejos: eso no es deslizarse
            apartOld = apart;
            apart = onBoat() ? 0.0F : Math.min(1.0F, apart + 0.34F);
        }
    }

    @Override
    protected void fight(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        if (tickCount % 20 == 0 && state() == DERIVA) {
            fighters.forEach(this::giveBoat); // tambien para el que llego tarde
        }
        switch (state()) {
            case DORMIDO -> {
                sail(0.0);
                if (fighters.stream().anyMatch(p -> isle(p.getX(), p.getZ()) < 1.0 && Math.abs(p.getY() - BEACHED) < 12.0)) {
                    wake();
                }
            }
            case NAVEGA -> {
                sail(attack.isEmpty() ? 0.36 : 0.14);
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
        if (!attack.isEmpty()) {
            runAttack(level, fighters);
        }
        tickSouls(level, fighters);
        tickGeysers(level, fighters);
        if (target != null) { // el cuerpo mira al jugador aunque la barca vaya para otro lado
            Vec3 ferryman = ferryman();
            facing = Mth.approachDegrees(facing, yaw(target.getX() - ferryman.x, target.getZ() - ferryman.z), 9.0F);
        } else {
            facing = Mth.approachDegrees(facing, getYRot(), 4.0F);
        }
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

    private Vec3 forward() {
        return way(getYRot());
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
        away = Mth.lerp(0.05, away, attack.equals("remazo") ? 3.6 : 7.0);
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

    @Override
    protected void wake() {
        super.wake();
        state(NAVEGA);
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
        attack = "";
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
        if (!attack.isEmpty() || glideFrom != null || --cooldown > 0) {
            return;
        }
        attacksDone++;
        if (onBoat() && attacksDone % 4 == 3 && isle(target.getX(), target.getZ()) < 1.1) { // la oportunidad de pegarle de cerca nunca tarda
            startRam(target);
            return;
        }
        double distance = ferryman().distanceTo(target.position());
        if (distance < (onBoat() ? 15.0 : 9.0) && random.nextInt(3) > 0) {
            begin(onBoat() ? "remazo" : "remazo_lava");
        } else if (random.nextBoolean()) {
            begin(onBoat() ? "almas" : "almas_lava");
        } else if (onBoat()) {
            begin("marea");
        } else {
            begin("geiseres");
        }
    }

    private void runAttack(ServerLevel level, List<ServerPlayer> fighters) {
        Vec3 from = ferryman();
        switch (attack) {
            case "remazo", "remazo_lava" -> {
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
            case "almas", "almas_lava" -> {
                if (attackTick >= 10 && attackTick <= 34 && attackTick % 4 == 0) {
                    Vec3 lamp = from.add(0.0, 9.5, 0.0);
                    souls.add(new Soul(lamp, new Vec3(random.nextGaussian() * 0.25, 0.35, random.nextGaussian() * 0.25)));
                    level.playSound(null, BlockPos.containing(lamp), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 4.0F, 0.7F + random.nextFloat() * 0.4F);
                } else if (attackTick > 40) {
                    end(40);
                }
            }
            case "marea" -> {
                if (attackTick == 18) {
                    wave(from);
                } else if (attackTick >= 34) {
                    end(36);
                }
            }
            case "geiseres" -> {
                if (attackTick == 18) {
                    sound(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.5F);
                    for (ServerPlayer player : fighters) {
                        for (int i = 0; i < 4; i++) { // adonde va a estar, no adonde esta
                            Vec3 spot = ahead(player, GEYSER * i / 3.0).add(random.nextGaussian() * i, 0.0, random.nextGaussian() * i);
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
        clearWaves();
        attack = "";
        glideFrom = null;
        cooldown = 90;
        state(DERIVA);
        triggerAnim("cuerpo", "romper");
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
        }
        say("boat");
    }

    private void giveBoat(ServerPlayer player) {
        if (!HellEvents.beaten(player, HellEvents.CARONTE) && given.add(player.getUUID())) {
            HellEvents.give(player, HellEvents.CARONTE);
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
            if (attack.isEmpty() && (cornered || stateTick % 340 == 339)) {
                dive = DIVE;
                triggerAnim("cuerpo", "hundirse");
                sound(SoundEvents.LAVA_EXTINGUISH, 3.0F, 0.5F);
            }
            if (glideFrom == null) {
                step(!attack.isEmpty() ? 0.1 : distance < 16.0 ? 0.36 : 0.16);
            }
            chooseAttack(target);
        }
        away = 8.5 + 2.5 * Math.sin(stateTick * 0.021); // sin tocar la pared del vientre
        Vec3 to = ring(angle, away);
        if (glideFrom != null) {
            double t = Math.min(1.0, stateTick / (double) GLIDE);
            to = glideFrom.lerp(to, t * t * (3 - 2 * t));
            if (t >= 1.0) {
                glideFrom = null;
            }
        }
        setPos(to.x, SURFACE - 0.4 + lift, to.z);
        setYRot(Mth.rotLerp(0.16F, getYRot(), facing)); // el cuerpo gira despues que la cabeza
        if (tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), SURFACE + 0.2, getZ(), 5, 1.4, 0.1, 1.4, 0.01);
        }
    }
}
