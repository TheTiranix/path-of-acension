// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.progression.client;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.Stealth;
import com.tcorigenes.tcorigenes.core.capability.event.EnderWarriorSize;
import com.tcorigenes.tcorigenes.progression.client.StatSources.Cut;
import com.tcorigenes.tcorigenes.progression.client.StatSources.Source;
import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import com.tcorigenes.tcorigenes.weapon.Defense;
import com.tudominio.elementaldamage.ModAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Las stats finales del jugador en el arbol de habilidades (pedidos de alejandr0). Cada fila es el resultado de todo junto, y las que frenan daño dicen ademas que parte frenan: por si solas, y
 * contando encantamientos, efectos, clase y raza. Al pasar por una fila se abre al lado de donde sale cada punto, con el icono del item (y su tooltip), y como funciona ese atributo. Se arrastra.
 */
public final class PlayerStatsPanel {
    private static final int ROW_HEIGHT = 10, HEADER = 13, WIDTH = 196, SIDE = 186, GAP = 4, PAD = 5, ICON = 17, LINE = 9;
    private static final int BORDER = 0xFF7A1515, GOLD = 0xFFE8C84A, PALE = 0xFFC9BDBD, WHITE = 0xFFFFFFFF, GREEN = 0xFF7CE07C, RED = 0xFFF07070, AQUA = 0xFF8FE3F0, DIM = 0xFF9A8A8A;
    private static final String[] STEPS = {"base", "secundario", "primario"};
    private static final float[] BLOWS = {10.0F, 100.0F, 1000.0F, 10000.0F};
    private static final Block[] MINED = {Blocks.STONE, Blocks.OAK_LOG, Blocks.DIRT, Blocks.HAY_BLOCK};

    /** Como se lee: un numero, un porcentaje, o puntos que frenan una parte del golpe entero, de lo que lo perfora, o de lo que queda. */
    private enum Kind { NUMBER, PERCENT, GUARD, TOUGH, PLATE, MINING }

    private record Row(String id, Supplier<Attribute> attribute, Kind kind) {
        Component label() {
            return Component.translatable("pa.stats." + id);
        }

        boolean isMagic() {
            return id.endsWith("_magica") || id.endsWith("_magico");
        }
    }

    private static final List<Row> ROWS = new ArrayList<>();
    private static int panelX = 8, panelY = 50, lastScreenW = -1, lastScreenH = -1;
    /** La fila abierta, y lo que ocupan sus cuadros: queda abierta mientras el mouse siga en alguno, asi se llega a los iconos. */
    @Nullable
    private static Row open;
    private static int sideX, sideY, sideW, sideH;

    private static void row(String id, Supplier<Attribute> attribute, Kind kind) {
        ROWS.add(new Row(id, attribute, kind));
    }

