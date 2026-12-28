// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La tormenta de arena de Ashen Realm para el que la sufre: lo empuja, lo levanta, le tapa la vista y le silba en los oidos. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class AshenWind {
    /** La fuerza del viento y la tormenta, suavizadas, y hacia donde van las particulas. */
    private static float wind, storm;
    private static Vec3 way = new Vec3(1, 0, 0.35);
    private static Howl howl;

    private AshenWind() {
    }

    static float felt() {
        return storm;
    }

    /** Lo que se mueve la arena por tick, en veces lo de un dia calmo. */
    static Vec3 carry() {
        return way.scale(1.0 + 5.0 * wind);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        if (level == null || player == null || level.dimension() != AshenWeather.ASHEN) {
            wind = storm = 0.0F;
            return;
        }
        double open = AshenWeather.exposure(player);
        wind = Mth.lerp(0.2F, wind, AshenWeather.wind(level));
        storm = Mth.lerp(0.05F, storm, AshenWeather.storm(level) * (open > 0.0 ? 1.0F : 0.25F));
        way = AshenWeather.way(level);
        if (wind * open > 0.05 && (howl == null || howl.isStopped())) {
            mc.getSoundManager().play(howl = new Howl());
        }
        push(level, player);
    }

    private static void push(ClientLevel level, LocalPlayer player) {
        if (player.getAbilities().flying || player.isSpectator() || player.isPassenger() || player.isInWater()) {
            return;
        }
        double push = AshenWeather.push(player);
        if (push < 0.05) {
            return;
        }
        Vec3 move = player.getDeltaMovement().add(way.scale(0.05 * push));
        if (push > AshenWeather.LIFTS) {
            double hard = (push - AshenWeather.LIFTS) / (1.0 - AshenWeather.LIFTS), high = player.getY() - level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
            double rise = (0.16 + 0.30 * hard) * Mth.clamp(1.0 - high / (4.0 + 8.0 * hard), -0.2, 1.0);
            move = new Vec3(move.x, Math.max(move.y, Math.min(rise, move.y + 0.14)), move.z);
        } else if (push > 0.3 && !player.onGround() && move.y < -0.10) {
            move = new Vec3(move.x, Math.max(move.y, -0.10), move.z); // entre rafagas lo sostiene: sigue de viaje en vez de caer y frenarse
        }
        if (push > 1.0) { // la extrema lo revolea como a una hoja
            double turn = player.tickCount * 0.21;
            move = move.add(way.z * 0.09 * Math.sin(turn), 0.05 * Math.sin(turn * 1.7), -way.x * 0.09 * Math.sin(turn));
        }
        player.setDeltaMovement(move);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (storm > 0.02F && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN && event.getType() == FogType.NONE) {
            float far = Mth.lerp(Mth.sqrt(Math.min(1.0F, storm)), event.getFarPlaneDistance(), storm > 1.0F ? 18.0F : 26.0F);
            event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * 0.1F));
            event.setFarPlaneDistance(far);
            event.setCanceled(true); // asi se aplica lo de arriba
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != AshenWeather.ASHEN || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        // la vision nocturna lleva la niebla al brillo maximo, y de noche lo que esta lejos quedaba violeta contra un cielo oscuro
        float most = Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue())), dim = Math.min(1.0F, Mth.lerp(RealmSky.day(level, (float) event.getPartialTick()), 0.24F, 1.0F) / Math.max(most, 0.001F));
        event.setRed(event.getRed() * dim);
        event.setGreen(event.getGreen() * dim);
        event.setBlue(event.getBlue() * dim);
        if (storm > 0.02F) {
            float k = Math.min(1.0F, storm * 1.4F), light = Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue())); // de noche la arena tambien es oscura
            event.setRed(Mth.lerp(k, event.getRed(), 0.80F * light));
            event.setGreen(Mth.lerp(k, event.getGreen(), 0.60F * light));
            event.setBlue(Mth.lerp(k, event.getBlue(), 0.38F * light));
        }
    }

    /** Cuanto tapa la arena lo que hay en el cielo. */
    static float veil() {
        return Math.min(1.0F, storm * 1.5F);
    }

    /** El silbido, que sigue a las rafagas. */
    private static final class Howl extends AbstractTickableSoundInstance {
        Howl() {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            volume = 0.02F;
        }

        @Override
        public void tick() {
            LocalPlayer player = Minecraft.getInstance().player;
            float goal = player == null ? 0.0F : wind * (float) Math.max(0.2, AshenWeather.exposure(player));
            volume = Mth.lerp(0.12F, volume, 0.9F * goal);
            pitch = 0.7F + 0.5F * goal;
            if (player == null || player.level().dimension() != AshenWeather.ASHEN || volume < 0.004F) {
                stop();
            }
        }
    }
}
