// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** El que acompaña a un jugador pelea contra lo que lo ataca y contra lo que el ataca, menos contra gente de su propio reino. */
class DefendFriendGoal extends Goal {
    private final FactionNpcEntity npc;
    private LivingEntity foe;

    DefendFriendGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        Player friend = npc.mind().leader();
        if (friend == null) {
            return false;
        }
        foe = isFoe(friend, friend.getLastHurtByMob(), friend.getLastHurtByMobTimestamp()) ? friend.getLastHurtByMob()
                : isFoe(friend, friend.getLastHurtMob(), friend.getLastHurtMobTimestamp()) ? friend.getLastHurtMob() : null;
        return foe != null;
    }

    private boolean isFoe(Player friend, LivingEntity other, int when) {
        return other != null && other.isAlive() && other != npc && friend.tickCount - when < 200 && !npc.isAlliedTo(other)
                && !(other instanceof FactionNpcEntity companion && companion.mind().leader() == friend) && npc.distanceToSqr(other) < 32.0 * 32.0;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.mind().leader() != null && foe.isAlive() && npc.getTarget() == foe && npc.distanceToSqr(foe) < 32.0 * 32.0;
    }

    @Override
    public void start() {
        npc.setTarget(foe);
    }

    @Override
    public void stop() {
        npc.setTarget(null);
    }
}
