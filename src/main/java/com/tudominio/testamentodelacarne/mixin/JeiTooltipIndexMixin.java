// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.compat.jei.LateTooltips;
import java.util.Map;
import mezz.jei.core.search.PrefixInfo;
import mezz.jei.core.search.PrefixedSearchable;
import mezz.jei.core.search.SearchMode;
import mezz.jei.gui.ingredients.IListElement;
import mezz.jei.gui.ingredients.IListElementInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Para buscar por descripcion, JEI arma al entrar al mundo la de cada objeto (20 mil): la mitad de lo que tardaba en entrar. Esa parte del indice se hace despues, de a poco, ya jugando (LateTooltips). */
@Pseudo
@Mixin(targets = "mezz.jei.gui.search.ElementSearch", remap = false)
public abstract class JeiTooltipIndexMixin {
    @Shadow(remap = false)
    @Final
    private Map<PrefixInfo<IListElementInfo<?>, IListElement<?>>, PrefixedSearchable<IListElementInfo<?>, IListElement<?>>> prefixedSearchables;

    @Redirect(method = "add", at = @At(value = "INVOKE", target = "Lmezz/jei/core/search/PrefixedSearchable;getMode()Lmezz/jei/core/search/SearchMode;"), require = 0, remap = false)
    private SearchMode tcorigenes$later(PrefixedSearchable<IListElementInfo<?>, IListElement<?>> index, IListElementInfo<?> item) {
        SearchMode mode = index.getMode();
        if (mode == SearchMode.DISABLED || !tcorigenes$tooltips(index)) {
            return mode;
        }
        LateTooltips.queue(index, item);
        return SearchMode.DISABLED;
    }

    @Unique
    private boolean tcorigenes$tooltips(PrefixedSearchable<IListElementInfo<?>, IListElement<?>> index) {
        for (Map.Entry<PrefixInfo<IListElementInfo<?>, IListElement<?>>, PrefixedSearchable<IListElementInfo<?>, IListElement<?>>> entry : prefixedSearchables.entrySet()) {
            if (entry.getValue() == index) {
                return entry.getKey().getPrefix() == '#';
            }
        }
        return false;
    }
}
