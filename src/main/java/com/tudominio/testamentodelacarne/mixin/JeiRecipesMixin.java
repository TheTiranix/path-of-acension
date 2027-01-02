// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.LoadBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI anota todas las recetas al entrar al mundo, en el hilo de dibujo: entre una y otra se redibuja la barra de carga. */
@Pseudo
@Mixin(targets = "mezz.jei.library.recipes.RecipeManagerInternal", remap = false)
public abstract class JeiRecipesMixin {
    @Inject(method = "addRecipe", at = @At("HEAD"), require = 0, remap = false)
    private void tcorigenes$pulse(CallbackInfoReturnable<Boolean> cir) {
        LoadBar.pulse();
    }
}
