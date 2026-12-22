// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.hell.BarcaEntity;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quien rema en un bote no puede golpear. En la Barca de Caronte si: hay que perseguirlo peleando. */
@Mixin(LocalPlayer.class)
public abstract class BarcaHandsMixin {
    @Inject(method = "m_108637_", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$freeHands(CallbackInfoReturnable<Boolean> cir) {
        if (((LocalPlayer) (Object) this).getVehicle() instanceof BarcaEntity) {
            cir.setReturnValue(false);
        }
    }
}
