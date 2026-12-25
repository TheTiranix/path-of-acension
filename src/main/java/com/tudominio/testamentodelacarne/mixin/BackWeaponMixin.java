// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Curios Back Slot dibuja el arma con la pose "head" del modelo y le resta el corrimiento que esa pose tiene en los dibujos planos (13 y 7 dieciseisavos). Los
 * modelos en 3D no traen esa pose o traen otra, y el arma quedaba colgada delante de la cara. Con la del marco, que es igual en los planos y centrada en todos,
 * queda siempre en la espalda.
 */
@Pseudo
@Mixin(targets = "com.kermitemperor.curiosbackslot.render.BackWeaponRenderer", remap = false)
public abstract class BackWeaponMixin {
    @Redirect(method = "render", remap = false, at = @At(value = "INVOKE", ordinal = 3, remap = false, target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;"
            + "m_269128_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private void tcorigenes$onTheBack(ItemRenderer renderer, ItemStack stack, ItemDisplayContext head, int light, int overlay, PoseStack pose,
                                      MultiBufferSource buffers, Level level, int seed) {
        pose.translate(0.0F, 13.0F / 16.0F, 7.0F / 16.0F);
        renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, seed);
    }
}
