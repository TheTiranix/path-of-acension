// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Los cielos rotos de Heaven (noche con via lactea) y de Hell (tormenta roja con manchas cian): una herida de luz y tentaculos que cuelgan (texturas de
 * tools/gen_heaven_sky.py). Es un cubo alrededor de la camara; los tentaculos van en otro mas cerca que se mece apenas, y la luz de la herida late. En Hell,
 * ademas, caen rayos; en Heaven titilan las estrellas, giran las galaxias, pasan fugaces y algun cometa, y se corren las pocas nubes (HeavenLights).
 */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RiftSky extends DimensionSpecialEffects {
    /** Hacia donde mira cada cara, su derecha y su arriba; el mismo orden que FACES en el script que pinta las texturas. */
    private static final int[][] FACES = {
            {0, 0, -1, 1, 0, 0, 0, 1, 0}, {1, 0, 0, 0, 0, 1, 0, 1, 0}, {0, 0, 1, -1, 0, 0, 0, 1, 0},
            {-1, 0, 0, 0, 0, -1, 0, 1, 0}, {0, 1, 0, 1, 0, 0, 0, 0, 1}, {0, -1, 0, 1, 0, 0, 0, 0, -1}};
    /** Medio pixel hacia adentro de cada cara, para que no se vea la costura con la de al lado. */
    private static final float INSET = 0.5F / 256.0F;

    private static final ResourceLocation CLOUDS = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/heaven_clouds.png");

    private final ResourceLocation sky;
    private final ResourceLocation strands;
    @Nullable
    private final ResourceLocation bolts;
    /** Solo en Heaven. */
    @Nullable
    private final HeavenLights lights;
    /** Ticks entre un rayo y otro. */
    private static final float BEAT = 90.0F;

    /** flat: la luz no cambia segun para donde mire cada cara del bloque, como en el Nether. */
    private RiftSky(String name, SkyType type, boolean flat) {
        super(Float.NaN, true, type, false, flat);
        sky = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/" + name + "_sky.png");
        strands = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/" + name + "_strands.png");
        bolts = name.equals("hell") ? ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/hell_bolts.png") : null;
        lights = name.equals("heaven") ? HeavenLights.heaven() : null;
    }

    @SubscribeEvent
    public static void onRegister(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath("tcorigenes", "heaven"), new RiftSky("heaven", SkyType.NORMAL, false));
        event.register(ResourceLocation.fromNamespaceAndPath("tcorigenes", "hell"), new RiftSky("hell", SkyType.NONE, true));
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack pose, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        float time = ticks + partialTick;
        // dos ondas que no coinciden: late, pero no como un reloj
        float pulse = 0.93F + 0.05F * Mth.sin(time * 0.021F) + 0.03F * Mth.sin(time * 0.053F + 1.3F);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(pulse, pulse, pulse, 1.0F);
        cube(pose.last().pose(), sky, 100.0F);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (bolts != null) {
            lightning(pose, time);
        }
        if (lights != null) {
            lights.draw(pose, time);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * 0.0007F) * 14.0F)); // van y vienen: si dieran la vuelta, taparian la herida
            cube(pose.last().pose(), CLOUDS, 92.0F);
            pose.popPose();
        }
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.011F) * 0.9F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.008F + 2.0F) * 0.9F));
        cube(pose.last().pose(), strands, 90.0F);
        pose.popPose();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    /** Un golpe y otro mas debil enseguida, cada vez en otro lugar del cielo. */
    private void lightning(PoseStack pose, float time) {
        int beat = Mth.floor(time / BEAT);
        long roll = beat * 341873128712L ^ 0x5DEECE66DL;
        float since = time - beat * BEAT - Math.floorMod(roll >>> 9, 50);
        float light = since < 0.0F ? 0.0F : (float) Math.exp(-since * 0.30F) + (since < 6.0F ? 0.0F : 0.65F * (float) Math.exp(-(since - 6.0F) * 0.22F));
        if (light < 0.02F) {
            return;
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, light));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(roll >>> 21, 360)));
        cube(pose.last().pose(), bolts, 95.0F);
        pose.popPose();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Sin nubes de vanilla: blancas y cuadradas, taparian la herida. */
    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f projection) {
        return true;
    }

    static void cube(Matrix4f matrix, ResourceLocation texture, float size) {
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < 6; i++) {
            corner(buffer, matrix, i, -1, -1, size);
            corner(buffer, matrix, i, 1, -1, size);
            corner(buffer, matrix, i, 1, 1, size);
            corner(buffer, matrix, i, -1, 1, size);
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void corner(BufferBuilder buffer, Matrix4f matrix, int face, int right, int up, float size) {
        int[] f = FACES[face];
        float u = right < 0 ? INSET : 1.0F - INSET;
        float v = up > 0 ? INSET : 1.0F - INSET;
        buffer.vertex(matrix, (f[0] + right * f[3] + up * f[6]) * size, (f[1] + right * f[4] + up * f[7]) * size, (f[2] + right * f[5] + up * f[8]) * size)
                .uv((face % 3 + u) / 3.0F, (face / 3 + v) / 2.0F).endVertex();
    }
}
