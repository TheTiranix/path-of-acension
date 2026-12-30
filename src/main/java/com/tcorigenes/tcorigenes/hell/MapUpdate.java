// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.heaven.HeavenIsles;
import com.tcorigenes.tcorigenes.heaven.HeavenShape;
import com.tcorigenes.tcorigenes.realm.AshenShape;
import com.tcorigenes.tcorigenes.realm.AshenWeather;
import com.tcorigenes.tcorigenes.realm.MoonShape;
import com.tcorigenes.tcorigenes.realm.Realm;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;

/**
 * El Cielo, el Infierno y las otras dimensiones propias son un dibujo: cuando cambia, en los mundos que ya los tenian hay que generar de nuevo la parte que cambio. Lo viejo no se borra,
 * queda al lado, en mapa_viejo_N.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class MapUpdate {
    /** Sumar uno cada vez que cambie HellShape, lo que ya estaba dibujado del Cielo, los oasis de Ashen Realm, los templos de la Luna, o TidalShape y SyntheticShape. */
    private static final int HELL = 2, HEAVEN = 3, ASHEN = 2, TIDAL = 2, SYNTHETIC = 2, MOON = 2;
    /** En los datos del jugador: con que version del mapa entro la ultima vez. */
    private static final String SEEN = "pa_mapa_visto";
    private static final Logger LOGGER = LogUtils.getLogger();

    private MapUpdate() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        long seed = event.getServer().getWorldData().worldGenOptions().seed();
        HellWastes.seed = HeavenIsles.seed = Realm.seed = Long.hashCode(seed) & 0xFFFFFF;
        Path root = event.getServer().getWorldPath(LevelResource.ROOT);
        update(DimensionType.getStorageFolder(DimensionTravelCommand.HELL, root), HELL, region -> true);
        update(DimensionType.getStorageFolder(DimensionTravelCommand.HEAVEN, root), HEAVEN, region -> true);
        update(DimensionType.getStorageFolder(AshenWeather.ASHEN, root), ASHEN, MapUpdate::oasis);
        update(folder(root, "tidal_ossuary"), TIDAL, region -> true);
        update(folder(root, "synthetic_wasteland"), SYNTHETIC, region -> true);
        update(folder(root, "luna"), MOON, MapUpdate::temple);
    }

    private static Path folder(Path root, String realm) {
        return DimensionType.getStorageFolder(ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", realm)), root);
    }

    /** Quien se habia quedado adentro de una de las que cambiaron enteras aparece arriba de todo, y no enterrado o a mitad del mar. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        CompoundTag data = event.getEntity().getPersistentData();
        if (data.getInt(SEEN) >= HEAVEN || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int seen = data.getInt(SEEN);
        data.putInt(SEEN, HEAVEN);
        String realm = player.level().dimension().location().getPath();
        if (realm.equals("heaven")) {
            player.teleportTo(0.5, HeavenShape.ARRIVAL_Y, HeavenShape.ARRIVAL_Z - 9.5);
        } else if (seen < TIDAL && (realm.equals("tidal_ossuary") || realm.equals("synthetic_wasteland"))) {
            player.serverLevel().getChunk(player.blockPosition());
            BlockPos top = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, player.blockPosition());
            player.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
        }
    }

    /** r.X.Z.mca */
    private static boolean oasis(String region) {
        String[] part = region.split("\\.");
        return part.length == 4 && AshenShape.isOasisRegion(Integer.parseInt(part[1]), Integer.parseInt(part[2]));
    }

    private static boolean temple(String region) {
        String[] part = region.split("\\.");
        return part.length == 4 && MoonShape.isTempleRegion(Integer.parseInt(part[1]), Integer.parseInt(part[2]));
    }

    private static void update(Path folder, int version, Predicate<String> stale) {
        Path mark = folder.resolve("pa_mapa.txt");
        try {
            int old = Files.exists(mark) ? Integer.parseInt(Files.readString(mark).trim()) : 1;
            if (old >= version) {
                return;
            }
            for (String kind : List.of("region", "entities", "poi")) {
                if (!Files.isDirectory(folder.resolve(kind))) {
                    continue;
                }
                List<Path> files;
                try (Stream<Path> all = Files.list(folder.resolve(kind))) {
                    files = all.filter(file -> stale.test(file.getFileName().toString())).toList();
                }
                Path kept = folder.resolve("mapa_viejo_" + old).resolve(kind);
                for (Path file : files) {
                    Files.createDirectories(kept);
                    Files.move(file, kept.resolve(file.getFileName()));
                }
                if (kind.equals("entities")) { // Pater se fue con el mapa viejo: hay que volver a despertarlo
                    Files.deleteIfExists(folder.resolve("data").resolve("tcorigenes_heaven_bells.dat"));
                }
                LOGGER.info("Mapa nuevo: {} archivos de {} quedaron en {}", files.size(), folder.resolve(kind), kept);
            }
            Files.createDirectories(folder);
            Files.writeString(mark, Integer.toString(version));
        } catch (IOException | NumberFormatException failed) {
            LOGGER.error("No se pudo renovar el mapa de {}: sigue el anterior", folder, failed);
        }
    }
}
