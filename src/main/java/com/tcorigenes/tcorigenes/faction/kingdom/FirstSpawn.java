// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El mundo empieza donde siempre, y alrededor se fundan cuatro ciudades de reinos distintos: sus territorios se juntan ahi (Founders). Solo en mundos nuevos. */
@EventBusSubscriber(modid = "tcorigenes")
public final class FirstSpawn {
    /** Lo mas cerca que puede quedar de una ciudad. */
    private static final int AWAY = 130;
    /** Cuantos lugares se prueban alrededor del comienzo. */
    private static final int SPOTS = 60;

    private FirstSpawn() {
    }

    @SubscribeEvent
    public static void onCreate(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || !level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            return;
        }
        BlockPos dry = dry(level, Founders.found(level));
        if (dry == null) {
            return; // que lo busque el juego
        }
        event.getSettings().setSpawn(dry, 0.0F);
        event.setCanceled(true);
        if (level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(MiscOverworldFeatures.BONUS_CHEST)
                    .ifPresent(chest -> chest.value().place(level, level.getChunkSource().getGenerator(), level.random, dry));
        }
    }

    /** En tierra firme, sin agua encima, y afuera de las ciudades. */
    private static BlockPos dry(ServerLevel level, BlockPos around) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        List<KingdomPiece> cities = Founders.cities(level);
        var random = level.getChunkSource().randomState();
        for (int i = 0; i < SPOTS; i++) {
            double far = 18.0 * Math.sqrt(i);
            int x = around.getX() + (int) (far * Math.cos(i * 2.4)), z = around.getZ() + (int) (far * Math.sin(i * 2.4));
            if (cities.stream().anyMatch(c -> Math.hypot(x - c.center().getX(), z - c.center().getZ()) < c.radius() + AWAY)) {
                continue;
            }
            int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
            if (ground <= level.getSeaLevel() || ground < generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random)) {
                continue;
            }
            BlockPos at = PlayerRespawnLogic.getSpawnPosInChunk(level, new ChunkPos(x >> 4, z >> 4));
            if (at != null) {
                return at;
            }
        }
        return null;
    }
}
