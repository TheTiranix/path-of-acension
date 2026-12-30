// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.HttpTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** La piel de cada jugador en escala de grises, para el Autómata (AutomataSkinMixin). Se hace una vez por piel, leyendo la que ya esta en la placa de video. */
public final class AutomataSkin {
    private static final Map<ResourceLocation, ResourceLocation> GREY = new HashMap<>();

    private AutomataSkin() {
    }

    public static ResourceLocation of(ResourceLocation skin) {
        ResourceLocation done = GREY.get(skin);
        if (done != null || !RenderSystem.isOnRenderThread()) {
            return done == null ? skin : done;
        }
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(skin);
        if (texture instanceof HttpTexture web && !isReady(web)) {
            return skin; // todavia se esta bajando
        }
        texture.bind();
        int width = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH), height = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0) {
            return skin;
        }
        NativeImage image = new NativeImage(width, height, false);
        image.downloadTexture(0, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = image.getPixelRGBA(x, y); // alfa, azul, verde, rojo
                int grey = Math.min(255, Math.round((color & 255) * 0.30F + (color >> 8 & 255) * 0.59F + (color >> 16 & 255) * 0.11F));
                image.setPixelRGBA(x, y, color & 0xFF000000 | grey << 16 | grey << 8 | grey);
            }
        }
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("tcorigenes", "automata_skin/" + GREY.size());
        Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(image));
        GREY.put(skin, name);
        return name;
    }

    /** Si la piel ya se termino de bajar: es privado (uploaded). */
    private static boolean isReady(HttpTexture skin) {
        return Boolean.TRUE.equals(ObfuscationReflectionHelper.getPrivateValue(HttpTexture.class, skin, "f_117999_"));
    }
}
