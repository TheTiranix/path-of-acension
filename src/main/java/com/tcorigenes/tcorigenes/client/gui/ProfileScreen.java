// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.favor.FavorManager;
import com.tcorigenes.tcorigenes.progression.client.SkillTreeScreen;
import com.tcorigenes.tcorigenes.client.ClientRaceData;
import com.tcorigenes.tcorigenes.client.HudConfig;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tcorigenes.tcorigenes.favor.client.ClientFavorData;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tcorigenes.tcorigenes.progression.client.ClientSkillData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Pantalla de perfil del personaje (personalizacion): pestaña "Perfil" con raza, clase, nivel de progresion, favor de cada dios y estadisticas
 * principales; pestaña "Interfaz" con las opciones de la barra de vida y la HUD (ver HudConfig). Se abre desde el arbol de habilidades (tecla H).
 */
public class ProfileScreen extends Screen {
    private static final int WIDTH = 330, HEIGHT = 222, MARGIN = 6, LEVELS = 8;
    private static final int GOLD = 0xFFE8C84A, INK = 0xFFE9DDC8, EDGE = 0xFF6E5526, DARK = 0xFF1A0F0C;
    /** El retrato del jugador a la izquierda; a la derecha, los niveles y los dioses de a tres. */
    private static final int SIDE = 92, FACE = 96, CARD_W = 70, CARD_H = 66, GAP = 3, PORTRAIT = 42, TEXTURE = 256, CLOSE = 200;
    /** El color de cada nivel de la barra, del pasto al Cielo. */
    private static final int[] LEVEL_COLORS = {0xFF6FA34A, 0xFFC4512F, 0xFF3F8F78, 0xFFB9A6D8, 0xFF1F8C9E, 0xFF2FD3E0, 0xFFD98A3A, 0xFFF3E3A0};

    private final int tier;
    private final PlayerClass playerClass;
    private final int patron;
    private boolean interfaceTab;
    private Button healthColorButton;
    private Button healthTextButton;
    private Button customHudButton;

    public ProfileScreen(int tier, int classOrdinal, int patron) {
        super(Component.translatable("tcorigenes.profile.title"));
        this.patron = patron;
        this.tier = Mth.clamp(tier, 1, LEVELS);
        PlayerClass[] classes = PlayerClass.values();
        this.playerClass = classOrdinal >= 0 && classOrdinal < classes.length ? classes[classOrdinal] : PlayerClass.NINGUNA;
    }

    public static void open(int tier, int classOrdinal, int patron) {
        Minecraft.getInstance().setScreen(new ProfileScreen(tier, classOrdinal, patron));
    }

    private int left() {
        return (this.width - WIDTH) / 2;
    }

    private int top() {
        return (this.height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        int w = (WIDTH - 2 * MARGIN - 8) / 3;
        Button profile = addRenderableWidget(Button.builder(Component.translatable("tcorigenes.profile.tab.profile"), button -> {
            interfaceTab = false;
            rebuildWidgets();
        }).bounds(x + MARGIN, y + 18, w, 14).build());
        Button options = addRenderableWidget(Button.builder(Component.translatable("tcorigenes.profile.tab.interface"), button -> {
            interfaceTab = true;
            rebuildWidgets();
        }).bounds(x + MARGIN + w + 4, y + 18, w, 14).build());
        profile.active = interfaceTab;
        options.active = !interfaceTab;
        addRenderableWidget(Button.builder(Component.translatable("pa.perfil.arbol"), button -> SkillTreeScreen.open()).bounds(x + MARGIN + (w + 4) * 2, y + 18, w, 14).build());
        if (interfaceTab) {
            customHudButton = addRenderableWidget(Button.builder(customHudLabel(), button -> {
                HudConfig.toggle(HudConfig.CUSTOM_HUD);
                button.setMessage(customHudLabel());
            }).bounds(x + 45, y + 72, WIDTH - 90, 20).build());
            healthColorButton = addRenderableWidget(Button.builder(healthColorLabel(), button -> {
                HudConfig.nextHealthColor();
                button.setMessage(healthColorLabel());
            }).bounds(x + 45, y + 98, WIDTH - 90, 20).build());
            healthTextButton = addRenderableWidget(Button.builder(healthTextLabel(), button -> {
                HudConfig.toggle(HudConfig.HEALTH_TEXT);
                button.setMessage(healthTextLabel());
            }).bounds(x + 45, y + 124, WIDTH - 90, 20).build());
            addRenderableWidget(Button.builder(lostHeartsLabel(), button -> {
                HudConfig.toggle(HudConfig.LOST_HEARTS);
                button.setMessage(lostHeartsLabel());
            }).bounds(x + 45, y + 150, WIDTH - 90, 20).build());
        }
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "tcorigenes.profile.on" : "tcorigenes.profile.off");
    }

