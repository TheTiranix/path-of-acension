// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.boss;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Las estrellas que orbitan a la forma final de Pater: luz pura, de frente a la camara, que late, titila y cada tanto destella. Textura de tools/gen_estrella.py. */
final class Stars extends RenderStateShard {
    private static final int COUNT = 16;
    /** El centro del agujero negro, arriba de sus pies, y a cuanto de ahi van la mas cercana y la mas lejana; en bloques del modelo. */
    private static final double HEART = 10.75, NEAR = 5.8, FAR = 10.6;
    private static final int[] COLORS = {0xFFF6DC, 0xCFE0FF, 0xFFD27A, 0xE2B8FF, 0xFFFFFF, 0x9FC4FF};
    private static final RenderType LIGHT = RenderType.create("pa_estrella", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorTexShader))
                    .setTextureState(new TextureStateShard(ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/god/estrella.png"), true, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private Stars() {
        super("pa_estrellas", () -> {
        }, () -> {
        });
    }

    /** spread: cuanto las abre o las junta la animacion (hueso "estrellas"). */
    static void draw(GodBossEntity god, PoseStack pose, MultiBufferSource buffers, float partialTick, float spread) {
        if (spread < 0.02F) {
            return;
        }
        VertexConsumer light = buffers.getBuffer(LIGHT);
        float time = god.tickCount + partialTick;
        for (int i = 0; i < COUNT; i++) {
            float high = 1.0F - (i + 0.5F) * 2.0F / COUNT, around = i * 2.39996F, pace = (i % 2 == 0 ? 1.0F : -1.0F) * (0.004F + 0.0035F * (i * 7 % 5) / 5.0F);
            double far = Mth.lerp((i * 5 % COUNT) / (double) COUNT, NEAR, FAR) * god.size() * spread;
            Vec3 at = new Vec3(Mth.sqrt(1.0F - high * high) * far, high * far * 0.8, 0.0).zRot(0.5F * Mth.sin(i * 1.7F)).yRot(around + time * pace).add(0.0, HEART * god.size(), 0.0);
            // titila rapido y desparejo, late lento y cada tanto destella
            float flicker = 0.82F + 0.10F * Mth.sin(time * (0.9F + i * 0.13F) + i) + 0.08F * Mth.sin(time * (2.3F - i * 0.07F)), beat = 0.5F + 0.5F * Mth.sin(time * (0.05F + i * 0.004F) + i * 2.1F);
            float flash = (float) Math.pow(Math.max(0.0F, Mth.sin(time * 0.021F + i * 1.9F)), 40.0), bright = Mth.clamp((0.45F + 0.55F * beat) * flicker + flash, 0.0F, 1.0F);
            float size = (i % 4 == 0 ? 1.5F : i % 4 == 1 ? 1.1F : 0.75F) * god.size() * Math.min(1.0F, spread) * (0.8F + 0.25F * beat + 0.9F * flash);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.mulPose(Axis.ZP.rotation(0.12F * Mth.sin(time * 0.03F + i)));
            quad(light, pose.last().pose(), size, COLORS[i % COLORS.length], bright);
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            quad(light, pose.last().pose(), size * 0.55F, 0xFFFFFF, bright * (0.5F + 0.5F * flash));
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer light, Matrix4f pose, float size, int color, float alpha) {
        Vector3f c = new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        light.vertex(pose, -size, -size, 0.0F).color(c.x, c.y, c.z, alpha).uv(0.0F, 1.0F).endVertex();
        light.vertex(pose, size, -size, 0.0F).color(c.x, c.y, c.z, alpha).uv(1.0F, 1.0F).endVertex();
        light.vertex(pose, size, size, 0.0F).color(c.x, c.y, c.z, alpha).uv(1.0F, 0.0F).endVertex();
        light.vertex(pose, -size, size, 0.0F).color(c.x, c.y, c.z, alpha).uv(0.0F, 0.0F).endVertex();
    }
}
