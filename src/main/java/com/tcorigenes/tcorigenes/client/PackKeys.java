// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Las teclas del pack (config/tcorigenes-teclas.txt, viene con la configuracion del modpack). Se ponen una sola vez por version de la lista: despues
 * cada uno las cambia como quiera. No viajan en options.txt porque ese archivo tambien guarda los graficos, el sonido y el idioma del jugador.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class PackKeys {
    private static final Logger LOGGER = LogManager.getLogger();
    private static boolean checked;

    private PackKeys() {
    }

    /** La primera pantalla que se abre: ya estan las teclas de todos los mods y ya se leyo options.txt. */
    @SubscribeEvent
    public static void onFirstScreen(ScreenEvent.Opening event) {
        if (checked) {
            return;
        }
        checked = true;
        Path list = FMLPaths.CONFIGDIR.get().resolve("tcorigenes-teclas.txt");
        if (!Files.exists(list)) {
            return;
        }
        try {
            Map<String, String> keys = new HashMap<>();
            for (String line : Files.readAllLines(list)) {
                int i = line.indexOf(':');
                if (i > 0) {
                    keys.put(line.substring(0, i), line.substring(i + 1).trim());
                }
            }
            int version = Integer.parseInt(keys.get("version"));
            if (version <= HudConfig.PACK_KEYS.get()) {
                return;
            }
            Options options = Minecraft.getInstance().options;
            Path file = options.getFile().toPath();
            if (Files.exists(file)) {
                Files.copy(file, file.resolveSibling("options_antes_de_las_teclas_" + version + ".txt"), StandardCopyOption.REPLACE_EXISTING);
            }
            int changed = 0;
            for (KeyMapping key : options.keyMappings) {
                String value = keys.get("key_" + key.getName());
                if (value != null) {
                    String[] parts = value.split(":");
                    key.setKeyModifierAndCode(parts.length > 1 ? KeyModifier.valueFromString(parts[1]) : KeyModifier.NONE, InputConstants.getKey(parts[0]));
                    changed++;
                }
            }
            KeyMapping.resetMapping();
            options.save();
            HudConfig.PACK_KEYS.set(version);
            HudConfig.SPEC.save();
            LOGGER.info("[Teclas] se pusieron las {} teclas del pack (lista {})", changed, version);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("[Teclas] no se pudieron poner las del pack", e);
        }
    }
}
