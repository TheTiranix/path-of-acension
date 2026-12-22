// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;

/** Civil miedoso que vio un crimen: corre gritando hasta el guardia mas cercano (o, si no hay, hasta cualquier vecino) y le cuenta. */
class CallForHelpGoal extends Goal {
    private static final double SEARCH = 64.0;
    private static final int PATIENCE = 900;
    private final FactionNpcEntity witness;
    private FactionNpcEntity listener;
    private int ticks;

    CallForHelpGoal(FactionNpcEntity witness) {
        this.witness = witness;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (witness.mind().isSurprised() || !witness.mind().hasNews() || witness.mind().fights()) {
            return false;
        }
        // un arquero no baja de la torre: solo si no hay otro guardia
        listener = witness.level().getEntitiesOfClass(FactionNpcEntity.class, witness.getBoundingBox().inflate(SEARCH),
                o -> o != witness && o.isAlive() && o.isAlliedTo(witness)).stream()
                .min(Comparator.comparingDouble(o -> o.distanceToSqr(witness) + SEARCH * SEARCH * 3 * (o.isArcher() ? 1 : o.isGuard() ? 0 : 2))).orElse(null);
        return listener != null;
    }

    @Override
    public boolean canContinueToUse() {
        return witness.mind().hasNews() && listener.isAlive() && ticks < PATIENCE;
    }

    @Override
    public void start() {
        ticks = 0;
        witness.useDoors(true);
    }

    @Override
    public void stop() {
        if (ticks >= PATIENCE) {
            witness.mind().dropNews();
        }
        witness.getNavigation().stop();
        witness.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        witness.getLookControl().setLookAt(listener);
        if (ticks % 10 == 0) {
            witness.getNavigation().moveTo(listener, 1.4);
        }
        if (ticks++ % 50 == 0) {
            witness.playSound(SoundEvents.VILLAGER_HURT, 1.6F, 1.35F);
        }
        double far = witness.distanceToSqr(listener);
        if (far < 9.0 || far < 100.0 && witness.getSensing().hasLineOfSight(listener)) {
            witness.mind().tell(listener);
        }
    }
}
