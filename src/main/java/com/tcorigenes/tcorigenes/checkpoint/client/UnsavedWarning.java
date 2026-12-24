// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.checkpoint.client;

import com.tcorigenes.tcorigenes.checkpoint.CheckpointManager;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Al volver a entrar hay que cargar un save de cama, asi que salir sin guardar pierde lo que se hizo desde el ultimo. Sin ningun save no se pierde nada. */
public final class UnsavedWarning {
    /** Menos de un minuto no vale la advertencia. */
    private static final long ENOUGH = 1200;
    private static boolean sure;

    private UnsavedWarning() {
    }

    /** true si en vez de salir muestra la advertencia. */
    public static boolean stop(PauseScreen pause) {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        long unsaved = sure || server == null ? 0 : CheckpointManager.unsavedTicks(server);
        sure = false;
        if (unsaved < ENOUGH) {
            return false;
        }
        mc.setScreen(new ConfirmScreen(leave -> {
            mc.setScreen(pause);
            if (leave) {
                sure = true;
                try {
                    ObfuscationReflectionHelper.findMethod(PauseScreen.class, "m_261092_").invoke(pause); // onDisconnect, que es privado
                } catch (ReflectiveOperationException e) {
                    LogUtils.getLogger().error("No se pudo salir del mundo", e);
                }
            }
        }, Component.translatable("pa.salir.titulo").withStyle(ChatFormatting.RED), Component.translatable("pa.salir.texto", unsaved / 1200), Component.translatable("pa.salir.si"),
                Component.translatable("pa.salir.no")));
        return true;
    }
}
