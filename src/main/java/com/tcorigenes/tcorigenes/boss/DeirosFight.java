// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import com.tcorigenes.tcorigenes.hell.AgarreEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Deiros. Primero, un caballero de acero negro con el espadon. Cuando le cortan la cabeza le salen otras dos y escupe fuego. Al final el cuerpo revienta y queda el ojo de
 * ocho alas. En las dos primeras etapas deja un orbe de fuego en el cielo: el proximo golpe que acierte te agarra, te lleva quemandote y te estrella contra el orbe, y
 * sigue pegandote en el aire.
 */
final class DeirosFight extends GodFight {
    private static final float[] ENDS = {0.6F, 0.25F};
    /** Donde queda el agarrado respecto de Deiros con la postura "sostener" (izquierda, arriba, adelante). */
    private static final Vec3 HAND = new Vec3(1.5, 6.0, 5.4);
    /** El centro del ojo, arriba de sus pies. */
    static final double IRIS = 10.75;

    @Nullable
    private GodProp orb;
    @Nullable
    private AgarreEntity grip;
    /** En que tick deja el proximo orbe. */
    private int nextOrb = 160;
    /** Hasta que tick cuenta el ultimo golpe que recibio como defensa en el duelo. */
    private int parried;
    private Vec3 aim = Vec3.ZERO;

    DeirosFight(GodBossEntity god) {
        super(god);
    }

    @Override
    float[] ends() {
        return ENDS;
    }

    @Override
    String idlePose() {
        return god.last() ? "flotar" : "parado";
    }

    @Override
    void hurtBy(@Nullable LivingEntity attacker) {
        parried = god.tickCount + 8;
    }

    // ------------------------------------------------------------------ las transformaciones

    @Override
    Move change(int next) {
        quit();
        return next == ENDS.length ? this::burst : this::beheaded;
    }

