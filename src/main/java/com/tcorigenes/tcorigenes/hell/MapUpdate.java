// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.heaven.HeavenIsles;
import com.tcorigenes.tcorigenes.realm.AshenShape;
import com.tcorigenes.tcorigenes.realm.AshenWeather;
import com.tcorigenes.tcorigenes.realm.Realm;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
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
    /** Sumar uno cada vez que cambie HellShape, lo que ya estaba dibujado del Cielo, o los oasis de Ashen Realm. */
    private static final int HELL = 2, HEAVEN = 2, ASHEN = 2;
    private static final Logger LOGGER = LogUtils.getLogger();

    private MapUpdate() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        long seed = event.getServer().getWorldData().worldGenOptions().seed();
        HellWastes.seed = HeavenIsles.seed = Realm.seed = Long.hashCode(seed) & 0xFFFFFF;
        Path root = event.getServer().getWorldPath(LevelResource.ROOT);
        update(DimensionType.getStorageFolder(DimensionTravelCommand.HELL, root), HELL, region -> true);
        update(DimensionType.getStorageFolder(DimensionTravelCommand.HEAVEN, root), HEAVEN, MapUpdate::beyond);
        update(DimensionType.getStorageFolder(AshenWeather.ASHEN, root), ASHEN, MapUpdate::oasis);
    }

    /** r.X.Z.mca */
    private static boolean oasis(String region) {
        String[] part = region.split("\\.");
        return part.length == 4 && AshenShape.isOasisRegion(Integer.parseInt(part[1]), Integer.parseInt(part[2]));
    }

    /** r.X.Z.mca a mas de 1024 bloques del trono: antes del archipielago ahi no habia nada. Lo de Pater y las ruinas no cambio. */
    private static boolean beyond(String region) {
        String[] part = region.split("\\.");
        return part.length == 4 && (outside(part[1]) || outside(part[2]));
    }

    private static boolean outside(String index) {
        return Integer.parseInt(index) > 1 || Integer.parseInt(index) < -2;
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
                LOGGER.info("Mapa nuevo: {} archivos de {} quedaron en {}", files.size(), folder.resolve(kind), kept);
            }
            Files.createDirectories(folder);
            Files.writeString(mark, Integer.toString(version));
        } catch (IOException | NumberFormatException failed) {
            LOGGER.error("No se pudo renovar el mapa de {}: sigue el anterior", folder, failed);
        }
    }
}
