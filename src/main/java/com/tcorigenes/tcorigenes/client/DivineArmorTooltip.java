// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.datafixers.util.Either;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** Los cuatro sets divinos: el nombre y la linea CELESTIAL GRADE en letras de arcoiris que van cambiando de color, y lo que da el set completo (ver ClimateImmunity). */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class DivineArmorTooltip {
    private DivineArmorTooltip() {
    }

    /** Cual de las cuatro es, como en los textos tooltip.tcorigenes.divine. */
    private static String which(ItemStack stack) {
        String path = ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
        return path.startsWith("solar_crystal_") ? "solar" : path.startsWith("lunar_stone_") ? "lunar" : path.startsWith("divine_primal_") ? "primal" : "polar";
    }

    private static Either<FormattedText, TooltipComponent> line(String key, net.minecraft.ChatFormatting color) {
        return Either.left(Component.translatable("tooltip.tcorigenes.divine." + key).withStyle(color));
    }

    private static boolean isDivine(ItemStack stack) {
        ResourceLocation id = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.toString().startsWith("testamentodelacarne:divine_") || id != null && id.getNamespace().equals("celestisynth")
                && (id.getPath().startsWith("solar_crystal_") || id.getPath().startsWith("lunar_stone_"))
                && !id.getPath().endsWith("_block");
    }

    /** Una vuelta entera al arcoiris cada cuatro segundos; entre una letra y la siguiente hay un veinteavo de vuelta. */
    private static int rainbow(int letter) {
        float hue = (System.currentTimeMillis() % 4000L) / 4000.0F - letter / 20.0F;
        return java.awt.Color.HSBtoRGB(hue, 0.75F, 1.0F) & 0xFFFFFF;
    }

    /** Texto con un color por letra, del arcoiris en movimiento. */
    private static MutableComponent wave(String text, Style base) {
        MutableComponent result = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            result.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(base.withColor(rainbow(i)).withBold(true)));
        }
        return result;
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        if (!isDivine(event.getItemStack())) {
            return;
        }
        List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
        if (elements.isEmpty()) {
            return;
        }
        // igual que las armas de Celestisynth: el nombre y la linea CELESTIAL GRADE cambian de color letra por letra y se mueven con el tiempo
        FormattedText first = elements.get(0).left().orElse(null);
        if (first != null) {
            elements.set(0, Either.left(wave(first.getString(), first instanceof Component name ? name.getStyle() : Style.EMPTY)));
        }
        String gradeText = Component.translatable("item.celestisynth.celestial_tier").getString();
        if (elements.stream().noneMatch(e -> e.left().map(t -> t.getString().equals(gradeText)).orElse(false))) {
            elements.add(1, Either.left(wave(gradeText, Style.EMPTY)));
        } else {
            for (int i = 0; i < elements.size(); i++) {
                if (elements.get(i).left().map(t -> t.getString().equals(gradeText)).orElse(false)) {
                    elements.set(i, Either.left(wave(gradeText, Style.EMPTY)));
                }
            }
        }
        String which = which(event.getItemStack());
        elements.addAll(Math.min(2, elements.size()), List.of(line("full", net.minecraft.ChatFormatting.GOLD), line("climate", net.minecraft.ChatFormatting.YELLOW),
                line(which + ".1", net.minecraft.ChatFormatting.YELLOW), line(which + ".2", net.minecraft.ChatFormatting.YELLOW), line(which + ".3", net.minecraft.ChatFormatting.YELLOW)));
    }
}
