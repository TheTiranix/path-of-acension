// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** Los chicos juegan a la mancha: uno corre a otro, y cuando lo alcanza le toca a el. Si hay un jugador cerca para verlos. */
class PlayGoal extends Goal {
    private static final double SEEN = 40.0, NEAR = 14.0;
    private static final int LONGEST = 260;
    private final FactionNpcEntity npc;
    private FactionNpcEntity friend;
    /** El que corre a los demas; con el otro se turnan. */
    private boolean chasing;
    private int rest;
    private int time;
    private int turn;

    PlayGoal(FactionNpcEntity npc) {
        this.npc = npc;
        rest = 40 + npc.getRandom().nextInt(200);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!npc.isBaby() || --rest > 0) {
            return false;
        }
        if (friend == null) { // si no, lo invito otro (ver start)
            rest = 60 + npc.getRandom().nextInt(80);
            if (!isIdle(npc) || npc.level().isNight() || npc.level().getNearestPlayer(npc, SEEN) == null) {
                return false;
            }
            List<FactionNpcEntity> near = npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(NEAR, 2.0, NEAR), o -> o != npc && o.isBaby() && isIdle(o));
            if (near.isEmpty()) {
                return false;
            }
            friend = near.get(npc.getRandom().nextInt(near.size()));
            chasing = true;
            friend.play.invite(npc);
        }
        return true;
    }

    private static boolean isIdle(FactionNpcEntity kid) {
        return kid.mind().isAtPeace() && kid.play.friend == null && !kid.isInWater();
    }

    private void invite(FactionNpcEntity by) {
        friend = by;
        chasing = false;
        rest = 0;
    }

    @Override
    public void start() {
        time = 0;
        turn = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return friend != null && friend.isAlive() && time < LONGEST && npc.mind().isAtPeace() && npc.distanceToSqr(friend) < 900.0;
    }

    @Override
    public void stop() {
        friend = null;
        rest = 300 + npc.getRandom().nextInt(700);
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        time += 2;
        turn -= 2;
        npc.getLookControl().setLookAt(friend);
        double far = npc.distanceToSqr(friend);
        if (chasing && turn <= 0) {
            if (far < 2.6) {
                chasing = false; // mancha: le toca al otro, que espera un segundo antes de correr
                friend.play.chasing = true;
                friend.play.turn = 24;
                npc.swing(InteractionHand.MAIN_HAND);
                npc.getNavigation().stop();
            } else {
                npc.getNavigation().moveTo(friend, 1.12);
                turn = 8;
            }
        } else if (!chasing && far < 64.0 && npc.getNavigation().isDone()) {
            Vec3 to = DefaultRandomPos.getPosAway(npc, 10, 3, friend.position());
            if (to != null) {
                npc.getNavigation().moveTo(to.x, to.y, to.z, 1.08);
            }
        }
    }
}
