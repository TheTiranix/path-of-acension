// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.client.RaceRenderEvents;
import com.tcorigenes.tcorigenes.client.RatPose;
import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La rata humana es chica, pero la espada que lleva no. En cuatro patas no se ve: las manos van en el suelo. */
@Mixin(ItemInHandLayer.class)
public abstract class RatHandMixin {
    @Inject(method = "m_117184_", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;m_269530_(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"),
            remap = false, require = 0, cancellable = true)
    private void testamentodelacarne$ownSize(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity instanceof Player player && RatRules.isRat(player)) {
            if (RatPose.isDown(player)) {
                pose.popPose(); // el juego ya la habia guardado
                ci.cancel();
                return;
            }
            RaceRenderEvents.ratHand(pose);
        }
    }
}
