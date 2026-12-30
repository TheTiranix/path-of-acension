// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La plegaria del Devoto en primera persona: guarda lo que tenga en la mano y sube las dos palmas juntas, que se mecen apenas mientras reza (de afuera: PlayerRacialPoseMixin). */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class PrayingHands {
    /** Donde quedan las palmas, y cuanto se abren los codos. */
    private static final float ASIDE = 0.07F, TOP = -0.17F, FAR = -0.80F, ELBOWS = 12.0F;
    /** Del hombro del modelo a la punta de los dedos, y del medio del cuerpo al brazo. */
    private static final float ARM = 0.75F, SHOULDER = 0.375F;

    private PrayingHands() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !ClientRacialState.isPraying(player.getId())) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible() || !(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        float in = ClientRacialState.joined(player.getId()), eased = in * in * (3.0F - 2.0F * in);
        float sway = Mth.sin((player.tickCount + event.getPartialTick()) * 0.12F) * 0.012F;
        PoseStack pose = event.getPoseStack();
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * (ASIDE + (1.0F - eased) * 0.45F), TOP + sway - (1.0F - eased) * 0.9F, FAR);
            pose.mulPose(Axis.XP.rotationDegrees(-14.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(side * ELBOWS));
            pose.translate(side * SHOULDER, -ARM, 0.0F);
            if (side > 0) {
                renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
            }
            pose.popPose();
        }
    }
}
