// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/** El centinela ronda el cofre secreto y el guardia de la puerta, la entrada de la ciudad: camina, se para a mirar y sigue. No se aleja de ahi (ver FactionNpcEntity.setHome). */
class PatrolGoal extends Goal {
    private final FactionNpcEntity npc;
    private int rest;

    PatrolGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.job() != Job.SENTRY && npc.job() != Job.WATCH || --rest > 0) {
            return false;
        }
        rest = 20 + npc.getRandom().nextInt(40);
        Vec3 to = LandRandomPos.getPos(npc, 9, 3);
        return to != null && npc.isWithinRestriction(BlockPos.containing(to)) && npc.getNavigation().moveTo(to.x, to.y, to.z, 0.75);
    }

    @Override
    public boolean canContinueToUse() {
        return !npc.getNavigation().isDone();
    }
}
