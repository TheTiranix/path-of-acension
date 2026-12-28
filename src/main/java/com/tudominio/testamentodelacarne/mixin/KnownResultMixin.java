// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.RecipeHolder;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** Toda mesa que hace recetas avisa que receta va a usar antes de mostrar el resultado: si el jugador no la sabe, no hay resultado (ver knowledge.Knowledge). */
@Mixin(ResultContainer.class)
public abstract class KnownResultMixin implements RecipeHolder {
    @Override
    public boolean setRecipeUsed(Level level, ServerPlayer player, Recipe<?> recipe) {
        return Knowledge.mayCraft(player, recipe) && RecipeHolder.super.setRecipeUsed(level, player, recipe);
    }
}