    private static Component customHudLabel() {
        return Component.translatable("tcorigenes.profile.opt.custom_hud", onOff(HudConfig.CUSTOM_HUD.get()));
    }

    private static Component lostHeartsLabel() {
        return Component.translatable("tcorigenes.profile.opt.lost_hearts", onOff(HudConfig.LOST_HEARTS.get()));
    }

    private static Component healthTextLabel() {
        return Component.translatable("tcorigenes.profile.opt.health_text", onOff(HudConfig.HEALTH_TEXT.get()));
    }

    private static Component healthColorLabel() {
        return Component.translatable("tcorigenes.profile.opt.health_color",
                Component.translatable("tcorigenes.profile.color." + HudConfig.HEALTH_COLOR.get()));
    }

    private static ResourceLocation portrait(Deity deity) {
        return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/god/" + deity.name().toLowerCase(Locale.ROOT) + ".png");
    }

    private static int godColor(Deity deity) {
        return switch (deity) {
            case PATER -> 0xFFE8C84A;
            case DEIROS -> 0xFFE05A2A;
            case MEIDRIS -> 0xFF4CB85A;
            case FILIS -> 0xFFE88AB4;
            case LUNA -> 0xFF8A8AE8;
            case NYTHROS -> 0xFF4FC3C9;
            case TEMPO -> 0xFF8A4AE8;
        };
    }

    private static String raceElementKey(Race race) {
        return switch (race) {
            case DEMONIO -> "fire";
            case ANGEL -> "light";
            case SIERVO_DE_LA_LUNA -> "lunar";
            case ENDER_WARRIOR -> "ender";
            case STONE_GIANT -> "earth";
            case AUTOMATA -> "air";
            case RATA -> "natural";
            default -> "none";
        };
    }

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int x = left();
        int y = top();
        frame(g, x - 3, y - 3, WIDTH + 6, HEIGHT + 6, EDGE);
        g.fillGradient(x, y, x + WIDTH, y + HEIGHT, 0xF8241512, 0xF80C0708);
        g.fillGradient(x, y, x + WIDTH, y + 15, 0x60E8C84A, 0x00E8C84A);
        g.drawCenteredString(font, title, x + WIDTH / 2, y + 5, GOLD);
        List<Component> tip = List.of();
        Player player = minecraft == null ? null : minecraft.player;
        if (player != null) {
            if (interfaceTab) {
                g.drawCenteredString(font, Component.translatable("tcorigenes.profile.interface_hint"), x + WIDTH / 2, y + 50, 0xFFAAAAAA);
            } else {
                renderSelf(g, player, x + MARGIN, y + 38, mouseX, mouseY);
                tip = renderLevels(g, x + MARGIN + FACE + 8, y + 38, mouseX, mouseY);
                List<Component> god = renderGods(g, x + MARGIN + FACE + 8, y + 76, mouseX, mouseY);
                tip = tip.isEmpty() ? god : tip;
            }
        }
        super.render(g, mouseX, mouseY, partial);
        if (!tip.isEmpty()) {
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    /** Un marco de dos lineas con las esquinas marcadas. */
    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.renderOutline(x + 1, y + 1, w - 2, h - 2, color);
        for (int i = 0; i < 4; i++) {
            int cx = i % 2 == 0 ? x : x + w - 4, cy = i / 2 == 0 ? y : y + h - 4;
            g.fill(cx, cy, cx + 4, cy + 4, color);
            g.fill(cx + 1, cy + 1, cx + 3, cy + 3, 0xFFFFF0C0);
        }
    }

    private void picture(GuiGraphics g, Deity god, int x, int y, int w, int h) {
        ResourceLocation texture = portrait(god);
        minecraft.getTextureManager().getTexture(texture).setFilter(true, false); // se achica a distintos tamaños: sin suavizar se ve sucio
        g.blit(texture, x, y, w, h, 0.0F, 0.0F, TEXTURE, Math.min(TEXTURE, TEXTURE * h / w), TEXTURE, TEXTURE); // en un lugar apaisado se muestra la parte de arriba
    }

