// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.Unhorsed;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La caida de la montura (core/Unhorsed): el cuerpo queda tirado un momento, y al que se cayo le da vueltas la camara. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class Tumble {
    private static final Map<Player, Integer> DOWN = new WeakHashMap<>();

    private Tumble() {
    }

    public static void start(int id) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(id) instanceof Player player) {
            DOWN.put(player, player.tickCount);
            player.setForcedPose(Pose.SWIMMING);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Integer since = event.phase == TickEvent.Phase.END && event.player.level().isClientSide() ? DOWN.get(event.player) : null;
        if (since != null && (event.player.tickCount - since > Unhorsed.DOWN || event.player.isDeadOrDying())) {
            DOWN.remove(event.player);
            event.player.setForcedPose(null);
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Player player = Minecraft.getInstance().player;
        Integer since = player == null || DOWN.isEmpty() ? null : DOWN.get(player);
        if (since != null) {
            float t = Mth.clamp((player.tickCount - since + (float) event.getPartialTick()) / Unhorsed.DOWN, 0.0F, 1.0F), fade = (1.0F - t) * (1.0F - t);
            event.setRoll(event.getRoll() + 34.0F * fade * Mth.sin(t * 9.0F + 0.6F));
            event.setPitch(event.getPitch() + 16.0F * fade * Mth.sin(t * 13.0F));
        }
    }
}
