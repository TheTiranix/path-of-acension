// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.progression.client;

import com.tcorigenes.tcorigenes.progression.SkillNode;
import com.tcorigenes.tcorigenes.progression.SkillTree;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** La animacion de cuando se aplican los cambios del arbol: la luz recorre cada enlace, el nodo se enciende con un anillo y chispas, y al final brilla toda la pagina. Son rectangulos, nada mas. */
final class UnlockShow {
    /** En milisegundos: entre un nodo y el siguiente, lo que tarda la luz en llegar y lo que dura el estallido. */
    private static final int EACH = 190, REACHES = 260, BURST = 620, FAREWELL = 1500, LONGEST = 2600;
    private static final int GOLD = 0xFFE9A8, GREEN = 0x55FF55, SPARKS = 10;

    private final Map<String, Long> starts = new HashMap<>();
    private final Set<String> rung = new HashSet<>();
    private Set<String> known;
    private long ends;

    /** Compara con lo que ya se conocia: lo nuevo se anima, en el orden del camino. */
    void watch(List<SkillNode> nodes, Set<String> unlocked) {
        if (known == null) {
            known = Set.copyOf(unlocked);
            return;
        }
        if (known.equals(unlocked)) {
            return;
        }
        List<SkillNode> fresh = nodes.stream().filter(n -> unlocked.contains(n.storageKey()) && !known.contains(n.storageKey())).sorted(Comparator.comparingInt(SkillNode::step)).toList();
        known = Set.copyOf(unlocked);
        long now = Util.getMillis(), at = now;
        int step = Math.min(EACH, LONGEST / Math.max(1, fresh.size()));
        for (SkillNode node : fresh) {
            starts.put(node.storageKey(), at);
            at += step;
        }
        if (!fresh.isEmpty()) {
            ends = at + REACHES + 200;
            play(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F);
        }
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.7F));
    }

    private long since(SkillNode node) {
        Long start = starts.get(node.storageKey());
        return start == null ? Long.MAX_VALUE / 2 : Util.getMillis() - start;
    }

    /** Todavia no le llego la luz: se dibuja como elegido y no como desbloqueado. */
    boolean isWaiting(SkillNode node) {
        return !starts.isEmpty() && since(node) < REACHES;
    }

    /** Cuanto se agranda el nodo en este momento. */
    float size(SkillNode node) {
        long t = starts.isEmpty() ? Long.MAX_VALUE : since(node) - REACHES;
        if (t < 0 || t > BURST) {
            return 1.0F;
        }
        float x = t / (float) BURST;
        return 1.0F + 0.55F * Mth.sin(Mth.PI * Math.min(1.0F, x * 1.6F)) * (1.0F - x);
    }

    /** La luz que corre por el enlace, y el estallido. Coordenadas del arbol. */
    void draw(GuiGraphics g, List<SkillNode> nodes, int cell, int half) {
        if (starts.isEmpty()) {
            return;
        }
        for (SkillNode node : nodes) {
            long t = since(node);
            if (t < 0 || t > REACHES + BURST) {
                continue;
            }
            int x = (int) Math.round(node.x() * cell), y = (int) Math.round(node.y() * cell);
            if (t < REACHES) {
                float run = t / (float) REACHES;
                for (String id : node.parents()) {
                    SkillNode parent = SkillTree.get(id);
                    if (parent != null && parent.phase() == node.phase()) {
                        travel(g, (int) Math.round(parent.x() * cell), (int) Math.round(parent.y() * cell), x, y, run);
                    }
                }
                continue;
            }
            if (rung.add(node.storageKey())) {
                play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + 0.09F * Math.min(10, rung.size()));
                play(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F + 0.08F * Math.min(10, rung.size()));
            }
            float x01 = (t - REACHES) / (float) BURST, fade = (1.0F - x01) * (1.0F - x01);
            int alpha = (int) (fade * 255.0F) << 24, ring = half + 3 + (int) (24.0F * (1.0F - (1.0F - x01) * (1.0F - x01)));
            frame(g, x, y, ring, alpha | GOLD);
            frame(g, x, y, ring - 3, (int) (fade * 110.0F) << 24 | GREEN);
            g.fill(x - half, y - half, x + half, y + half, (int) (fade * 190.0F) << 24 | 0xFFFFFF);
            for (int i = 0; i < SPARKS; i++) {
                double angle = i * Math.PI * 2.0 / SPARKS + node.step() * 0.7, far = half + 34.0 * Math.sqrt(x01);
                int sx = x + (int) (Math.cos(angle) * far), sy = y + (int) (Math.sin(angle) * far + 10.0 * x01 * x01);
                g.fill(sx - 1, sy - 1, sx + 1, sy + 1, alpha | (i % 2 == 0 ? GOLD : 0xFF9A5A));
            }
        }
    }

    /** Los enlaces van primero de costado, a la altura del padre, y despues derecho (ver SkillTreeScreen.drawLink). */
    private static void travel(GuiGraphics g, int px, int py, int cx, int cy, float run) {
        int wide = Math.abs(cx - px), tall = Math.abs(cy - py), gone = (int) ((wide + tall) * run);
        int along = Math.min(gone, wide), down = gone - along, sx = Integer.signum(cx - px), sy = Integer.signum(cy - py);
        g.fill(Math.min(px, px + sx * along), py - 1, Math.max(px, px + sx * along) + 1, py + 1, 0xFF000000 | GOLD);
        if (down > 0) {
            g.fill(cx - 1, Math.min(py, py + sy * down), cx + 1, Math.max(py, py + sy * down) + 1, 0xFF000000 | GOLD);
        }
        int hx = px + sx * along, hy = py + sy * down;
        g.fill(hx - 3, hy - 3, hx + 3, hy + 3, 0x66000000 | GOLD);
        g.fill(hx - 2, hy - 2, hx + 2, hy + 2, 0xFFFFFFFF);
    }

    private static void frame(GuiGraphics g, int x, int y, int r, int color) {
        g.fill(x - r, y - r, x + r, y - r + 1, color);
        g.fill(x - r, y + r - 1, x + r, y + r, color);
        g.fill(x - r, y - r + 1, x - r + 1, y + r - 1, color);
        g.fill(x + r - 1, y - r + 1, x + r, y + r - 1, color);
    }

    /** El cierre, encima de todo. */
    void farewell(GuiGraphics g, Font font, int width, int height) {
        if (starts.isEmpty()) {
            return;
        }
        long t = Util.getMillis() - ends;
        if (t < 0) {
            return;
        }
        if (t > FAREWELL) {
            starts.clear();
            rung.clear();
            return;
        }
        if (rung.add("")) {
            play(SoundEvents.PLAYER_LEVELUP, 0.75F);
        }
        float x = t / (float) FAREWELL, glow = Math.max(0.0F, 1.0F - x * 3.0F), shown = Math.min(1.0F, x * 6.0F) * Math.min(1.0F, (1.0F - x) * 3.0F);
        g.fill(0, 0, width, height, (int) (glow * 70.0F) << 24 | GOLD);
        int band = height / 2 - 15, alpha = (int) (shown * 200.0F) << 24;
        g.fillGradient(0, band, width, band + 15, 0x001A0505, alpha | 0x1A0505);
        g.fillGradient(0, band + 15, width, band + 30, alpha | 0x1A0505, 0x001A0505);
        if (shown > 0.05F) {
            g.pose().pushPose();
            g.pose().translate(width / 2.0F, band + 9.0F, 0.0F);
            float size = 1.4F + 0.25F * (1.0F - Math.min(1.0F, x * 6.0F));
            g.pose().scale(size, size, 1.0F);
            g.drawCenteredString(font, Component.translatable("pa.arbol.aplicado"), 0, 0, (int) (shown * 255.0F) << 24 | GOLD);
            g.pose().popPose();
        }
    }
}
