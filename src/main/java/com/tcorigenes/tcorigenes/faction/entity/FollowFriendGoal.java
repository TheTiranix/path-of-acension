// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Acompaña al jugador que se lo pidio (ver Bonds). Si queda muy atras aparece al lado, como un lobo. */
class FollowFriendGoal extends Goal {
    private final FactionNpcEntity npc;
    private Player friend;
    private int ticks;

    FollowFriendGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        friend = npc.mind().leader();
        return friend != null && !friend.isSpectator() && npc.distanceToSqr(friend) > 30.0;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.mind().leader() == friend && !friend.isSpectator() && npc.distanceToSqr(friend) > 7.0;
    }

    @Override
    public void start() {
        ticks = 0;
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public void tick() {
        npc.getLookControl().setLookAt(friend);
        if (ticks++ % 5 != 0) {
            return;
        }
        if (npc.distanceToSqr(friend) > 24.0 * 24.0 && friend.onGround()) {
            Entity body = npc.getRootVehicle();
            body.moveTo(friend.getX(), friend.getY(), friend.getZ(), body.getYRot(), body.getXRot());
            npc.getNavigation().stop();
        } else {
            npc.getNavigation().moveTo(friend, 1.3);
        }
    }
}
