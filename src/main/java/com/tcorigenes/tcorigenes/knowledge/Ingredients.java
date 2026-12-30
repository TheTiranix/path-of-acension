// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import com.tudominio.testamentodelacarne.crafting.ModCrafting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Con que esta hecho un objeto. */
public final class Ingredients {
    private Ingredients() {
    }

    /** La receta que se muestra: la de una mesa y, si no hay, la de herreria. */
    @Nullable
    public static Recipe<?> recipe(Level level, Item item) {
        var manager = level.getRecipeManager();
        Stream<Recipe<?>> all = Stream.of(manager.getAllRecipesFor(RecipeType.CRAFTING), manager.getAllRecipesFor(ModCrafting.TIER3_TYPE.get()), manager.getAllRecipesFor(RecipeType.SMITHING)).flatMap(List::stream);
        return all.filter(recipe -> !recipe.isSpecial() && recipe.getResultItem(level.registryAccess()).is(item)).findFirst().orElse(null);
    }

    /** Los ingredientes de esa receta, sin repetir. */
    public static List<Ingredient> distinct(Level level, Item item) {
        Recipe<?> recipe = recipe(level, item);
        Map<Item, Ingredient> parts = new LinkedHashMap<>();
        if (recipe != null) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.getItems().length > 0) {
                    parts.putIfAbsent(ingredient.getItems()[0].getItem(), ingredient);
                }
            }
        }
        return List.copyOf(parts.values());
    }

    /** "3x Lingote de hierro", una linea por ingrediente. */
    public static List<Component> of(Level level, Item item) {
        Recipe<?> recipe = recipe(level, item);
        if (recipe == null) {
            return List.of();
        }
        Map<Item, Integer> count = new LinkedHashMap<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length > 0) {
                count.merge(options[0].getItem(), 1, Integer::sum);
            }
        }
        return count.entrySet().stream().<Component>map(e -> Component.literal("  " + e.getValue() + "x ").append(new ItemStack(e.getKey()).getHoverName()).withStyle(ChatFormatting.GRAY)).toList();
    }
}
