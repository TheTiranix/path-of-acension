// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Apenas le rompen algo a la ciudad, el que no este peleando corre y lo repone, un bloque atras de otro. Los arqueros no dejan su puesto. */
class RebuildGoal extends Goal {
    private static final double SEARCH = 160.0;
    /** Los de cerca van primero: cada uno mira cada vez mas lejos mientras quede trabajo sin tomar. */
    private static final double FIRST_LOOK = 16.0;
    private static final double ARM = 5.0;
    /** Si en este tiempo no llega (un techo, una torre), lo pone desde donde este. */
    private static final int PATIENCE = 25;
    private static final int PACE = 5;
    private final FactionNpcEntity npc;
    /** Bloques que repone de una vez, si los tiene a mano: son los unicos que reparan. */
    private static final int HANDFUL = 4;
    /** Desde aca ya no va caminando. */
    private static final double FAR = 22.0;
    private BlockPos job;
    private int rest;
    private double look = FIRST_LOOK;
    private int trying;

    RebuildGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return npc.job() == Job.BUILDER && !npc.isPassenger() && npc.getTarget() == null && npc.mind().leader() == null && !npc.mind().hasNews() && !npc.mind().isSurprised();
    }

    @Override
    public boolean canUse() {
        if (--rest > 0 || !isFree()) {
            return false;
        }
        rest = 4;
        look = Repairs.hasWork(npc) ? Math.min(SEARCH, look + 16.0) : FIRST_LOOK;
        job = look > FIRST_LOOK ? Repairs.claim(npc, look) : null;
        return job != null;
    }

    @Override
    public boolean canContinueToUse() {
        return job != null && isFree();
    }

    @Override
    public void start() {
        rest = 0;
        trying = 0;
        npc.useDoors(true);
        arrive();
    }

    @Override
    public void stop() {
        if (job != null) {
            Repairs.release(npc, job);
            job = null;
        }
        rest = 0;
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** Desde la otra punta de la ciudad no llegaria a tiempo: aparece a unos pasos de la obra, si nadie lo ve irse ni llegar. */
    private void arrive() {
        if (job == null || job.distToCenterSqr(npc.position()) < FAR * FAR || isSeen(npc.position())) {
            return;
        }
        for (int i = 0; i < 40; i++) {
            BlockPos at = job.offset(npc.getRandom().nextInt(21) - 10, npc.getRandom().nextInt(6) - 3, npc.getRandom().nextInt(21) - 10);
            Vec3 feet = Vec3.atBottomCenterOf(at);
            if (at.distSqr(job) > 9.0 && npc.level().getBlockState(at.below()).isFaceSturdy(npc.level(), at.below(), Direction.UP) && npc.level().getFluidState(at).isEmpty()
                    && npc.level().noCollision(npc, npc.getType().getDimensions().makeBoundingBox(feet)) && !isSeen(feet)) {
                npc.teleportTo(feet.x, feet.y, feet.z);
                return;
            }
        }
    }

    private boolean isSeen(Vec3 at) {
        Vec3 chest = at.add(0.0, 1.2, 0.0);
        for (Player player : npc.level().players()) {
            Vec3 way = chest.subtract(player.getEyePosition());
            if (way.lengthSqr() < 64.0 * 64.0 && (way.lengthSqr() < 36.0 || way.normalize().dot(player.getLookAngle()) > 0.2)
                    && npc.level().clip(new ClipContext(player.getEyePosition(), chest, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (job == null) {
            return; // termino; el juego recien lo nota al tick siguiente
        }
        npc.getLookControl().setLookAt(job.getX() + 0.5, job.getY() + 0.5, job.getZ() + 0.5, 40.0F, 60.0F);
        rest--;
        double dx = job.getX() + 0.5 - npc.getX();
        double dz = job.getZ() + 0.5 - npc.getZ();
        if (dx * dx + dz * dz > ARM * ARM && trying++ < PATIENCE + 55 && !(trying > PATIENCE && npc.getNavigation().isDone())) {
            if (trying % (npc.getNavigation().isDone() ? 8 : 20) == 1) {
                npc.getNavigation().moveTo(job.getX() + 0.5, job.getY(), job.getZ() + 0.5, 1.35);
            }
            return;
        }
        npc.getNavigation().stop();
        if (rest > 0) {
            return;
        }
        npc.swing(InteractionHand.MAIN_HAND);
        Repairs.fix(npc, job);
        rest = PACE;
        trying = 0;
        for (int i = 1; i < HANDFUL; i++) {
            BlockPos next = Repairs.claim(npc, ARM);
            if (next == null) {
                break;
            }
            Repairs.fix(npc, next);
        }
        job = Repairs.claim(npc, SEARCH);
        arrive();
    }
}
