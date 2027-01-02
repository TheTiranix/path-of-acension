// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.BedScene;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** El texto de los sueños de Ethereal Dreamscape tapaba la animacion de acostarse: espera a que termine. Y a cuantas noches les toca lo decide BedScene, sin el cartel de "no soñaste nada". */
@Pseudo
@Mixin(targets = "com.valheimsleep.DreamOverlayHandler", remap = false)
public abstract class DreamMixin {
    @Redirect(method = "onClientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;m_5803_()Z", remap = false), remap = false, require = 0)
    private static boolean tcorigenes$wait(LocalPlayer player) {
        return BedScene.dreams(player);
    }

    @Redirect(method = "onClientTick", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D"), remap = false, require = 0)
    private static double tcorigenes$always() {
        return 0.0;
    }
}
