// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.compat.GasMask;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** El filtro, lo que se ve por la mascara y lo que aguanta cerca del fuego: que la encuentre en Curios (ver GasMask). */
@Pseudo
@Mixin(targets = {"net.pixelbank.burnt.procedures.GasMaskOnProcedure", "net.pixelbank.burnt.procedures.GasMaskOverlayDisplayProcedure",
        "net.pixelbank.burnt.procedures.GasMaskArmorHelmetTickEventProcedure"}, remap = false)
public abstract class GasMaskWornMixin {
    @Redirect(method = "execute*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_6844_(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;", remap = false), remap = false)
    private static ItemStack tcorigenes$inCurios(LivingEntity entity, EquipmentSlot slot) {
        return GasMask.seen(entity, slot);
    }
}
