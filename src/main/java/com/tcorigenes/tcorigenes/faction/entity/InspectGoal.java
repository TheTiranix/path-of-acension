// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.social.Customs;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** El guardia que va a revisar a alguien: se le pone al lado y lo mira. Lo demas lo lleva Customs. */
class InspectGoal extends Goal {
    private final FactionNpcEntity npc;
    private Player player;

    InspectGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        player = npc.isGuard() && npc.getTarget() == null ? Customs.duty(npc) : null;
        return player != null;
    }

    @Override
    public void start() {
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        npc.useDoors(false);
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        npc.getLookControl().setLookAt(player, 40.0F, 40.0F);
        if (npc.distanceTo(player) < 2.4 && npc.getSensing().hasLineOfSight(player)) {
            npc.getNavigation().stop();
        } else if (npc.tickCount % 6 < 2) {
            npc.getNavigation().moveTo(player, 1.1);
        }
    }
}
