// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La locura ya no manda un bicho a buscarte: la sufre tu propio cuerpo (core.Madness). */
@Pseudo
@Mixin(targets = "croissantnova.sanitydim.entity.InnerEntitySpawner", remap = false)
public abstract class InnerEntityMixin {
    @Inject(method = "trySpawnForPlayer", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tcorigenes$alone(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
