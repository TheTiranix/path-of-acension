// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** En primera persona, la mano del que tironea de un soporte de armadura: se estira hacia la pieza y vuelve de golpe (de afuera: PlayerRacialPoseMixin). */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class PullingHands {
    private PullingHands() {
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && ClientRacialState.isPulling(player.getId())) {
            float pull = ClientRacialState.pull(player.tickCount + event.getPartialTick());
            event.getPoseStack().translate(0.0, 0.10 + 0.05 * pull, -0.55 + 0.50 * pull);
            event.getPoseStack().mulPose(Axis.XP.rotationDegrees(-6.0F + 16.0F * pull));
        }
    }
}
