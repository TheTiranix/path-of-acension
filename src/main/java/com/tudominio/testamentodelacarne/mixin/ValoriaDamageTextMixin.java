// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Valoria escribe el total de cada golpe como si fuera un nombre, con su caja gris: ahora ese numero lo muestran nuestros carteles (client.DamagePops). */
@Pseudo
@Mixin(targets = "com.idark.valoria.ClientEvents", remap = false)
public abstract class ValoriaDamageTextMixin {
    @Inject(method = "onEntityRender", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tcorigenes$ours(CallbackInfo ci) {
        ci.cancel();
    }
}
