// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eldritch Blast: cada rayo hace 3 de daño (hacia 15) antes de los bonos de poder. La espera, en SpellCooldownMixin. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.spells.eldritch.EldritchBlastSpell", remap = false)
public abstract class EldritchBlastMixin {
    @Inject(method = "getDamage", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$three(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(cir.getReturnValue() * 3.0F / 15.0F);
    }
}
