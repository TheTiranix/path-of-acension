// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** El guerrero ender que esquiva una flecha aparece unos bloques al costado o mas atras. Nunca adentro de una pared: tiene que entrar entero, con el alto de su raza, y poder ir derecho hasta ahi. */
public final class ArrowBlink {
    private static final int TRIES = 24;
    private static final double NEAR = 2.5, FAR = 5.0;
    /** Lo que puede subir o bajar el piso del lugar nuevo. */
    private static final double STEP = 3.0;

    private ArrowBlink() {
    }

    /** from: de donde venia la flecha. */
    public static void away(LivingEntity dodger, Vec3 from) {
        if (!(dodger.level() instanceof ServerLevel level) || dodger.isPassenger()) {
            return;
        }
        Vec3 back = dodger.position().subtract(from).multiply(1.0, 0.0, 1.0);
        back = back.lengthSqr() < 0.01 ? dodger.getLookAngle().multiply(-1.0, 0.0, -1.0) : back;
        for (int i = 0; i < TRIES; i++) {
            float turn = (float) Math.toRadians(dodger.getRandom().nextFloat() * 200.0F - 100.0F); // de un costado al otro, pasando por atras
            Vec3 spot = landing(level, dodger, dodger.position().add(back.normalize().yRot(turn).scale(NEAR + dodger.getRandom().nextDouble() * (FAR - NEAR))));
            if (spot != null) {
                smoke(level, dodger);
                dodger.teleportTo(spot.x, spot.y, spot.z);
                dodger.fallDistance = 0.0F;
                smoke(level, dodger);
                level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.2F);
                return;
            }
        }
    }

    /** Donde quedaria parado ahi, o null si no entra, no hay piso cerca o hay algo en el medio. */
    private static Vec3 landing(ServerLevel level, LivingEntity dodger, Vec3 at) {
        HitResult floor = level.clip(new ClipContext(at.add(0.0, STEP, 0.0), at.add(0.0, -STEP, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dodger));
        if (floor.getType() == HitResult.Type.MISS) {
            return null;
        }
        Vec3 spot = floor.getLocation().add(0.0, 0.02, 0.0);
        AABB body = dodger.getBoundingBox().move(spot.subtract(dodger.position()));
        if (!level.noCollision(dodger, body) || level.containsAnyLiquid(body)) {
            return null;
        }
        Vec3 middle = dodger.getBoundingBox().getCenter();
        return level.clip(new ClipContext(middle, body.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dodger)).getType() == HitResult.Type.MISS ? spot : null;
    }

    private static void smoke(ServerLevel level, LivingEntity dodger) {
        level.sendParticles(ParticleTypes.PORTAL, dodger.getX(), dodger.getY(0.5), dodger.getZ(), 40, dodger.getBbWidth() * 0.5, dodger.getBbHeight() * 0.3, dodger.getBbWidth() * 0.5, 0.4);
    }
}
