// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.compat.jei.ModJeiPlugin;
import com.tcorigenes.tcorigenes.core.Tr;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * Dos botones pegados al borde izquierdo de la ventana del inventario (supervivencia y creativo)
 * que abren en JEI las listas ordenadas de daño y de armadura. Van ahi y no en la esquina de la
 * pantalla porque esa la usan los botones de FTB Quests / FTB Teams. La zona se registra en JEI
 * (ver ModJeiPlugin) para que su lista de items no los tape.
 */
public final class RankingButtons {
    public static final int WIDTH = 108;
    public static final int HEIGHT = 16;

    private RankingButtons() {
    }

    public static boolean supports(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    /** Rectangulo que ocupan los botones apilados, para reservarlo en JEI. */
    public static Rect2i area(AbstractContainerScreen<?> screen) {
        int width = SideButton.room(screen, WIDTH);
        // pedido de alejandr0: a la izquierda del inventario (debajo del boton de pacifista)
        return new Rect2i(SideButton.left(screen, width), top(screen, 0), width, HEIGHT * 4 + 12);
    }

    private static int top(AbstractContainerScreen<?> screen, int row) {
        return screen.getGuiTop() + 28 + (HEIGHT + 4) * row;
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!supports(event.getScreen()) || !ModList.get().isLoaded("jei")) {
            return;
        }
        add(event, 0, Component.translatable("pa.msg.760506f841"), ModJeiPlugin::showDamage);
        add(event, 1, Component.translatable("pa.msg.21dbaa5cb3"), ModJeiPlugin::showArmor);
        add(event, 2, Component.literal(Tr.s("Sets de magos")), ModJeiPlugin::showMageSets);
        add(event, 3, Component.translatable("pa.jei.projectiles"), ModJeiPlugin::showProjectiles);
    }

    private static void add(ScreenEvent.Init.Post event, int row, Component text, Runnable show) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) event.getScreen();
        event.addListener(new SideButton(screen, top(screen, row), WIDTH, HEIGHT, text, button -> show.run()));
    }
}
