// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Lo que brilla (la textura _glowmask), pintado encima del modelo. No es el AutoGlowingGeoLayer de GeckoLib porque ese borra esas partes de la textura
 * de abajo, y con los mods de graficos del pack la de arriba no se dibuja: los ojos y el farol quedaban negros.
 */
public class GlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    public GlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, T entity, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        RenderType glow = RenderType.entityTranslucentEmissive(getTextureResource(entity).withPath(path -> path.replace(".png", "_glowmask.png")));
        getRenderer().reRender(model, pose, buffers, entity, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
