// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.core.AirSlashEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** El corte de aire: una medialuna inclinada que avanza, crece y se deshace. */
public class AirSlashRenderer extends EntityRenderer<AirSlashEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/air_slash.png");
    private static final float FADE_FROM = 6.0F;
    private static final float FADE = 5.0F;

    public AirSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AirSlashEntity slash, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = slash.tickCount + partial;
        float alpha = Math.min(1.0F, 1.0F - (age - FADE_FROM) / FADE);
        if (alpha <= 0.0F) {
            return;
        }
        float size = 0.8F + Math.min(1.0F, age / 4.0F) * 0.7F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(slash.getViewYRot(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(-slash.getViewXRot(partial)));
        pose.mulPose(Axis.ZP.rotationDegrees((slash.getId() % 2 == 0 ? 1 : -1) * (28.0F + slash.getId() * 7 % 25)));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        PoseStack.Pose at = pose.last();
        corner(buffer, at, -size, -size, 0.0F, 1.0F, alpha);
        corner(buffer, at, size, -size, 1.0F, 1.0F, alpha);
        corner(buffer, at, size, size, 1.0F, 0.0F, alpha);
        corner(buffer, at, -size, size, 0.0F, 0.0F, alpha);
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, float x, float z, float u, float v, float alpha) {
        buffer.vertex(at.pose(), x, 0.0F, z).color(1.0F, 1.0F, 1.0F, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(at.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(AirSlashEntity slash) {
        return TEXTURE;
    }
}
