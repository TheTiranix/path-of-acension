// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;

/** El que ataca una avanzada y tiene al enemigo arriba de la torre sube por la escalera de mano: el camino de vanilla no sabe usarlas. */
class StormGoal extends Goal {
    private static final double ABOVE = 3.0;
    private static final int REACH = 10;
    private static final int PATIENCE = 200;
    private final FactionNpcEntity npc;
    /** A quien fue a buscar: subiendo lo deja de ver, y el blanco se olvida a los tres segundos. */
    private LivingEntity foe;
    private BlockPos foot;
    private int top;
    private int time;
    private int rest;

    StormGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (npc.orders() == null || npc.isPassenger() || npc.isArcher() || !isAbove() || --rest > 0) {
            return false;
        }
        rest = 20;
        foot = ladder(npc.orders());
        return foot != null;
    }

    private boolean isAbove() {
        foe = npc.getTarget() != null ? npc.getTarget() : foe;
        return foe != null && foe.isAlive() && foe.getY() > npc.getY() + ABOVE && foe.distanceToSqr(npc) < 32.0 * 32.0;
    }

    /** El pie de la escalera mas cercana al centro de la avanzada. */
    private BlockPos ladder(BlockPos center) {
        BlockPos best = null;
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-REACH, 1, -REACH), center.offset(REACH, 1, REACH))) {
            if (npc.level().getBlockState(at).is(Blocks.LADDER) && (best == null || at.distSqr(center) < best.distSqr(center))) {
                best = at.immutable();
            }
        }
        if (best != null) {
            top = best.getY();
            while (npc.level().getBlockState(best.atY(top)).is(Blocks.LADDER)) {
                top++;
            }
        }
        return best;
    }

    @Override
    public void start() {
        time = 0;
    }

    @Override
    public boolean canContinueToUse() {
        // ya piso la plataforma o lo tiene al lado: sigue el combate de siempre
        boolean up = npc.getY() > top - 0.05 && (!npc.level().getBlockState(npc.blockPosition().below()).is(Blocks.LADDER) || npc.distanceToSqr(foe) < 4.0);
        return ++time < PATIENCE && foe.isAlive() && !up && npc.level().getBlockState(foot).is(Blocks.LADDER);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        if (foe.isAlive()) {
            npc.setTarget(foe);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 column = Vec3.atBottomCenterOf(foot);
        double dx = column.x - npc.getX();
        double dz = column.z - npc.getZ();
        if (npc.getY() >= top - 0.1) { // ya asomo: un paso hacia el enemigo para no volver a caer por el hueco
            Vec3 to = foe.position().subtract(npc.position()).multiply(1.0, 0.0, 1.0).normalize();
            npc.setDeltaMovement(to.x * 0.22, npc.getY() < top + 0.1 ? 0.12 : npc.getDeltaMovement().y, to.z * 0.22);
        } else if (dx * dx + dz * dz > 3.0) { // en diagonal ya alcanza: adelante de la escalera puede haber otro esperando
            if (npc.getNavigation().isDone() || time % 20 == 0) {
                BlockPos front = foot.relative(npc.level().getBlockState(foot).getValue(LadderBlock.FACING));
                npc.getNavigation().moveTo(front.getX() + 0.5, front.getY(), front.getZ() + 0.5, 1.1);
            }
        } else {
            npc.getNavigation().stop();
            npc.setDeltaMovement(dx * 0.3, npc.onClimbable() ? 0.2 : npc.getDeltaMovement().y, dz * 0.3);
        }
        npc.fallDistance = 0.0F;
    }
}
