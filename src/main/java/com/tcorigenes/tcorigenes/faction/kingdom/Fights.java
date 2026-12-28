// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Donde se esta peleando: nadie sale a reparar a menos de 15 bloques de una pelea (un cubo de 30) hasta 10 segundos despues de que termina. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Fights {
    private static final int HALF = 15;
    private static final int CALM = 200;
    /** Sin golpes por este rato ya no es una pelea, aunque uno siga queriendo pegarle al otro. */
    private static final int STALE = 1200;
    private static final Map<LivingEntity, Fight> FIGHTS = new HashMap<>();

    /** hit: el ultimo golpe que dio o recibio; at y when: donde y cuando se lo vio peleando por ultima vez. */
    private static final class Fight {
        private long hit;
        private long when;
        private BlockPos at;
    }

    private Fights() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity()) {
            hit(attacker);
            hit(event.getEntity());
        }
    }

    private static void hit(LivingEntity who) {
        Fight fight = FIGHTS.computeIfAbsent(who, w -> new Fight());
        fight.hit = fight.when = who.level().getGameTime();
        fight.at = who.blockPosition();
    }

    /** Hay una pelea a menos de 15 bloques de ahi, o termino hace menos de 10 segundos. */
    static boolean isNear(Level level, BlockPos pos) {
        if (FIGHTS.isEmpty()) {
            return false;
        }
        long now = level.getGameTime();
        FIGHTS.entrySet().removeIf(entry -> {
            Fight fight = entry.getValue();
            if (entry.getKey() instanceof Mob mob && mob.isAlive() && mob.getTarget() != null && mob.getTarget().isAlive() && now - fight.hit < STALE) {
                fight.when = now;
                fight.at = mob.blockPosition();
            }
            return now - fight.when > CALM;
        });
        for (Map.Entry<LivingEntity, Fight> entry : FIGHTS.entrySet()) {
            BlockPos at = entry.getValue().at;
            if (entry.getKey().level() == level && Math.abs(at.getX() - pos.getX()) <= HALF && Math.abs(at.getY() - pos.getY()) <= HALF && Math.abs(at.getZ() - pos.getZ()) <= HALF) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        FIGHTS.clear();
    }
}
