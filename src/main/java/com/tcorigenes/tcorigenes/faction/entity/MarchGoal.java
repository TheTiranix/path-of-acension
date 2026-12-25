// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** El soldado con ordenes marcha hacia donde lo mandaron mientras no tenga con quien pelear. */
class MarchGoal extends Goal {
    private static final double CLOSE = 6.0;
    private static final double DOORWAY = 2.5;
    private final FactionNpcEntity npc;
    private int stuck;
    private int trapped;
    private Vec3 last = Vec3.ZERO;

    MarchGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        BlockPos to = npc.orders() != null ? npc.orders() : npc.post();
        return to != null && npc.getTarget() == null && !to.closerToCenterThan(npc.position(), CLOSE);
    }

    @Override
    public void start() {
        npc.useDoors(true);
        stuck = 0;
        trapped = 0;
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

    /** Mientras esta afuera va al porton que tiene mas cerca: derecho al centro, el camino termina contra el cerco. El que defiende va al suyo. */
    private BlockPos aim() {
        BlockPos center = npc.orders();
        if (center == null || npc.gates().isEmpty() || npc.isInFort(npc)) {
            return center == null ? npc.post() : center;
        }
        BlockPos gate = npc.gates().stream().min(Comparator.comparingDouble(g -> g.distToCenterSqr(npc.position()))).orElse(center);
        double x = gate.getX() - center.getX();
        double z = gate.getZ() - center.getZ();
        double aside = Math.abs((npc.getX() - center.getX() - 0.5) * z - (npc.getZ() - center.getZ() - 0.5) * x) / Math.hypot(x, z);
        return aside < DOORWAY && gate.distToCenterSqr(npc.position()) < 64.0 ? center : gate; // frente al porton ya entra derecho
    }

    @Override
    public void tick() {
        if (npc.tickCount % 20 > 1 && !npc.getNavigation().isDone()) {
            return;
        }
        BlockPos to = aim();
        if (to == null) {
            return;
        }
        boolean still = npc.position().distanceToSqr(last) < 0.6;
        stuck = still ? stuck + 1 : 0;
        trapped = still ? trapped + 1 : 0;
        if (trapped > 6 && npc.isPassenger()) {
            npc.stopRiding(); // la montura no pasa: sigue a pie
        }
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
