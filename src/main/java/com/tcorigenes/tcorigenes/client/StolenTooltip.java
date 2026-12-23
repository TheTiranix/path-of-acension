// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.social.Stolen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** "Robado en ...": se ve cuales objetos lo pueden delatar. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class StolenTooltip {
    private StolenTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Kingdom kingdom = event.getItemStack().hasTag() ? Kingdom.byId(event.getItemStack().getTag().getString(Stolen.MARK)) : null;
        if (kingdom != null) {
            event.getToolTip().add(1, Component.translatable("pa.robado.marca", kingdom.getDisplayName()).withStyle(ChatFormatting.RED));
        }
    }
}
