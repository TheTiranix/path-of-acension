// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/** De noche el que no es guardia se va a dormir a la cama libre mas cercana a su casa, como un aldeano. Se levanta con el sol, o si lo despiertan. */
class SleepGoal extends Goal {
    private static final int DUSK = 12600, DAWN = 23300;
    /** No se acuestan todos juntos: cada uno tiene su hora, hasta estos ticks mas tarde. */
    private static final int SPREAD = 1200;
    /** Alcanza a los barrios: en algunas ciudades el centro tiene menos camas que gente. */
    private static final double REACH = 120.0;
    /** Sin un jugador a menos de esto no camina: aparece acostado. */
    private static final double SEEN = 32.0;
    private static final int GIVE_UP = 2000;
    private final FactionNpcEntity npc;
    private BlockPos bed;
    private int rest;
    private int ticks;

    SleepGoal(FactionNpcEntity npc) {
        this.npc = npc;
        this.rest = npc.getRandom().nextInt(60);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean isBedtime() {
        long time = npc.level().getDayTime() % 24000;
        int late = Math.floorMod(npc.getUUID().hashCode() >>> 5, SPREAD);
        return !npc.level().dimensionType().hasFixedTime() && time >= DUSK + late && time < DAWN + late / 2;
    }

    @Override
    public boolean canUse() {
        boolean may = !npc.isGuard() && isBedtime() && npc.mind().isAtPeace();
        if (npc.isSleeping()) { // el mundo se guardo con el acostado
            bed = npc.getSleepingPos().orElse(null);
            if (!may) {
                npc.stopSleeping();
            }
            return may;
        }
        if (!may || --rest > 0) {
            return false;
        }
        BlockPos home = npc.hasRestriction() ? npc.getRestrictCenter() : npc.blockPosition();
        // el medico duerme al lado de la enfermeria, o no duerme
        bed = Repairs.bed((ServerLevel) npc.level(), home, npc.job() == Job.HEALER ? HealGoal.WARD : REACH, false, b -> true);
        rest = bed == null ? 600 : 100;
        return bed != null;
    }

    @Override
    public boolean canContinueToUse() {
        return isBedtime() && npc.mind().isAtPeace() && ticks < GIVE_UP && (npc.isSleeping() || !lay);
    }

    /** Ya se acosto: si ahora esta parado es que lo despertaron. */
    private boolean lay;

    @Override
    public void start() {
        ticks = 0;
        lay = npc.isSleeping();
        npc.takeBed(bed);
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
        if (npc.isSleeping()) {
            return;
        }
        ticks += 2; // los objetivos corren tick por medio
        if (Beds.lie(npc, bed, SEEN)) {
            lay = true;
        } else if (ticks % 20 < 2 || npc.getNavigation().isDone()) {
            npc.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 0.75);
        }
    }
}
