// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.boss;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Las barras de vida de los dioses: una por dios y por etapa, en textures/gui/bars (se arman en Blockbench: tools/hell_models/barras.js). Cual toca lo dice el nombre de la
 * barra, "entity.tcorigenes.god_X" o "entity.tcorigenes.god_X.ETAPA". Un dios sin la suya usa la comun.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class GodBars {
    private static final String KEY = "entity.tcorigenes.god_";
    /** La textura tiene el doble de detalle que la pantalla: marco de 512x112 y debajo tres tiras de 400x14 (vida, vacio, golpe). */
    private static final int WIDTH = 512, HEIGHT = 160, FRAME = 112, HOLE_X = 56, HOLE_Y = 74, LONG = 400, TALL = 14, STRIP = 16;
    private static final int GAP = 14;
    /** Lo que falta para que la marca del ultimo golpe alcance a la vida. */
    private static final Map<UUID, Float> TRAILS = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> DRAWN = new HashMap<>();
    private static long last;

    private GodBars() {
    }

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent boss = event.getBossEvent();
        if (!(boss.getName().getContents() instanceof TranslatableContents name) || !name.getKey().startsWith(KEY)) {
            return;
        }
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/bars/" + name.getKey().substring(KEY.length()).replace('.', '_') + ".png");
        if (!DRAWN.computeIfAbsent(texture, at -> Minecraft.getInstance().getResourceManager().getResource(at).isPresent())) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(FRAME / 2 + GAP);
        draw(event.getGuiGraphics(), texture, name.getKey().endsWith(".1") ? 1 : name.getKey().endsWith(".2") ? 2 : 0, boss, event.getWindow().getGuiScaledWidth() / 2, event.getY() - 10);
    }

    private static void draw(GuiGraphics graphics, ResourceLocation texture, int stage, LerpingBossEvent boss, int middle, int top) {
        long now = Util.getMillis();
        float life = boss.getProgress(), passed = Mth.clamp((now - last) / 1000.0F, 0.0F, 0.1F);
        last = now;
        float trail = Math.max(life, TRAILS.getOrDefault(boss.getId(), life) - passed * 0.12F);
        TRAILS.put(boss.getId(), trail);
        float beat = life < 0.25F ? 0.5F + 0.5F * Mth.sin(now * 0.012F) : 0.5F + 0.5F * Mth.sin(now * 0.003F);
        graphics.pose().pushPose();
        graphics.pose().translate(middle, top, 0.0F);
        graphics.pose().scale(0.5F, 0.5F, 1.0F);
        graphics.pose().translate(-WIDTH / 2.0F, 0.0F, 0.0F);
        RenderSystem.enableBlend();
        strip(graphics, texture, 1, 1.0F);
        strip(graphics, texture, 2, trail);
        strip(graphics, texture, 0, life);
        graphics.setColor(1.0F, 1.0F, 1.0F, 0.35F * beat); // la vida late
        strip(graphics, texture, 2, life);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(texture, 0, 0, 0.0F, 0.0F, WIDTH, FRAME, WIDTH, HEIGHT);
        graphics.pose().popPose();
        graphics.drawCenteredString(Minecraft.getInstance().font, boss.getName(), middle, top + FRAME / 2 + 1, 0xFFE8D8);
        int width = Minecraft.getInstance().font.width(boss.getName()) / 2 + 10;
        for (int i = 0; i < 3; i++) { // un rombo por barra de vida que le queda
            int x = middle + width + i * 9, y = top + FRAME / 2 + 5;
            for (int k = -3; k <= 3; k++) {
                int half = 3 - Math.abs(k);
                graphics.fill(x - half, y + k, x + half + 1, y + k + 1, i >= stage ? 0xFFFFD27A : 0xFF3A2C2C);
            }
        }
    }

    private static void strip(GuiGraphics graphics, ResourceLocation texture, int row, float part) {
        int width = Mth.ceil(LONG * part);
        if (width > 0) {
            graphics.blit(texture, HOLE_X, HOLE_Y, 0.0F, FRAME + row * STRIP, width, TALL, WIDTH, HEIGHT);
        }
    }
}
