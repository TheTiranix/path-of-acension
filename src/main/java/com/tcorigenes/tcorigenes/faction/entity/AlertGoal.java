// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.faction.social.Customs;
import com.tcorigenes.tcorigenes.faction.social.Speech;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Suena una alarma: el guardia corre hasta donde fue (o a la salida que le toco) y despues busca por los alrededores: para a los vecinos que se cruza, y a los jugadores los revisa de arriba
 * abajo (Customs). Si pesca a alguien lo persigue, y de eso ya se ocupan las otras metas.
 */
class AlertGoal extends Goal {
    private static final double THERE = 5.0;
    private static final double AROUND = 18.0;
    /** Por mas que no llegue (una sala sin camino), despues de este rato busca donde esta. */
    private static final int PATIENCE = 400;
    private static final int LOOKS = 45;
    private static final int LINES = 3;
    private final FactionNpcEntity npc;
    private final Set<UUID> seen = new HashSet<>();
    private BlockPos where;
    private boolean arrived;
    private int walked;
    private LivingEntity suspect;
    private int looked;

    AlertGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        BlockPos to = npc.isPassenger() ? null : npc.mind().alarm();
        if (to == null || Customs.duty(npc) != null) {
            return false;
        }
        if (!to.equals(where)) {
            where = to;
            arrived = false;
            walked = 0;
            seen.clear();
        }
        return true;
    }

    @Override
    public void start() {
        npc.useDoors(true);
        npc.setAggressive(true); // con el arma en la mano
    }

    @Override
    public void stop() {
        npc.useDoors(false);
        npc.setAggressive(false);
        npc.getNavigation().stop();
        suspect = null;
    }

    @Override
    public void tick() {
        if (!arrived) {
            arrived = where.closerToCenterThan(npc.position(), THERE) || (walked += 2) > PATIENCE;
            if (npc.tickCount % 20 < 2 || npc.getNavigation().isDone()) {
                go();
            }
        } else if (suspect == null) {
            search();
        } else if (!suspect.isAlive() || suspect.distanceToSqr(npc) > AROUND * AROUND * 2.0) {
            suspect = null;
        } else {
            question();
        }
    }

    private void go() {
        // el mapa de la ciudad lleva a cualquier sala; el camino comun, solo a lo que esta cerca
        Path path = Repairs.route((ServerLevel) npc.level(), new UUID(0xA1A12A4L, where.asLong()), where, npc.blockPosition());
        if (path != null && path.getNodeCount() > 1) {
            npc.getNavigation().moveTo(path, 1.25);
        } else {
            npc.getNavigation().moveTo(where.getX() + 0.5, where.getY(), where.getZ() + 0.5, 1.25);
        }
    }

    /** El que tenga mas cerca y todavia no haya mirado; primero, los jugadores. Si no queda nadie, da una vuelta. */
    private void search() {
        if (npc.level().getNearestPlayer(npc, AROUND) instanceof ServerPlayer player && npc.getSensing().hasLineOfSight(player) && Customs.search(player, npc)) {
            return; // lo sigue InspectGoal
        }
        suspect = npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(AROUND, 5.0, AROUND), o -> o.isAlive() && !o.isGuard() && !o.isSleeping() && o.isAlliedTo(npc) && !seen.contains(o.getUUID()))
                .stream().min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
        looked = 0;
        if (suspect != null) {
            seen.add(suspect.getUUID());
        } else if (npc.getNavigation().isDone()) {
            Vec3 to = LandRandomPos.getPos(npc, npc.mind().guardsExit() ? 5 : 12, 4);
            if (to != null && (!npc.mind().guardsExit() || where.closerToCenterThan(to, THERE * 2.0))) {
                npc.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        }
    }

    private void question() {
        npc.getLookControl().setLookAt(suspect, 40.0F, 40.0F);
        if (npc.distanceToSqr(suspect) > 7.0) {
            if (npc.tickCount % 10 < 2) {
                npc.getNavigation().moveTo(suspect, 1.1);
            }
            suspect = (looked -= 2) < -120 ? null : suspect; // no hay como llegarle
            return;
        }
        npc.getNavigation().stop();
        looked = Math.max(0, looked) + 2;
        if (suspect instanceof FactionNpcEntity neighbour) {
            neighbour.getNavigation().stop();
            neighbour.getLookControl().setLookAt(npc, 40.0F, 40.0F);
            if (looked == 2) {
                Speech.say(npc, Component.translatable("pa.alerta.pregunta." + npc.getRandom().nextInt(LINES)));
            } else if (looked == 30) {
                Speech.say(neighbour, Component.translatable("pa.alerta.respuesta." + npc.getRandom().nextInt(LINES)));
            }
        }
        if (looked > LOOKS + 20) {
            suspect = null;
        }
    }
}
