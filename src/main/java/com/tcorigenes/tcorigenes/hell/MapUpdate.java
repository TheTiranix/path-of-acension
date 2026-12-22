// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.slf4j.Logger;

/** El Infierno es un dibujo fijo: cuando cambia, en los mundos que ya lo tenian hay que generarlo de nuevo. Lo viejo no se borra, queda al lado. */
@EventBusSubscriber(modid = "tcorigenes")
public final class MapUpdate {
    /** Sumar uno cada vez que cambie HellShape. */
    private static final int HELL = 2;
    private static final Logger LOGGER = LogUtils.getLogger();

    private MapUpdate() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Path root = event.getServer().getWorldPath(LevelResource.ROOT);
        update(DimensionType.getStorageFolder(DimensionTravelCommand.HELL, root), HELL);
    }

    private static void update(Path folder, int version) {
        Path mark = folder.resolve("pa_mapa.txt");
        try {
            int old = Files.exists(mark) ? Integer.parseInt(Files.readString(mark).trim()) : 1;
            if (old >= version) {
                return;
            }
            if (Files.isDirectory(folder.resolve("region"))) {
                Path kept = Files.createDirectories(folder.resolve("mapa_viejo_" + old));
                for (String part : List.of("region", "entities", "poi")) {
                    if (Files.isDirectory(folder.resolve(part))) {
                        Files.move(folder.resolve(part), kept.resolve(part));
                    }
                }
                LOGGER.info("Mapa nuevo en {}: el anterior quedo en {}", folder, kept);
            }
            Files.createDirectories(folder);
            Files.writeString(mark, Integer.toString(version));
        } catch (IOException | NumberFormatException failed) {
            LOGGER.error("No se pudo renovar el mapa de {}: sigue el anterior", folder, failed);
        }
    }
}
