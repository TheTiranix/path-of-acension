// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.LoadBar;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Mientras se leen los datos del mundo Minecraft espera con la pantalla quieta: que la barra siga andando. */
@Mixin(value = WorldOpenFlows.class, remap = false)
public abstract class WorldDataWaitMixin {
    @Redirect(method = "m_246486_", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;m_18701_(Ljava/util/function/BooleanSupplier;)V"), require = 0)
    private void tcorigenes$wait(Minecraft mc, BooleanSupplier done) {
        mc.managedBlock(() -> {
            LoadBar.pulse();
            return done.getAsBoolean();
        });
    }
}
