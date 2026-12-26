// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import net.minecraft.world.damagesource.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La protección fija de {@link ArmorFormula} en la cuenta de Minecraft. Los golpes comunes no pasan por acá si está Apothic Attributes: ver ApothicArmorMixin. */
@Mixin(CombatRules.class)
public abstract class CombatRulesMixin {

    @Inject(method = "m_19272_", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void testamentodelacarne$fixedArmor(float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(damage * ArmorFormula.taken(armor));
    }
}
