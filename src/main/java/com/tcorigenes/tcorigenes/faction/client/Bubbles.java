// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/** Lo que los habitantes dicen en voz alta, escrito sobre su cabeza unos segundos. */
public final class Bubbles {
    private static final int WIDTH = 130;
    private static final double FARTHEST = 18.0;

    /** rows: ya partido en renglones; hacerlo en cada cuadro costaba mas que dibujarlo. */
    private record Said(List<FormattedCharSequence> rows, long from, long until) {
    }

    private static final Map<Integer, Said> SAID = new HashMap<>();

    private Bubbles() {
    }

    public static void show(int npc, Component line) {
        Minecraft game = Minecraft.getInstance();
        if (game.level != null) {
            long now = game.level.getGameTime();
            SAID.values().removeIf(s -> s.until < now || s.from > now);
            SAID.put(npc, new Said(game.font.split(line, WIDTH), now, now + 40 + Math.min(80, game.font.width(line) / 3)));
        }
    }

    static void draw(FactionNpcEntity npc, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Said said = SAID.isEmpty() ? null : SAID.get(npc.getId());
        Minecraft game = Minecraft.getInstance();
        if (said == null || game.player == null || npc.distanceToSqr(game.player) > FARTHEST * FARTHEST) {
            return;
        }
        float left = said.until - npc.level().getGameTime() - partialTick;
        float age = npc.level().getGameTime() - said.from + partialTick;
        if (left <= 0.0F || age < 0.0F) {
            SAID.remove(npc.getId());
            return;
        }
        float alpha = Math.min(1.0F, Math.min(age / 4.0F, left / 10.0F));
        if (alpha < 0.05F) {
            return;
        }
        Font font = game.font;
        List<FormattedCharSequence> rows = said.rows;
        pose.pushPose();
        // arriba del nombre
        pose.translate(0.0F, npc.getNameTagOffsetY() + 0.32F, 0.0F);
        pose.mulPose(game.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.026F, -0.026F, 0.026F);
        Matrix4f at = pose.last().pose();
        int back = (int) (alpha * 0xB0) << 24 | 0x1A0E10;
        int ink = (int) (alpha * 0xFF) << 24 | 0xF4E7C8;
        for (int i = 0; i < rows.size(); i++) {
            FormattedCharSequence row = rows.get(i);
            font.drawInBatch(row, -font.width(row) / 2.0F, (i - rows.size()) * 10, ink, false, at, buffers, Font.DisplayMode.NORMAL, back, 0xF000F0);
        }
        pose.popPose();
    }
}
