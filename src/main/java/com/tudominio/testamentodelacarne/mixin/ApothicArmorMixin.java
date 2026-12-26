// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apothic Attributes desvía los golpes a su propia cuenta, a / (a + armadura), que protege menos cuanto más fuerte es el golpe. La perforación de armadura, y la dureza
 * que la resiste, se aplican antes y siguen igual.
 */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.attributeslib.api.ALCombatRules", remap = false)
public abstract class ApothicArmorMixin {
    @Inject(method = "getArmorDamageReduction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void testamentodelacarne$fixedArmor(float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ArmorFormula.taken(armor));
    }
}
