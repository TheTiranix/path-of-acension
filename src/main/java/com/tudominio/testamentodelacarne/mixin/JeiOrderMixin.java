// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.recipe.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Al ver como se hace un objeto, las recetas de las mesas de nivel 2 y 3 van primero, tenga lo que tenga el archivo de orden de JEI. */
@Pseudo
@Mixin(targets = "mezz.jei.common.config.sorting.MappedSortingConfig", remap = false)
public abstract class JeiOrderMixin {
    private static final List<String> FIRST = List.of("tcorigenes:tier3_crafting", "tcorigenes:tier2_crafting");

    @Inject(method = "getComparator(Ljava/util/Collection;)Ljava/util/Comparator;", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$tablesFirst(Collection<?> values, CallbackInfoReturnable<Comparator<Object>> cir) {
        cir.setReturnValue(Comparator.<Object>comparingInt(value -> value instanceof RecipeType<?> type ? -FIRST.indexOf(type.getUid().toString()) - 1 : 0).thenComparing(cir.getReturnValue()));
    }
}
