// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.knowledge.Ingredients;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TomeReadPacket;
import com.tudominio.testamentodelacarne.crafting.Tier3ShapedRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;

/** Un tomo abierto: portada con su grabado, texto, un esquema, recetas dibujadas y, al final, todo lo que enseña. Al llegar a la ultima hoja se aprende. */
public final class TomeScreen extends Screen {
    private static final int PAGE_W = 146, PAGE_H = 186, MARGIN = 12, INNER = PAGE_W - MARGIN * 2;
    private static final int INK = 0xFF3A2A1C, FADED = 0xFF8A6F4E, PAPER = 0xFFEBDDBB, PAPER_DARK = 0xFFD8C69C, SLOT = 0x40785A36;
    private static final float SMALL = 0.8F;
    private static final int COLUMNS = 6, ROWS = 7, EXAMPLES = 4;

    /** Una hoja se dibuja con (g, x, y): la esquina de adentro del margen. */
    private interface Leaf {
        void draw(GuiGraphics g, int x, int y, int mouseX, int mouseY);
    }

    private final String id;
    /** Que libro del tomo es (item.TomeItem). El primero cuenta la historia; los demas van derecho a las recetas. */
    private final int volume;
    private final boolean offhand;
    private final List<Leaf> leaves = new ArrayList<>();
    private int spread;
    private boolean read;
    private ItemStack pointed = ItemStack.EMPTY;

    private TomeScreen(String id, int volume, boolean offhand) {
        super(volume == 0 ? Component.translatable("item.tcorigenes.tomo_" + id) : Component.translatable("pa.saber.libro", Component.translatable("item.tcorigenes.tomo_" + id), volume, Tomes.VOLUMES));
        this.id = id;
        this.volume = volume;
        this.offhand = offhand;
    }

    public static void open(String id, int volume, boolean offhand) {
        Minecraft.getInstance().setScreen(new TomeScreen(id, volume, offhand));
    }

    @Override
    protected void init() {
        leaves.clear();
        Tomes.Tome tome = Tomes.get(id);
        if (tome == null || minecraft.level == null) {
            return;
        }
        leaves.add(this::cover);
        boolean first = volume <= 1;
        for (int i = 0; i < tome.textos() && first; i++) {
            Component text = Component.translatable("pa.tomo." + id + "." + i);
            leaves.add((g, x, y, mx, my) -> text(g, text, x, y + 4, INNER, INK));
        }
        if (first) {
            leaves.add((g, x, y, mx, my) -> scheme(g, tome, x, y, mx, my));
        }
        List<Item> all = Tomes.taughtBy(Tomes.name(id, volume));
        // en los libros sueltos los ejemplos son de los suyos
        List<Item> shown = (volume == 0 ? tome.recetas().stream().map(TomeScreen::item) : all.stream()).filter(item -> item != Items.AIR && Ingredients.recipe(minecraft.level, item) != null).limit(EXAMPLES).toList();
        for (int i = 0; i < shown.size(); i += 2) {
            List<Item> pair = shown.subList(i, Math.min(i + 2, shown.size()));
            leaves.add((g, x, y, mx, my) -> {
                for (int k = 0; k < pair.size(); k++) {
                    recipe(g, pair.get(k), x, y + k * 82, mx, my);
                }
            });
        }
        for (int i = 0; i < all.size(); i += COLUMNS * ROWS) {
            List<Item> part = all.subList(i, Math.min(i + COLUMNS * ROWS, all.size()));
            leaves.add((g, x, y, mx, my) -> index(g, part, all.size(), x, y, mx, my));
        }
        spread = Math.min(spread, last());
    }

