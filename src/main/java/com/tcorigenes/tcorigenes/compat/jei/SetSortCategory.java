// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import com.tcorigenes.tcorigenes.client.HudOverrides;
import com.tcorigenes.tcorigenes.compat.LightArmorSets;
import java.text.DecimalFormat;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Categoria de JEI de sets de armadura: cada fila muestra casco, pechera, pantalones y botas del set, su nombre, su proteccion y su dureza totales. */
public class SetSortCategory extends SortCategory<SetSortRecipe> {
    public static final int ROWS_PER_PAGE = 6;
    private static final int ROW_HEIGHT = 20;
    private static final int WIDTH = 9 * 18 + 58;
    private static final int HEIGHT = ROWS_PER_PAGE * ROW_HEIGHT;
    private static final DecimalFormat FORMAT = new DecimalFormat("0.##");

    public SetSortCategory(RecipeType<SetSortRecipe> type, Component title, ItemStack iconStack, IGuiHelper guiHelper) {
        super(type, title, iconStack, WIDTH, HEIGHT, guiHelper);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SetSortRecipe recipe, IFocusGroup focuses) {
        for (int row = 0; row < recipe.sets().size(); row++) {
            ItemStack[] pieces = recipe.sets().get(row).pieces();
            for (int i = 0; i < 4; i++) {
                if (pieces[i] != null) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, i * 18 + 1, row * ROW_HEIGHT + 1).addItemStack(pieces[i]);
                }
            }
        }
    }

    @Override
    public void draw(SetSortRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        for (int row = 0; row < recipe.sets().size(); row++) {
            LightArmorSets.ArmorSet set = recipe.sets().get(row);
            int y = row * ROW_HEIGHT;
            String total = FORMAT.format(set.total()), toughness = FORMAT.format(set.toughness());
            int toughnessX = WIDTH - font.width(toughness) - 2, iconX = toughnessX - 11, totalX = iconX - 4 - font.width(total), shieldX = totalX - 11;
            guiGraphics.drawString(font, font.plainSubstrByWidth(set.name(), shieldX - 78 - 3), 78, y + 6, 0xFF404040, false);
            HudOverrides.defenseIcon(guiGraphics, shieldX, y + 5, false);
            guiGraphics.drawString(font, total, totalX, y + 6, 0xFF2E7D32, false);
            HudOverrides.defenseIcon(guiGraphics, iconX, y + 5, true);
            guiGraphics.drawString(font, toughness, toughnessX, y + 6, 0xFF1F6F80, false);
        }
    }
}
