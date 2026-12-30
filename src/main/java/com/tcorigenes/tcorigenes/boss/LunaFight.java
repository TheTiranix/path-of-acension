// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Luna. Flota lejos, manda sus medialunas, hace caer lunas y, si te acercas, te corta con lo que la rodea o te clava las manos de hueso. Al final la luna le entra en el cuerpo
 * y es un coloso: desde el pecho tira un rayo de luz de luna.
 */
final class LunaFight extends GodFight {
    private static final float[] ENDS = {0.4F};
    private Vec3 aim = Vec3.ZERO;

    LunaFight(GodBossEntity god) {
        super(god);
    }

    @Override
    float[] ends() {
        return ENDS;
    }

    @Override
    String idlePose() {
        return "parado";
    }

    @Override
    Move change(int next) {
        return this::swallow;
    }

    /** Se le abre el pecho y la luna de atras le entra; todo se oscurece. */
    private boolean swallow(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 8.0F, 0.4F);
        }
        particles(level, t < 40 ? ParticleTypes.END_ROD : ParticleTypes.SQUID_INK, point(0.0, 6.5, 0.0), 14, (0.8 + Math.min(t, 60) * 0.03) * god.size(), 0.1);
        if (t == 60) {
            god.stage(god.stage() + 1);
            god.pose("nacer");
            sound(SoundEvents.WARDEN_ROAR, 8.0F, 0.4F);
            sound(SoundEvents.END_PORTAL_SPAWN, 6.0F, 0.6F);
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(0.0, 0.5, 0.0));
            }
        }
        if (t == 128) {
            particles(level, ParticleTypes.FLASH, point(0.0, 9.5, 1.0), 10, 6.0, 0.0);
            sound(SoundEvents.BEACON_ACTIVATE, 8.0F, 0.4F);
        }
        return t >= 160;
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 14.0F);
        Vec3 to = floor(level, beside(target, 9.0)).add(0.0, god.last() ? 0.0 : 1.2, 0.0);
        double left = god.position().distanceTo(to);
        god.pose(left > 3.0 ? "volar" : "parado");
        fly(to, god.last() ? 0.5 : left > 12.0 ? 0.7 : 0.34);
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 26;
            return distance < 26.0 && roll < 4 ? this::claws : roll < 6 ? this::moonbeam : roll < 8 ? this::crescents : this::moonfall;
        }
        rest = 18;
        if (distance < 7.0) {
            return roll < 6 ? this::whirl : this::hands;
        }
        return roll < 6 ? this::crescents : this::moonfall;
    }

    // ------------------------------------------------------------------ sus poderes

    /** Las medialunas salen de a una y doblan hasta encontrarte. */
    private boolean crescents(ServerLevel level, LivingEntity target, int t) {
        boolean last = god.last();
        if (t == 0) {
            god.play(last ? "medialunas" : "lanzar");
            sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 4.0F, 0.8F);
        }
        face(target.position(), 12.0F);
        int from = last ? 18 : 12;
        if (t >= from && t < from + 12 && (t - from) % (last ? 2 : 3) == 0) {
            int i = (t - from) / (last ? 2 : 3);
            double a = i * 2.4;
            Vec3 at = point(Math.cos(a) * (last ? 8.0 : 2.4), 5.5, Math.sin(a) * (last ? 8.0 : 2.4));
            Vec3 out = new Vec3(Math.cos(a), 0.25, Math.sin(a)).yRot((float) -Math.toRadians(god.getYRot())).add(forward().scale(0.6)).normalize();
            GodProp.shoot(level, god, GodProp.MEDIALUNA, at, out.scale(last ? 1.4 : 0.8), damage(0.35), target);
            sound(SoundEvents.TRIDENT_THROW, 3.0F, 0.7F);
        }
        return t >= from + 22;
    }

    /** Levanta la luna y bajan otras mas chicas, cada una donde ibas a estar. */
    private boolean moonfall(ServerLevel level, LivingEntity target, int t) {
        boolean last = god.last();
        if (t == 0) {
            god.play(last ? "lluvia" : "marea");
            sound(SoundEvents.BEACON_POWER_SELECT, 6.0F, 0.5F);
        }
        face(target.position(), 5.0F);
        if (t >= 14 && t < 48 && t % (last ? 3 : 5) == 0) {
            double a = random.nextDouble() * Math.PI * 2.0, r = random.nextDouble() * (last ? 18.0 : 5.0);
            Vec3 ground = target.position().add(target.getDeltaMovement().multiply(8.0, 0.0, 8.0)).add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
            Vec3 sky = clip(level, ground, new Vec3(0.0, 1.0, 0.0), last ? 50.0 : 24.0).add(0.0, -1.0, 0.0);
            GodProp.shoot(level, god, GodProp.LUNA, sky, new Vec3(0.0, last ? -1.8 : -0.9, 0.0), damage(0.5), null);
            particles(level, ParticleTypes.END_ROD, ground, 16, last ? 2.5 : 1.0, 0.02); // el aviso
        }
        return t >= 60;
    }

    /** Las medialunas se abren y cortan alrededor. */
    private boolean whirl(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("corte");
        }
        if (t >= 9 && t < 18 && t % 3 == 0) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 1.4F);
            for (LivingEntity foe : foes(level, god.position(), 9.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 7.0 && hit(foe, 0.35)) {
                    push(foe, away.normalize().scale(0.8).add(0.0, 0.3, 0.0));
                }
            }
        }
        return t >= 28;
    }

    /** Las manos de hueso y los tentaculos: dos zarpazos que marchitan. */
    private boolean hands(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("garras");
        }
        if (t < 13) {
            face(target.position(), 20.0F);
            if (god.distanceTo(target) > 3.5) {
                fly(god.position().add(forward().scale(0.4)), 0.4);
            }
        }
        if (t == 8 || t == 13) {
            sound(SoundEvents.PHANTOM_BITE, 3.0F, 0.6F);
            for (LivingEntity foe : foes(level, point(0.0, 3.0, 2.0), 7.0)) {
                Vec3 to = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (to.length() < 6.0 && (to.length() < 2.0 || forward().dot(to.normalize()) > 0.2) && hit(foe, 0.5)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                }
            }
        }
        return t >= 24;
    }

    // ------------------------------------------------------------------ el coloso

    /** Un brazo y despues el otro. */
    private boolean claws(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("zarpazo");
        }
        if (t < 26) {
            face(target.position(), 6.0F);
        }
        if (t == 15 || t == 29) {
            sound(SoundEvents.WARDEN_ATTACK_IMPACT, 6.0F, 0.5F);
            for (LivingEntity foe : foes(level, god.position(), 32.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 26.0 && (away.length() < 14.0 || forward().dot(away.normalize()) > 0.0) && hit(foe, 0.7)) {
                    push(foe, away.normalize().scale(1.8).add(0.0, 0.5, 0.0));
                }
            }
        }
        return t >= 48;
    }

    private boolean moonbeam(ServerLevel level, LivingEntity target, int t) {
        Vec3 moon = point(0.0, 9.5, 3.2);
        if (t == 0) {
            god.play("rayo");
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 8.0F, 0.7F);
        }
        if (t < 30) {
            aim = target.getBoundingBox().getCenter().subtract(moon).normalize();
            face(target.position(), 8.0F);
            particles(level, ParticleTypes.END_ROD, moon, 20, 7.0, -0.08);
            return false;
        }
        if (t == 30) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 0.6F);
        }
        if (t < 86) {
            aim = sear(level, target, moon, aim, t, 0.25, foe -> foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 30, 0)));
            face(god.position().add(aim), 8.0F);
        } else {
            god.beam(Vec3.ZERO);
        }
        return t >= 98;
    }
}
