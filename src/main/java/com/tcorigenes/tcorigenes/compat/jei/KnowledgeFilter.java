// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import com.tcorigenes.tcorigenes.client.ClientKnowledge;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

/** JEI muestra solo lo que el jugador conoce: ni los objetos en la lista ni las recetas de lo que todavia no aprendio. */
public final class KnowledgeFilter {
    private record Known<T extends Recipe<?>>(RecipeType<T> type, T recipe) {
    }

    @Nullable
    private static IJeiRuntime runtime;
    private static final Map<Item, List<ItemStack>> STACKS = new IdentityHashMap<>();
    private static final Map<Item, List<Known<?>>> RECIPES = new IdentityHashMap<>();
    /** Los que estan escondidos ahora. */
    private static final Set<Item> HIDDEN = Collections.newSetFromMap(new IdentityHashMap<>()), MUTE = Collections.newSetFromMap(new IdentityHashMap<>());

    private KnowledgeFilter() {
    }

    /** gated: las recetas que ya estan escondidas en la mesa comun por ser de otra mesa. */
    static void start(@Nullable IJeiRuntime now, Set<Recipe<?>> gated) {
        runtime = now;
        STACKS.clear();
        RECIPES.clear();
        HIDDEN.clear();
        MUTE.clear();
        if (now == null) {
            return;
        }
        for (ItemStack stack : now.getIngredientManager().getAllItemStacks()) {
            STACKS.computeIfAbsent(stack.getItem(), k -> new ArrayList<>()).add(stack);
        }
        index(RecipeTypes.CRAFTING, gated);
        index(RecipeTypes.SMITHING, gated);
        index(ModJeiPlugin.TIER2_CRAFTING, Set.of());
        index(ModJeiPlugin.TIER3_CRAFTING, Set.of());
        index(ModJeiPlugin.CELESTIAL_CRAFTING, Set.of());
        ClientKnowledge.refresh();
    }

    private static <T extends Recipe<?>> void index(RecipeType<T> type, Set<Recipe<?>> gated) {
        RegistryAccess access = Minecraft.getInstance().level.registryAccess();
        runtime.getRecipeManager().createRecipeLookup(type).includeHidden().get().forEach(recipe -> {
            if (gated.contains(recipe)) {
                return;
            }
            try {
                RECIPES.computeIfAbsent(recipe.getResultItem(access).getItem(), k -> new ArrayList<>()).add(new Known<>(type, recipe));
            } catch (RuntimeException e) {
                return; // recetas especiales que no saben decir su resultado sin contexto
            }
        });
    }

    /** false: JEI todavia no arranco. */
    public static boolean apply() {
        if (runtime == null) {
            return false;
        }
        List<ItemStack> add = new ArrayList<>(), remove = new ArrayList<>();
        STACKS.forEach((item, stacks) -> {
            if (ClientKnowledge.shows(item)) {
                if (HIDDEN.remove(item)) {
                    add.addAll(stacks);
                }
            } else if (HIDDEN.add(item)) {
                remove.addAll(stacks);
            }
        });
        if (!remove.isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, remove);
        }
        if (!add.isEmpty()) {
            runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, add);
        }
        Map<RecipeType<?>, List<Recipe<?>>> show = new IdentityHashMap<>(), hide = new IdentityHashMap<>();
        RECIPES.forEach((item, recipes) -> {
            boolean known = ClientKnowledge.knows(item);
            if (known ? MUTE.remove(item) : MUTE.add(item)) {
                recipes.forEach(r -> (known ? show : hide).computeIfAbsent(r.type(), k -> new ArrayList<>()).add(r.recipe()));
            }
        });
        show.forEach((type, recipes) -> toggle(type, recipes, true));
        hide.forEach((type, recipes) -> toggle(type, recipes, false));
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void toggle(RecipeType type, List recipes, boolean show) {
        if (show) {
            runtime.getRecipeManager().unhideRecipes(type, recipes);
        } else {
            runtime.getRecipeManager().hideRecipes(type, recipes);
        }
    }
}