    /** La cara del dios, para una tarjeta apaisada. */
    private void face(GuiGraphics g, Deity god, int x, int y, int w, int h) {
        ResourceLocation texture = portrait(god);
        minecraft.getTextureManager().getTexture(texture).setFilter(true, false);
        int top = switch (god) {
            case PATER -> 65;
            case MEIDRIS -> 95;
            case FILIS -> 50;
            case DEIROS -> 28;
            default -> 76;
        };
        g.blit(texture, x, y, w, h, (TEXTURE - CLOSE) / 2.0F, top, CLOSE, CLOSE * h / w, TEXTURE, TEXTURE);
    }

    /** El jugador delante de su dios, y quien es. */
    private void renderSelf(GuiGraphics g, Player player, int x, int y, int mouseX, int mouseY) {
        Deity god = patron >= 0 && patron < Deity.values().length && Deity.values()[patron] != Deity.TEMPO ? Deity.values()[patron] : null;
        frame(g, x, y, FACE, SIDE, god == null ? EDGE : godColor(god));
        if (god != null) {
            picture(g, god, x + 2, y + 2, FACE - 4, SIDE - 4);
            g.fillGradient(x + 2, y + 2, x + FACE - 2, y + SIDE - 2, 0x50000000, 0xC0000000);
        } else {
            g.fillGradient(x + 2, y + 2, x + FACE - 2, y + SIDE - 2, 0xFF2C2230, 0xFF0E0A12);
        }
        int feet = y + SIDE - 8, middle = x + FACE / 2;
        g.enableScissor(x + 2, y + 2, x + FACE - 2, y + SIDE - 2);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, middle, feet, 38, middle - mouseX, feet - 58 - mouseY, player);
        g.disableScissor();
        Race race = ClientRaceData.get(player.getUUID());
        int line = y + SIDE + 5;
        g.drawCenteredString(font, player.getName().copy().withStyle(ChatFormatting.BOLD), middle, line, 0xFFFFFFFF);
        line += 12;
        line = row(g, Component.translatable("tcorigenes.profile.race", race.getDisplayName()), x, line, INK);
        line = row(g, Component.translatable("tcorigenes.profile.class", playerClass.getDisplayName()), x, line, INK);
        line = row(g, Component.translatable("tcorigenes.profile.element", Component.translatable("tcorigenes.profile.element." + raceElementKey(race))), x, line, INK);
        line = row(g, Component.translatable("tcorigenes.profile.level", 1 + ClientSkillData.bought()), x, line, 0xFF7CD66A);
        g.fill(x, line + 1, x + FACE, line + 2, EDGE);
        line += 5;
        line = row(g, Component.translatable("pa.perfil.vida", number(player.getMaxHealth())), x, line, 0xFFE0605A);
        line = row(g, Component.translatable("pa.perfil.proteccion", number(player.getArmorValue())), x, line, 0xFFB8C4D0);
        row(g, Component.translatable("pa.perfil.dureza", number(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS))), x, line, 0xFF7FC6D8);
    }

    /** Una linea que entra siempre: si es larga se achica. */
    private int row(GuiGraphics g, Component text, int x, int y, int color) {
        fit(g, text, x, y, FACE, color);
        return y + 10;
    }

    private void fit(GuiGraphics g, Component text, int x, int y, int room, int color) {
        float scale = Math.min(1.0F, (float) room / font.width(text));
        g.pose().pushPose();
        g.pose().translate(x, y + (1.0F - scale) * 4.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Los ocho niveles por las dimensiones a las que se llego. */
    private List<Component> renderLevels(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int wide = CARD_W * 3 + GAP * 2, each = (wide - (LEVELS - 1) * 2) / LEVELS;
        g.drawString(font, Component.translatable("pa.perfil.progresion", tier, LEVELS), x, y, GOLD, false);
        fit(g, Component.translatable("tcorigenes.profile.tier." + tier), x, y + 10, wide, INK);
        List<Component> tip = List.of();
        for (int i = 0; i < LEVELS; i++) {
            int at = x + i * (each + 2), top = y + 21, color = LEVEL_COLORS[i];
            boolean reached = i < tier;
            g.fill(at, top, at + each, top + 11, 0xFF000000);
            g.fillGradient(at + 1, top + 1, at + each - 1, top + 10, reached ? color : 0xFF2A201E, reached ? shade(color, 0.55F) : DARK);
            if (reached) {
                g.fill(at + 1, top + 1, at + each - 1, top + 2, 0x70FFFFFF);
            }
            if (i == tier - 1) {
                float pulse = 0.5F + 0.5F * Mth.sin(Util.getMillis() / 350.0F);
                g.renderOutline(at - 1, top - 1, each + 2, 13, (int) (90 + 165 * pulse) << 24 | 0xFFE9A0);
            }
            g.drawCenteredString(font, String.valueOf(i + 1), at + each / 2, top + 2, reached ? 0xFFFFFFFF : 0xFF6A5A52);
            if (mouseX >= at && mouseX < at + each && mouseY >= top && mouseY < top + 11) {
                tip = List.of(Component.translatable("tcorigenes.profile.tier", i + 1, Component.translatable("tcorigenes.profile.tier." + (i + 1))).withStyle(ChatFormatting.GOLD),
                        Component.translatable(reached ? "pa.perfil.alcanzado" : "pa.perfil.falta." + (i + 1)).withStyle(reached ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            }
        }
        return tip;
    }

    private static int shade(int color, float k) {
        return 0xFF000000 | (int) ((color >> 16 & 255) * k) << 16 | (int) ((color >> 8 & 255) * k) << 8 | (int) ((color & 255) * k);
    }

    private List<Component> renderGods(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        List<Component> tip = List.of();
        int n = 0;
        for (Deity god : Deity.values()) {
            if (god == Deity.TEMPO) {
                continue;
            }
            int cx = x + n % 3 * (CARD_W + GAP), cy = y + n / 3 * (CARD_H + GAP), color = godColor(god), favor = ClientFavorData.getFavor(god);
            n++;
            boolean mine = god.ordinal() == patron, over = mouseX >= cx && mouseX < cx + CARD_W && mouseY >= cy && mouseY < cy + CARD_H;
            g.fill(cx, cy, cx + CARD_W, cy + CARD_H, 0xFF000000);
            g.fillGradient(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 1, shade(color, over ? 0.38F : 0.26F), 0xFF0D0809);
            g.renderOutline(cx, cy, CARD_W, CARD_H, mine ? GOLD : shade(color, over ? 1.0F : 0.55F));
            face(g, god, cx + 1, cy + 1, CARD_W - 2, PORTRAIT);
            g.fillGradient(cx + 1, cy + PORTRAIT - 11, cx + CARD_W - 1, cy + PORTRAIT + 1, 0x00000000, 0xE0000000);
            g.drawCenteredString(font, (mine ? "\u2605 " : "") + god.getDisplayName(), cx + CARD_W / 2, cy + PORTRAIT - 7, mine ? GOLD : color);
            int barX = cx + 4, barW = CARD_W - 8, barY = cy + PORTRAIT + 5, mid = barX + barW / 2;
            g.fill(barX - 1, barY - 1, barX + barW + 1, barY + 6, 0xFF000000);
            g.fill(barX, barY, barX + barW, barY + 5, 0xFF2A1F1E);
            // con raiz: de 0 a 100 se tiene que notar aunque el tope sea 10000
            int len = Math.round(Math.signum(favor) * (float) Math.sqrt(Math.min(1.0F, Math.abs(favor) / (float) FavorManager.MOST)) * (barW / 2));
            int full = favor < 0 ? 0xFFB03030 : color;
            g.fillGradient(Math.min(mid, mid + len), barY, Math.max(mid, mid + len), barY + 5, full, shade(full, 0.6F));
            g.fill(mid, barY - 1, mid + 1, barY + 6, 0xFFFFFFFF);
            g.drawCenteredString(font, (favor > 0 ? "+" : "") + favor, cx + CARD_W / 2, barY + 8, favor < 0 ? 0xFFE07070 : INK);
            if (over) {
                tip = new ArrayList<>(List.of(Component.literal(god.getDisplayName()).withStyle(style -> style.withColor(color & 0xFFFFFF)), Component.translatable("pa.perfil.favor", favor, FavorManager.MOST).withStyle(ChatFormatting.GRAY)));
                if (mine) {
                    tip.add(Component.translatable("pa.perfil.patron").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        return tip;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
