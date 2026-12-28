// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tudominio.elementaldamage.ElementalDamageIndicator;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El maniqui de Valoria no pasa por los eventos de daño de Forge: sin esto, sin el texto de Valoria (ver ValoriaDamageTextMixin) no mostraba ningun numero. */
@Pseudo
@Mixin(targets = "com.idark.valoria.registries.entity.living.decoration.MannequinEntity", remap = false)
public abstract class ValoriaMannequinMixin {
    @Inject(method = "m_6469_", at = @At("RETURN"), remap = false, require = 0)
    private void tcorigenes$number(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            source.typeHolder().unwrapKey().ifPresent(type -> ElementalDamageIndicator.show((LivingEntity) (Object) this, type, amount));
        }
    }
}
