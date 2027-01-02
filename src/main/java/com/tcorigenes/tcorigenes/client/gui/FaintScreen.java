// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.effect.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Desmayado de sueño o de tanto tomar: todo negro hasta que se despierte (ver core.SleepDebt). */
public class FaintScreen extends Screen {
    private int age;

    public FaintScreen() {
        super(Component.translatable(Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasEffect(ModEffects.DRUNK.get()) ? "pa.sleep.fainted_drunk" : "pa.sleep.fainted"));
    }

    @Override
    public void tick() {
        age++;
        if (minecraft.player == null || !minecraft.player.isSleeping()) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int dark = (int) (Math.min(1.0F, (age + partialTick) / 25.0F) * 250);
        graphics.fill(0, 0, width, height, dark << 24);
        if (age > 30) {
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 4, 0x8A8A8A);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
