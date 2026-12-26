// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Despues de preguntar por un lugar, unas chispas delante del jugador le marcan para donde queda, durante medio minuto o hasta que llega. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Guide {
    private static final int LASTS = 700;

    private record Way(BlockPos to, long until) {
    }

    private static final Map<UUID, Way> WAYS = new HashMap<>();

    private Guide() {
    }

    static void show(ServerPlayer player, BlockPos to) {
        WAYS.put(player.getUUID(), new Way(to, player.level().getGameTime() + LASTS));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (WAYS.isEmpty() || event.phase != TickEvent.Phase.END || event.player.tickCount % 6 != 0 || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Way way = WAYS.get(player.getUUID());
        if (way == null) {
            return;
        }
        Vec3 to = Vec3.atCenterOf(way.to).subtract(player.position().add(0.0, 1.0, 0.0));
        if (player.level().getGameTime() > way.until || to.length() < 4.0 || !player.isAlive()) {
            WAYS.remove(player.getUUID());
            return;
        }
        Vec3 step = to.normalize();
        for (int i = 2; i <= 6 && i < to.length(); i++) {
            Vec3 at = player.position().add(0.0, 1.0, 0.0).add(step.scale(i));
            player.serverLevel().sendParticles(player, ParticleTypes.WAX_ON, false, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        WAYS.remove(event.getEntity().getUUID());
    }
}
