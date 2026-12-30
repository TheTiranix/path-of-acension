// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import com.tcorigenes.tcorigenes.hell.MazoItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Nythros. Una sombra con baston y espada corta que aparece y desaparece: se teletransporta para esquivar y para caerte encima, y tira ojos que persiguen y explotan. Despues
 * abre los ojos, primero los de la cara y enseguida los de todo el cuerpo, y al final es una maraña de sombras.
 */
final class NythrosFight extends GodFight {
    private static final float[] ENDS = {0.65F, 0.3F};
    /** Entre una esquivada y la siguiente. */
    private static final int DODGE = 50;
    private int dodged;
    /** Con que ataca apenas aparece, y donde. */
    private Move after = this::slash;
    private Vec3 spot = Vec3.ZERO;

    NythrosFight(GodBossEntity god) {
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

    // ------------------------------------------------------------------ las transformaciones

    @Override
    Move change(int next) {
        return next == ENDS.length ? this::unravel : this::awaken;
    }

    /** Se envuelve en las alas, abre los ojos de la cara y despues los del cuerpo. */
    private boolean awaken(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.stage(1);
            god.pose("abrir");
            sound(SoundEvents.WARDEN_HEARTBEAT, 6.0F, 0.5F);
        }
        if (t == 24) {
            sound(SoundEvents.ENDERMAN_STARE, 6.0F, 0.5F);
        }
        if (t >= 40 && t < 78 && t % 3 == 0) {
            sound(SoundEvents.ENDER_EYE_DEATH, 4.0F, 0.5F + (t - 40) * 0.02F);
        }
        ender(level, point(0.0, 5.0, 0.0), 10, 1.6);
        if (t == 74) {
            sound(SoundEvents.ENDERMAN_SCREAM, 6.0F, 0.4F);
            dread(level, 24.0);
        }
        return t >= 100;
    }

