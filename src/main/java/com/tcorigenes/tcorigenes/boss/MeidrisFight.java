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
 * Meidris. Pelea de lejos con el arco y hace brotar raices; si te le acercas salta para atras. El pelo se le va volviendo ramas y la piel corteza (GodGeoRenderer), hasta que
 * es un arbol enorme, lento, que todavia sostiene el arco.
 */
final class MeidrisFight extends GodFight {
    private static final float[] ENDS = {0.4F};
    private Vec3 aim = Vec3.ZERO;

    MeidrisFight(GodBossEntity god) {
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
        return this::root;
    }

    /** Las ramas la levantan y la tapan; en su lugar crece el arbol. */
    private boolean root(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.WARDEN_DIG, 6.0F, 0.6F);
        }
        particles(level, ParticleTypes.COMPOSTER, point(0.0, 5.0, 0.0), 12, 1.0 + Math.min(t, 60) * 0.04, 0.1);
        if (t % 9 == 0) {
            sound(SoundEvents.BAMBOO_WOOD_BREAK, 5.0F, 0.4F + t * 0.004F);
        }
        if (t == 60) {
            god.stage(god.stage() + 1);
            god.pose("nacer");
            particles(level, ParticleTypes.CHERRY_LEAVES, point(0.0, 8.0, 0.0), 500, 14.0, 0.2);
            sound(SoundEvents.WARDEN_EMERGE, 8.0F, 0.5F);
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(0.0, 0.5, 0.0));
            }
        }
        if (t == 130) {
            sound(SoundEvents.RAVAGER_ROAR, 8.0F, 0.4F);
        }
        return t >= 160;
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 16.0F);
        Vec3 flat = god.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        if (god.last()) {
            Vec3 to = floor(level, beside(target, STAND));
            boolean far = god.position().distanceTo(to) > 1.5;
            god.pose(far ? "caminar" : "parado");
            fly(to, 0.42);
            return;
        }
        // da vueltas alrededor, a distancia de arco
        Vec3 around = (flat.lengthSqr() < 0.01 ? forward().scale(-1.0) : flat.normalize()).yRot(god.tickCount / 160 % 2 == 0 ? 0.12F : -0.12F).scale(11.0);
        Vec3 to = floor(level, target.position().add(around));
        double left = god.position().distanceTo(to);
        if (left > 5.5 || left < 3.0) { // en el medio sigue como venia: si no, cambiaba de postura en cada tick
            god.pose(left > 5.5 ? "correr" : "caminar");
        }
        fly(to, left > 4.0 ? 0.42 : 0.2);
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 26;
            return distance < 26.0 && roll < 4 ? this::claw : roll < 6 ? this::rings : roll < 8 ? this::volley : this::leaves;
        }
        rest = 16;
        if (distance < 6.0) {
            return roll < 6 ? this::leap : this::sweep;
        }
        return roll < 5 ? this::shot : roll < 8 ? this::roots : this::rain;
    }

    // ------------------------------------------------------------------ la cazadora

    /** Tres flechas de savia, adonde vas a estar. */
    private boolean shot(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("disparo");
            sound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 2.0F, 0.6F);
        }
        face(target.position(), 20.0F);
        if (t == 14) {
            loose(level, target, 3, 0.1, 0.4);
        }
        return t >= 21;
    }

    private void loose(ServerLevel level, LivingEntity target, int count, double fan, double part) {
        Vec3 from = god.last() ? point(6.0, 11.0, 6.0) : point(0.6, 7.2, 2.6);
        double speed = god.last() ? 3.6 : 2.2;
        Vec3 to = target.getBoundingBox().getCenter(), lead = to.add(target.getDeltaMovement().multiply(1.0, 0.0, 1.0).scale(from.distanceTo(to) / speed));
        Vec3 way = lead.subtract(from).normalize();
        for (int i = 0; i < count; i++) {
            GodProp.shoot(level, god, GodProp.FLECHA, from, way.yRot((float) ((i - (count - 1) / 2.0) * fan)).scale(speed), damage(part), null);
        }
        sound(SoundEvents.ARROW_SHOOT, 4.0F, god.last() ? 0.4F : 0.7F);
    }

    /** Tira para arriba y al rato llueven. */
    private boolean rain(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("lluvia");
        }
        if (t == 20) {
            Vec3 up = point(0.6, 10.0, 1.6);
            for (int i = 0; i < 3; i++) {
                GodProp.shoot(level, god, GodProp.FLECHA, up, forward().scale(0.3).add((i - 1) * 0.2, 1.0, 0.0).normalize().scale(2.2), 0.0F, null);
            }
            sound(SoundEvents.ARROW_SHOOT, 4.0F, 0.6F);
            aim = target.position();
        }
        if (t >= 34 && t < 74) {
            aim = aim.lerp(target.position(), 0.12);
            double a = random.nextDouble() * Math.PI * 2.0, r = Math.sqrt(random.nextDouble()) * 6.0;
            Vec3 floor = aim.add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
            GodProp.shoot(level, god, GodProp.FLECHA, clip(level, floor, new Vec3(0.0, 1.0, 0.0), 24.0).add(0.0, -1.0, 0.0), new Vec3(0.0, -1.8, 0.0), damage(0.2), null);
        }
        return t >= 78;
    }

    /** La mano en el piso: una fila de raices va hasta el otro, y lo que queda cerca se enreda. */
    private boolean roots(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("raices");
            sound(SoundEvents.ROOTED_DIRT_BREAK, 4.0F, 0.5F);
        }
        if (t == 9) {
            aim = target.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize();
            for (LivingEntity foe : foes(level, god.position(), 16.0)) {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
        }
        if (t >= 10 && t < 28 && t % 2 == 0) {
            GodProp.sprout(level, god, GodProp.RAIZ, floor(level, god.position().add(aim.scale(2.0 + (t - 10) * 0.95))), damage(0.45));
        }
        return t >= 38;
    }

    private boolean sweep(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("golpe");
        }
        if (t < 7) {
            face(target.position(), 20.0F);
        }
        if (t == 8) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.8F);
            for (LivingEntity foe : foes(level, point(0.0, 3.0, 2.0), 7.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 6.5 && hit(foe, 0.6)) {
                    push(foe, away.normalize().scale(1.4).add(0.0, 0.4, 0.0));
                }
            }
        }
        return t >= 18;
    }

    /** Salta para atras y contesta en el aire. */
    private boolean leap(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("salto");
            sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.8F);
        }
        face(target.position(), 30.0F);
        fly(god.position().add(forward().scale(-0.8)).add(0.0, t < 7 ? 0.35 : -0.35, 0.0), 0.9);
        if (t < 14) {
            return false;
        }
        begin(this::shot);
        return false;
    }

    // ------------------------------------------------------------------ el arbol

    private boolean claw(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("zarpazo");
        }
        if (t < 12) {
            face(target.position(), 10.0F);
        }
        if (t == 15) {
            sound(SoundEvents.WARDEN_ATTACK_IMPACT, 5.0F, 0.5F);
            for (LivingEntity foe : foes(level, god.position(), 32.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 26.0 && (away.length() < 14.0 || forward().dot(away.normalize()) > 0.0) && hit(foe, 1.0)) {
                    push(foe, away.normalize().scale(2.4).add(0.0, 0.5, 0.0));
                }
            }
        }
        return t >= 38;
    }

    /** Las dos garras contra el piso: anillos de raices, cada uno mas afuera. */
    private boolean rings(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("raices");
        }
        if (t == 19) {
            sound(SoundEvents.GENERIC_EXPLODE, 5.0F, 0.5F);
        }
        if (t >= 19 && t <= 43 && (t - 19) % 6 == 0) {
            int ring = (t - 19) / 6;
            double radius = 16.0 + ring * 7.5;
            int count = (int) (radius * 0.55);
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2.0 * i / count + ring * 0.4;
                GodProp.sprout(level, god, GodProp.RAIZ, floor(level, god.position().add(Math.cos(a) * radius, 0.0, Math.sin(a) * radius)), damage(0.5));
            }
        }
        return t >= 56;
    }

    private boolean volley(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("flechazo");
            sound(SoundEvents.CROSSBOW_LOADING_START, 5.0F, 0.4F);
        }
        face(target.position(), 8.0F);
        if (t == 28) {
            loose(level, target, 9, 0.085, 0.5);
        }
        return t >= 46;
    }

    /** Sacude la copa: las hojas buscan. */
    private boolean leaves(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("hojas");
            sound(SoundEvents.AZALEA_LEAVES_BREAK, 6.0F, 0.5F);
        }
        if (t >= 6 && t < 34 && t % 2 == 0) {
            double a = random.nextDouble() * Math.PI * 2.0;
            Vec3 from = point(Math.cos(a) * 6.0, 15.0 + random.nextDouble() * 3.0, Math.sin(a) * 6.0);
            GodProp.shoot(level, god, GodProp.HOJA, from, new Vec3(Math.cos(a), 0.4, Math.sin(a)).normalize(), damage(0.22), target);
        }
        return t >= 44;
    }
}
