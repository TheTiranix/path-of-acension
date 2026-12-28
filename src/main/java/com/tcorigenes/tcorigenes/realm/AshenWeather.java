// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.hell.HellShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** El viento y el sol de Ashen Realm. Todo sale de la hora, asi el servidor y cada jugador ven la misma tormenta sin tener que avisarse nada. */
public final class AshenWeather {
    public static final ResourceKey<Level> ASHEN = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", "ashen_realm"));
    private static final ResourceKey<Biome> OASIS = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("tcorigenes", "ashen_oasis"));
    /** Cada diez minutos puede haber una tormenta, algo mas de la mitad de las veces: dura de dos a cuatro y medio, y cada una tiene su fuerza. */
    private static final int PERIOD = 12000;
    /** Las rafagas: cada siete segundos una, y muy de vez en cuando el viento se corta de golpe detras de ella. */
    private static final int BEAT = 140;
    /** Lo que sopla entre rafaga y rafaga. */
    private static final double STEADY = 0.65;
    /** Desde que fuerza levanta a alguien del suelo. */
    public static final double LIFTS = 0.6;

    private AshenWeather() {
    }

    /** La que se pidio con /weather sandstorm: desde cuando, cuanto dura y con que fuerza (0 = calma). Vale para los dos lados: al cliente se la cuenta StormPacket. */
    private static long orderedAt;
    private static int orderedFor;
    private static float ordered;

    /** time: la hora del juego en la que empieza. */
    public static void order(long time, int length, float power) {
        orderedAt = time;
        orderedFor = length;
        ordered = power;
    }

    /** De 0 (calma) a 1 (la peor), sin las rafagas. La extrema, que solo sale con el comando, pasa de 1. */
    public static float storm(Level level) {
        long time = level.getGameTime();
        if (time >= orderedAt && time < orderedAt + orderedFor) {
            return ordered * (float) Mth.clamp(Math.min(time - orderedAt, orderedAt + orderedFor - time) / 60.0, 0.0, 1.0);
        }
        int s = HellShape.hash((int) Math.floorDiv(time, PERIOD), 911, 5);
        if (HellShape.rand(s, 6) > 0.55) {
            return 0.0F;
        }
        double length = 2400 + 3000 * HellShape.rand(s, 1), since = Math.floorMod(time, PERIOD) - (PERIOD - length) * HellShape.rand(s, 2);
        double edge = Mth.clamp(Math.min(since, length - since) / 500.0, 0.0, 1.0);
        return (float) ((0.25 + 0.75 * HellShape.rand(s, 3)) * edge * edge * (3.0 - 2.0 * edge));
    }

    /** Cuanto polvo suelto anda en el aire sin que haya tormenta, de 0 a 1: la mitad del tiempo esta limpio, y cambia de a poco cada cuatro minutos. */
    public static float haze(Level level) {
        long span = 4800, time = level.getGameTime();
        int now = (int) Math.floorDiv(time, span);
        return Mth.lerp((float) Mth.clamp(Math.floorMod(time, span) / 1200.0, 0.0, 1.0), haze(now - 1), haze(now));
    }

    private static float haze(int turn) {
        return (float) Math.max(0.0, HellShape.rand(HellShape.hash(turn, 914, 5), 1) * 2.0 - 1.0);
    }

    private static double gust(long time) {
        int s = HellShape.hash((int) Math.floorDiv(time, BEAT), 912, 5);
        double since = Math.floorMod(time, BEAT) - 40 * HellShape.rand(s, 1), length = 50 + 45 * HellShape.rand(s, 2);
        return since < 0 || since > length + 30 ? STEADY : since <= length ? 1.0 : HellShape.rand(s, 3) < 0.12 ? 0.0 : STEADY;
    }

    /** La fuerza del viento en este momento. */
    public static float wind(Level level) {
        float storm = storm(level);
        if (storm <= 0.0F) {
            return 0.0F;
        }
        double sum = 0;
        for (int i = 0; i < 8; i++) { // para que no arranque ni corte en un solo tick
            sum += gust(level.getGameTime() - i);
        }
        return (float) (storm * sum / 8);
    }

    /** Hacia donde sopla: cada tormenta para un lado, girando de a poco. */
    public static Vec3 way(Level level) {
        long time = level.getGameTime();
        double a = HellShape.rand(HellShape.hash((int) Math.floorDiv(time, PERIOD), 911, 5), 4) * Mth.TWO_PI + 0.4 * Math.sin(time * 0.002);
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** Cuanto del viento le llega: nada bajo techo y poco detras de una pared. */
    public static double exposure(LivingEntity body) {
        Vec3 eye = body.getEyePosition();
        if (!body.level().canSeeSky(BlockPos.containing(eye))) {
            return 0.0;
        }
        return hits(body, eye, eye.subtract(way(body.level()).scale(5.0))) ? 0.15 : 1.0;
    }

    /** Lo que de verdad lo empuja, ya con su resistencia al retroceso. */
    public static double push(LivingEntity body) {
        double wind = wind(body.level());
        return wind < 0.02 ? 0.0 : wind * Math.max(0.0, 1.0 - body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * exposure(body);
    }

    private static boolean hits(LivingEntity body, Vec3 from, Vec3 to) {
        return body.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, body)).getType() != HitResult.Type.MISS;
    }

    // ---------------------------------------------------------------- la lluvia del oasis

    /** Cuanto deja pasar de la lluvia del Overworld: una de cada tres, y solo se ve en el oasis (el unico bioma con lluvia). */
    public static float rain(Level level) {
        long span = 48000, time = level.getGameTime();
        if (HellShape.rand(HellShape.hash((int) Math.floorDiv(time, span), 913, 5), 1) > 0.35) {
            return 0.0F;
        }
        long since = Math.floorMod(time, span);
        return (float) Mth.clamp(Math.min(since, span - since) / 200.0, 0.0, 1.0);
    }

    /** Ahi no hace tanto calor ni quema el piso. */
    public static boolean isOasis(Level level, BlockPos pos) {
        return level.getBiome(pos).is(OASIS);
    }

    // ---------------------------------------------------------------- el sol

    /** Hacia donde esta el sol; el mismo giro que le da RealmSky. */
    public static Vec3 sun(Level level) {
        double turn = level.getTimeOfDay(1.0F) * Mth.TWO_PI, tilt = 4.0 * Mth.DEG_TO_RAD;
        return new Vec3(-Math.sin(turn), Math.cos(turn) * Math.cos(tilt), -Math.cos(turn) * Math.sin(tilt));
    }

    /** Si esta mirando de frente al sol: de 0 a 1, segun que tan al centro. Con lentes, con algo delante o con la arena tapandolo, nada. */
    public static double gaze(LivingEntity body, boolean lenses) {
        Level level = body.level();
        Vec3 sun = sun(level), eye = body.getEyePosition();
        double facing = (body.getViewVector(1.0F).dot(sun) - 0.955) / 0.035;
        if (lenses || facing <= 0 || sun.y < 0.02 || storm(level) > 0.45 || hits(body, eye, eye.add(sun.scale(90.0)))) {
            return 0.0;
        }
        return Math.min(1.0, facing);
    }
}
