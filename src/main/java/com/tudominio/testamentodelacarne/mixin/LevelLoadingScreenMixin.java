// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sin el porcentaje ni el cuadrado de chunks: en su lugar va la barra de LoadBar. */
@Mixin(value = LevelLoadingScreen.class, remap = false)
public abstract class LevelLoadingScreenMixin {
    @Redirect(method = "m_88315_", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;m_96149_(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/server/level/progress/StoringChunkProgressListener;IIII)V"), require = 0)
    private void tcorigenes$noSquare(GuiGraphics g, StoringChunkProgressListener progress, int x, int y, int cell, int gap) {
    }

    @Redirect(method = "m_88315_", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280137_(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"), require = 0)
    private void tcorigenes$noPercent(GuiGraphics g, Font font, String text, int x, int y, int color) {
    }
}
