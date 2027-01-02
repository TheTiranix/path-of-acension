// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Las piezas de la interfaz del jugador (tools/gen_hud.py): un pixel de la hoja es uno de interfaz, sin achicar ni estirar nada. */
public final class HudSheet {
    private static final ResourceLocation SHEET = new ResourceLocation("tcorigenes", "textures/gui/hud/hud.png");
    private static final int SHEET_W = 256, SHEET_H = 128, ICONS_Y = 95, DIGITS_Y = 105;
    private static final String GLYPHS = "0123456789/:.%-k";
    /** Lo que avanza cada numero; el contorno de uno se comparte con el del siguiente. */
    private static final int STEP = 5;
    public static final int EDGE = 0xFF961824, LIGHT = 0xFFD65258, INNER = 0xFF2C080E, HOLE = 0xD714070A;

    public enum Icon { HEALTH, FOOD, THIRST, MANA, STAMINA, BATTERY, ARMOR, TOUGHNESS, AIR, MOUNT, LEVEL }

    private HudSheet() {
    }

    static void piece(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        RenderSystem.enableBlend(); // las formas, al salir, la apagan: sin esto lo transparente se ve negro
        RenderSystem.defaultBlendFunc();
        g.blit(SHEET, x, y, u, v, w, h, SHEET_W, SHEET_H);
    }

    public static void icon(GuiGraphics g, Icon icon, int x, int y) {
        piece(g, x, y, 9 * icon.ordinal(), ICONS_Y, 9, 9);
    }

    /** Un casillero suelto de 22 x 22, igual a los de la barra rapida. */
    public static void slot(GuiGraphics g, int x, int y) {
        piece(g, x, y, 120, 40, 22, 22);
    }

    static void tint(GuiGraphics g, int rgb, float alpha) {
        g.setColor((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, alpha);
    }

    static void plain(GuiGraphics g) {
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static int width(String number) {
        return number.length() * STEP + 1;
    }

    /** Un numero con su contorno, de 9 de alto. Devuelve donde termina. */
    public static int number(GuiGraphics g, String number, int x, int y, int rgb) {
        tint(g, rgb, 1.0F);
        for (int i = 0; i < number.length(); i++) {
            int cell = GLYPHS.indexOf(number.charAt(i));
            if (cell >= 0) {
                piece(g, x, y, cell * 6, DIGITS_Y, 6, 9);
            }
            x += STEP;
        }
        plain(g);
        return x + 1;
    }

    /** Centrado entre dos columnas. */
    static void centered(GuiGraphics g, String number, int from, int to, int y, int rgb) {
        number(g, number, Math.floorDiv(from + to - width(number), 2), y, rgb);
    }

    /** Una placa oscura de 11 de alto con borde y las esquinas cortadas, para lo que va suelto arriba de las barras. */
    static void plate(GuiGraphics g, int x, int y, int w) {
        g.drawManaged(() -> {
            g.fill(x + 1, y + 1, x + w - 1, y + 10, HOLE);
            g.fill(x, y + 1, x + 1, y + 10, EDGE);
            g.fill(x + w - 1, y + 1, x + w, y + 10, EDGE);
            g.fill(x + 1, y, x + w - 1, y + 1, EDGE);
            g.fill(x + 1, y + 10, x + w - 1, y + 11, EDGE);
        });
    }

    static int lerp(int a, int b, float t) {
        int red = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), green = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), blue = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
