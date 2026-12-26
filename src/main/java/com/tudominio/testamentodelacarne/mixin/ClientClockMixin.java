// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.DayClock;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El cliente lleva la hora por su cuenta entre un aviso y otro del servidor: tiene que ir al mismo paso, o el sol salta (ver DayClock). */
@Mixin(ClientLevel.class)
public abstract class ClientClockMixin {
    @Inject(method = "m_104826_", remap = false, cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;m_104746_(J)V", remap = false)) // tickTime
    private void tcorigenes$pace(CallbackInfo info) {
        if (!DayClock.advances((ClientLevel) (Object) this)) {
            info.cancel();
        }
    }
}
