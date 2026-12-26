// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.Tr;
import java.io.BufferedReader;
import java.io.IOException;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Lo nuevo de esta version: assets/tcorigenes/changelog.md, el mismo texto que se publica en GitHub. Se abre desde el menu principal (MenuButtons) y la pausa. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ChangelogScreen extends Screen {
    private final Screen parent;

    public ChangelogScreen(Screen parent) {
        super(Component.literal(Tr.f("Novedades de la %s", version())));
        this.parent = parent;
    }

    public static String version() {
        return ModList.get().getModContainerById("testamentodelacarne").orElseThrow().getModInfo().getVersion().toString();
    }

    /** En la pausa va debajo del ultimo boton ancho; con F3+Esc no hay botones y no se agrega. */
    @SubscribeEvent
    public static void onPause(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof PauseScreen pause) {
            event.getListenersList().stream().filter(w -> w instanceof Button b && b.getWidth() > 150).mapToInt(w -> ((Button) w).getY() + ((Button) w).getHeight()).max().ifPresent(y ->
                    event.addListener(Button.builder(Component.literal(Tr.s("Novedades")), b -> Minecraft.getInstance().setScreen(new ChangelogScreen(pause))).bounds(pause.width / 2 - 102, y + 4, 204, 20).build()));
        }
    }

    @Override
    protected void init() {
        int w = Math.min(420, width - 40);
        addRenderableWidget(new StringWidget(0, 14, width, 9, title, font));
        addRenderableWidget(new FittingMultiLineTextWidget((width - w) / 2, 32, w, height - 72, text(), font));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 75, height - 32, 150, 20).build());
    }

    /** Del markdown solo hacen falta los titulos, las viñetas y las negritas. La parte de instalacion es para GitHub. */
    private static Component text() {
        MutableComponent out = Component.empty();
        try (BufferedReader in = Minecraft.getInstance().getResourceManager().openAsReader(new ResourceLocation("tcorigenes", "changelog.md"))) {
            in.lines().skip(2).takeWhile(line -> !line.equals("## Instalación")).forEach(line -> {
                if (line.startsWith("## ")) {
                    out.append(Component.literal(line.substring(3)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                } else {
                    String[] parts = line.replaceFirst("^( *)- ", "$1• ").replace("`", "").split("\\*\\*");
                    for (int i = 0; i < parts.length; i++) {
                        out.append(Component.literal(parts[i]).withStyle(i % 2 == 1 ? ChatFormatting.WHITE : ChatFormatting.GRAY));
                    }
                }
                out.append("\n");
            });
        } catch (IOException e) {
            out.append(e.toString());
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
