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
 * Filis. Redime y cura, tambien a si mismo: camina hacia vos, golpea con la palma, manda sus dos ruedas de luz y del piso salen manos que agarran. Al final es todos los que
 * redimio, juntos en un solo cuerpo.
 */
final class FilisFight extends GodFight {
    /** Cuanto recupera cada vez, de su vida, y cuantos ticks pasan hasta que puede de nuevo. */
    private static final float MEND = 0.02F;
    private static final int MEND_COOLDOWN = 600;
    private int nextMend = 400;
    private Vec3 aim = Vec3.ZERO;

    FilisFight(GodBossEntity god) {
        super(god);
    }

    @Override
    String idlePose() {
        return "parado";
    }

    @Override
    Move change(int next) {
        return next == LAST ? this::gather : this::rage;
    }

    /** Todos los que redimio salen a la vez. */
    private boolean gather(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.TOTEM_USE, 8.0F, 0.4F);
        }
        particles(level, ParticleTypes.GLOW, point(0.0, 6.0, 0.0), 14, (0.8 + Math.min(t, 60) * 0.03) * god.size(), 0.2);
        if (t < 60 && t % 6 == 0) {
            sound(SoundEvents.VEX_CHARGE, 4.0F, 0.4F + t * 0.005F);
        }
        if (t == 60) {
            god.stage(god.stage() + 1);
            god.pose("nacer");
            sound(SoundEvents.WITHER_SPAWN, 8.0F, 0.6F);
            particles(level, ParticleTypes.FLASH, point(0.0, 3.0, 0.0), 12, 6.0, 0.0);
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(0.0, 0.5, 0.0));
            }
        }
        if (t == 128) {
            sound(SoundEvents.WARDEN_ROAR, 8.0F, 0.7F);
        }
        return t >= 160;
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 14.0F);
        Vec3 to = floor(level, beside(target, 4.4));
        double left = god.position().distanceTo(to);
        god.pose(left < 1.0 ? "parado" : !god.last() && left > 8.0 ? "correr" : "caminar");
        fly(to, god.last() ? 0.42 : left > 8.0 ? 0.46 : 0.24);
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 64;
            return distance < 26.0 && roll < 3 ? this::clap : distance < 34.0 && roll < 5 ? this::wail : roll < 7 ? this::grasp : roll < 9 ? this::thistle : this::wheels;
        }
        rest = god.stage() == 1 ? 32 : 42;
        if (god.tickCount >= nextMend && god.getHealth() < god.getMaxHealth() * 0.9F) {
            nextMend = god.tickCount + MEND_COOLDOWN;
            return this::mend;
        }
        if (distance < 7.0) {
            return roll < 7 ? this::palm : this::grasp;
        }
        return roll < 6 ? this::wheels : this::grasp;
    }

    // ------------------------------------------------------------------ el redentor

    /** La palma: el golpe sigue de largo hecho una onda de luz, y lastima cuando llega. */
    private boolean palm(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("palma");
        }
        if (t < 14) {
            face(target.position(), 18.0F);
            fly(floor(level, beside(target, 3.5)), 0.25);
        }
        swing(level, "filis", "palma", t, 11, 15, 0.7, 0.8, foe -> {
            once(foe);
            push(foe, forward().scale(1.7).add(0.0, 0.4, 0.0));
        });
        int since = t - 13 - LAG;
        if (since == 0) {
            sound(SoundEvents.TOTEM_USE, 2.0F, 1.6F);
        }
        if (since >= 0 && since < 7) {
            double far = 4.0 + since * 1.1, wide = 0.6 + since * 0.22;
            Vec3 front = point(0.0, 1.4, far);
            particles(level, ParticleTypes.GLOW, front, 26, wide, 0.05);
            for (LivingEntity foe : foes(level, front, wide + 1.0)) {
                if (once(foe) && hit(foe, 0.5)) {
                    push(foe, forward().scale(1.4).add(0.0, 0.4, 0.0));
                }
            }
        }
        return t >= 39;
    }

    /** Junta las ruedas arriba y se cura; a los que tiene cerca los marchita. Un golpe fuerte no lo corta, alejarse si evita el resto. */
    private boolean mend(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            lookAway();
            god.play("curar");
            sound(SoundEvents.BEACON_ACTIVATE, 4.0F, 1.2F);
        }
        if (t >= 14 && t < 46 && t % 4 == 0) {
            god.heal(god.getMaxHealth() * MEND / 8.0F);
            particles(level, ParticleTypes.HEART, point(0.0, 8.0, 0.0), 4, 1.4, 0.02);
            particles(level, ParticleTypes.GLOW, god.position(), 20, 5.0, 0.02);
            for (LivingEntity foe : foes(level, god.position(), 9.0)) {
                foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            }
        }
        return t >= 60;
    }

    /** Las dos ruedas, una de cada lado; en la forma final salen mas. */
    private boolean wheels(ServerLevel level, LivingEntity target, int t) {
        boolean last = god.last();
        if (t == 0) {
            god.play(last ? "ruedas" : "lanzar");
            sound(SoundEvents.BEACON_POWER_SELECT, 4.0F, 1.4F);
        }
        face(target.position(), 12.0F);
        int out = last ? 18 : 14;
        if (t == out) {
            sound(SoundEvents.TRIDENT_RIPTIDE_3, 4.0F, 0.6F);
            for (int i = 0; i < (last ? 6 : 2); i++) {
                int side = i % 2 * 2 - 1;
                Vec3 from = last ? point(side * 8.0, 9.0 + i, 5.0) : point(side * 2.1, 7.4, 2.4);
                Vec3 way = target.getBoundingBox().getCenter().subtract(from).normalize().yRot(side * (0.35F + i * 0.12F));
                GodProp.shoot(level, god, GodProp.RUEDA, from, way.scale(last ? 1.5 : 0.95), damage(last ? 0.4 : 0.5), target);
            }
        }
        return t >= out + 18;
    }

    /** Manos que salen del piso y agarran: primero donde estas, despues alrededor. */
    private boolean grasp(ServerLevel level, LivingEntity target, int t) {
        boolean last = god.last();
        if (t == 0) {
            lookAway();
            god.play("manos");
            sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 3.0F, 1.6F);
        }
        int from = last ? 18 : 10;
        if (t >= from && t < from + 30 && (t - from) % 6 == 0) {
            int wave = (t - from) / 6;
            aim = target.position();
            sprout(level, aim);
            for (int i = 0; i < wave * (last ? 3 : 2); i++) {
                double a = random.nextDouble() * Math.PI * 2.0, r = (last ? 7.0 : 3.0) + random.nextDouble() * wave * (last ? 5.0 : 1.6);
                sprout(level, aim.add(Math.cos(a) * r, 0.0, Math.sin(a) * r));
            }
        }
        return t >= from + 40;
    }

    private void sprout(ServerLevel level, Vec3 at) {
        GodProp.sprout(level, god, GodProp.MANO, floor(level, at), damage(0.35));
    }

    // ------------------------------------------------------------------ los muchos

    /** Las dos manos sueltas se juntan adelante, a la altura del piso. */
    private boolean clap(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("aplauso");
            sound(SoundEvents.WARDEN_AGITATED, 6.0F, 0.5F);
        }
        if (t < 20) {
            face(target.position(), 8.0F);
        }
        if (t == 25 + LAG) {
            sound(SoundEvents.GENERIC_EXPLODE, 6.0F, 0.6F);
            particles(level, ParticleTypes.EXPLOSION_EMITTER, point(0.0, 1.0, 4.6), 4, 3.0, 0.0);
        }
        swing(level, "filis_final", "aplauso", t, 19, 32, 2.8, 1.1,
                foe -> push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(2.0).add(0.0, 0.7, 0.0)));
        return t >= 61;
    }

    /** Todas las bocas gritan. */
    private boolean wail(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("grito");
        }
        if (t == 20) {
            sound(SoundEvents.WARDEN_ROAR, 8.0F, 1.2F);
            sound(SoundEvents.GHAST_SCREAM, 8.0F, 0.4F);
            for (LivingEntity foe : foes(level, god.position(), 44.0)) {
                hit(foe, 0.35);
                foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.8).add(0.0, 0.4, 0.0));
            }
        }
        if (t >= 20 && t < 34) {
            double radius = 14.0 + (t - 20) * 2.2;
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * i / 20.0;
                particles(level, ParticleTypes.SONIC_BOOM, god.position().add(Math.cos(a) * radius, 3.0, Math.sin(a) * radius), i % 8 == t % 8 ? 1 : 0, 0.2, 0.0);
            }
        }
        return t >= 56;
    }

    /** El cardo se abre y larga sus espinas. */
    private boolean thistle(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("cardo");
            sound(SoundEvents.AZALEA_LEAVES_BREAK, 6.0F, 0.5F);
        }
        face(target.position(), 6.0F);
        if (t >= 17 && t < 44 && t % 2 == 0) {
            Vec3 flower = point(0.2, 17.0, 1.0), way = target.getBoundingBox().getCenter().subtract(flower).normalize();
            Vec3 spread = way.add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.5).normalize();
            GodProp.shoot(level, god, GodProp.ESPINA, flower, spread.scale(1.7), damage(0.2), target);
            sound(SoundEvents.ARROW_SHOOT, 3.0F, 0.5F);
        }
        return t >= 60;
    }
}
