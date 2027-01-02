// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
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
    /** A cuanto se para: el largo de su espada menos un palmo. */
    private static final double REACH = 3.9;
    /** Donde tiene la mano al soltar la espada: a la izquierda, arriba y adelante. */
    private static final Vec3 HAND = new Vec3(-0.6, 6.4, 3.4);
    /** La espada que tiro y todavia no volvio, y en que tick la agarro. */
    @Nullable
    private GodProp sword;
    private int caught;

    PaterFight(GodBossEntity god) {
        super(god);
    }

    @Override
    String idlePose() {
        return god.last() ? "flotar" : fighting() ? "guardia" : "parado";
    }

    @Override
    Move change(int next) {
        return next == LAST ? this::unfold : this::rage;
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
        Vec3 to = beside(target, REACH).add(0.0, 0.1, 0.0);
        double left = god.position().distanceTo(to);
        god.pose(left > 4.0 ? "volar" : idlePose());
        fly(to, (left > 14.0 ? 0.8 : 0.34) * (god.last() ? 1.5 : 1.0));
    }

    @Override
    Move choose(ServerLevel level, LivingEntity target) {
        double distance = god.distanceTo(target);
        int roll = random.nextInt(10);
        if (god.last()) {
            rest = 66;
            return roll < 4 && distance < 25.0 ? this::scissors : roll < 6 ? this::comets : roll < 8 ? this::swords : this::supernova;
        }
        rest = god.stage() == 1 ? 34 : 46;
        if (distance > 9.0) {
            return roll < 3 ? this::hurl : roll < 6 ? this::swords : roll < 8 ? this::bolts : this::crush;
        }
        return roll < 4 ? this::combo : roll < 6 ? this::crush : roll < 8 ? this::whirl : roll < 9 ? this::hurl : this::bolts;
    }

    // ------------------------------------------------------------------ las espadas

    /** Derecha, izquierda y las dos cruzadas de arriba abajo. */
    private boolean combo(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("combo");
        }
        if (t < 11 || t > 24 && t < 27 || t > 32 && t < 42) { // entre corte y corte lo sigue; mientras baja la hoja, no
            face(target.position(), 12.0F);
            fly(beside(target, REACH), 0.3);
        }
        if (t == 14 || t == 27 || t == 43) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, t == 43 ? 0.5F : 0.8F);
        }
        swing(level, "pater", "combo", t, 10, 16, NEAR, 0.5, foe -> {
        });
        swing(level, "pater", "combo", t, 23, 29, NEAR, 0.5, foe -> {
        });
        swing(level, "pater", "combo", t, 39, 46, NEAR, 1.0, foe -> {
        });
        return t >= 60;
    }

    /** Girando con las dos espadas abiertas: tres vueltas. */
    private boolean whirl(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("giro");
        }
        if (t < 34) {
            fly(beside(target, REACH), t < 14 ? 0.3 : 0.6);
        }
        if (t >= 16 && t < 34) {
            level.sendParticles(ParticleTypes.END_ROD, god.getX(), god.getY(0.2), god.getZ(), 6, 3.0, 0.4, 3.0, 0.05);
            if (t % 6 == 4) {
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 1.0F);
            }
        }
        for (int turn = 12; turn < 30; turn += 6) {
            swing(level, "pater", "giro", t, turn, turn + 5, NEAR, 0.35, foe -> {
            });
        }
        return t >= 43;
    }

    /** Junta las manos en el puño, salta y le cae encima con todo el peso atras de la hoja. */
    private boolean crush(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("aplastar");
            sound(SoundEvents.BEACON_POWER_SELECT, 4.0F, 0.7F);
        }
        if (t < 28) {
            face(target.position(), 16.0F);
            fly(beside(target, REACH), t < 15 ? 0.2 : 1.1);
        }
        if (t == 15) {
            sound(SoundEvents.PHANTOM_FLAP, 4.0F, 0.5F);
        }
        swing(level, "pater", "aplastar", t, 24, 30, NEAR, 1.4, foe -> {
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
            push(foe, new Vec3(0.0, -0.8, 0.0));
        });
        if (t == 27 + LAG) {
            Vec3 at = floor(level, point(0.0, 0.0, REACH));
            sound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
            sound(SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
            particles(level, ParticleTypes.EXPLOSION, at, 5, 1.0, 0.0);
            particles(level, ParticleTypes.END_ROD, at, 80, 0.6, 0.35);
        }
        return t >= 58;
    }

    /** Le tira la espada de la mano derecha; va, vuelve sola y la agarra en el aire. */
    private boolean hurl(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("arrojar");
            caught = 0;
        }
        if (caught == 0) {
            face(target.position(), 10.0F);
        }
        if (t == 13 + LAG) {
            god.pose("esperar");
            Vec3 from = point(HAND.x, HAND.y, HAND.z), to = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(6.0, 0.0, 6.0));
            sword = GodProp.hurl(level, god, GodProp.ESPADA_PATER, from, to.subtract(from).normalize().scale(1.5), damage(0.8));
            sound(SoundEvents.TRIDENT_THROW, 4.0F, 0.5F);
        }
        if (caught == 0 && t > 13 + LAG && (sword == null || sword.isRemoved())) {
            caught = t;
            sword = null;
            god.play("atrapar");
            god.pose(idlePose());
            sound(SoundEvents.TRIDENT_RETURN, 4.0F, 0.6F);
        }
        return caught > 0 && t >= caught + 20;
    }

    /** Levanta la mano derecha y llueven espadas de luz, cada vez mas cerca. */
    private boolean swords(ServerLevel level, LivingEntity target, int t) {
        int until = god.last() ? 84 : 68;
        if (t == 0) {
            lookAway();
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
            lookAway();
            god.play("juicio");
            sound(SoundEvents.TRIDENT_THUNDER, 4.0F, 1.4F);
        }
        if (t == 18 || t == 26 || t == 34) {
            for (LivingEntity foe : foes(level, god.position(), 40.0)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(foe.getX() + (random.nextDouble() - 0.5) * 6.0, foe.getY(), foe.getZ() + (random.nextDouble() - 0.5) * 6.0);
                    level.addFreshEntity(bolt);
                }
            }
        }
        return t >= 48;
    }

    // ------------------------------------------------------------------ la maraña de galaxias

    /** Abre las dos espadas, baja y las cierra a ras del piso. */
    private boolean scissors(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.play("tijera");
        }
        if (t < 20) {
            face(target.position(), 8.0F);
        }
        if (t == 22) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 6.0F, 0.3F);
        }
        swing(level, "pater_final", "tijera", t, 16, 25, GIANT_NEAR, 1.1, foe -> push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(2.2).add(0.0, 0.5, 0.0)));
        return t >= 53;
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
