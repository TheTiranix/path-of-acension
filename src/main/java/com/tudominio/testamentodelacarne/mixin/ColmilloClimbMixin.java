// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.hell.ColmilloItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Con el Colmillo de Cerbero en la mano toda pared es una escalera (LivingEntity.onClimbable). */
@Mixin(LivingEntity.class)
public abstract class ColmilloClimbMixin {
    @Inject(method = "m_6147_", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$climb(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (Object) this instanceof Player player && ColmilloItem.clings(player)) {
            cir.setReturnValue(true);
        }
    }
}
