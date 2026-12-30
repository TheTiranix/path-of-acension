// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Los mobs de la oscuridad aparecen cuando el terreno entra en rango, no de a poco alrededor del jugador: a cada chunk que recien queda a distancia de
 * aparicion se le dan varios intentos juntos, con las reglas y el tope del juego. La distancia minima la pone NaturalSpawnerMixin.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class EarlySpawns {
    /** Mas lejos de 128 bloques el juego los borra enseguida. */
    private static final int RADIUS = 7;
    private static final int TRIES = 4;
    private static final int CHUNKS_PER_TICK = 12;
    private static final Map<UUID, ChunkPos> LAST = new HashMap<>();
    private static final Map<UUID, ServerLevel> LAST_LEVEL = new HashMap<>();
    private static final ArrayDeque<Entry> PENDING = new ArrayDeque<>();

    private record Entry(ServerLevel level, ChunkPos chunk) {
    }

    private EarlySpawns() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
        LAST_LEVEL.clear();
        PENDING.clear();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        ChunkPos now = player.chunkPosition();
        ChunkPos before = LAST.put(player.getUUID(), now);
        ServerLevel level = player.serverLevel();
        boolean sameLevel = LAST_LEVEL.put(player.getUUID(), level) == level;
        if (sameLevel && now.equals(before)) {
            return;
        }
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                ChunkPos chunk = new ChunkPos(now.x + x, now.z + z);
                if (!sameLevel || before == null || chunk.getChessboardDistance(before) > RADIUS) {
                    PENDING.add(new Entry(level, chunk));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (int i = 0; i < CHUNKS_PER_TICK && !PENDING.isEmpty(); i++) {
            Entry entry = PENDING.poll();
            ServerLevel level = entry.level();
            LevelChunk chunk = level.getChunkSource().getChunkNow(entry.chunk().x, entry.chunk().z);
            NaturalSpawner.SpawnState state = level.getChunkSource().getLastSpawnState();
            if (chunk == null || state == null || level.getDifficulty() == Difficulty.PEACEFUL
                    || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || !level.isPositionEntityTicking(entry.chunk().getWorldPosition())) {
                continue;
            }
            for (int n = 0; n < TRIES; n++) {
                NaturalSpawner.spawnForChunk(level, chunk, state, false, true, false);
            }
        }
    }
}
