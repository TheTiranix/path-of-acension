// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/** El compendio de nombres arcanos, con la pantalla de los libros del juego: una persona por pagina. */
public final class CompendiumPages {
    private static final Style RUNES = Style.EMPTY.withFont(new ResourceLocation("minecraft", "alt")).withColor(ChatFormatting.DARK_PURPLE);

    private CompendiumPages() {
    }

    public static void open(ListTag names) {
        List<FormattedText> pages = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            CompoundTag one = names.getCompound(i);
            MutableComponent page = Component.literal(one.getString("Nombre") + "\n").withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD);
            page.append(Component.translatable("kingdom.tcorigenes." + one.getString("Reino")).withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.DARK_GRAY)));
            page.append(Component.literal("\n\n" + one.getString("Arcano").toLowerCase(java.util.Locale.ROOT) + "\n\n").withStyle(RUNES.withBold(false)));
            page.append(Component.literal(one.getString("Arcano")).withStyle(Style.EMPTY.withBold(false).withItalic(true).withColor(ChatFormatting.DARK_PURPLE)));
            pages.add(page);
        }
        if (pages.isEmpty()) {
            pages.add(Component.translatable("pa.compendio.vacio").withStyle(ChatFormatting.DARK_GRAY));
        }
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return pages.size();
            }

            @Override
            public FormattedText getPageRaw(int page) {
                return pages.get(page);
            }
        }));
    }
}
