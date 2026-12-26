// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Acostarse, para dormir o para que lo curen. */
final class Beds {
    private static final double NEAR = 2.2;

    private Beds() {
    }

    /** Si ya llego, o si no hay ningun jugador a menos de seen bloques de el ni de la cama, se acuesta. Devuelve si quedo acostado. */
    static boolean lie(FactionNpcEntity npc, BlockPos bed, double seen) {
        boolean there = bed.closerToCenterThan(npc.position(), NEAR);
        if (!there && (npc.level().hasNearbyAlivePlayer(npc.getX(), npc.getY(), npc.getZ(), seen) || npc.level().hasNearbyAlivePlayer(bed.getX(), bed.getY(), bed.getZ(), seen))) {
            return false;
        }
        BlockState state = npc.level().getBlockState(bed);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.OCCUPIED)) {
            return false;
        }
        npc.getNavigation().stop();
        npc.startSleeping(bed);
        return true;
    }

    /** Se levanta, o deja de ir, y la cama queda libre. */
    static void leave(FactionNpcEntity npc) {
        if (npc.isSleeping()) {
            npc.stopSleeping();
        }
        npc.takeBed(null);
        npc.useDoors(false);
        npc.getNavigation().stop();
    }
}
