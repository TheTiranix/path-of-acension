// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Las esperas que no son las del mod, en ticks. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.AbstractSpell", remap = false)
public abstract class SpellCooldownMixin {
    private static final Map<String, Integer> OWN = Map.of("irons_spellbooks:eldritch_blast", 20 * 20);

    @Shadow(remap = false)
    public abstract String getSpellId();

    @Inject(method = "getSpellCooldown", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$own(CallbackInfoReturnable<Integer> cir) {
        Integer own = OWN.get(getSpellId());
        if (own != null) {
            cir.setReturnValue(own);
        }
    }
}
