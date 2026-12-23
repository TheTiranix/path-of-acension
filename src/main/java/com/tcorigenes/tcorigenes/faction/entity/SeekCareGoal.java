// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.List;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Malherido y ya sin pelea, va a la sala de curaciones: se acuesta en un catre libre, o espera parado si no queda ninguno, hasta que un medico lo atienda (HealGoal).
 * Si no viene nadie se repone solo, de a poco.
 */
class SeekCareGoal extends Goal {
    private static final float HURT = 0.6F;
    private static final double REACH = 130.0;
    private static final double SEEN = 32.0;
    /** Ticks sin que nadie le pegue para dar la pelea por terminada. */
    private static final int CALM = 100;
    private static final int GIVE_UP = 1800;
    private final FactionNpcEntity npc;
    private BlockPos cot;
    private BlockPos room;
    private int rest;
    private int ticks;

    SeekCareGoal(FactionNpcEntity npc) {
        this.npc = npc;
        this.rest = npc.getRandom().nextInt(40);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean isCalm() {
        return npc.mind().isAtPeace() && (npc.getLastHurtByMob() == null || npc.tickCount - npc.getLastHurtByMobTimestamp() > CALM);
    }

    @Override
    public boolean canUse() {
        if (--rest > 0 || npc.job() == Job.HEALER || npc.getHealth() >= npc.getMaxHealth() * HURT || npc.isSleeping() || !isCalm()) {
            return false;
        }
        rest = 40;
        ServerLevel level = (ServerLevel) npc.level();
        List<BlockPos> healers = HealGoal.posts(npc, REACH);
        cot = Repairs.bed(level, npc.blockPosition(), REACH, true, b -> healers.stream().anyMatch(h -> h.closerThan(b, HealGoal.WARD)));
        if (cot == null) {
            cot = Repairs.bed(level, npc.blockPosition(), REACH, true, b -> true);
        }
        room = cot != null ? cot : Repairs.places(level, npc.blockPosition()).get("curaciones");
        if (room == null || !room.closerThan(npc.blockPosition(), REACH)) {
            rest = 300; // en esta ciudad no hay: que venga un medico
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return npc.getHealth() < npc.getMaxHealth() && isCalm() && ticks < GIVE_UP;
    }

    @Override
    public void start() {
        ticks = 0;
        npc.takeBed(cot);
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        if (npc.isSleeping()) {
            npc.stopSleeping();
        }
        npc.takeBed(null);
        npc.useDoors(false);
        npc.getNavigation().stop();
        rest = 200;
    }

    @Override
    public void tick() {
        ticks += 2;
        boolean there = npc.isSleeping() || (cot != null ? Beds.lie(npc, cot, SEEN) : room.closerToCenterThan(npc.position(), 4.0));
        if (!there) {
            if (ticks % 20 < 2 || npc.getNavigation().isDone()) {
                npc.getNavigation().moveTo(room.getX() + 0.5, room.getY(), room.getZ() + 0.5, 0.9);
            }
        } else if (ticks % 60 < 2) {
            npc.heal(1.0F);
        }
    }
}
