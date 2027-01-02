// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import com.tcorigenes.tcorigenes.weapon.Defense;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apothic Attributes desvía los golpes a su propia cuenta, a / (a + armadura), que protege menos cuanto más fuerte es el golpe. La reemplaza entera la de {@link Defense}. */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.attributeslib.api.ALCombatRules", remap = false)
public abstract class ApothicArmorMixin {
    @Inject(method = "getDamageAfterArmor", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tcorigenes$defend(LivingEntity target, DamageSource source, float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(Defense.after(target, source, damage));
    }

    @Inject(method = "getArmorDamageReduction", at = @At("HEAD"), cancellable = true, remap = false)
    private static void testamentodelacarne$fixedArmor(float damage, float armor, float toughness, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ArmorFormula.taken(armor));
    }
}
