// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La mesa de herreria no pregunta quien la usa: lo que no se sabe hacer no sale. Los adornos no cuentan, porque el objeto es el mismo. */
@Mixin(SmithingMenu.class)
public abstract class KnownSmithingMixin extends ItemCombinerMenu {
    private KnownSmithingMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Inject(method = "m_6640_", at = @At("TAIL"), remap = false)
    private void testamentodelacarne$known(CallbackInfo ci) {
        ItemStack made = this.resultSlots.getItem(0);
        if (!made.isEmpty() && !this.inputSlots.getItem(SmithingMenu.BASE_SLOT).is(made.getItem()) && this.player instanceof ServerPlayer crafter && !Knowledge.mayCraft(crafter, made.getItem())) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }
}
