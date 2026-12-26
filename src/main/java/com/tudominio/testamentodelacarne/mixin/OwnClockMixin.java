// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.DayClock;
import net.minecraft.world.level.storage.DerivedLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Las dimensiones que no son el Overworld leian la hora de el y no la podian cambiar: ahora llevan la suya (ver DayClock). */
@Mixin(DerivedLevelData.class)
public abstract class OwnClockMixin implements DayClock.Own {
    @Unique
    private boolean tcorigenes$own;
    @Unique
    private long tcorigenes$time;

    @Override
    public void tcorigenes$start(long time) {
        tcorigenes$own = true;
        tcorigenes$time = time;
    }

    @Inject(method = "m_6792_", remap = false, at = @At("HEAD"), cancellable = true) // getDayTime
    private void tcorigenes$read(CallbackInfoReturnable<Long> info) {
        if (tcorigenes$own) {
            info.setReturnValue(tcorigenes$time);
        }
    }

    @Inject(method = "m_6247_", remap = false, at = @At("HEAD")) // setDayTime
    private void tcorigenes$write(long time, CallbackInfo info) {
        tcorigenes$time = time;
    }
}
