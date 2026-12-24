// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.client.hell.GlowLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;

/** El brillo de una armadura con modelo propio. */
class ArmorGlowLayer<T extends GeoAnimatable> extends GlowLayer<T> {
    ArmorGlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    /** Las armaduras se dibujan un pelo mas cerca de la camara (VIEW_OFFSET_Z_LAYERING): sin el mismo corrimiento el brillo queda tapado. */
    @Override
    public void render(PoseStack pose, T item, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        pose.pushPose();
        pose.last().pose().scaleLocal(0.99975586F);
        super.render(pose, item, model, type, buffers, buffer, partialTick, light, overlay);
        pose.popPose();
    }
}
