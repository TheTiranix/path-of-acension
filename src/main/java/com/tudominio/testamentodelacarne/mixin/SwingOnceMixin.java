// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.HitTiming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El golem, el hoglin y otros avisan la animacion al pegar: con el golpe que ya la mostro no se avisa otra vez (ver HitTiming). */
@Mixin(ServerLevel.class)
public abstract class SwingOnceMixin {
    private static final byte ATTACKS = 4;

    @Inject(method = "m_7605_", at = @At("HEAD"), cancellable = true, remap = false) // broadcastEntityEvent
    private void tcorigenes$once(Entity entity, byte event, CallbackInfo ci) {
        if (event == ATTACKS && HitTiming.isLanding(entity)) {
            ci.cancel();
        }
    }
}
