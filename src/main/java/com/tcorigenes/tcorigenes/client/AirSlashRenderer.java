// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.util.Mth;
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
    private static final float FADE = 6.0F;
    /** La hoja: un arco curvado hacia adelante, mas alto en el medio, para que se vea tambien desde atras (que es desde donde lo mira el que lo tira). */
    private static final int PIECES = 12;
    private static final float SPREAD = 1.25F, BULGE = 0.7F, TALL = 0.34F;
    /** Un punto lleno de la textura. */
    private static final float U = 0.5F, V = 0.235F;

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
        float size = 1.1F + Math.min(1.0F, age / 4.0F) * 0.9F;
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
        blade(buffer, at, size * 1.16F, -0.06F, alpha * 0.85F, 1.0F); // el borde, celeste oscuro: contra el cielo el blanco no se ve
        for (int echo = 0; echo < 3; echo++) { // dos ecos mas flojos atras
            blade(buffer, at, size * (1.0F - echo * 0.12F), -echo * 0.55F, alpha * (0.95F - echo * 0.25F), 0.0F);
        }
        pose.popPose();
    }

    private static void blade(VertexConsumer buffer, PoseStack.Pose at, float size, float back, float alpha, float deep) {
        for (int i = 0; i < PIECES; i++) {
            edge(buffer, at, size, back, alpha, i, 1.0F, deep);
            edge(buffer, at, size, back, alpha, i, -1.0F, deep);
            edge(buffer, at, size, back, alpha, i + 1, -1.0F, deep);
            edge(buffer, at, size, back, alpha, i + 1, 1.0F, deep);
        }
    }

    private static void edge(VertexConsumer buffer, PoseStack.Pose at, float size, float back, float alpha, int piece, float side, float deep) {
        float angle = (piece / (float) PIECES * 2.0F - 1.0F) * SPREAD, thick = Mth.cos(angle / SPREAD * Mth.HALF_PI);
        buffer.vertex(at.pose(), Mth.sin(angle) * size, side * thick * TALL * size, (Mth.cos(angle) * BULGE - 0.3F) * size + back).color(0.92F - 0.80F * deep, 0.98F - 0.50F * deep, 1.0F - 0.18F * deep, alpha * (0.25F + 0.75F * thick)).uv(U, V)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(at.normal(), 0.0F, 1.0F, 0.0F).endVertex();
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
