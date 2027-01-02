// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Le estan tirando flechas: muy de vez en cuando, en vez de seguir corriendo con el escudo, se mete un momento atras de una pared o de un pilar. */
class CoverGoal extends Goal {
    private static final float CHANCE = 0.08F;
    private static final int REST = 700, WAIT = 45, MOST = 150;
    /** El arquero se cubre a veces; el mago, seguido y sin esperar a que le tiren, pero sale enseguida a lanzar. */
    private static final float ARCHER = 0.3F, MAGE = 0.6F;
    private static final int REACH = 6, STEPS = 11;
    private final FactionNpcEntity npc;
    private int next;
    private Path path;
    private int time;
    private int hidden;
    private int wait;

    CoverGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        boolean mage = npc.job() == Job.MAGE;
        LivingEntity shooter = npc.shooter() == null && mage ? npc.getTarget() : npc.shooter();
        if (shooter == null || npc.tickCount < next || npc.isLookout() || npc.isPassenger() || !npc.onGround() || npc.distanceToSqr(shooter) < 49.0) {
            return false;
        }
        next = npc.tickCount + 60; // una sola tirada por cada andanada
        if (npc.getRandom().nextFloat() >= (mage ? MAGE : npc.isArcher() ? ARCHER : CHANCE)) {
            return false;
        }
        path = shelter(shooter);
        return path != null;
    }

    private Path shelter(LivingEntity shooter) {
        BlockPos me = npc.blockPosition();
        BlockPos best = null;
        for (BlockPos at : BlockPos.betweenClosed(me.offset(-REACH, -1, -REACH), me.offset(REACH, 1, REACH))) {
            if (best != null && at.distSqr(me) >= best.distSqr(me)) {
                continue;
            }
            Vec3 feet = Footing.floor(npc, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.1, 0.1);
            if (feet != null && isHidden(shooter, feet, 0.7) && isHidden(shooter, feet, 1.65)) {
                best = at.immutable();
            }
        }
        Path way = best == null ? null : npc.getNavigation().createPath(best, 0);
        return way != null && way.canReach() && way.getNodeCount() <= STEPS ? way : null;
    }

    private boolean isHidden(LivingEntity shooter, Vec3 feet, double up) {
        return npc.level().clip(new ClipContext(shooter.getEyePosition(), feet.add(0.0, up, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter)).getType() == HitResult.Type.BLOCK;
    }

    @Override
    public void start() {
        time = 0;
        hidden = 0;
        wait = (WAIT + npc.getRandom().nextInt(WAIT)) / (npc.job() == Job.MAGE ? 2 : 1);
        npc.getNavigation().moveTo(path, 1.3);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = npc.getTarget();
        return time < MOST && hidden < wait && !(target != null && npc.distanceToSqr(target) < 16.0);
    }

    @Override
    public void stop() {
        int rest = npc.job() == Job.MAGE ? REST / 6 : npc.isArcher() ? REST / 2 : REST;
        next = npc.tickCount + rest + npc.getRandom().nextInt(rest);
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        time += 2;
        if (npc.getNavigation().isDone()) {
            hidden += 2;
        }
    }
}
