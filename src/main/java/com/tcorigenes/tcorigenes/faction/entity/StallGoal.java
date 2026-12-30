// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.social.Market;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Cada tanto, de dia, un vecino con oficio va a atender un puesto del mercado que este libre; se queda un par de minutos y se va. Mientras esta ahi se le puede comprar (social.Market). */
class StallGoal extends Goal {
    private static final double SEEN = 48.0;
    private static final int FAR = 24;
    /** Lo que tarda como mucho en llegar. */
    private static final int WALK = 400;

    private final FactionNpcEntity npc;
    private BlockPos spot;
    private int rest;
    private int left;
    private int walked;

    StallGoal(FactionNpcEntity npc) {
        this.npc = npc;
        rest = npc.getRandom().nextInt(400);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (--rest > 0) {
            return false;
        }
        rest = 100 + npc.getRandom().nextInt(200);
        if (npc.job() != Job.CITIZEN || !npc.mind().isFree() || !npc.level().isDay() || npc.level().getNearestPlayer(npc, SEEN) == null || !Market.isTrader(npc)) {
            return false;
        }
        spot = Market.stall((ServerLevel) npc.level(), npc.blockPosition(), FAR);
        return spot != null && npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(FAR * 2.0, 8.0, FAR * 2.0), other -> other != npc && spot.equals(other.stall())).isEmpty();
    }

    @Override
    public void start() {
        left = 1500 + npc.getRandom().nextInt(2500);
        walked = 0;
        npc.attend(spot);
        npc.useDoors(true);
    }

    @Override
    public boolean canContinueToUse() {
        return npc.getTradingPlayer() != null || left > 0 && walked < WALK && npc.mind().isAtWork() && npc.level().isDay();
    }

    @Override
    public void stop() {
        npc.attend(null);
        npc.useDoors(false);
        npc.getNavigation().stop();
        rest = 1200 + npc.getRandom().nextInt(3000);
    }

    @Override
    public void tick() {
        Vec3 at = Vec3.atBottomCenterOf(spot);
        if (npc.isSelling()) {
            left -= 2;
            npc.getNavigation().stop();
            BlockPos counter = Market.counter((ServerLevel) npc.level(), spot);
            if (counter != null && npc.level().getNearestPlayer(npc, 6.0) == null) {
                npc.getLookControl().setLookAt(counter.getX() + 0.5, npc.getEyeY(), counter.getZ() + 0.5);
            }
        } else if ((walked += 2) % 20 == 2) {
            npc.getNavigation().moveTo(at.x, at.y, at.z, 0.7);
        } else if (npc.getNavigation().isDone() && npc.distanceToSqr(at) < 4.0) {
            npc.getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.6);
        }
    }
}
