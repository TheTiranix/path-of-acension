// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.DayClock;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La hora del Overworld no avanza en todos los ticks (ver DayClock). Lo unico que falta en tickTime cuando llega aca es sumar uno a la hora. */
@Mixin(ServerLevel.class)
public abstract class ServerClockMixin {
    @Inject(method = "m_8809_", remap = false, cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;m_8615_(J)V", remap = false)) // tickTime
    private void tcorigenes$pace(CallbackInfo info) {
        if (!DayClock.advances((ServerLevel) (Object) this)) {
            info.cancel();
        }
    }
}
