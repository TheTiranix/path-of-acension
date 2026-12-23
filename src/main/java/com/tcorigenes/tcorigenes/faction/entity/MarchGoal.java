// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** El soldado con ordenes marcha hacia donde lo mandaron mientras no tenga con quien pelear. */
class MarchGoal extends Goal {
    private static final double CLOSE = 6.0;
    private final FactionNpcEntity npc;
    private int stuck;
    private Vec3 last = Vec3.ZERO;

    MarchGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        BlockPos to = npc.orders();
        return to != null && npc.getTarget() == null && !to.closerToCenterThan(npc.position(), CLOSE);
    }

    @Override
    public void start() {
        npc.useDoors(true);
        stuck = 0;
    }

    @Override
    public void stop() {
        npc.useDoors(false);
        npc.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return false;
    }

    @Override
    public void tick() {
        if (npc.tickCount % 20 > 1 && !npc.getNavigation().isDone()) {
            return;
        }
        BlockPos to = npc.orders();
        stuck = npc.position().distanceToSqr(last) < 0.6 ? stuck + 1 : 0;
        last = npc.position();
        Vec3 aim = to.getCenter();
        if (stuck > 2 || !npc.getNavigation().moveTo(aim.x, aim.y, aim.z, 1.0)) {
            // lejos o trabado: por tramos, hacia ese lado
            Vec3 step = DefaultRandomPos.getPosTowards(npc, 16, 7, aim, Math.PI / 2);
            if (step != null) {
                npc.getNavigation().moveTo(step.x, step.y, step.z, 1.0);
            }
            stuck = 0;
        }
    }
}
