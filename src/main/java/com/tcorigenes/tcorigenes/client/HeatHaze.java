// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.tcorigenes.tcorigenes.realm.AshenWeather;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * El calor de Ashen Realm sobre la imagen ya dibujada: lo que esta lejos tiembla y se ve borroso, y el sol tira rayos que tapan las mesas. Solo de dia, y nada con un shaderpack puesto,
 * que trae lo suyo. shaders/core/heat_haze.
 */
public final class HeatHaze {
    private static ShaderInstance shader;

    private HeatHaze() {
    }

    @EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Register {
        @SubscribeEvent
        public static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("tcorigenes", "heat_haze"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
        }
    }

    private static boolean isShaderpackOn() {
        if (!ModList.get().isLoaded("oculus")) {
            return false;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return (boolean) api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    @EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
    static final class Draw {
        @SubscribeEvent
        public static void onStage(RenderLevelStageEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shader == null || mc.level == null || mc.level.dimension() != AshenWeather.ASHEN) {
                return;
            }
            float day = RealmSky.day(mc.level, event.getPartialTick()), clear = 1.0F - AshenWind.veil();
            if (day <= 0.02F || isShaderpackOn()) {
                return;
            }
            Vec3 sun = AshenWeather.sun(mc.level);
            Vector4f at = new Vector4f((float) sun.x, (float) sun.y, (float) sun.z, 0.0F).mul(event.getPoseStack().last().pose()).mul(event.getProjectionMatrix());
            float ahead = at.w <= 0.0F ? 0.0F : Mth.clamp(at.w * 3.0F, 0.0F, 1.0F) * Mth.clamp((float) sun.y * 5.0F + 0.4F, 0.0F, 1.0F);
            draw(mc, event.getProjectionMatrix(), day, ahead * clear * day, ahead == 0.0F ? 0.5F : at.x / at.w * 0.5F + 0.5F, ahead == 0.0F ? 0.5F : at.y / at.w * 0.5F + 0.5F,
                    (event.getRenderTick() % 24000 + event.getPartialTick()) / 20.0F);
        }

        private static void draw(Minecraft mc, Matrix4f projection, float heat, float rays, float sunX, float sunY, float time) {
            RenderTarget main = mc.getMainRenderTarget();
            shader.safeGetUniform("Heat").set(heat, rays, time, (float) main.width / main.height);
            shader.safeGetUniform("Sun").set(sunX, sunY);
            shader.safeGetUniform("Depth").set(projection.m22(), projection.m32());
            ScreenPass.draw(shader, true);
        }
    }
}
