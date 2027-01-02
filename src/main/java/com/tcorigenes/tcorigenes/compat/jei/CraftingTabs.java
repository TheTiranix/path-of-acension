// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

/** El orden de las solapas de crafteo de JEI: la mesa comun, la de nivel 2, la de nivel 3 y las de mas arriba, todas juntas donde estaba la primera de ellas. */
public final class CraftingTabs {
    private static final List<RecipeType<?>> ORDER = List.of(RecipeTypes.CRAFTING, ModJeiPlugin.TIER2_CRAFTING, ModJeiPlugin.TIER3_CRAFTING, ModJeiPlugin.TIER4_CRAFTING, ModJeiPlugin.CELESTIAL_CRAFTING);

    private CraftingTabs() {
    }

    public static List<?> sort(List<?> tabs) {
        List<Object> tables = new ArrayList<>(), all = new ArrayList<>(tabs);
        int first = -1;
        for (RecipeType<?> type : ORDER) {
            for (int i = 0; i < tabs.size(); i++) {
                if (((IRecipeCategory<?>) tabs.get(i)).getRecipeType().equals(type)) {
                    tables.add(tabs.get(i));
                    first = first < 0 ? i : Math.min(first, i);
                }
            }
        }
        if (tables.size() < 2) {
            return tabs;
        }
        all.removeAll(tables);
        all.addAll(Math.min(first, all.size()), tables);
        return all;
    }
}
