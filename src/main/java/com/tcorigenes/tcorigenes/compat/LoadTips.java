// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.aetherteam.aether.Aether;
import com.aetherteam.aether.AetherConfig;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/** Los consejos de la pantalla de carga, que dibuja el Aether pegados al borde de abajo. Solo se toca si el Aether esta. */
public final class LoadTips {
    private static int width, count, height;

    private LoadTips() {
    }

    /** Lo que ocupa desde el borde el consejo mas largo: asi lo que va arriba no salta al cambiar de consejo. */
    public static int height(Font font, int screenWidth) {
        List<Component> all = AetherConfig.CLIENT.enable_trivia.get() ? Aether.TRIVIA_READER.getTrivia() : List.of();
        if (screenWidth != width || all.size() != count) {
            width = screenWidth;
            count = all.size();
            height = all.stream().mapToInt(tip -> 7 + font.wordWrapHeight(Component.translatable("gui.aether.pro_tip").append(" ").append(tip), screenWidth)).max().orElse(0);
        }
        return height;
    }
}
