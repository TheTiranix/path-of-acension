// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Pater. Dos espadas, los rayos de siempre y, con la mano derecha en alto, una lluvia de espadas de luz. Al final el cuerpo se le abre en una maraña de galaxias con muchos brazos. */
final class PaterFight extends GodFight {
    private static final float[] ENDS = {0.4F};

    PaterFight(GodBossEntity god) {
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
    Move change(int next) {
        return this::unfold;
    }

    private boolean unfold(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.BEACON_ACTIVATE, 8.0F, 0.4F);
        }
        particles(level, ParticleTypes.END_ROD, point(0.0, 6.7, 0.0), t < 60 ? 6 + t / 4 : 40, (0.6 + t * 0.03) * god.size(), 0.15);
        if (t == 60) {
            god.stage(god.stage() + 1);
            god.pose("nacer");
            particles(level, ParticleTypes.FLASH, point(0.0, 6.0, 0.0), 12, 8.0, 0.0);
            sound(SoundEvents.TOTEM_USE, 8.0F, 0.4F);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 8.0F, 0.5F);
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(0.0, 0.6, 0.0));
            }
        }
        return t >= 168;
    }

    // ------------------------------------------------------------------ moverse y elegir

    @Override
    void approach(ServerLevel level, LivingEntity target) {
        passWalls(target);
        face(target.position(), 14.0F);
        Vec3 to = beside(target, 4.6).add(0.0, 0.3, 0.0);
        double left = god.position().distanceTo(to);
        god.pose(left > 4.0 ? "volar" : idlePose());
        fly(to, (left > 14.0 ? 0.8 : 0.34) * (god.last() ? 1.5 : 1.0));
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 28;
            return roll < 4 && distance < 25.0 ? this::scissors : roll < 6 ? this::comets : roll < 8 ? this::swords : this::supernova;
        }
        rest = 20;
        if (distance > 9.0) {
            return roll < 4 ? this::swords : roll < 7 ? this::bolts : this::whirl;
        }
        return roll < 6 ? this::combo : roll < 8 ? this::whirl : roll < 9 ? this::swords : this::bolts;
    }

    // ------------------------------------------------------------------ las espadas

    /** Derecha, izquierda y las dos juntas. */
    private boolean combo(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("combo");
        }
        if (t < 24) {
            face(target.position(), 14.0F);
            if (god.distanceTo(target) > 4.0) {
                fly(god.position().add(forward().scale(0.25)), 0.25);
            }
        }
        if (t == 7 || t == 15 || t == 25) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, t == 25 ? 0.5F : 0.8F);
            Vec3 forward = forward();
            for (LivingEntity foe : foes(level, point(0.0, 3.0, 2.0), 8.0)) {
                Vec3 to = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (to.length() < 7.0 && (to.length() < 2.0 || forward.dot(to.normalize()) > 0.4)) {
                    hit(foe, t == 25 ? 1.0 : 0.5);
                }
            }
        }
        return t >= 38;
    }

    /** Girando con las dos espadas abiertas. */
    private boolean whirl(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("giro");
        }
        if (t >= 5 && t < 21) {
            fly(target.position().add(0.0, 0.3, 0.0), 0.85);
            level.sendParticles(ParticleTypes.END_ROD, god.getX(), god.getY(0.5), god.getZ(), 6, 3.0, 0.4, 3.0, 0.05);
            if (t % 4 == 1) {
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 1.0F);
                for (LivingEntity foe : foes(level, point(0.0, 3.0, 0.0), 6.5)) {
                    if (foe.position().subtract(god.position()).horizontalDistance() < 5.5) {
                        hit(foe, 0.35);
                    }
                }
            }
        }
        return t >= 28;
    }

    /** Levanta la mano derecha y llueven espadas de luz, cada vez mas cerca. */
    private boolean swords(ServerLevel level, LivingEntity target, int t) {
        int until = god.last() ? 84 : 68;
        if (t == 0) {
            god.play("lluvia");
            sound(SoundEvents.BEACON_POWER_SELECT, 6.0F, 1.6F);
        }
        face(target.position(), 4.0F);
        if (t >= 12 && t < until && t % 2 == 0) {
            for (int i = 0; i < (god.last() ? 3 : 1); i++) {
                double radius = (god.last() ? 26.0 : 8.0) * Mth.lerp((double) (t - 12) / (until - 12), 1.0, 0.35), a = random.nextDouble() * Math.PI * 2.0, r = Math.sqrt(random.nextDouble()) * radius;
                Vec3 floor = target.position().add(target.getDeltaMovement().multiply(6.0, 0.0, 6.0)).add(Math.cos(a) * r, 0.5, Math.sin(a) * r), sky = clip(level, floor, new Vec3(0.0, 1.0, 0.0), god.last() ? 60.0 : 26.0).add(0.0, -1.0, 0.0);
                GodProp.shoot(level, god, GodProp.ESPADA, sky, new Vec3(0.0, god.last() ? -2.4 : -1.5, 0.0), damage(0.4), null);
            }
        }
        return t >= until + 10;
    }

    // ------------------------------------------------------------------ la luz

    /** Los rayos del Creador sobre todos los que pelean con el. */
    private boolean bolts(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("juicio");
            sound(SoundEvents.TRIDENT_THUNDER, 4.0F, 1.4F);
        }
        if (t == 12 || t == 20 || t == 28) {
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(foe.getX() + (random.nextDouble() - 0.5) * 6.0, foe.getY(), foe.getZ() + (random.nextDouble() - 0.5) * 6.0);
                    level.addFreshEntity(bolt);
                }
            }
        }
        return t >= 40;
    }

    // ------------------------------------------------------------------ la maraña de galaxias

    private boolean scissors(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("tijera");
        }
        if (t < 14) {
            face(target.position(), 12.0F);
        }
        if (t == 16) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 6.0F, 0.3F);
            for (LivingEntity foe : foes(level, god.position(), 32.0)) {
                Vec3 away = foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0);
                if (away.length() < 26.0 && (away.length() < 14.0 || forward().dot(away.normalize()) > 0.1) && hit(foe, 1.1)) {
                    push(foe, away.normalize().scale(2.2).add(0.0, 0.5, 0.0));
                }
            }
        }
        return t >= 44;
    }

    /** Cada mano tira una estrella que busca. */
    private boolean comets(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("cometas");
        }
        face(target.position(), 6.0F);
        if (t >= 10 && t < 34 && t % 2 == 0) {
            int side = t % 4 == 0 ? 1 : -1;
            Vec3 from = point(side * (5.0 + random.nextDouble() * 3.0), 6.0 + random.nextDouble() * 10.0, 2.0);
            GodProp.shoot(level, god, GodProp.COMETA, from, from.subtract(point(0.0, 9.0, 0.0)).normalize().scale(1.2), damage(0.3), target);
            sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 3.0F, 0.6F);
        }
        return t >= 56;
    }

    /** Junta toda la luz y la suelta. Atras de una pared no llega. */
    private boolean supernova(ServerLevel level, LivingEntity target, int t) {
        Vec3 heart = point(0.0, 9.0, 0.0);
        if (t == 0) {
            god.play("supernova");
            sound(SoundEvents.BEACON_AMBIENT, 8.0F, 0.5F);
        }
        if (t < 66) {
            for (int i = 0; i < 30; i++) {
                Vec3 far = heart.add((random.nextDouble() - 0.5) * 100.0, (random.nextDouble() - 0.5) * 70.0, (random.nextDouble() - 0.5) * 100.0), in = heart.subtract(far);
                for (ServerPlayer player : level.players()) {
                    level.sendParticles(player, ParticleTypes.END_ROD, true, far.x, far.y, far.z, 0, in.x, in.y, in.z, 0.05);
                }
            }
            if (t % 12 == 0) {
                sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 6.0F, 0.5F + t * 0.02F);
            }
        }
        if (t == 69) {
            particles(level, ParticleTypes.FLASH, heart, 30, 20.0, 0.0);
            particles(level, ParticleTypes.EXPLOSION_EMITTER, heart, 24, 20.0, 0.0);
            particles(level, ParticleTypes.END_ROD, heart, 800, 4.0, 2.4);
            sound(SoundEvents.GENERIC_EXPLODE, 10.0F, 0.4F);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.5F);
            for (LivingEntity foe : foes(level, heart, 60.0)) {
                if (exposed(level, heart, foe)) {
                    hit(foe, 1.5);
                    push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(0.0, 0.8, 0.0));
                }
            }
        }
        return t >= 100;
    }
}
