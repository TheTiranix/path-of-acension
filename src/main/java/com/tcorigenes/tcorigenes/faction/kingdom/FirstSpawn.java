// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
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
import org.slf4j.Logger;

/** El mundo empieza en la frontera donde se juntan los territorios de cuatro reinos distintos, en tierra firme; si en ese mundo no se juntan cuatro, donde se junten tres o dos. Solo en mundos nuevos. */
@EventBusSubscriber(modid = "tcorigenes")
public final class FirstSpawn {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int[] KINGDOMS = {4, 3, 2};
    /** Hasta donde se busca desde el centro del mundo, y de a cuanto. */
    private static final int REACH = 4000, STEP = 100;
    /** Lo mas cerca que puede quedar de una ciudad; si asi no hay lugar, un poco mas cerca. */
    private static final int[] AWAY = {260, 130};
    /** Cuantas fronteras se prueban, de la mas pareja en adelante, y cuantos lugares alrededor de cada una. */
    private static final int BORDERS = 40, SPOTS = 40;

    private FirstSpawn() {
    }

    @SubscribeEvent
    public static void onCreate(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long start = System.nanoTime();
        Atlas.cities(level, 0, 0, REACH + 2500, false); // pide todas a la vez; de a una tarda medio minuto
        List<KingdomPiece> cities = Atlas.cities(level, 0, 0, REACH + 2500, true);
        BlockPos dry = cities == null ? null : find(level, cities);
        if (dry == null) {
            LOGGER.info("[tcorigenes] Sin fronteras entre reinos cerca del centro: el mundo empieza donde siempre ({} ms)", (System.nanoTime() - start) / 1_000_000);
            return;
        }
        event.getSettings().setSpawn(dry, 0.0F);
        event.setCanceled(true);
        if (level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(MiscOverworldFeatures.BONUS_CHEST)
                    .ifPresent(chest -> chest.value().place(level, level.getChunkSource().getGenerator(), level.random, dry));
        }
        LOGGER.info("[tcorigenes] El mundo empieza en {}, frontera de {} ({} ciudades, {} ms)", dry.toShortString(), forces(cities, dry.getX(), dry.getZ()).keySet(), cities.size(), (System.nanoTime() - start) / 1_000_000);
    }

    /** Cuanto manda cada reino en ese lugar; solo los que llegan. */
    private static Map<Kingdom, Double> forces(List<KingdomPiece> cities, int x, int z) {
        Map<Kingdom, Double> out = new EnumMap<>(Kingdom.class);
        for (KingdomPiece city : cities) {
            double force = Territory.force(city, x, z);
            if (force > 0.0) {
                out.merge(city.kingdom(), force, Math::max);
            }
        }
        return out;
    }

    @Nullable
    private static BlockPos find(ServerLevel level, List<KingdomPiece> cities) {
        for (int kingdoms : KINGDOMS) {
            for (int away : AWAY) {
                for (BlockPos border : borders(cities, kingdoms, away)) {
                    BlockPos dry = dry(level, cities, border, away);
                    if (dry != null) {
                        return dry;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isNearCity(List<KingdomPiece> cities, int x, int z, int away) {
        return cities.stream().anyMatch(c -> Math.hypot(x - c.center().getX(), z - c.center().getZ()) < c.radius() + away);
    }

    /** Los lugares donde se juntan esa cantidad de reinos, del mas parejo al menos. */
    private static List<BlockPos> borders(List<KingdomPiece> cities, int kingdoms, int away) {
        Map<BlockPos, Double> found = new HashMap<>();
        for (int x = -REACH; x <= REACH; x += STEP) {
            for (int z = -REACH; z <= REACH; z += STEP) {
                List<Double> forces = forces(cities, x, z).values().stream().sorted(Collections.reverseOrder()).toList();
                if (forces.size() >= kingdoms && !isNearCity(cities, x, z, away)) {
                    found.put(new BlockPos(x, 0, z), forces.get(0) - forces.get(kingdoms - 1) + Math.hypot(x, z) / REACH * 0.03); // entre dos iguales, el mas cercano al centro
                }
            }
        }
        return found.entrySet().stream().sorted(Map.Entry.comparingByValue()).limit(BORDERS).map(Map.Entry::getKey).toList();
    }

    /** En tierra firme, sin agua encima, y afuera de las ciudades. */
    @Nullable
    private static BlockPos dry(ServerLevel level, List<KingdomPiece> cities, BlockPos around, int away) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        for (int i = 0; i < SPOTS; i++) {
            double far = 18.0 * Math.sqrt(i);
            int x = around.getX() + (int) (far * Math.cos(i * 2.4)), z = around.getZ() + (int) (far * Math.sin(i * 2.4));
            if (isNearCity(cities, x, z, away)) {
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
