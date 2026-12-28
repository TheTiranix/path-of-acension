// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.weapon.ArmorDurability;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Las armaduras y herramientas de Mekanism y de Ice and Fire, y el guantelete de Mowzie's Mobs, sacan los usos de su propia configuracion y no miran los del item: aca usan los que les puso ArmorDurability. */
@Pseudo
@Mixin(targets = {"mekanism.tools.common.item.ItemMekanismArmor", "mekanism.tools.common.item.ItemMekanismSword", "mekanism.tools.common.item.ItemMekanismAxe",
        "mekanism.tools.common.item.ItemMekanismPickaxe", "mekanism.tools.common.item.ItemMekanismShovel", "mekanism.tools.common.item.ItemMekanismHoe",
        "mekanism.tools.common.item.ItemMekanismPaxel", "com.github.alexthe666.iceandfire.item.ItemDragonsteelArmor", "com.github.alexthe666.iceandfire.item.ItemModSword",
        "com.github.alexthe666.iceandfire.item.ItemModAxe", "com.github.alexthe666.iceandfire.item.ItemModPickaxe", "com.github.alexthe666.iceandfire.item.ItemModShovel",
        "com.github.alexthe666.iceandfire.item.ItemModHoe", "com.bobmowzie.mowziesmobs.server.item.ItemEarthrendGauntlet"}, remap = false)
public abstract class OwnUsesMixin {
    @Inject(method = "getMaxDamage", at = @At("HEAD"), cancellable = true, remap = false)
    private void tcorigenes$ourUses(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        Integer uses = ArmorDurability.CHANGED.get((Item) (Object) this);
        if (uses != null) {
            cir.setReturnValue(uses);
        }
    }
}
