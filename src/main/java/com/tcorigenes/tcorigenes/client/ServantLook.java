// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Los siervos de la Luna se ven con los colores de su piel invertidos (la textura la cambia ServantTextureMixin). */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ServantLook {
    private static final Set<Integer> SERVANTS = new HashSet<>();
    private static final Map<ResourceLocation, ResourceLocation> INVERTED = new HashMap<>();

    private ServantLook() {
    }

    public static void mark(int entity) {
        SERVANTS.add(entity);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        SERVANTS.clear();
    }

    /** La textura con la que se dibuja: la misma, o la invertida si es un siervo. */
    public static ResourceLocation skin(Entity entity, ResourceLocation texture) {
        return texture == null || SERVANTS.isEmpty() || !SERVANTS.contains(entity.getId()) ? texture : INVERTED.computeIfAbsent(texture, ServantLook::invert);
    }

    private static ResourceLocation invert(ResourceLocation texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) {
            return texture; // una piel bajada o armada en el momento: se queda como esta
        }
        try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(in);
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    image.setPixelRGBA(x, y, image.getPixelRGBA(x, y) ^ 0x00FFFFFF); // el alfa va arriba y no se toca
                }
            }
            return Minecraft.getInstance().getTextureManager().register("pa_siervo", new DynamicTexture(image));
        } catch (IOException | RuntimeException e) {
            return texture;
        }
    }
}
