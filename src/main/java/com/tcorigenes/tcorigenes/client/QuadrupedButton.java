// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.Quadruped;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.ToggleQuadrupedPacket;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El boton "Cuadrupedo" al lado del inventario, solo para la rata humana. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class QuadrupedButton {
    private static final int WIDTH = 78, HEIGHT = 20;

    private QuadrupedButton() {
    }

    public static void see(UUID who, boolean on) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Quadruped.see(player, who, on);
        }
    }

    private static Component label(boolean on) {
        return Component.translatable(on ? "pa.rata.cuadrupedo.si" : "pa.rata.cuadrupedo.no");
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || ClientRaceData.get(player.getUUID()) != Race.RATA || !(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) {
            return;
        }
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) event.getScreen();
        event.addListener(new SideButton(screen, screen.getGuiTop() - HEIGHT, WIDTH, HEIGHT, label(Quadruped.is(player)), button -> {
            button.setMessage(label(!Quadruped.is(player)));
            Networking.sendToServer(new ToggleQuadrupedPacket());
        }));
    }
}
