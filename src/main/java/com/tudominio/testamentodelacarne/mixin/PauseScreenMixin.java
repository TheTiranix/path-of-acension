// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.checkpoint.client.UnsavedWarning;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Antes de salir del mundo, avisa si se va a perder lo hecho desde el ultimo save (ver UnsavedWarning). */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {

    @Inject(method = "m_261092_", at = @At("HEAD"), cancellable = true, remap = false, require = 0) // onDisconnect
    private void testamentodelacarne$warn(CallbackInfo ci) {
        if (UnsavedWarning.stop((PauseScreen) (Object) this)) {
            ci.cancel();
        }
    }
}
