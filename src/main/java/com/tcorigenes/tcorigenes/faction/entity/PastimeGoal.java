// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Los ratos libres: rezar en el templo, calentarse en una fogata, leer en un atril. Nadie camina hasta ahi para eso: pasea como siempre, y si justo pasa por al lado
 * capaz que se queda un rato.
 */
class PastimeGoal extends Goal {
    private static final double SEEN = 40.0;
    private static final int NEAR = 2;

    private final FactionNpcEntity npc;
    private FactionNpcEntity.Pastime pastime;
    private Vec3 at;
    private int rest;
    private int left;

    PastimeGoal(FactionNpcEntity npc) {
        this.npc = npc;
        rest = npc.getRandom().nextInt(200);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--rest > 0) {
            return false;
        }
        rest = 20 + npc.getRandom().nextInt(20);
        if (npc.isGuard() || npc.stall() != null || !npc.mind().isFree() || npc.isInWater() || npc.level().getNearestPlayer(npc, SEEN) == null) {
            return false;
        }
        pastime = FactionNpcEntity.Pastime.NONE;
        for (BlockPos pos : BlockPos.betweenClosed(npc.blockPosition().offset(-NEAR, 0, -NEAR), npc.blockPosition().offset(NEAR, 1, NEAR))) {
            BlockState state = npc.level().getBlockState(pos);
            if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT) || state.getBlock() instanceof LecternBlock) {
                pastime = state.getBlock() instanceof LecternBlock ? FactionNpcEntity.Pastime.READ : FactionNpcEntity.Pastime.WARM;
                at = Vec3.atCenterOf(pos);
            }
        }
        if (pastime == FactionNpcEntity.Pastime.NONE && Repairs.isTemple((ServerLevel) npc.level(), npc.blockPosition())) {
            pastime = FactionNpcEntity.Pastime.PRAY;
            at = npc.position().add(Vec3.directionFromRotation(0.0F, npc.getYRot()).scale(3.0));
        }
        return pastime != FactionNpcEntity.Pastime.NONE && npc.getRandom().nextInt(3) == 0;
    }

    @Override
    public void start() {
        left = 200 + npc.getRandom().nextInt(300);
        npc.getNavigation().stop();
        npc.pass(pastime);
    }

    @Override
    public boolean canContinueToUse() {
        return left > 0 && npc.mind().isFree();
    }

    @Override
    public void stop() {
        npc.pass(FactionNpcEntity.Pastime.NONE);
        rest = 700 + npc.getRandom().nextInt(1500);
    }

    @Override
    public void tick() {
        left -= 2;
        npc.getNavigation().stop();
        npc.getLookControl().setLookAt(at.x, at.y, at.z);
    }
}