    /** Lo que quedaba de cuerpo se deshace. */
    private boolean unravel(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.WARDEN_ROAR, 6.0F, 0.4F);
        }
        ender(level, point(0.0, 5.0, 0.0), 20, 1.0 + Math.min(t, 60) * 0.05);
        if (t == 60) {
            god.stage(god.stage() + 1);
            god.pose("nacer");
            sound(SoundEvents.END_PORTAL_SPAWN, 6.0F, 0.4F);
            particles(level, ParticleTypes.SQUID_INK, point(0.0, 5.0, 0.0), 300, 3.0, 0.3);
        }
        if (t == 132) {
            sound(SoundEvents.ENDERMAN_SCREAM, 8.0F, 0.3F);
            dread(level, 70.0);
        }
        return t >= 160;
    }

    /** Lo que no habia que ver: el frio entra y la vista se va. */
    private void dread(ServerLevel level, double radius) {
        for (LivingEntity foe : foes(level, god.getBoundingBox().getCenter(), radius)) {
            foe.setTicksFrozen(Math.max(foe.getTicksFrozen(), foe.getTicksRequiredToFreeze() + 160));
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
            foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
        }
    }

    // ------------------------------------------------------------------ aparecer y desaparecer

    /** Un golpe que ve venir no lo encuentra: aparece atras del que se lo tiro. */
    @Override
    boolean dodges(DamageSource source) {
        if (changing() || god.tickCount < dodged || !(source.getEntity() instanceof LivingEntity attacker) || random.nextInt(3) != 0 || MazoItem.sentenced(god)) {
            return false;
        }
        dodged = god.tickCount + DODGE;
        blink(attacker, this::slash);
        return true;
    }

    private void blink(LivingEntity target, Move then) {
        double reach = god.last() ? STAND : 4.0;
        Vec3 behind = target.position().subtract(Vec3.directionFromRotation(0.0F, target.getYRot()).scale(reach));
        spot = god.last() || god.level().noCollision(god, god.getDimensions(god.getPose()).makeBoundingBox(behind).deflate(0.4)) ? behind : target.position().add(0.0, 0.5, 0.0);
        after = then;
        begin(this::vanish);
    }

    private boolean vanish(ServerLevel level, LivingEntity target, int t) {
        boolean tangle = god.last();
        if (t == 0) {
            if (!tangle) {
                god.play("esfumar");
            }
            sound(SoundEvents.ENDERMAN_TELEPORT, 3.0F, 0.5F);
            ender(level, god.getBoundingBox().getCenter(), 80, 1.6);
        }
        if (t == 7) {
            god.teleportTo(spot.x, spot.y, spot.z);
            face(target.position(), 180.0F);
            if (!tangle) {
                god.play("aparecer");
            }
            sound(SoundEvents.ENDERMAN_TELEPORT, 3.0F, 0.7F);
            ender(level, god.getBoundingBox().getCenter(), 80, 1.6);
        }
        if (t < 14) {
            return false;
        }
        begin(after);
        return false;
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 16.0F);
        Vec3 to = beside(target, 5.0).add(0.0, 0.4, 0.0);
        double left = god.position().distanceTo(to);
        god.pose(left > 3.0 ? "volar" : idlePose());
        fly(to, god.last() ? 0.55 : 0.32);
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 26;
            if (distance > 44.0 && roll < 5 && !MazoItem.sentenced(god)) {
                blink(target, this::lash);
                return this::vanish;
            }
            return roll < 4 ? this::stare : roll < 8 && distance < 24.0 ? this::lash : roll < 8 ? this::stare : this::devour;
        }
        rest = god.stage() == 1 ? 14 : 22;
        if (roll < 4) {
            return this::release;
        }
        if (distance > 8.0 && !MazoItem.sentenced(god)) {
            blink(target, roll < 8 ? this::slash : this::slam);
            return this::vanish;
        }
        return roll < 8 ? this::slash : this::slam;
    }

    // ------------------------------------------------------------------ la sombra

    private boolean slash(ServerLevel level, LivingEntity target, int t) {
        if (god.last()) {
            return lash(level, target, t);
        }
        if (t == 0) {
            god.play("tajo");
        }
        if (t < 7) {
            face(target.position(), 25.0F);
        }
        if (t == 8) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.7F);
            strike(level, 7.0, 0.7);
        }
        return t >= 17;
    }

    private void strike(ServerLevel level, double reach, double part) {
        Vec3 forward = forward();
        for (LivingEntity foe : foes(level, point(0.0, 3.0, 2.0), reach + 1.5)) {
            Vec3 to = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
            if (to.length() < reach && (to.length() < 2.0 || forward.dot(to.normalize()) > 0.3)) {
                hit(foe, part);
            }
        }
    }

    /** El baston contra el piso: una onda de ender alrededor. */
    private boolean slam(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("golpe");
        }
        if (t >= 12 && t < 22) {
            double radius = (t - 11) * 0.9;
            for (int i = 0; i < 28; i++) {
                double a = Math.PI * i / 14.0;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, god.getX() + Math.cos(a) * radius, god.getY() + 0.3, god.getZ() + Math.sin(a) * radius, 2, 0.1, 0.2, 0.1, 0.02);
            }
        }
        if (t == 13) {
            sound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 4.0F, 0.6F);
            for (LivingEntity foe : foes(level, point(0.0, 1.0, 0.0), 9.0)) {
                hit(foe, 0.9);
                push(foe, new Vec3(0.0, 0.7, 0.0));
            }
        }
        return t >= 30;
    }

    /** La perla del baston larga ojos que persiguen; con los suyos abiertos, el doble. */
    private boolean release(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("lanzar");
            sound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 3.0F, 0.6F);
        }
        face(target.position(), 10.0F);
        if (t >= 10 && t < 30 && t % (god.stage() == 1 ? 2 : 4) == 0) {
            eye(level, target, point(-1.4, 10.5, 1.0));
        }
        return t >= 40;
    }

    private void eye(ServerLevel level, LivingEntity target, Vec3 from) {
        Vec3 out = new Vec3(random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5).add(forward().scale(0.4)).normalize();
        GodProp.shoot(level, god, GodProp.OJO, from, out.scale(god.last() ? 1.0 : 0.5), damage(0.35), target);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    // ------------------------------------------------------------------ la maraña

    /** Todos los ojos se abren de golpe y de cada uno sale otro. */
    private boolean stare(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("mirada");
        }
        face(target.position(), 8.0F);
        if (t == 17) {
            sound(SoundEvents.ENDERMAN_STARE, 8.0F, 0.4F);
        }
        if (t >= 18 && t < 42 && t % 2 == 0) {
            double a = random.nextDouble() * Math.PI * 2.0;
            eye(level, target, point(Math.cos(a) * 3.6, 11.0 + Math.sin(a) * 3.6, 2.5));
        }
        return t >= 60;
    }

    /** El baston y la espada cruzados, de lado a lado. */
    private boolean lash(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("latigazo");
        }
        if (t < 12) {
            face(target.position(), 14.0F);
        }
        if (t == 14) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 5.0F, 0.3F);
            for (LivingEntity foe : foes(level, god.position(), 30.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 24.0 && hit(foe, 1.0)) {
                    push(foe, away.normalize().scale(2.2).add(0.0, 0.5, 0.0));
                }
            }
        }
        return t >= 38;
    }

    /** Arrastra a todos hacia adentro y despues los escupe. */
    private boolean devour(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("devorar");
            sound(SoundEvents.PORTAL_TRIGGER, 5.0F, 0.4F);
        }
        Vec3 heart = point(0.0, 1.5, 0.0);
        if (t >= 12 && t < 66) {
            ender(level, heart, 30, 5.0);
            for (LivingEntity foe : foes(level, heart, 64.0)) {
                Vec3 in = heart.subtract(foe.position());
                push(foe, foe.getDeltaMovement().scale(0.6).add(in.normalize().scale(in.length() > 14.0 ? 0.32 : 0.1)));
                if (t % 10 == 0 && in.length() < 16.0) {
                    hit(foe, 0.12);
                }
            }
        }
        if (t == 70) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 6.0F, 0.4F);
            particles(level, ParticleTypes.EXPLOSION_EMITTER, heart, 16, 8.0, 0.0);
            for (LivingEntity foe : foes(level, heart, 28.0)) {
                hit(foe, 1.1);
                push(foe, foe.position().subtract(heart).multiply(1.0, 0.0, 1.0).normalize().scale(2.2).add(0.0, 0.7, 0.0));
            }
        }
        return t >= 82;
    }

    private void ender(ServerLevel level, Vec3 at, int count, double spread) {
        int many = (int) (count * god.size());
        particles(level, ParticleTypes.PORTAL, at, many, spread * god.size(), 0.6);
        particles(level, ParticleTypes.REVERSE_PORTAL, at, many / 2, spread * god.size(), 0.05);
    }
}
