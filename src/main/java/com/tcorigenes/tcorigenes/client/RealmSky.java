// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.realm.TidalShape;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Los cielos de Tidal Ossuary (nubes negras y, cada tanto, un ojo), Synthetic Wasteland (un techo de humo y, cada tanto, un relampago), la Luna (estrellas, galaxias, algun cometa, la
 * Tierra y un sol chico) y Ashen Realm (de dia, un sol enorme sobre un cielo quemado; de noche, estrellas y dos lunas que lo cruzan), y el color de la luz en cada una.
 * Texturas de tools/gen_realm_sky.py.
 */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RealmSky extends DimensionSpecialEffects {
    private enum Kind {
        TIDAL_OSSUARY, SYNTHETIC_WASTELAND, LUNA, ASHEN_REALM;

        final String id = name().toLowerCase(Locale.ROOT);
    }

    private static final ResourceLocation BOLTS = texture("hell_bolts");
    /** El cielo del desierto de arriba hacia el horizonte: al mediodia y con el sol bajo. */
    private static final float[][] NOON = {{0.80F, 0.80F, 0.75F}, {0.86F, 0.84F, 0.77F}, {0.91F, 0.87F, 0.77F}, {0.93F, 0.89F, 0.76F}}, DUSK = {{0.17F, 0.15F, 0.34F}, {0.46F, 0.24F, 0.40F}, {0.93F, 0.46F, 0.24F}, {1.0F, 0.66F, 0.30F}};

    private final Kind kind;
    private final ResourceLocation sky;
    private final ResourceLocation lights;
    /** Solo en la Luna. */
    @Nullable
    private final HeavenLights stars;

    private RealmSky(Kind kind) {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
        this.kind = kind;
        this.sky = texture(kind.id + "_sky");
        this.lights = texture(kind.id + "_lights");
        this.stars = kind == Kind.LUNA ? HeavenLights.moon() : null;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/" + name + ".png");
    }

    @SubscribeEvent
    public static void onRegister(RegisterDimensionSpecialEffectsEvent event) {
        for (Kind kind : Kind.values()) {
            event.register(ResourceLocation.fromNamespaceAndPath("tcorigenes", kind.id), new RealmSky(kind));
        }
    }

    /** 1 de dia, 0 de noche, con un rato largo en el medio. */
    static float day(ClientLevel level, float partialTick) {
        float light = Mth.clamp(Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI) * 1.05F + 0.5F, 0.0F, 1.0F);
        return light * light * (3.0F - 2.0F * light);
    }

    /** Cuanto falta o hace que salio el sol: 1 con el sol en el horizonte. */
    private static float dusk(ClientLevel level, float partialTick) {
        float high = Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI);
        float near = Mth.clamp(1.0F - Math.abs(high) / 0.62F, 0.0F, 1.0F);
        return near * near * (3.0F - 2.0F * near);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        ClientLevel level = Minecraft.getInstance().level;
        if (kind != Kind.ASHEN_REALM || level == null) {
            return color;
        }
        float day = day(level, 1.0F), dusk = dusk(level, 1.0F) * 0.75F;
        return new Vec3(0.13, 0.12, 0.22).lerp(color, day).lerp(new Vec3(DUSK[3][0], DUSK[3][1], DUSK[3][2]), dusk * day);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false; // con true Embeddium no dibuja el cielo; la niebla del mar la pone Depths
    }

    /** El aire sucio de Synthetic Wasteland: el polvo tapa lo lejano, y mas en la tierra seca. */
    @EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
    static final class Smog {
        private static float far = 170.0F;

        @SubscribeEvent
        public static void onFog(ViewportEvent.RenderFog event) {
            ClientLevel level = Minecraft.getInstance().level;
            if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE || level == null || !(level.effects() instanceof RealmSky realm) || realm.kind != Kind.SYNTHETIC_WASTELAND) {
                return;
            }
            boolean dusty = level.getBiome(event.getCamera().getBlockPosition()).unwrapKey().map(key -> key.location().getPath().equals("synthetic_dustland")).orElse(false);
            far += ((dusty ? 115.0F : 170.0F) - far) * 0.01F; // de a poco, al cruzar de un lado al otro
            event.setNearPlaneDistance(2.0F);
            event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), far));
            event.setCanceled(true); // asi se aplica lo de arriba
        }
    }

    /** La niebla del mar negro: arriba se cierra pronto, y abajo es mas oscura cuanto mas hondo. */
    @EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
    static final class Depths {
        private static boolean here() {
            ClientLevel level = Minecraft.getInstance().level;
            return level != null && level.effects() instanceof RealmSky realm && realm.kind == Kind.TIDAL_OSSUARY;
        }

        /** 0 en la superficie, 1 en el fondo. */
        static float deep() {
            return (float) Mth.clamp(1.0 - Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y / TidalShape.REALM.sea(), 0.0, 1.0);
        }

        /** Vanilla lleva el color del agua al brillo maximo cuando los ojos se acostumbran: aca nunca se acostumbran. */
        @SubscribeEvent
        public static void onColor(ViewportEvent.ComputeFogColor event) {
            if (event.getCamera().getFluidInCamera() != FogType.WATER || !here()) {
                return;
            }
            float most = Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue()));
            float dim = Math.min(1.0F, Mth.lerp((float) Math.sqrt(deep()), 0.27F, 0.006F) / Math.max(most, 0.001F));
            event.setRed(event.getRed() * dim);
            event.setGreen(event.getGreen() * dim);
            event.setBlue(event.getBlue() * dim);
        }

        /** Abajo del agua se ve cada vez menos lejos. */
        @SubscribeEvent
        public static void onWaterFog(ViewportEvent.RenderFog event) {
            if (event.getType() == FogType.WATER && here()) {
                event.setNearPlaneDistance(Mth.lerp(deep(), event.getNearPlaneDistance(), -2.0F));
                event.setFarPlaneDistance(event.getFarPlaneDistance() * Mth.lerp(deep(), 1.0F, 0.42F));
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onFog(ViewportEvent.RenderFog event) {
            if (event.getMode() == FogRenderer.FogMode.FOG_TERRAIN && event.getType() == FogType.NONE && here()) {
                event.setNearPlaneDistance(6.0F);
                event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), 130.0F));
                event.setCanceled(true); // asi se aplica lo de arriba
            }
        }
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack pose, double camX, double camY, double camZ, Matrix4f projection) {
        return true;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture lightTexture, double camX, double camY, double camZ) {
        return kind != Kind.ASHEN_REALM; // ahi llueve en el oasis: lo dibuja el juego, que mira el bioma de cada lugar
    }

    /** El lado oscuro de la Luna: 0 hasta los 2000 bloques hacia el este y 1 desde los 2200. Hacia el oeste no se llega nunca. */
    private static float farSide() {
        double x = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().x;
        return (float) Mth.smoothstep(Mth.clamp((x - 2000.0) / 200.0, 0.0, 1.0));
    }

    /** block y sky: de 0 a 15, la luz de cada casillero de la tabla. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTick, float skyDarken, float skyLight, float blockLight, int block, int sky, Vector3f colors) {
        float lit = block / 15.0F, open = sky / 15.0F;
        switch (kind) {
            case TIDAL_OSSUARY -> { // la luz de lo que vive, fria; donde no llega, menos cuanto mas hondo, hasta nada
                float deep = Depths.deep(), bright = Mth.lerp(deep, 1.0F, 0.45F), faint = Mth.lerp(deep, 1.35F, 0.0F);
                colors.mul(0.62F * bright, 0.92F * bright, 1.06F * bright);
                colors.add(0.022F * faint, 0.046F * faint, 0.075F * faint);
            }
            case SYNTHETIC_WASTELAND -> {
                colors.mul(1.06F, 0.97F, 0.86F);
                colors.add(0.21F * open + 0.02F, 0.165F * open + 0.018F, 0.115F * open + 0.015F);
            }
            case LUNA -> { // un poco mas oscura que una noche del Overworld, y casi nada del lado oscuro
                float hard = open * open * open * (1.0F - 0.95F * farSide());
                colors.set(Math.max(colors.x * lit, hard * 0.115F), Math.max(colors.y * lit, hard * 0.118F), Math.max(colors.z * lit, hard * 0.19F));
                colors.add(0.008F, 0.008F, 0.012F);
            }
            case ASHEN_REALM -> {
                float day = day(level, partialTick) * open, night = (1.0F - day(level, partialTick)) * open;
                colors.mul(1.0F + 0.42F * day, 1.0F + 0.33F * day, 1.0F + 0.16F * day);
                colors.add(0.10F * day + 0.02F * night, 0.085F * day + 0.035F * night, 0.05F * day + 0.09F * night);
            }
        }
        colors.set(Mth.clamp(colors.x, 0.0F, 1.0F), Mth.clamp(colors.y, 0.0F, 1.0F), Mth.clamp(colors.z, 0.0F, 1.0F));
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack pose, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        float time = ticks + partialTick;
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (kind == Kind.ASHEN_REALM) {
            desert(level, partialTick, pose, time);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (kind == Kind.TIDAL_OSSUARY) {
                nebula(pose, time);
            } else {
                RiftSky.cube(pose.last().pose(), sky, 100.0F);
            }
            switch (kind) {
                case TIDAL_OSSUARY -> watcher(pose, time);
                case SYNTHETIC_WASTELAND -> storm(pose, time);
                default -> {
                    stars.draw(pose, time);
                    RenderSystem.setShader(GameRenderer::getPositionTexShader);
                    float near = 1.0F - farSide();
                    if (near > 0.01F) { // del lado oscuro no se ven ni la Tierra ni el sol
                        sprite(pose, 0, 2, -38.0F, 34.0F, 30.0F, near, false);
                        sprite(pose, 1, 2, 128.0F, 47.0F, 26.0F, near, true);
                    }
                }
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    /** Las nubes derivan muy de a poco y otras dos capas de las mismas, para lados distintos, aparecen y se apagan encima: se revuelven sin que se note donde. */
    private void nebula(PoseStack pose, float time) {
        layer(pose, time * 0.0045F, 0.0F, 1.0F, 1.0F, false);
        layer(pose, 130.0F - time * 0.011F, 7.0F, 99.0F / 100.0F, 0.20F + 0.13F * Mth.sin(time * 0.0061F), true);
        layer(pose, 245.0F + time * 0.016F, -9.0F, 98.0F / 100.0F, 0.15F + 0.13F * Mth.sin(time * 0.0083F + 2.0F), true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void layer(PoseStack pose, float turn, float tilt, float size, float alpha, boolean add) {
        if (add) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        RiftSky.cube(pose.last().pose(), sky, 100.0F * size);
        pose.popPose();
    }

    /** Algo que se despierta detras de las nubes, mira un rato y se vuelve a dormir. Cada vez en otro lado. */
    private void watcher(PoseStack pose, float time) {
        float span = 3600.0F, since = time % span, open = Mth.clamp(Math.min(since - 2500.0F, 3400.0F - since) / 160.0F, 0.0F, 1.0F);
        if (open <= 0.0F) {
            return;
        }
        long roll = Mth.floor(time / span) * 341873128712L ^ 0x5DEECE66DL;
        sprite(pose, 0, 1, Math.floorMod(roll >>> 9, 360), 26.0F + Math.floorMod(roll >>> 19, 16), 44.0F * (0.25F + 0.75F * open), open * (0.40F + 0.05F * Mth.sin(time * 0.07F)), true);
    }

    /** Los rayos de Hell, apagados y calidos, detras del humo. */
    private void storm(PoseStack pose, float time) {
        float beat = 260.0F;
        long roll = Mth.floor(time / beat) * 132897987541L ^ 0x5DEECE66DL;
        float since = time % beat - Math.floorMod(roll >>> 9, 200), light = since < 0.0F ? 0.0F : (float) Math.exp(-since * 0.26F);
        if (light < 0.02F) {
            return;
        }
        RenderSystem.setShaderColor(1.0F, 0.74F, 0.46F, light * 0.7F);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(roll >>> 21, 360)));
        RiftSky.cube(pose.last().pose(), BOLTS, 95.0F);
        pose.popPose();
    }

    private void desert(ClientLevel level, float partialTick, PoseStack pose, float time) {
        float turn = level.getTimeOfDay(partialTick) * 360.0F, day = day(level, partialTick), dusk = dusk(level, partialTick), veil = AshenWind.veil(), clear = 1.0F - veil;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (day < 1.0F) {
            pose.pushPose();
            pose.mulPose(Axis.of(new Vector3f(0.3F, 0.2F, 1.0F).normalize()).rotationDegrees(turn * 0.5F)); // las estrellas tambien giran
            RiftSky.cube(pose.last().pose(), sky, 100.0F);
            pose.popPose();
        }
        if (day > 0.0F || veil > 0.0F) {
            dome(pose.last().pose(), day, dusk, veil);
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        // las lunas salen cuando se pone el sol, cruzan todo el cielo y se ponen al amanecer; la chica, colorada, va adelante y por otro camino
        float pale = (1.0F - 0.72F * day) * clear;
        orbit(pose, 1, turn + 180.0F, 16.0F, 16.0F, pale, false);
        orbit(pose, 2, turn + 216.0F, -20.0F, 9.0F, pale, false);
        float haze = 1.0F + 0.03F * Mth.sin(time * 0.09F) + 0.02F * Mth.sin(time * 0.23F);
        orbit(pose, 0, turn, 4.0F, 52.0F * haze, 0.85F * (1.0F - 0.75F * veil), true); // en la tormenta queda apenas un resplandor
        orbit(pose, 0, turn, 4.0F, 46.0F, clear, false);
    }

    /** Un astro que sale por el este; tilt lo corre hacia el costado. */
    private void orbit(PoseStack pose, int tile, float turn, float tilt, float size, float alpha, boolean add) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(tilt));
        pose.mulPose(Axis.XP.rotationDegrees(turn + 90.0F));
        quad(pose.last().pose(), tile, 3, size, alpha, add);
        pose.popPose();
    }

    private void sprite(PoseStack pose, int tile, int tiles, float yaw, float pitch, float size, float alpha, boolean add) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        quad(pose.last().pose(), tile, tiles, size, alpha, add);
        pose.popPose();
    }

    /** Un cuadrado de frente a la camara, a 90 bloques. */
    private void quad(Matrix4f matrix, int tile, int tiles, float size, float alpha, boolean add) {
        if (add) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        RenderSystem.setShaderTexture(0, lights);
        float u0 = (float) tile / tiles, u1 = (tile + 1.0F) / tiles;
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -size, -size, -90.0F).uv(u0, 1.0F).endVertex();
        buffer.vertex(matrix, size, -size, -90.0F).uv(u1, 1.0F).endVertex();
        buffer.vertex(matrix, size, size, -90.0F).uv(u1, 0.0F).endVertex();
        buffer.vertex(matrix, -size, size, -90.0F).uv(u0, 0.0F).endVertex();
        BufferUploader.drawWithShader(buffer.end());
    }

    /** El cielo de dia: cuatro franjas de color. En la tormenta, todo del color de la arena. */
    private void dome(Matrix4f matrix, float day, float dusk, float veil) {
        float[] heights = {1.0F, 0.62F, 0.20F, 0.0F, -0.35F};
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull(); // se la ve de adentro: sin esto no se dibuja y las estrellas aparecen de golpe
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int sides = 24;
        for (int ring = 0; ring < 4; ring++) {
            for (int i = 0; i < sides; i++) {
                float a = i * Mth.TWO_PI / sides, b = (i + 1) * Mth.TWO_PI / sides;
                dot(buffer, matrix, a, heights[ring], ring, day, dusk, veil);
                dot(buffer, matrix, b, heights[ring], ring, day, dusk, veil);
                dot(buffer, matrix, b, heights[ring + 1], ring + 1, day, dusk, veil);
                dot(buffer, matrix, a, heights[ring + 1], ring + 1, day, dusk, veil);
            }
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
    }

    private static void dot(BufferBuilder buffer, Matrix4f matrix, float angle, float high, int ring, float day, float dusk, float veil) {
        float wide = Mth.sqrt(Math.max(0.0F, 1.0F - high * high));
        float[] noon = NOON[Math.min(3, ring)], low = DUSK[Math.min(3, ring)];
        float light = 0.16F + 0.84F * day, k = dusk * (0.55F + 0.45F * Math.abs(Mth.cos(angle))); // el rojo, mas del lado del sol
        buffer.vertex(matrix, Mth.cos(angle) * wide * 95.0F, high * 95.0F, Mth.sin(angle) * wide * 95.0F)
                .color(Mth.lerp(veil, Mth.lerp(k, noon[0], low[0]), 0.74F * light), Mth.lerp(veil, Mth.lerp(k, noon[1], low[1]), 0.55F * light), Mth.lerp(veil, Mth.lerp(k, noon[2], low[2]), 0.35F * light), Math.max(day, veil)).endVertex();
    }
}
