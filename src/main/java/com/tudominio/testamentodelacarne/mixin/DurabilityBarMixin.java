// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.DurabilityView;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La barra de durabilidad del mod en lugar de la de Minecraft (ver DurabilityView). Las de energia de otros mods siguen igual. */
@Mixin(GuiGraphics.class)
public abstract class DurabilityBarMixin {
    @Redirect(method = "m_280302_", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150947_()Z", remap = false)) // isBarVisible
    private boolean tcorigenes$noVanillaBar(ItemStack stack) {
        return !stack.isDamageableItem() && stack.isBarVisible();
    }

    @Inject(method = "m_280302_", remap = false, at = @At("HEAD")) // renderItemDecorations
    private void tcorigenes$bar(Font font, ItemStack stack, int x, int y, String count, CallbackInfo info) {
        if (stack.isDamageableItem()) {
            DurabilityView.bar((GuiGraphics) (Object) this, stack, x, y);
        }
    }
}
