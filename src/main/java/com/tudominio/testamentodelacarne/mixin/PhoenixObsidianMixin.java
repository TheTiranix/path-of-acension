// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * La armadura phoenix del Aether ya no se vuelve obsidiana en el agua. La mecanica queda guardada, apagada: el que la hace es PhoenixArmor.damageArmor del Aether, y
 * con ENABLED en true vuelve tal cual (habria que sacar tambien la armadura de obsidiana de RemovedItems).
 */
@Mixin(targets = "com.aetherteam.aether.event.listeners.abilities.ArmorAbilityListener", remap = false)
public abstract class PhoenixObsidianMixin {
    private static final boolean ENABLED = false;

    @Redirect(method = "onEntityUpdate", at = @At(value = "INVOKE",
            target = "Lcom/aetherteam/aether/item/combat/abilities/armor/PhoenixArmor;damageArmor(Lnet/minecraft/world/entity/LivingEntity;)V"), remap = false, require = 0)
    private static void testamentodelacarne$staysPhoenix(LivingEntity wearer) {
        if (ENABLED) {
            com.aetherteam.aether.item.combat.abilities.armor.PhoenixArmor.damageArmor(wearer);
        }
    }
}
