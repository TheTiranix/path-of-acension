// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TippedArrowItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Que hace cada efecto de una pocion, debajo de su renglon. Apothic Attributes ya lo escribe si es uno solo y el mod trae el texto; los que faltaban estan en nuestro idioma como "efecto.desc". */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class PotionHints {
    private PotionHints() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof PotionItem) && !(event.getItemStack().getItem() instanceof TippedArrowItem)) {
            return;
        }
        List<Component> lines = event.getToolTip();
        for (MobEffectInstance instance : PotionUtils.getMobEffects(event.getItemStack())) {
            String key = key(instance.getEffect());
            if (key == null || lines.stream().anyMatch(line -> line.getString().equals(I18n.get(key)))) {
                continue;
            }
            String name = instance.getEffect().getDisplayName().getString();
            int at = 1;
            while (at < lines.size() && !lines.get(at).getString().contains(name)) {
                at++;
            }
            lines.add(Math.min(at + 1, lines.size()), Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static String key(MobEffect effect) {
        for (String suffix : new String[] {".desc", ".description"}) {
            if (I18n.exists(effect.getDescriptionId() + suffix)) {
                return effect.getDescriptionId() + suffix;
            }
        }
        return null;
    }
}
