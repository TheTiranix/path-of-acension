// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.AutomataSkin;
import com.tcorigenes.tcorigenes.client.ClientRaceData;
import com.tcorigenes.tcorigenes.core.Race;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El Autómata es gris de la cabeza a los pies, tambien la mano en primera persona. */
@Mixin(AbstractClientPlayer.class)
public abstract class AutomataSkinMixin {
    @Inject(method = "m_108560_", at = @At("RETURN"), cancellable = true, remap = false)
    private void testamentodelacarne$grey(CallbackInfoReturnable<ResourceLocation> cir) {
        if (ClientRaceData.get(((AbstractClientPlayer) (Object) this).getUUID()) == Race.AUTOMATA) {
            cir.setReturnValue(AutomataSkin.of(cir.getReturnValue()));
        }
    }
}
