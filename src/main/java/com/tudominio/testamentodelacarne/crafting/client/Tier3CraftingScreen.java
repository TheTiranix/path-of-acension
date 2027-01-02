// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting.client;

import com.tudominio.testamentodelacarne.crafting.CraftingGate;
import com.tudominio.testamentodelacarne.crafting.Tier3CraftingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Pantalla de las mesas de crafteo tier 3 y 4 (5x5) y de la celestial (9x9, con el inventario al costado). Texturas: tools/gen_portals.py la segunda. */
public class Tier3CraftingScreen extends AbstractContainerScreen<Tier3CraftingMenu> {
    private static final ResourceLocation CELESTIAL = ResourceLocation.fromNamespaceAndPath("testamentodelacarne", "textures/gui/celestial_crafting.png");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("testamentodelacarne", "textures/gui/tier3_crafting.png");

    private final boolean wide;

    public Tier3CraftingScreen(Tier3CraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.wide = menu.craftingTier() == CraftingGate.CELESTIAL;
        this.imageWidth = this.wide ? 352 : 176;
        this.imageHeight = this.wide ? 190 : 214;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = this.wide ? 182 : 8;
        this.inventoryLabelY = this.wide ? 93 : this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int color = this.wide ? 0xE8DCFF : 0x404040; // la celestial es oscura
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, color, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, color, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int size = this.wide ? 512 : 256;
        graphics.blit(this.wide ? CELESTIAL : TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, size, size / (this.wide ? 2 : 1));
    }
}
