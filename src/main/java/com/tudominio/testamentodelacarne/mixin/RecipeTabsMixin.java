// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.compat.jei.CraftingTabs;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JEI pone primero las solapas de la mesa que esta abierta; las de crafteo van siempre de la mesa comun a la de mas nivel (ver CraftingTabs). */
@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeSortUtil", remap = false)
public abstract class RecipeTabsMixin {
    @Inject(method = "sortRecipeCategories", at = @At("RETURN"), cancellable = true, remap = false)
    private static void tcorigenes$tables(CallbackInfoReturnable<List<?>> cir) {
        cir.setReturnValue(CraftingTabs.sort(cir.getReturnValue()));
    }
}
