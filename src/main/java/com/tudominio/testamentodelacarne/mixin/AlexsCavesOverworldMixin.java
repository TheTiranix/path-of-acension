// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Los biomas de Alex's Caves no reemplazan mas a las cuevas de ningun mundo: solo estan en Primal Caves, que los pone en su propia lista. Por esta condicion pasan los
 * dos caminos que usa ese mod para meterlos (el evento de Citadel y su mixin de MultiNoiseBiomeSource).
 */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.config.BiomeGenerationNoiseCondition", remap = false)
public abstract class AlexsCavesOverworldMixin {
    @Inject(method = "test*", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$onlyInPrimalCaves(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