    /** Le cortan la cabeza, que rueda; del cuello en llamas salen dos. */
    private boolean beheaded(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.stage(1);
            god.pose("decapitar");
            sound(SoundEvents.PLAYER_ATTACK_CRIT, 4.0F, 0.5F);
            sound(SoundEvents.WITHER_HURT, 4.0F, 0.5F);
        }
        Vec3 neck = point(0.0, t < 22 || t > 60 ? 8.0 : 5.6, 0.2);
        if (t > 4) {
            particles(level, ParticleTypes.FLAME, neck, 6, 0.25, 0.08);
        }
        if (t == 46 || t == 60) {
            particles(level, ParticleTypes.LAVA, neck, 60, 0.6, 0.0);
            sound(SoundEvents.RAVAGER_ROAR, 5.0F, t == 46 ? 0.5F : 0.7F);
            shove(level, 12.0, 1.4);
        }
        return t >= 92;
    }

    /** El cuerpo no lo contiene mas: se hincha, revienta y queda el ojo. */
    private boolean burst(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.WARDEN_ROAR, 6.0F, 0.5F);
        }
        if (t < 60) {
            particles(level, t % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, point(0.0, 5.0, 0.0), 4 + t / 4, 0.6 + t * 0.03, 0.1);
            return false;
        }
        if (t == 60) {
            particles(level, ParticleTypes.EXPLOSION_EMITTER, point(0.0, 5.0, 0.0), 6, 2.0, 0.0);
            particles(level, ParticleTypes.CRIMSON_SPORE, point(0.0, 5.0, 0.0), 300, 4.0, 0.4);
            sound(SoundEvents.GENERIC_EXPLODE, 8.0F, 0.5F);
            sound(SoundEvents.WITHER_SPAWN, 8.0F, 0.4F);
            shove(level, 40.0, 3.0); // el lugar que va a ocupar el ojo
            god.stage(god.stage() + 1);
            god.pose("nacer");
        }
        fly(god.position().add(0.0, t < 120 ? 0.05 : 0.0, 0.0), 0.05);
        if (t == 128) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 8.0F, 0.4F);
        }
        return t >= 158;
    }

    private void shove(ServerLevel level, double radius, double force) {
        for (LivingEntity foe : foes(level, god.getBoundingBox().getCenter(), radius)) {
            Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize();
            push(foe, away.scale(force).add(0.0, 0.5, 0.0));
        }
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 14.0F);
        Vec3 spot = beside(target, 4.2);
        double left = god.position().distanceTo(spot);
        if (god.last()) {
            god.pose(left > 12.0 ? "volar" : "flotar");
            fly(spot, left > 12.0 ? 1.1 : 0.5);
            return;
        }
        boolean flying = left > 14.0 || Math.abs(target.getY() - god.getY()) > 4.0;
        if (left > 1.0) {
            fly(spot, (flying ? 0.75 : left > 6.0 ? 0.4 : 0.26) * (god.stage() == 1 ? 1.15 : 1.0));
        }
        god.pose(left <= 1.0 ? "parado" : flying ? "volar" : left > 6.0 ? "correr" : "caminar");
        if (orb != null && orb.isRemoved()) {
            orb = null; // se apago sin que agarrara a nadie
        }
        if (god.tickCount >= nextOrb && orb == null) {
            rest = 0;
        }
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = target.position().subtract(god.position()).horizontalDistance();
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 34;
            return distance < 24.0 && roll < 4 ? this::sweep : distance < 34.0 && roll < 6 ? this::scream : roll < 8 ? this::gaze : this::feathers;
        }
        rest = god.stage() == 1 ? 10 : 18;
        if (god.tickCount >= nextOrb && orb == null && playing(target)) {
            nextOrb = god.tickCount + 700;
            double room = clip(level, target.getEyePosition(), new Vec3(0.0, 1.0, 0.0), 30.0).y - target.getY();
            if (room > 11.0) {
                aim = target.position().add(0.0, room - 5.0, 0.0);
                return this::raiseOrb;
            }
        }
        if (distance > 9.0) {
            return this::embers;
        }
        if (god.stage() == 1 && roll < 4) {
            return this::breathe;
        }
        return roll < 7 ? this::slash : roll < 9 ? this::claw : this::slam;
    }

    // ------------------------------------------------------------------ el caballero

    private boolean slash(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("tajo");
        }
        if (t < 9) {
            face(target.position(), 12.0F);
        }
        if (t == 9) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
        }
        if (t == 11) {
            strike(level, target, 7.5, 70.0, 1.0);
        }
        return t >= 26;
    }

    private boolean claw(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("garra");
        }
        if (t < 8) {
            face(target.position(), 16.0F);
            fly(god.position().add(forward().scale(0.3)), 0.3);
        }
        if (t == 9) {
            sound(SoundEvents.WARDEN_ATTACK_IMPACT, 2.0F, 0.8F);
        }
        if (t == 10) {
            strike(level, target, 6.5, 50.0, 0.7);
        }
        return t >= 18;
    }

    /** El espadon de arriba abajo: parte el piso y la onda quema alrededor. */
    private boolean slam(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("golpe");
        }
        if (t < 13) {
            face(target.position(), 8.0F);
        }
        if (t == 16) {
            Vec3 at = point(-1.2, 0.3, 6.0);
            sound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
            particles(level, ParticleTypes.EXPLOSION, at, 6, 1.4, 0.0);
            for (LivingEntity foe : foes(level, at, 6.0)) {
                foe.setSecondsOnFire(5);
                if (hit(foe, 1.2) && foe == target) {
                    seize(foe);
                }
            }
        }
        if (t > 16 && t < 28) {
            double radius = (t - 15) * 0.9;
            Vec3 at = point(-1.2, 0.2, 6.0);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * i / 12.0;
                level.sendParticles(ParticleTypes.FLAME, at.x + Math.cos(a) * radius, at.y, at.z + Math.sin(a) * radius, 1, 0.1, 0.1, 0.1, 0.03);
            }
        }
        return t >= 34;
    }

    /** Pega a los que tiene adelante. */
    private void strike(ServerLevel level, LivingEntity target, double reach, double angle, double part) {
        Vec3 forward = forward();
        for (LivingEntity foe : foes(level, point(0.0, 3.0, 2.0), reach + 1.5)) {
            Vec3 to = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
            boolean front = to.length() < 2.0 || forward.dot(to.normalize()) > Math.cos(Math.toRadians(angle));
            if (to.length() < reach && front && hit(foe, part) && foe == target) {
                seize(foe);
            }
        }
    }

    /** Brasas de hellbringsteno, de lejos. */
    private boolean embers(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("rugido");
            sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.6F);
        }
        face(target.position(), 12.0F);
        if (t >= 16 && t < 34 && t % 3 == 0) {
            Vec3 from = point((random.nextDouble() - 0.5) * 9.0, 7.0 + random.nextDouble() * 4.0, 0.0);
            Vec3 lead = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(8.0, 0.0, 8.0));
            GodProp.shoot(level, god, GodProp.BRASA, from, lead.subtract(from).normalize().scale(1.1), damage(0.3), null);
            sound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
        }
        return t >= 44;
    }

    /** Las dos cabezas escupen fuego. */
    private boolean breathe(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.8F);
        }
        face(target.position(), 3.0F);
        if (t < 14) {
            return false;
        }
        for (int side = -1; side <= 1; side += 2) {
            Vec3 mouth = point(side * 0.9, 9.0, 1.2);
            Vec3 way = target.getBoundingBox().getCenter().subtract(mouth).normalize();
            Vec3 turned = forward().scale(way.horizontalDistance()).add(0.0, way.y, 0.0);
            for (int i = 0; i < 5; i++) {
                Vec3 spray = turned.add((random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3).scale(0.9);
                level.sendParticles(ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 0, spray.x, spray.y, spray.z, 1.0);
            }
        }
        if (t % 8 == 0) {
            sound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
            Vec3 forward = forward();
            for (LivingEntity foe : foes(level, point(0.0, 4.0, 6.0), 12.0)) {
                Vec3 to = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (forward.dot(to.normalize()) > 0.86) {
                    hit(foe, 0.2);
                    foe.setSecondsOnFire(4);
                }
            }
        }
        return t >= 62;
    }

    // ------------------------------------------------------------------ el orbe, el agarre y la pelea en el aire

    private boolean raiseOrb(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("orbe");
            sound(SoundEvents.BLAZE_AMBIENT, 4.0F, 0.4F);
        }
        Vec3 palm = point(1.6, 11.0, 0.0);
        if (t > 10 && t < 30) {
            Vec3 at = palm.lerp(aim, (t - 10) / 20.0);
            particles(level, ParticleTypes.FLAME, at, 14, 0.5, 0.02);
            particles(level, ParticleTypes.LAVA, at, 3, 0.4, 0.0);
        }
        if (t == 30) {
            orb = GodProp.hang(level, god, GodProp.ORBE, aim, 460);
            sound(SoundEvents.TOTEM_USE, 6.0F, 0.4F);
            particles(level, ParticleTypes.EXPLOSION, aim, 8, 1.6, 0.0);
        }
        return t >= 48;
    }

    @Override
    void quit() {
        letGo();
        dropOrb();
    }

    private void dropOrb() {
        if (orb != null) {
            orb.discard();
            orb = null;
        }
    }

    private void letGo() {
        if (grip != null) {
            grip.release();
            grip = null;
        }
    }

    /** Con el orbe en el cielo, el golpe que acierta agarra: el movimiento que estaba haciendo se corta ahi. */
    private void seize(LivingEntity foe) {
        if (orb == null || orb.isRemoved() || !playing(foe)) {
            return;
        }
        foe.stopRiding();
        grip = AgarreEntity.seize(foe, god, HAND);
        sound(SoundEvents.WARDEN_ATTACK_IMPACT, 4.0F, 0.5F);
        begin(this::carry);
    }

    /** Volando con la presa en la mano, quemandola, hasta el orbe. */
    private boolean carry(ServerLevel level, LivingEntity target, int t) {
        god.pose("sostener");
        god.noPhysics = true;
        if (orb == null || orb.isRemoved() || grip == null || target.getVehicle() != grip) {
            quit();
            return true;
        }
        Vec3 heart = orb.getBoundingBox().getCenter();
        if (Math.hypot(heart.x - god.getX(), heart.z - god.getZ()) > 7.0) {
            face(heart, 25.0F);
        }
        double left = fly(heart.subtract(point(HAND.x, HAND.y + 1.0, HAND.z).subtract(god.position())), Math.min(1.3, 0.25 + t * 0.05));
        particles(level, ParticleTypes.FLAME, target.getBoundingBox().getCenter(), 8, 0.4, 0.05);
        if (t % 10 == 5) {
            hit(target, 0.06);
            target.setSecondsOnFire(3);
            sound(SoundEvents.FIRE_AMBIENT, 3.0F, 0.8F);
        }
        if (left > 1.0 && t < 90) {
            return false;
        }
        quit();
        particles(level, ParticleTypes.EXPLOSION_EMITTER, heart, 3, 1.2, 0.0);
        particles(level, ParticleTypes.LAVA, heart, 120, 1.5, 0.0);
        particles(level, ParticleTypes.FLAME, heart, 200, 0.5, 0.5);
        sound(SoundEvents.GENERIC_EXPLODE, 8.0F, 0.6F);
        hit(target, 1.0);
        target.setSecondsOnFire(6);
        push(target, forward().scale(2.0).add(0.0, 0.7, 0.0));
        begin(this::duel);
        return false;
    }

    /** Cuerpo a cuerpo en el aire: lo cruza, le pega y lo manda para otro lado antes de que caiga. Un golpe a tiempo le corta el suyo. */
    private boolean duel(ServerLevel level, LivingEntity target, int t) {
        god.pose("rafaga");
        god.noPhysics = true;
        target.fallDistance = 0.0F;
        if (!playing(target) || t >= 156 || t > 30 && target.onGround()) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0));
            return true;
        }
        int beat = t % 13;
        Vec3 chest = target.getBoundingBox().getCenter().add(0.0, -5.5, 0.0);
        if (beat == 0) {
            double a = random.nextDouble() * Math.PI * 2.0;
            aim = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            sound(SoundEvents.PHANTOM_SWOOP, 3.0F, 0.6F);
        }
        face(target.position(), 60.0F);
        fly(chest.add(aim.scale(4.0)), beat < 8 ? 2.4 : 0.5);
        particles(level, ParticleTypes.FLAME, god.getBoundingBox().getCenter(), 6, 1.2, 0.02);
        if (beat == 9) {
            if (god.tickCount < parried) { // se le adelanto
                sound(SoundEvents.SHIELD_BLOCK, 3.0F, 0.6F);
                particles(level, ParticleTypes.CRIT, target.getEyePosition(), 30, 0.6, 0.4);
                push(target, target.getDeltaMovement().multiply(0.5, 0.0, 0.5).add(0.0, 0.5, 0.0));
            } else if (god.position().distanceTo(target.position()) < 11.0) {
                hit(target, 0.25);
                sound(SoundEvents.PLAYER_ATTACK_STRONG, 3.0F, 0.5F);
                particles(level, ParticleTypes.SWEEP_ATTACK, target.getBoundingBox().getCenter(), 3, 0.6, 0.0);
                push(target, aim.scale(-1.5).add(0.0, 0.52, 0.0));
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ el ojo

    /** El rayo: cierra el parpado, lo abre y sigue al que mira, mas lento de lo que corre. */
    private boolean gaze(ServerLevel level, LivingEntity target, int t) {
        Vec3 iris = point(0.0, IRIS, 1.6), to = target.getBoundingBox().getCenter().subtract(iris).normalize();
        if (t == 0) {
            god.play("rayo");
            aim = to;
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 6.0F, 0.6F);
        }
        if (t < 30) {
            aim = to;
            face(target.position(), 10.0F);
            particles(level, ParticleTypes.FLAME, iris, 24, 5.0, -0.08);
            return false;
        }
        if (t == 30) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 0.5F);
        }
        if (t < 88) {
            aim = sear(level, target, iris, aim, t, 0.25, foe -> foe.setSecondsOnFire(5));
            face(god.position().add(aim), 10.0F);
        } else {
            god.beam(Vec3.ZERO);
        }
        return t >= 100;
    }

    /** Dos aletazos, cada uno suelta un abanico de plumas encendidas que buscan. */
    private boolean feathers(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("plumas");
        }
        face(target.position(), 8.0F);
        if (t == 15 || t == 31) {
            sound(SoundEvents.ENDER_DRAGON_FLAP, 6.0F, 0.6F);
            for (int i = 0; i < 12; i++) {
                int side = i % 2 * 2 - 1, k = i / 2;
                Vec3 from = point(side * (3.0 + k * 1.1), IRIS - 2.0 + k * 0.9, 0.0);
                Vec3 out = point(side * (6.0 + k * 1.6), IRIS + k, 5.0).subtract(from).normalize();
                GodProp.shoot(level, god, GodProp.PLUMA, from, out.scale(1.2), damage(0.22), target);
            }
        }
        return t >= 52;
    }

    /** Las alas de abajo se abren y revolean el espadon. */
    private boolean sweep(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("espadazo");
        }
        if (t < 14) {
            face(target.position(), 10.0F);
        }
        if (t == 18 || t == 26) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 5.0F, 0.3F);
            for (LivingEntity foe : foes(level, god.position(), 30.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 24.0 && hit(foe, 0.8)) {
                    push(foe, away.normalize().scale(2.0).add(0.0, 0.5, 0.0));
                }
            }
        }
        return t >= 48;
    }

    private boolean scream(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("grito");
        }
        if (t == 14) {
            sound(SoundEvents.WARDEN_ROAR, 8.0F, 0.4F);
            particles(level, ParticleTypes.SONIC_BOOM, point(0.0, IRIS, 2.0), 12, 6.0, 0.0);
            for (LivingEntity foe : foes(level, god.getBoundingBox().getCenter(), 50.0)) {
                hit(foe, 0.3);
                foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
            }
            shove(level, 50.0, 2.4);
        }
        return t >= 48;
    }
}
