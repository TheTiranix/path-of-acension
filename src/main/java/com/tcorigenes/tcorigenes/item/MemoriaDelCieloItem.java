// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Se ofrece en el altar de Pater para subir al Cielo (ver HeavenGate). El texto cuenta como se arma el lugar. */
public class MemoriaDelCieloItem extends Item {
    public MemoriaDelCieloItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tcorigenes.heaven.item.lore").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        for (int i = 1; i <= 3; i++) {
            tooltip.add(Component.translatable("tcorigenes.heaven.item." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
