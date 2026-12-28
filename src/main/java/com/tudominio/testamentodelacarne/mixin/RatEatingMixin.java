// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.hell.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La rata humana no mastica: roe. */
@Mixin(LivingEntity.class)
public abstract class RatEatingMixin {
    @Inject(method = "m_7866_", at = @At("HEAD"), cancellable = true, remap = false)
    private void testamentodelacarne$gnaw(ItemStack stack, CallbackInfoReturnable<SoundEvent> cir) {
        if ((Object) this instanceof Player player && RatRules.isRat(player)) {
            cir.setReturnValue(ModSounds.RAT_EAT.get());
        }
    }
}
