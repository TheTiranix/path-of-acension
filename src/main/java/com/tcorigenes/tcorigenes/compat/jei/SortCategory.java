// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Lo que comparten las listas ordenadas que agregamos a JEI: titulo, icono y un fondo vacio de tamaño fijo. */
abstract class SortCategory<T> implements IRecipeCategory<T> {
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final int width;
    private final int height;

    protected SortCategory(RecipeType<T> type, Component title, ItemStack iconStack, int width, int height, IGuiHelper guiHelper) {
        this.type = type;
        this.title = title;
        this.icon = guiHelper.createDrawableItemStack(iconStack);
        this.background = guiHelper.createBlankDrawable(width, height);
        this.width = width;
        this.height = height;
    }

    @Override
    public RecipeType<T> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }
}
