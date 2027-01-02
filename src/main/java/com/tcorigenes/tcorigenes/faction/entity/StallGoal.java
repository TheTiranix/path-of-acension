// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.social.Market;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Cada tanto, de dia, un vecino con oficio va a atender un puesto del mercado que este libre; se queda un par de minutos y se va. Mientras esta ahi se le puede comprar (social.Market).
 * Si el puesto queda lejos o el camino es muy enredado, aparece ahi mientras ningun jugador mira para ese lado ni para donde estaba.
 */
class StallGoal extends Goal {
    private static final double SEEN = 64.0;
    /** Hasta donde va a buscar un puesto, y desde donde ya no va caminando. */
    private static final int FAR = 72, NEAR = 24;
    /** Cuanto camina antes de darse por perdido, y cuanto espera, como mucho, a que no lo miren. */
    private static final int TRIES = 200, WAITS = 1600;
    /** Lo que entra en la pantalla para cada lado, y algo mas. */
    private static final double VIEW = 0.3;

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
        spot = Market.freeStall((ServerLevel) npc.level(), npc, FAR);
        return spot != null;
    }

    /** Algun jugador de por aca tiene ese lugar delante de los ojos. */
    private boolean isSeen(Vec3 at) {
        for (Player player : npc.level().players()) {
            Vec3 to = at.add(0.0, 1.0, 0.0).subtract(player.getEyePosition());
            if (!player.isSpectator() && to.lengthSqr() < SEEN * SEEN * 4.0 && (to.lengthSqr() < 16.0 || to.normalize().dot(player.getLookAngle()) > VIEW)) {
                return true;
            }
        }
        return false;
    }

    /** Aparece ahi, si nadie lo ve irse ni llegar. */
    private boolean slip(Vec3 at) {
        if (isSeen(npc.position()) || isSeen(at)) {
            return false;
        }
        npc.getNavigation().stop();
        npc.moveTo(at.x, at.y, at.z, npc.getYRot(), 0.0F);
        return true;
    }

    @Override
    public void start() {
        left = 1500 + npc.getRandom().nextInt(2500);
        walked = 0;
        npc.attend(spot);
        Market.take((ServerLevel) npc.level(), spot, npc);
        npc.useDoors(true);
    }

    @Override
    public boolean canContinueToUse() {
        return npc.getTradingPlayer() != null || left > 0 && walked < WAITS && npc.mind().isAtWork() && npc.level().isDay();
    }

    @Override
    public void stop() {
        npc.attend(null);
        npc.useDoors(false);
        npc.getNavigation().stop();
        if (npc.hasRestriction() && !npc.getRestrictCenter().closerToCenterThan(npc.position(), NEAR)) {
            slip(Vec3.atBottomCenterOf(npc.getRestrictCenter())); // de vuelta a su casa
        }
        rest = 600 + npc.getRandom().nextInt(1800);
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
            boolean close = spot.closerToCenterThan(npc.position(), NEAR);
            Path path = close ? npc.getNavigation().createPath(spot, 0) : null;
            if ((path == null || !path.canReach() || walked > TRIES) && slip(at)) {
                return;
            }
            if (path != null) {
                npc.getNavigation().moveTo(path, 0.7);
            }
        } else if (npc.getNavigation().isDone() && npc.distanceToSqr(at) < 4.0) {
            npc.getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.6);
        }
    }
}
