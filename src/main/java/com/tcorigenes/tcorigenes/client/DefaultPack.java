// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Klautos Fantasia, el pack de texturas del modpack. Es para versiones mas nuevas y el juego no lo reconoce (su pack.mcmeta no dice pack_format), pero lo de adentro sirve: se lo presenta aca, leyendo el zip del autor tal
 * como viene. No va adentro del mod ni del modpack: su licencia no deja redistribuirlo, asi que cada uno lo baja de Modrinth a resourcepacks. La primera vez que aparece queda puesto, arriba de los demas; despues cada uno hace lo
 * que quiera (config/tcorigenes-pack.txt recuerda que ya se puso).
 */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DefaultPack {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String ID = "klautos_fantasia";

    private DefaultPack() {
    }

    @SubscribeEvent
    public static void onPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        event.addRepositorySource(packs -> {
            Path zip = find();
            if (zip != null) {
                packs.accept(Pack.create(ID, Component.literal("Klautos Fantasia"), false, id -> new FilePackResources(id, zip.toFile(), false),
                        new Pack.Info(Component.translatable("pa.pack.klautos"), 15, FeatureFlagSet.of()), PackType.CLIENT_RESOURCES, Pack.Position.TOP, false, PackSource.DEFAULT));
            }
        });
        Path done = FMLPaths.CONFIGDIR.get().resolve("tcorigenes-pack.txt");
        if (find() == null || Files.exists(done)) {
            return;
        }
        try { // las opciones ya se leyeron, y todavia no se armo la lista de packs puestos
            Minecraft.getInstance().options.resourcePacks.add(ID);
            Files.writeString(done, ID);
            LOGGER.info("[Texturas] se puso Klautos Fantasia por primera vez");
        } catch (IOException e) {
            LOGGER.warn("[Texturas] no se pudo anotar que ya se puso Klautos Fantasia", e);
        }
    }

    private static Path find() {
        Path folder = FMLPaths.GAMEDIR.get().resolve("resourcepacks");
        if (!Files.isDirectory(folder)) {
            return null;
        }
        try (var all = Files.list(folder)) {
            return all.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).matches("klautos.*\\.zip")).findFirst().orElse(null);
        } catch (IOException e) {
            return null;
        }
    }
}
