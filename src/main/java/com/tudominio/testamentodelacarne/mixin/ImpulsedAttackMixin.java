// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.ImpulsedStrike;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El golpe impulsado usa su animacion en vez de la del combo. */
@Pseudo
@Mixin(targets = "net.bettercombat.logic.PlayerAttackHelper", remap = false)
public abstract class ImpulsedAttackMixin {
    @Inject(method = "getCurrentAttack", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void tcorigenes$impulsed(Player player, int combo, CallbackInfoReturnable<Object> info) {
        if (info.getReturnValue() != null && ImpulsedStrike.isStriking(player)) {
            info.setReturnValue(ImpulsedStrike.animated(info.getReturnValue()));
        }
    }
}
