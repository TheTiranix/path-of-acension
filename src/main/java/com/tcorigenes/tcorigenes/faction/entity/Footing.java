// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Donde se puede parar un habitante, y con que impulso exacto llega de un salto. */
final class Footing {
    private static final double JUMP = 0.42;
    /** Lo mas rapido que sale corriendo y saltando: con esto pasa un hueco de tres bloques. */
    private static final double FASTEST = 0.66;
    private static final double GRAVITY = 0.08, DRAG_Y = 0.98, DRAG = 0.91;

    private Footing() {
    }

    /** El piso de esa columna mas parecido a la altura y, sin subir mas de up ni bajar mas de down; null si ahi no se puede parar. */
    @Nullable
    static Vec3 floor(FactionNpcEntity npc, double x, double y, double z, double up, double down) {
        Level level = npc.level();
        for (int by = Mth.floor(y + up); by >= Mth.floor(y - down - 1.0); by--) {
            BlockPos pos = new BlockPos(Mth.floor(x), by, Mth.floor(z));
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                if (!state.getFluidState().isEmpty()) {
                    return null;
                }
                continue;
            }
            double top = by + shape.max(Direction.Axis.Y);
            if (top > y + up + 0.01) {
                continue;
            }
            Vec3 at = new Vec3(x, top, z);
            return top >= y - down - 0.01 && isFree(npc, at) && isHarmless(npc, at) ? at : null;
        }
        return null;
    }

    private static boolean isHarmless(FactionNpcEntity npc, Vec3 at) {
        BlockPathTypes type = WalkNodeEvaluator.getBlockPathTypeStatic(npc.level(), BlockPos.containing(at.x, at.y + 0.1, at.z).mutable());
        return type != BlockPathTypes.DAMAGE_FIRE && type != BlockPathTypes.DAMAGE_OTHER && type != BlockPathTypes.LAVA && type != BlockPathTypes.DANGER_FIRE && type != BlockPathTypes.DAMAGE_CAUTIOUS;
    }

    static boolean isFree(FactionNpcEntity npc, Vec3 at) {
        double half = npc.getBbWidth() * 0.5 - 0.05;
        return npc.level().noCollision(npc, new AABB(at.x - half, at.y + 0.01, at.z - half, at.x + half, at.y + npc.getBbHeight(), at.z + half));
    }

    /** Puede ir derecho y caminando hasta ahi sin caerse ni chocar: hay piso parejo en todo el trayecto. */
    static boolean isWalkable(FactionNpcEntity npc, Vec3 to) {
        Vec3 from = npc.position();
        double far = Math.hypot(to.x - from.x, to.z - from.z), y = from.y;
        int steps = Mth.ceil(far / 0.45);
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 at = floor(npc, Mth.lerp(t, from.x, to.x), y, Mth.lerp(t, from.z, to.z), 0.6, 0.6);
            if (at == null) {
                return false;
            }
            y = at.y;
        }
        return true;
    }

    /** El impulso para caer justo ahi de un salto, sin chocar con nada en el camino; null si no llega. */
    @Nullable
    static Vec3 leap(FactionNpcEntity npc, Vec3 to) {
        Vec3 from = npc.position();
        double dx = to.x - from.x, dz = to.z - from.z, far = Math.hypot(dx, dz), up = to.y - from.y;
        double y = 0.0, vy = JUMP;
        int ticks = 0;
        do {
            y += vy;
            vy = (vy - GRAVITY) * DRAG_Y;
            ticks++;
        } while (ticks < 60 && (vy > 0.0 || y > up));
        double speed = far * (1.0 - DRAG) / (1.0 - Math.pow(DRAG, ticks));
        if (ticks >= 60 || far < 0.5 || speed > FASTEST) {
            return null;
        }
        double gone = 0.0, now = speed;
        y = 0.0;
        vy = JUMP;
        for (int i = 1; i < ticks; i++) {
            gone += now;
            now *= DRAG;
            y += vy;
            vy = (vy - GRAVITY) * DRAG_Y;
            if (!isFree(npc, new Vec3(from.x + dx / far * gone, from.y + y, from.z + dz / far * gone))) {
                return null;
            }
        }
        return new Vec3(dx / far * speed, JUMP, dz / far * speed);
    }
}
