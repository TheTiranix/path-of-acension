// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Dos que se cruzan en un lugar angosto y se traban: uno retrocede hasta donde pueda hacerse a un lado y espera a que pase el otro. Quien cede lo decide la
 * direccion en la que va, no la persona: asi ceden juntos todos los que van para el mismo lado.
 */
final class GiveWayGoal extends Goal {
    /** Cada cuantos ticks se fija, y cuanto tiene que llevar trabado. */
    private static final int EVERY = 4, STUCK = 14;
    private static final int LEAST = 24, LONGEST = 160, REST = 80, BACK = 10;
    private static final double NEAR = 1.7, LANE = 4.5;
    private final FactionNpcEntity npc;
    private Vec3 last = Vec3.ZERO, heading = Vec3.ZERO;
    @Nullable
    private Vec3 spot;
    private int stuck, time, restUntil;

    GiveWayGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Hacia donde lo lleva su camino, en el plano; null si no va a ningun lado. */
    @Nullable
    private static Vec3 heading(FactionNpcEntity who) {
        Path path = who.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return null;
        }
        BlockPos next = path.getNodePos(Math.min(path.getNextNodeIndex() + 1, path.getNodeCount() - 1));
        Vec3 way = new Vec3(next.getX() + 0.5 - who.getX(), 0.0, next.getZ() + 0.5 - who.getZ());
        return way.lengthSqr() < 0.04 ? null : way.normalize();
    }

    @Override
    public boolean canUse() {
        if (Math.floorMod(npc.tickCount + npc.getId(), EVERY) > 1 || npc.tickCount < restUntil || npc.getTarget() != null || npc.isPassenger()) {
            return false;
        }
        boolean still = npc.position().distanceToSqr(last) < 0.09;
        last = npc.position();
        Vec3 way = heading(npc);
        stuck = still && way != null ? stuck + EVERY : 0;
        if (stuck < STUCK || way.x + way.z * 0.37 <= 0.0 || !isBlocked(way, NEAR)) {
            return false;
        }
        heading = way;
        spot = aside();
        return spot != null;
    }

    /** Hay alguien adelante, cerca, que viene para este lado. */
    private boolean isBlocked(Vec3 way, double reach) {
        for (FactionNpcEntity other : npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(reach, 1.0, reach), o -> o != npc && o.isAlive())) {
            Vec3 to = new Vec3(other.getX() - npc.getX(), 0.0, other.getZ() - npc.getZ());
            Vec3 its = heading(other);
            if (its != null && its.dot(way) < -0.4 && to.dot(way) > -0.3) {
                return true;
            }
        }
        return false;
    }

    /** El lugar mas cercano para atras donde haya espacio al costado del camino; si no hay ninguno, unos pasos atras. */
    @Nullable
    private Vec3 aside() {
        Vec3 side = new Vec3(-heading.z, 0.0, heading.x), free = null;
        for (int i = 1; i <= BACK; i++) {
            Vec3 back = npc.position().subtract(heading.scale(i));
            if (!fits(back)) {
                break; // el camino doblaba: mas atras ya no es por donde vino
            }
            free = back;
            for (double far = 1.4; far <= 2.5; far += 1.1) {
                for (int hand = -1; hand <= 1; hand += 2) {
                    Vec3 at = back.add(side.scale(far * hand));
                    if (fits(at)) {
                        return at;
                    }
                }
            }
        }
        return free;
    }

    private boolean fits(Vec3 at) {
        BlockPos feet = BlockPos.containing(at);
        return !npc.level().getBlockState(feet.below()).getCollisionShape(npc.level(), feet.below()).isEmpty() && npc.level().noCollision(npc, npc.getDimensions(npc.getPose()).makeBoundingBox(at));
    }

    @Override
    public void start() {
        time = 0;
        npc.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.8);
    }

    @Override
    public boolean canContinueToUse() {
        return npc.getTarget() == null && time < LONGEST && (time < LEAST || !npc.getNavigation().isDone() || isBlocked(heading, LANE));
    }

    @Override
    public void tick() {
        time += 2;
        if (npc.getNavigation().isDone()) {
            npc.getLookControl().setLookAt(npc.getX() + heading.x * 3.0, npc.getEyeY(), npc.getZ() + heading.z * 3.0);
        }
    }

    @Override
    public void stop() {
        stuck = 0;
        restUntil = npc.tickCount + REST;
        npc.getNavigation().stop();
    }
}
