// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.social.Chatter;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.goal.Goal;

/** Dos vecinos sin nada que hacer se juntan y charlan un rato, si hay un jugador cerca para escucharlos. */
class ChatterGoal extends Goal {
    private static final double HEARD = 18.0, SEARCH = 7.0, CLOSE = 2.4;
    /** Entre una frase y la siguiente. */
    private static final int PAUSE = 55;
    private static final int PATIENCE = 120;
    private final FactionNpcEntity npc;
    private FactionNpcEntity other;
    private List<Component> lines;
    /** Cuantas veces mas se le pregunta antes de volver a buscar con quien: es tick por medio. */
    private int rest;
    private int ticks;
    private int walked;

    ChatterGoal(FactionNpcEntity npc) {
        this.npc = npc;
        this.rest = 40 + npc.getRandom().nextInt(200);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--rest > 0) {
            return false;
        }
        rest = 40 + npc.getRandom().nextInt(60);
        if (!npc.mind().isFree() || npc.level().getNearestPlayer(npc, HEARD) == null) {
            return false;
        }
        List<FactionNpcEntity> near = npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(SEARCH, 1.0, SEARCH),
                o -> o != npc && o.isAlliedTo(npc) && o.mind().isFree() && npc.hasLineOfSight(o));
        if (near.isEmpty()) {
            return false;
        }
        other = near.get(npc.getRandom().nextInt(near.size()));
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < PAUSE * 3 && walked < PATIENCE && other.isAlive() && npc.getTarget() == null && other.getTarget() == null;
    }

    @Override
    public void start() {
        lines = Chatter.pick(npc, other);
        ticks = 0;
        walked = 0;
        other.mind().chatWith(npc, PATIENCE + PAUSE * 3);
    }

    @Override
    public void stop() {
        other.mind().endChat();
        npc.getNavigation().stop();
        rest = 500 + npc.getRandom().nextInt(900);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        npc.getLookControl().setLookAt(other, 30.0F, 30.0F);
        if (ticks == 0 && npc.distanceToSqr(other) > CLOSE * CLOSE) {
            if (walked++ % 10 == 0) {
                npc.getNavigation().moveTo(other, 0.7);
            }
            return;
        }
        npc.getNavigation().stop();
        // si sigue o no se decide tick por medio: puede llegar aca una vez de mas
        if (ticks % PAUSE == 0 && ticks / PAUSE < lines.size()) {
            Chatter.say(ticks / PAUSE == 1 ? other : npc, lines.get(ticks / PAUSE));
        }
        ticks++;
    }
}
