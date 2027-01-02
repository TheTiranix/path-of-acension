// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.MeatChunks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Butcher's Delight deja una vaca muerta por cualquier animal que herede de la vaca: a esos les toca su propio trozo de carne. */
@Pseudo
@Mixin(targets = "net.mcreator.butchersdelight.procedures.CustomDropsProcedure", remap = false)
public abstract class ButcherBodiesMixin {
    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true)
    private static void tcorigenes$ownMeat(LivingDeathEvent event, CallbackInfo ci) {
        if (event != null && MeatChunks.leaves(event.getEntity())) {
            ci.cancel();
        }
    }
}
