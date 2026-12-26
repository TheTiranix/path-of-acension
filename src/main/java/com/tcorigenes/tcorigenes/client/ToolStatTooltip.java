// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.Tr;
import com.tcorigenes.tcorigenes.weapon.ToolBalance;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DiggerItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** Velocidad y nivel de minado en el tooltip de TODAS las herramientas de excavar (picos, hachas, palas, azadas y paxeles). */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ToolStatTooltip {
    private ToolStatTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ToolBalance.Stat stat = ToolBalance.statOf(ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem()));
        if (stat == null && event.getItemStack().getItem() instanceof DiggerItem digger) {
            // el resto de las herramientas del pack (vanilla y de otros mods): la velocidad y el nivel de su propio material
            try {
                var tier = digger.getTier();
                if (tier != null) {
                    stat = new ToolBalance.Stat(tier.getSpeed() / ToolBalance.DIAMOND_SPEED, tier.getLevel());
                }
            } catch (RuntimeException ignored) {
                // algun mod con tier raro (ej. armas de Cataclysm con forma de herramienta): sin datos de minado
            }
        }
        if (stat == null) {
            return;
        }
        String speed = String.format(Locale.ROOT, "%.2f", stat.speed());
        event.getToolTip().add(Component.literal(Tr.f("Velocidad de minado: %s", speed)).withStyle(ChatFormatting.DARK_GREEN));
        event.getToolTip().add(Component.literal(Tr.f("Nivel de minado: %s", stat.level())).withStyle(ChatFormatting.DARK_GREEN));
    }
}
