// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/**
 * La armadura de otro mod con otros colores: su textura no se copia en este mod, se pinta al usarla con la que ya esta instalada. Los colores que cambian
 * estan en textures/palettes (nombre_from y nombre, ver tools/gen_mage_sets.py); los iconos usan las mismas paletas desde el atlas de bloques.
 */
public final class Recolored {
    private static final Map<String, ResourceLocation> DONE = new HashMap<>();

    private Recolored() {
    }

    /** La textura source pintada con esa paleta; si algo falta, la misma source. */
    public static ResourceLocation of(ResourceLocation source, String palette) {
        return DONE.computeIfAbsent(palette + "/" + source, key -> {
            try (NativeImage from = read(palette(palette + "_from")); NativeImage to = read(palette(palette))) {
                Map<Integer, Integer> colors = new HashMap<>();
                for (int x = 0; x < from.getWidth(); x++) {
                    colors.put(from.getPixelRGBA(x, 0) & 0xFFFFFF, to.getPixelRGBA(x, 0) & 0xFFFFFF);
                }
                NativeImage image = read(source);
                for (int x = 0; x < image.getWidth(); x++) {
                    for (int y = 0; y < image.getHeight(); y++) {
                        int pixel = image.getPixelRGBA(x, y);
                        image.setPixelRGBA(x, y, pixel & 0xFF000000 | colors.getOrDefault(pixel & 0xFFFFFF, pixel & 0xFFFFFF));
                    }
                }
                ResourceLocation name = new ResourceLocation("testamentodelacarne", "recolored/" + palette + "/" + source.getPath());
                Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(image));
                return name;
            } catch (IOException e) {
                LogManager.getLogger().warn("[testamentodelacarne] No se pudo pintar {} con {}", source, palette, e);
                return source;
            }
        });
    }

    private static ResourceLocation palette(String name) {
        return new ResourceLocation("testamentodelacarne", "textures/palettes/" + name + ".png");
    }

    private static NativeImage read(ResourceLocation at) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(at)) {
            return NativeImage.read(in);
        }
    }
}
