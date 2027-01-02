// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.datafixers.util.Pair;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

/**
 * Los efectos que da cada objeto y cuando, si su descripcion no los nombra. Estan en item_effects.json, medidos en el juego objeto por objeto (golpear, usar, llevar puesto, comer), porque cada mod los pone en su codigo.
 * Cada renglon es "cuando efecto nivel ticks porcentaje".
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ItemEffects {
    private static final String FILE = "/assets/tcorigenes/item_effects.json";
    private static Map<String, List<String>> known;

    private ItemEffects() {
    }

    private static Map<String, List<String>> known() {
        if (known == null) {
            known = Map.of();
            try (InputStream in = ItemEffects.class.getResourceAsStream(FILE)) {
                known = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, List<String>>>() { }.getType());
            } catch (IOException | RuntimeException e) {
                LogManager.getLogger().warn("[tcorigenes] No se pudo leer {}", FILE, e);
            }
        }
        return known;
    }

    /** Despues de los demas mods, para ver lo que ya dijeron. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent event) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        List<String> own = id == null ? null : known().get(id.toString());
        if (own == null) {
            return;
        }
        List<Component> lines = event.getToolTip();
        List<Component> fresh = new ArrayList<>();
        for (String entry : own) {
            String[] part = entry.split(" ");
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation(part[1]));
            if (effect == null) {
                continue;
            }
            String name = effect.getDisplayName().getString().toLowerCase();
            if (lines.stream().skip(1).noneMatch(line -> line.getString().toLowerCase().contains(name))) {
                fresh.add(line(part, effect, percent(event.getItemStack().getItem(), part, effect)));
            }
        }
        int at = 1;
        while (at < lines.size() && !(lines.get(at).getContents() instanceof TranslatableContents text && text.getKey().contains(".modifiers."))) {
            at++;
        }
        while (at > 1 && lines.get(at - 1).getString().isEmpty()) {
            at--; // el renglon en blanco que separa los atributos queda debajo
        }
        lines.addAll(at, fresh);
    }

    /** La comida dice ella misma con que frecuencia da cada efecto. */
    private static int percent(Item item, String[] part, MobEffect effect) {
        if (part[0].equals("eat") && item.getFoodProperties() != null) {
            for (Pair<MobEffectInstance, Float> own : item.getFoodProperties().getEffects()) {
                if (own.getFirst() != null && own.getFirst().getEffect() == effect) {
                    return Math.round(own.getSecond() * 100.0F);
                }
            }
        }
        return Integer.parseInt(part[4]);
    }

    private static Component line(String[] part, MobEffect effect, int percent) {
        int level = Integer.parseInt(part[2]), ticks = Integer.parseInt(part[3]);
        MutableComponent what = effect.getDisplayName().copy();
        if (level > 1) {
            what.append(" ").append(level <= 10 ? Component.translatable("enchantment.level." + level) : Component.literal(Integer.toString(level)));
        }
        if (ticks > 0) {
            what.append(" (" + (ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format("%.1f", ticks / 20.0)) + " s)");
        }
        what.withStyle(effect.getCategory().getTooltipFormatting());
        MutableComponent when = Component.translatable("pa.efecto." + part[0]);
        return (percent < 100 ? when.append(" ").append(Component.translatable("pa.efecto.chance", percent)) : when).append(": ").withStyle(ChatFormatting.GRAY).append(what);
    }
}
