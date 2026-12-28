// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.effect.ModEffects;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El efecto Incansable, sobre todo lo que gasta estamina de ParCool. */
@Pseudo
@Mixin(targets = "com.alrex.parcool.common.capability.stamina.ParCoolStamina", remap = false)
public abstract class TirelessMixin {
    @Shadow
    @Final
    private Player player;
    @Unique
    private boolean tcorigenes$eased;

    @Shadow
    public abstract void consume(int amount);

    @Inject(method = "consume", at = @At("HEAD"), cancellable = true, remap = false)
    private void tcorigenes$tireless(int amount, CallbackInfo ci) {
        if (tcorigenes$eased || player == null) {
            return;
        }
        int left = ModEffects.effort(player, amount);
        if (left != amount) {
            ci.cancel();
            if (left > 0) {
                tcorigenes$eased = true;
                consume(left);
                tcorigenes$eased = false;
            }
        }
    }
}
