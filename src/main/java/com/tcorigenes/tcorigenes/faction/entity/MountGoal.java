// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** Vuelve a subirse al animal que dejo cerca: cuando ya estiro las piernas o, corriendo, si hay que pelear. */
class MountGoal extends Goal {
    private final FactionNpcEntity npc;
    private int ticks;

    MountGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return npc.tickCount % 5 == 0 && !npc.isPassenger() && (npc.getTarget() != null || npc.isRested() && npc.mind().isFree()) && npc.mount() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !npc.isPassenger() && ticks < 300 && npc.mount() != null;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        Mob mount = npc.mount();
        if (mount == null) {
            return;
        }
        npc.getLookControl().setLookAt(mount);
        if (npc.distanceToSqr(mount) < 6.0) {
            npc.startRiding(mount);
        } else if (ticks % 10 == 0) {
            npc.getNavigation().moveTo(mount, npc.getTarget() != null ? 1.2 : 0.75);
        }
        ticks += 2;
    }
}
