// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.checkpoint.client.PreloadCheckpoint;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Un mundo con saves de cama pregunta cual cargar antes de abrirse, y asi carga una sola vez (ver PreloadCheckpoint). */
@Mixin(value = WorldOpenFlows.class, remap = false)
public abstract class WorldOpenMixin {
    @Inject(method = "m_233133_", at = @At("HEAD"), cancellable = true, remap = false) // loadLevel
    private void tcorigenes$pickFirst(Screen parent, String levelId, CallbackInfo ci) {
        if (PreloadCheckpoint.asks(parent, levelId)) {
            ci.cancel();
        }
    }
}
