// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.realm.AshenHazards;
import com.tcorigenes.tcorigenes.realm.AshenWeather;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Mirar al sol de Ashen Realm. Mientras se mira, encandila y los parpados se van cerrando; despues queda la retina quemada: una pupila chamuscada en cada lugar de
 * la vista donde dio el sol, con el borde en brasa que se apaga de a poco, y todo lo demas borroso, lloroso y lavado. shaders/core/sun_burn.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class SunGlare {
    /** Un lugar de la vista donde dio el sol: x e y desde el centro, en alturas de pantalla; cuanto se quemo, y cuando fue la ultima vez. */
    private static final class Spot {
        final float x;
        final float y;
        float depth;
        int last;

        Spot(float x, float y, float depth, int last) {
            this.x = x;
            this.y = y;
            this.depth = depth;
            this.last = last;
        }
    }

    private static final int MOST = 6;
    private static final List<Spot> SPOTS = new ArrayList<>();
    /** Su json declara la misma mezcla que los de vanilla: si no, el juego le cambia la mezcla a lo que se dibuja despues. */
    private static ShaderInstance shader;
    private static float glare, burn, lids, wereLids;
    private static int clock, blink = -100;

    private SunGlare() {
    }

    @EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Register {
        @SubscribeEvent
        public static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("tcorigenes", "sun_burn"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) {
            return;
        }
        clock++;
        boolean here = player != null && player.level().dimension() == AshenWeather.ASHEN && !player.isSpectator();
        double gaze = here ? AshenWeather.gaze(player, AshenHazards.isHeadCovered(player)) : 0.0;
        glare = Mth.lerp(gaze > glare ? 0.025F : 0.07F, glare, (float) gaze);
        if (gaze > 0.0) {
            expose(player, (float) gaze);
        }
        MobEffectInstance hurt = player == null ? null : player.getEffect(ModEffects.BURNT_SIGHT.get());
        burn = Mth.lerp(0.06F, burn, hurt == null ? 0.0F : Math.min(1.0F, hurt.getDuration() / 900.0F) * (0.70F + 0.15F * hurt.getAmplifier()));
        if (hurt != null && SPOTS.isEmpty()) { // ya venia quemado: volvio a entrar, o se lo dieron
            SPOTS.add(new Spot(0.0F, 0.0F, 0.55F + 0.2F * hurt.getAmplifier(), clock - 200));
        } else if (hurt == null && burn < 0.01F && glare < 0.01F) {
            SPOTS.clear();
        }
        if (burn > 0.15F && clock - blink > 50 + Math.floorMod(blink * 31, 70)) {
            blink = clock;
        }
        int since = clock - blink;
        wereLids = lids;
        lids = Math.max(Math.min(0.45F, glare * 0.5F), since < 3 ? since / 2.0F : since < 8 ? 1.0F - (since - 2) / 6.0F : 0.0F);
    }

    /** Quema el lugar de la vista donde esta cayendo el sol. */
    private static void expose(LocalPlayer player, float gaze) {
        Vec3 sun = AshenWeather.sun(player.level()), look = player.getViewVector(1.0F), up = player.getUpVector(1.0F), right = look.cross(up);
        double scale = 1.0 / (2.0 * Math.tan(Math.toRadians(Minecraft.getInstance().options.fov().get()) / 2.0) * sun.dot(look));
        float x = (float) (sun.dot(right) * scale), y = (float) (sun.dot(up) * scale);
        for (Spot spot : SPOTS) {
            if (Math.hypot(spot.x - x, spot.y - y) < 0.085) {
                spot.depth = Math.min(1.0F, spot.depth + 0.014F * gaze);
                spot.last = clock;
                return;
            }
        }
        if (SPOTS.size() >= MOST) {
            SPOTS.remove(SPOTS.stream().min(Comparator.comparingDouble(s -> s.depth)).orElseThrow());
        }
        SPOTS.add(new Spot(x, y, 0.12F, clock));
    }

    private static void draw(float partialTick) {
        if (shader == null || burn < 0.01F && glare < 0.01F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float seen = Math.min(1.0F, Math.max(burn * 1.4F, glare * 3.0F));
        shader.safeGetUniform("Burn").set(burn, glare, (clock % 24000 + partialTick) / 20.0F, (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()));
        shader.safeGetUniform("Lids").set(Mth.lerp(partialTick, wereLids, lids));
        for (int i = 0; i < MOST; i++) {
            Spot spot = i < SPOTS.size() ? SPOTS.get(i) : null;
            shader.safeGetUniform("Spot" + i).set(spot == null ? 0.0F : spot.x, spot == null ? 0.0F : spot.y, spot == null ? 0.0F : spot.depth * seen, spot == null ? 0.0F : (clock - spot.last + partialTick) / 20.0F);
        }
        ScreenPass.draw(shader, false);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        event.getGuiGraphics().flush();
        draw(event.getPartialTick());
    }

    /** Con la interfaz escondida no hay evento de interfaz, y tapar la quemadura con F1 seria trampa. */
    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && Minecraft.getInstance().options.hideGui && Minecraft.getInstance().screen == null) {
            draw(event.getPartialTick());
        }
    }
}