    private static Item item(String name) {
        return ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(name));
    }

    private int last() {
        return Math.max(0, (leaves.size() - 1) / 2);
    }

    // ------------------------------------------------------------------ hojas

    private void cover(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        g.blit(ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/tomo/" + id + ".png"), x + (INNER - 96) / 2, y, 0, 0.0F, 0.0F, 96, 96, 96, 96);
        int at = y + 106;
        for (FormattedCharSequence line : font.split(title, INNER)) {
            g.drawString(font, line, x + (INNER - font.width(line)) / 2, at, INK, false);
            at += 10;
        }
        text(g, Component.translatable("pa.tomo." + id + ".autor").withStyle(Style.EMPTY.withItalic(true)), x, at + 6, INNER, FADED);
    }

    /** Texto un poco mas chico que el comun, para que entre un parrafo largo. */
    private int text(GuiGraphics g, Component text, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, (int) (width / SMALL));
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(SMALL, SMALL, 1.0F);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 0, i * 10, color, false);
        }
        g.pose().popPose();
        return y + (int) (lines.size() * 10 * SMALL);
    }

    private void scheme(GuiGraphics g, Tomes.Tome tome, int x, int y, int mouseX, int mouseY) {
        int at = y + 8;
        for (List<String> row : tome.esquema()) {
            int width = row.stream().mapToInt(s -> s.length() == 1 ? 9 : 18).sum();
            int left = x + (INNER - width) / 2;
            g.fill(x, at - 5, x + INNER, at + 23, 0x18785A36);
            for (String cell : row) {
                if (cell.length() == 1) {
                    g.drawString(font, cell.equals(">") ? "\u2192" : cell, left + 1, at + 5, FADED, false);
                    left += 9;
                } else {
                    icon(g, new ItemStack(item(cell)), left, at, mouseX, mouseY);
                    left += 18;
                }
            }
            at += 38;
        }
        text(g, Component.translatable("pa.tomo." + id + ".pie").withStyle(Style.EMPTY.withItalic(true)), x, at + 2, INNER, FADED);
    }

    private void recipe(GuiGraphics g, Item item, int x, int y, int mouseX, int mouseY) {
        Recipe<?> recipe = Ingredients.recipe(minecraft.level, item);
        ItemStack result = new ItemStack(item);
        g.drawString(font, font.plainSubstrByWidth(result.getHoverName().getString(), INNER), x, y, INK, false);
        List<Ingredient> parts = recipe.getIngredients();
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : recipe instanceof Tier3ShapedRecipe big ? big.getWidth() : Math.min(3, Math.max(1, parts.size()));
        int side = Math.max(3, width), cell = side > 3 ? 12 : 18;
        for (int i = 0; i < side * side; i++) {
            g.fill(x + i % side * cell + 1, y + 11 + i / side * cell, x + i % side * cell + cell, y + 10 + i / side * cell + cell, SLOT);
        }
        int height = (parts.size() + width - 1) / width, dx = (side - width) / 2, dy = Math.max(0, (side - height) / 2);
        for (int i = 0; i < parts.size() && i < side * side; i++) {
            ItemStack[] options = parts.get(i).getItems();
            if (options.length > 0) {
                ItemStack stack = options[(int) (System.currentTimeMillis() / 1200 % options.length)];
                scaled(g, stack, x + (i % width + dx) * cell, y + 10 + (i / width + dy) * cell, cell / 18.0F, mouseX, mouseY);
            }
        }
        g.drawString(font, "\u2192", x + side * cell + 7, y + 10 + side * cell / 2 - 4, FADED, false);
        icon(g, result, x + side * cell + 22, y + 10 + side * cell / 2 - 9, mouseX, mouseY);
    }

    private void index(GuiGraphics g, List<Item> part, int total, int x, int y, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("pa.saber.indice", total), x, y, INK, false);
        for (int i = 0; i < part.size(); i++) {
            icon(g, new ItemStack(part.get(i)), x + i % COLUMNS * 20 + 1, y + 14 + i / COLUMNS * 21, mouseX, mouseY);
        }
    }

    private void icon(GuiGraphics g, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        scaled(g, stack, x, y, 1.0F, mouseX, mouseY);
    }

    private void scaled(GuiGraphics g, ItemStack stack, int x, int y, float scale, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(x + 1, y + 1, 0.0F);
        g.pose().scale(scale, scale, scale);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        if (mouseX >= x && mouseY >= y && mouseX < x + 18 * scale && mouseY < y + 18 * scale) {
            pointed = stack;
        }
    }

    // ------------------------------------------------------------------ libro

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        pointed = ItemStack.EMPTY;
        int left = width / 2 - PAGE_W, top = (height - PAGE_H) / 2;
        g.fill(left - 5, top - 5, left + PAGE_W * 2 + 5, top + PAGE_H + 5, 0xFF2C1D14);
        g.fill(left - 3, top - 3, left + PAGE_W * 2 + 3, top + PAGE_H + 3, 0xFF5A3B26);
        for (int side = 0; side < 2; side++) {
            int x = left + side * PAGE_W;
            g.fill(x, top, x + PAGE_W, top + PAGE_H, PAPER);
            for (int i = 0; i < 10; i++) { // la sombra del lomo
                int at = side == 0 ? x + PAGE_W - 1 - i : x + i;
                g.fill(at, top, at + 1, top + PAGE_H, (int) (70 * (1.0F - i / 10.0F)) << 24 | 0x5A3B26);
            }
            g.renderOutline(x + 5, top + 5, PAGE_W - 10, PAGE_H - 10, PAPER_DARK);
            int page = spread * 2 + side;
            if (page < leaves.size()) {
                leaves.get(page).draw(g, x + MARGIN, top + MARGIN, mouseX, mouseY);
                String number = Integer.toString(page + 1);
                g.drawString(font, number, x + (PAGE_W - font.width(number)) / 2, top + PAGE_H - 14, FADED, false);
            }
        }
        if (spread > 0) {
            g.drawString(font, "\u2190", left + 10, top + PAGE_H - 15, INK, false);
        }
        if (spread < last()) {
            g.drawString(font, "\u2192", left + PAGE_W * 2 - 17, top + PAGE_H - 15, INK, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (!pointed.isEmpty()) {
            g.renderTooltip(font, pointed, mouseX, mouseY);
        }
        if (!read && !leaves.isEmpty() && spread == last()) {
            read = true;
            Networking.sendToServer(new TomeReadPacket(offhand));
        }
    }

    private void turn(int way) {
        int next = Math.max(0, Math.min(last(), spread + way));
        if (next != spread) {
            spread = next;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && Math.abs(x - width / 2.0) < PAGE_W + 5) {
            turn(x < width / 2.0 ? -1 : 1);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        turn(amount > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 262 || key == 267) { // flecha derecha, avance de pagina
            turn(1);
            return true;
        }
        if (key == 263 || key == 266) {
            turn(-1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
