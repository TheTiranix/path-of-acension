// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import com.tcorigenes.tcorigenes.core.Forbidden;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.ForbiddenPacket;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Mira lo que hay escrito en el buscador de JEI. Avisa una vez: hasta que no se borre no vuelve a contar. */
final class SearchWatch {
    private static final int EVERY = 10;
    private static IJeiRuntime runtime;
    private static boolean listening;
    private static int clock;
    private static int last = -1;

    private SearchWatch() {
    }

    static void start(IJeiRuntime now) {
        runtime = now;
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.addListener(SearchWatch::onTick);
        }
    }

    private static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++clock % EVERY != 0 || runtime == null || Minecraft.getInstance().player == null) {
            return;
        }
        int name = Forbidden.find(runtime.getIngredientFilter().getFilterText());
        if (name >= 0 && name != last) {
            Networking.sendToServer(new ForbiddenPacket(name));
        }
        last = name;
    }
}
