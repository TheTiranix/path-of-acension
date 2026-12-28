// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.PlateArmor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La armadura de dark metal de Born in Chaos, con el modelo simple de placas (ver client.PlateArmor). */
@Pseudo
@Mixin(targets = {"net.mcreator.borninchaosv.item.DarkMetalArmorItem$Helmet", "net.mcreator.borninchaosv.item.DarkMetalArmorItem$Chestplate", "net.mcreator.borninchaosv.item.DarkMetalArmorItem$Boots"}, remap = false)
public abstract class DarkMetalTextureMixin {
    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true, remap = false)
    private void testamentodelacarne$plates(ItemStack stack, Entity entity, EquipmentSlot slot, String type, CallbackInfoReturnable<String> cir) {
        if (PlateArmor.replacesDarkMetal()) {
            cir.setReturnValue(PlateArmor.DARK_METAL_TEXTURE);
        }
    }
}
