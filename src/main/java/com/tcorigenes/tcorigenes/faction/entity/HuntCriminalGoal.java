// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Guardia o civil valiente que sabe de un crimen: ataca al culpable donde lo vea, y por un rato sigue la pista. No lo corre mas alla de su ciudad. */
class HuntCriminalGoal extends Goal {
    static final double FARTHEST = 72.0;
    private final FactionNpcEntity npc;
    private Player culprit;

    HuntCriminalGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        culprit = npc.mind().fights() && !npc.mind().isSurprised() ? npc.mind().wanted() : null;
        if (culprit == null || !npc.mind().isAlarmed() && npc.hasRestriction() && npc.getRestrictCenter().distToCenterSqr(culprit.position()) > FARTHEST * FARTHEST) {
            return false;
        }
        double sight = npc.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (npc.distanceToSqr(culprit) < sight * sight && npc.getSensing().hasLineOfSight(culprit)) {
            npc.mind().keepTrail(culprit);
        }
        return npc.mind().onTrail(culprit);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() && npc.getTarget() == culprit;
    }

    @Override
    public void start() {
        npc.setTarget(culprit);
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        npc.setTarget(null);
        npc.useDoors(false);
    }
}
