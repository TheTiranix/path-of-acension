// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Como se mueve la rata humana: agachada pierde un 40% de velocidad y no un 70%, arrastrandose casi no pierde (lo que falta, en RatRules) y trepa un 50% mas rapido. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class RatSteps {
    private static final float SNEAK = 0.6F;
    private static final double CLIMB = 0.5;

    private RatSteps() {
    }

    /** Ultimo: para cuando llega, el juego ya achico las teclas al 30%. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !player.isMovingSlowly() || player.isUsingItem() || !RatRules.isRat(player)) {
            return;
        }
        Input input = event.getInput();
        float pushed = Math.max(Math.abs(input.forwardImpulse), Math.abs(input.leftImpulse)), wanted = player.isVisuallyCrawling() ? 1.0F : SNEAK;
        if (pushed > 0.0F && pushed < wanted) {
            input.forwardImpulse *= wanted / pushed;
            input.leftImpulse *= wanted / pushed;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof LocalPlayer player && player.onClimbable() && player.getDeltaMovement().y > 0.05 && RatRules.isRat(player)) {
            player.move(MoverType.SELF, new Vec3(0.0, player.getDeltaMovement().y * CLIMB, 0.0));
        }
    }
}
