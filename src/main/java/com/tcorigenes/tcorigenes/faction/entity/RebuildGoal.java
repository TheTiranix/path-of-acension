// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;

/** Apenas le rompen algo a la ciudad, el que no este peleando corre y lo repone, un bloque atras de otro. Los arqueros no dejan su puesto. */
class RebuildGoal extends Goal {
    private static final double SEARCH = 72.0;
    /** Los de cerca van primero: cada uno mira cada vez mas lejos mientras quede trabajo sin tomar. */
    private static final double FIRST_LOOK = 16.0;
    private static final double ARM = 5.0;
    /** Si en este tiempo no llega (un techo, una torre), lo pone desde donde este. */
    private static final int PATIENCE = 25;
    private static final int PACE = 5;
    private final FactionNpcEntity npc;
    private BlockPos job;
    private int rest;
    private double look = FIRST_LOOK;
    private int trying;

    RebuildGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return !npc.isArcher() && !npc.isPassenger() && npc.getTarget() == null && npc.mind().leader() == null && !npc.mind().hasNews() && !npc.mind().isSurprised();
    }

    @Override
    public boolean canUse() {
        if (--rest > 0 || !isFree()) {
            return false;
        }
        rest = 4;
        look = Repairs.hasWork(npc) ? Math.min(SEARCH, look + 6.0) : FIRST_LOOK;
        job = look > FIRST_LOOK ? Repairs.claim(npc, look) : null;
        return job != null;
    }

    @Override
    public boolean canContinueToUse() {
        return job != null && isFree();
    }

    @Override
    public void start() {
        rest = 0;
        trying = 0;
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        if (job != null) {
            Repairs.release(npc, job);
            job = null;
        }
        rest = 0;
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (job == null) {
            return; // termino; el juego recien lo nota al tick siguiente
        }
        npc.getLookControl().setLookAt(job.getX() + 0.5, job.getY() + 0.5, job.getZ() + 0.5, 40.0F, 60.0F);
        rest--;
        double dx = job.getX() + 0.5 - npc.getX();
        double dz = job.getZ() + 0.5 - npc.getZ();
        if (dx * dx + dz * dz > ARM * ARM && trying++ < PATIENCE + 175 && !(trying > PATIENCE && npc.getNavigation().isDone())) {
            if (trying % (npc.getNavigation().isDone() ? 8 : 20) == 1) {
                npc.getNavigation().moveTo(job.getX() + 0.5, job.getY(), job.getZ() + 0.5, 1.35);
            }
            return;
        }
        npc.getNavigation().stop();
        if (rest > 0) {
            return;
        }
        npc.swing(InteractionHand.MAIN_HAND);
        Repairs.fix(npc, job);
        rest = PACE;
        trying = 0;
        job = Repairs.claim(npc, SEARCH);
    }
}
