// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.Juices;
import com.tcorigenes.tcorigenes.item.drink.Drink;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Lo que hace cada bebida con alcohol, debajo del nombre. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class DrinkTooltip {
    private DrinkTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (Juices.isJuice(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("pa.jugo.comida").withStyle(ChatFormatting.GOLD));
            return;
        }
        Drink drink = Drink.of(event.getItemStack());
        if (drink == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("pa.bebida.cordura", Math.round(drink.vessel().calm * 100)).withStyle(ChatFormatting.AQUA));
        if (drink.strong()) {
            lines.add(Component.translatable(drink.vessel() == Drink.Vessel.FLASK ? "pa.bebida.fuerte.petaca" : "pa.bebida.fuerte").withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.translatable("pa.bebida.cuenta." + drink.vessel().name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("pa.bebida.borrachera").withStyle(ChatFormatting.DARK_GRAY));
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
    }
}