    private static Supplier<Attribute> apothic(String name) {
        return () -> ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("attributeslib", name));
    }

    static {
        row("vida", () -> Attributes.MAX_HEALTH, Kind.NUMBER);
        row("proteccion", () -> Attributes.ARMOR, Kind.GUARD);
        row("proteccion_fisica", ModAttributes.PHYSICAL_PROTECTION, Kind.GUARD);
        row("proteccion_magica", ModAttributes.MAGIC_PROTECTION, Kind.GUARD);
        row("dureza", () -> Attributes.ARMOR_TOUGHNESS, Kind.TOUGH);
        row("dureza_fisica", ModAttributes.PHYSICAL_TOUGHNESS, Kind.TOUGH);
        row("dureza_magica", ModAttributes.MAGIC_TOUGHNESS, Kind.TOUGH);
        row("blindaje", ModAttributes.PLATING, Kind.PLATE);
        row("blindaje_fisico", ModAttributes.PHYSICAL_PLATING, Kind.PLATE);
        row("blindaje_magico", ModAttributes.MAGIC_PLATING, Kind.PLATE);
        row("ataque", () -> Attributes.ATTACK_DAMAGE, Kind.NUMBER);
        row("velocidad_ataque", () -> Attributes.ATTACK_SPEED, Kind.NUMBER);
        row("critico", ModAttributes.CRIT_DAMAGE, Kind.PERCENT);
        row("perforacion", apothic("armor_pierce"), Kind.NUMBER);
        row("rotura", apothic("armor_shred"), Kind.PERCENT);
        row("alcance", ForgeMod.ENTITY_REACH, Kind.NUMBER);
        row("movimiento", () -> Attributes.MOVEMENT_SPEED, Kind.NUMBER);
        row("mineria", apothic("mining_speed"), Kind.MINING);
        row("esquive", ModAttributes.DODGE_CHANCE, Kind.PERCENT);
        row("sigilo", ModAttributes.STEALTH, Kind.NUMBER);
        row("resiste_luz", ModAttributes.RESIST_LIGHT, Kind.PERCENT);
        row("resiste_fuego", ModAttributes.RESIST_FIRE, Kind.PERCENT);
        row("resiste_agua", ModAttributes.RESIST_WATER, Kind.PERCENT);
        row("resiste_lunar", ModAttributes.RESIST_LUNAR, Kind.PERCENT);
        row("resiste_ender", ModAttributes.RESIST_ENDER, Kind.PERCENT);
    }

    private PlayerStatsPanel() {
    }

    private static int height() {
        return HEADER + ROWS.size() * ROW_HEIGHT + PAD;
    }

    /** El punto esta sobre el panel o sobre lo que abrio al lado (ver SkillTreeScreen). */
    public static boolean isOver(double mouseX, double mouseY) {
        return isInside(mouseX, mouseY, panelX, panelY, WIDTH, height()) || open != null && isInside(mouseX, mouseY, sideX - GAP, sideY, sideW + GAP, sideH);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static void moveBy(double dx, double dy, int screenW, int screenH) {
        panelX = (int) Math.round(Math.max(0, Math.min(screenW - WIDTH, panelX + dx)));
        panelY = (int) Math.round(Math.max(0, Math.min(screenH - height(), panelY + dy)));
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, 0xF4240707, 0xF80E0303);
        g.renderOutline(x, y, w, h, BORDER);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x30FFFFFF);
    }

    /** x e y son solo donde aparece la primera vez en una pantalla de este tamaño. */
    public static void render(GuiGraphics g, Font font, int mouseX, int mouseY, int x, int y) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (g.guiWidth() != lastScreenW || g.guiHeight() != lastScreenH) {
            lastScreenW = g.guiWidth();
            lastScreenH = g.guiHeight();
            panelX = x;
            panelY = Math.max(0, Math.min(y, lastScreenH - height()));
        }
        if (!isOver(mouseX, mouseY)) {
            open = null;
        }
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 300.0F); // los iconos del arbol van arriba de todo lo demas
        frame(g, panelX, panelY, WIDTH, height());
        g.drawString(font, Component.translatable("pa.stats.titulo"), panelX + PAD, panelY + 3, GOLD, false);
        int rowY = panelY + HEADER;
        for (Row row : ROWS) {
            AttributeInstance instance = row.attribute().get() == null ? null : player.getAttribute(row.attribute().get());
            if (instance != null) {
                if (isInside(mouseX, mouseY, panelX, rowY, WIDTH, ROW_HEIGHT)) {
                    open = row;
                }
                if (open == row) {
                    g.fill(panelX + 1, rowY, panelX + WIDTH - 1, rowY + ROW_HEIGHT, 0x50A02020);
                }
                drawRow(g, font, player, row, instance, rowY + 1);
            }
            rowY += ROW_HEIGHT;
        }
        if (open != null) {
            drawSide(g, font, player, open, mouseX, mouseY);
        }
        g.pose().popPose();
    }

    private static void drawRow(GuiGraphics g, Font font, Player player, Row row, AttributeInstance instance, int y) {
        g.drawString(font, row.label(), panelX + PAD, y, PALE, false);
        int right = panelX + WIDTH - PAD;
        double value = value(player, row, instance);
        if (row.kind() == Kind.GUARD || row.kind() == Kind.TOUGH || row.kind() == Kind.PLATE) {
            double stops = stops(row, value);
            if (row.kind() == Kind.GUARD) {
                right = rightly(g, font, StatSources.percent(1.0 - (1.0 - stops) * StatSources.left(player, StatSources.cuts(player, row.isMagic()))), right, y, AQUA) - 5;
            }
            if (value > 0.0) {
                right = rightly(g, font, StatSources.percent(stops), right, y, GREEN) - 5;
            }
        }
        rightly(g, font, shown(row, value), right, y, WHITE);
    }

    private static int rightly(GuiGraphics g, Font font, String text, int right, int y, int color) {
        int x = right - font.width(text);
        g.drawString(font, text, x, y, color, false);
        return x;
    }

    private static String shown(Row row, double value) {
        return row.kind() == Kind.PERCENT ? StatSources.percent(value) : StatSources.number(value, false);
    }

    /** La parte que frenan esos puntos; del blindaje, contra el golpe mas debil. */
    private static double stops(Row row, double value) {
        return row.kind() == Kind.PLATE ? ArmorFormula.peak((float) value) : 1.0 - ArmorFormula.taken((float) value);
    }

    /** Del sigilo se muestra lo que vale, con el tope y la mejora de su raza; de la rotura, tambien lo que un demonio no mira; y de la mineria, lo que rinde lo que tiene en la mano. */
    private static double value(Player player, Row row, AttributeInstance instance) {
        return switch (row.id()) {
            case "sigilo" -> Stealth.points(player);
            case "rotura" -> 1.0 - (1.0 - instance.getValue()) * (isDemon(player) ? 1.0 - Defense.DEMON : 1.0);
            case "mineria" -> player.getDigSpeed(mined(player), null);
            default -> instance.getValue();
        };
    }

    private static boolean isDemon(Player player) {
        return EnderWarriorSize.raceOf(player) == Race.DEMONIO;
    }

    /** El bloque que mejor rompe con lo que tiene en la mano. */
    private static BlockState mined(Player player) {
        BlockState best = MINED[0].defaultBlockState();
        for (Block block : MINED) {
            best = player.getMainHandItem().getDestroySpeed(block.defaultBlockState()) > player.getMainHandItem().getDestroySpeed(best) ? block.defaultBlockState() : best;
        }
        return best;
    }

    // ------------------------------------------------------------------ al costado: de donde sale y como funciona

    private static List<Source> sources(Player player, Row row, AttributeInstance instance) {
        List<Source> sources = new ArrayList<>();
        if (row.kind() == Kind.MINING) {
            ItemStack tool = player.getMainHandItem();
            BlockState block = mined(player);
            if (!tool.isEmpty() && tool.getDestroySpeed(block) > 1.0F) {
                sources.add(new Source(tool, null, StatSources.number(tool.getDestroySpeed(block), false), tool.getHoverName(), true));
                int level = EnchantmentHelper.getBlockEfficiency(player);
                if (level > 0) {
                    sources.add(new Source(tool, null, "+" + (level * level + 1), Enchantments.BLOCK_EFFICIENCY.getFullname(level), true));
                }
            }
            if (player.hasEffect(MobEffects.DIG_SPEED)) {
                sources.add(new Source(ItemStack.EMPTY, MobEffects.DIG_SPEED, "+" + StatSources.percent(0.2 * (player.getEffect(MobEffects.DIG_SPEED).getAmplifier() + 1)), MobEffects.DIG_SPEED.getDisplayName(), true));
            }
            if (player.hasEffect(MobEffects.DIG_SLOWDOWN)) {
                sources.add(new Source(ItemStack.EMPTY, MobEffects.DIG_SLOWDOWN, "x" + StatSources.number(Math.pow(0.3, Math.min(4, player.getEffect(MobEffects.DIG_SLOWDOWN).getAmplifier() + 1)), false), MobEffects.DIG_SLOWDOWN.getDisplayName(), false));
            }
        }
        if (row.id().equals("rotura") && isDemon(player)) {
            sources.add(new Source(ItemStack.EMPTY, null, "+" + StatSources.percent(Defense.DEMON), Component.literal(Race.DEMONIO.getDisplayName()), true));
        }
        sources.addAll(StatSources.of(player, instance, row.kind() == Kind.PERCENT));
        return sources;
    }

    /** Lo que se explica de cada fila, ya partido en renglones. */
    private static List<FormattedCharSequence> help(Font font, Player player, Row row, double value, int width) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        String key = "pa.stats.ayuda." + row.id();
        if (I18n.exists(key)) {
            lines.addAll(font.split(Component.translatable(key), width));
        }
        if (row.kind() == Kind.PLATE && value > 0.0) {
            lines.add(FormattedCharSequence.EMPTY);
            for (float blow : BLOWS) {
                lines.addAll(font.split(Component.translatable("pa.stats.contra", StatSources.number(blow, false), StatSources.percent(ArmorFormula.plated(blow, (float) value))), width));
            }
        }
        if (row.id().equals("sigilo")) {
            lines.addAll(font.split(Component.translatable("pa.sigilo.vista", StatSources.percent(Stealth.unseen(player))), width));
            lines.addAll(font.split(Component.translatable("pa.sigilo.alarma", StatSources.percent(Stealth.quiet(player))), width));
            lines.addAll(font.split(Component.translatable("pa.sigilo.pulso", StatSources.percent(Stealth.steady(player))), width));
        }
        return lines;
    }

    private static void drawSide(GuiGraphics g, Font font, Player player, Row row, int mouseX, int mouseY) {
        AttributeInstance instance = player.getAttribute(row.attribute().get());
        double value = value(player, row, instance);
        List<Source> sources = sources(player, row, instance);
        List<Cut> cuts = row.kind() == Kind.GUARD ? StatSources.cuts(player, row.isMagic()) : List.of();
        List<FormattedCharSequence> help = help(font, player, row, value, SIDE - PAD * 2);
        boolean stops = row.kind() == Kind.GUARD || row.kind() == Kind.TOUGH || row.kind() == Kind.PLATE;
        int tall = PAD + 11 + LINE * STEPS.length + 2 + (stops ? LINE + 2 : 0) + Math.max(1, sources.size()) * ICON + (row.kind() == Kind.GUARD ? LINE + 5 + Math.max(1, cuts.size()) * ICON : 0) + PAD;
        int helpTall = help.isEmpty() ? 0 : PAD + 12 + help.size() * LINE + PAD;
        boolean apart = panelX + WIDTH + GAP * 2 + SIDE * 2 <= g.guiWidth();
        sideX = panelX + WIDTH + GAP + SIDE <= g.guiWidth() ? panelX + WIDTH + GAP : panelX - GAP - SIDE;
        sideW = apart && helpTall > 0 ? SIDE * 2 + GAP : SIDE;
        sideH = Math.max(tall, apart || helpTall == 0 ? helpTall : tall + GAP + helpTall);
        sideY = Math.max(0, Math.min(panelY, g.guiHeight() - sideH));
        frame(g, sideX, sideY, SIDE, tall);
        int x = sideX + PAD, y = sideY + PAD;
        g.drawString(font, Component.empty().append(row.label()).append(": " + shown(row, value)), x, y, GOLD, false);
        y += 11;
        if (stops) {
            g.drawString(font, Component.translatable(row.kind() == Kind.GUARD ? "pa.stats.frena" : row.kind() == Kind.TOUGH ? "pa.stats.frena_perforado" : "pa.stats.frena_hasta", StatSources.percent(stops(row, value))), x, y, GREEN, false);
            y += LINE + 2;
        }
        double[] steps = StatSources.steps(instance);
        String explained = null;
        for (int i = 0; i < STEPS.length; i++) { // la cuenta, paso por paso
            String shown = i == 0 ? StatSources.number(steps[0], row.kind() == Kind.PERCENT) : (steps[i] < 0.0 ? "" : "+") + StatSources.percent(steps[i]);
            g.drawString(font, Component.translatable("pa.stats.paso." + STEPS[i], shown), x, y, i == 0 || steps[i] == 0.0 ? DIM : steps[i] > 0.0 ? GREEN : RED, false);
            explained = isInside(mouseX, mouseY, sideX, y - 1, SIDE, LINE) ? STEPS[i] : explained;
            y += LINE;
        }
        y += 2;
        Source touched = null;
        for (Source source : sources) {
            touched = drawSource(g, font, source, x, y, mouseX, mouseY) ? source : touched;
            y += ICON;
        }
        if (sources.isEmpty()) {
            g.drawString(font, Component.translatable("pa.stats.nada"), x, y + 4, DIM, false);
            y += ICON;
        }
        if (row.kind() == Kind.GUARD) {
            g.fill(x, y + 1, sideX + SIDE - PAD, y + 2, BORDER);
            g.drawString(font, Component.translatable("pa.stats.con_todo", StatSources.percent(1.0 - (1.0 - stops(row, value)) * StatSources.left(player, cuts))), x, y + 4, AQUA, false);
            y += LINE + 5;
            for (Cut cut : cuts) {
                touched = drawSource(g, font, cut.source(), x, y, mouseX, mouseY) ? cut.source() : touched;
                y += ICON;
            }
            if (cuts.isEmpty()) {
                g.drawString(font, Component.translatable("pa.stats.sin_extras"), x, y + 4, DIM, false);
            }
        }
        if (!help.isEmpty()) {
            int hx = apart ? sideX + SIDE + GAP : sideX, hy = apart ? sideY : sideY + tall + GAP;
            frame(g, hx, hy, SIDE, helpTall);
            g.drawString(font, Component.translatable("pa.stats.como"), hx + PAD, hy + PAD, GOLD, false);
            int lineY = hy + PAD + 12;
            for (FormattedCharSequence line : help) {
                g.drawString(font, line, hx + PAD, lineY, PALE, false);
                lineY += LINE;
            }
        }
        if (explained != null) {
            g.renderTooltip(font, font.split(Component.translatable("pa.stats.paso." + explained + ".ayuda"), 200), mouseX, mouseY);
        } else if (touched != null && !touched.item().isEmpty()) {
            g.renderTooltip(font, touched.item(), mouseX, mouseY);
        } else if (touched != null && touched.effect() != null) {
            g.renderTooltip(font, touched.effect().getDisplayName(), mouseX, mouseY);
        }
    }

    /** Dibuja una linea y dice si el mouse esta sobre su icono. */
    private static boolean drawSource(GuiGraphics g, Font font, Source source, int x, int y, int mouseX, int mouseY) {
        g.fill(x, y, x + 16, y + 16, 0x60000000);
        if (!source.item().isEmpty()) {
            g.renderItem(source.item(), x, y);
        } else if (source.effect() != null) {
            g.blit(x, y, 0, 16, 16, Minecraft.getInstance().getMobEffectTextures().get(source.effect()));
        } else {
            g.drawCenteredString(font, "*", x + 8, y + 4, DIM);
        }
        g.drawString(font, source.amount(), x + 20, y + 4, source.good() ? GREEN : RED, false);
        int nameX = x + 24 + font.width(source.amount());
        g.drawString(font, font.plainSubstrByWidth(source.name().getString(), x + SIDE - PAD * 2 - nameX), nameX, y + 4, PALE, false);
        return isInside(mouseX, mouseY, x, y, 16, 16);
    }
}
