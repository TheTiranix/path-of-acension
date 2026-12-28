// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.lang.reflect.Field;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/**
 * Un boton pegado a la izquierda del inventario. El libro de recetas y el panel de atributos se abren ahi mismo sin volver a armar la pantalla, asi que busca su lugar en cada cuadro: se corre,
 * se achica si queda poco y se esconde si no entra.
 */
final class SideButton extends Button {
    static final int GAP = 4;
    /** El libro de recetas, con las pestañas que le salen a la izquierda, y el panel de atributos. */
    private static final int BOOK = 180, PANEL = 131, MARGIN = 2, NARROWEST = 44;
    /** Si el panel de atributos (Apothic Attributes) esta abierto; null si no esta el mod. */
    @Nullable
    private static final Field PANEL_OPEN = panelOpen();

    private final AbstractContainerScreen<?> screen;
    private final int widest;

    SideButton(AbstractContainerScreen<?> screen, int y, int width, int height, Component text, OnPress press) {
        super(0, y, width, height, text, press, DEFAULT_NARRATION);
        this.screen = screen;
        this.widest = width;
        place();
    }

    /** Donde empieza, mirando de izquierda a derecha, lo que ya hay: el inventario o lo que este abierto a su lado. */
    private static int edge(AbstractContainerScreen<?> screen) {
        int left = screen.getGuiLeft();
        if (!(screen instanceof InventoryScreen inventory)) {
            return left;
        }
        if (inventory.getRecipeBookComponent().isVisible()) {
            return left - BOOK;
        }
        try {
            return PANEL_OPEN != null && PANEL_OPEN.getBoolean(null) ? left - PANEL : left;
        } catch (IllegalAccessException e) {
            return left;
        }
    }

    @Nullable
    private static Field panelOpen() {
        try {
            return Class.forName("dev.shadowsoffire.attributeslib.client.AttributesGui").getField("wasOpen");
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** Lo ancho que puede ser un boton ahi; 0 si no entra. */
    static int room(AbstractContainerScreen<?> screen, int widest) {
        int room = Math.min(widest, edge(screen) - GAP - MARGIN);
        return room < NARROWEST ? 0 : room;
    }

    static int left(AbstractContainerScreen<?> screen, int width) {
        return edge(screen) - GAP - width;
    }

    private void place() {
        int room = room(screen, widest);
        visible = room > 0;
        setWidth(room);
        setX(left(screen, room));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        place();
        super.render(g, mouseX, mouseY, partialTick);
    }
}
