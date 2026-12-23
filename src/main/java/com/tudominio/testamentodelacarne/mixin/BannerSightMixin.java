// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.client.Sight;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un estandarte tiene varias capas de tela, y un reino tiene decenas: los tapados por una pared no se dibujan (ver Sight). */
@Mixin(BannerRenderer.class)
public abstract class BannerSightMixin {
    @Inject(method = "m_6922_(Lnet/minecraft/world/level/block/entity/BannerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0) // render
    private void testamentodelacarne$hidden(BannerBlockEntity banner, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!Sight.isVisible(banner, Sight.eye())) {
            ci.cancel();
        }
    }
}
