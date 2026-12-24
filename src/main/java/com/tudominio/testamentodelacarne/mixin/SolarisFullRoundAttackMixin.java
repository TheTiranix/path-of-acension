// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El giro de Solaris ya no arrastra al jugador en circulos: camina por donde quiere mientras gira (ver SolarisAttackMixin). */
@Mixin(targets = "com.aqutheseal.celestisynth.common.attack.solaris.SolarisFullRoundAttack", remap = false)
public abstract class SolarisFullRoundAttackMixin {

    @Inject(method = "movePlayerInCircularMotion", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$walkFreely(Player player, int tick, boolean isRight, CallbackInfo ci) {
        ci.cancel();
    }
}
