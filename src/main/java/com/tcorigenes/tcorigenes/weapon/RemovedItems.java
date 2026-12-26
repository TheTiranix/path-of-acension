// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Armas "eliminadas" del pack (tipos repetidos entre Variant Tools y Basic Weapons: se deja la daga de
 * Variant Tools y la glaive de Basic Weapons; y se sacan las picas, hachas grandes y hachas de mano).
 * Los items de otros mods no se pueden borrar del registro: se sacan de las recetas (KubeJS), de la
 * pestaña creativa y de JEI, y si llegan a aparecer en un inventario (loot, cofres) se descartan.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class RemovedItems {
    public static final Set<ResourceLocation> IDS = new HashSet<>();
    /** Los que se cambian por otro en vez de perderse: el zafiro de Valoria por el de Ice and Fire. */
    private static final Map<ResourceLocation, ResourceLocation> INSTEAD = Map.of(
            ResourceLocation.parse("valoria:sapphire_gem"), ResourceLocation.parse("iceandfire:sapphire_gem"),
            ResourceLocation.parse("valoria:sapphire_block"), ResourceLocation.parse("iceandfire:sapphire_block"),
            ResourceLocation.parse("valoria:sapphire_ore"), ResourceLocation.parse("iceandfire:sapphire_ore"),
            ResourceLocation.parse("valoria:deepslate_sapphire_ore"), ResourceLocation.parse("tcorigenes:deepslate_sapphire_ore"),
            ResourceLocation.parse("valoria:sapphire_crystal"), ResourceLocation.parse("iceandfire:sapphire_gem"));

    static {
        IDS.addAll(INSTEAD.keySet());
        String[] materials = {"wooden", "stone", "iron", "golden", "diamond", "netherite"};
        for (String piece : new String[] {"more_useful_copper:copper_axe", "more_useful_copper:copper_pickaxe", "more_useful_copper:copper_shovel", "more_useful_copper:copper_hoe", "more_useful_copper:copper_sword", "more_useful_copper:copper_helmet", "more_useful_copper:copper_chestplate", "more_useful_copper:copper_leggings", "more_useful_copper:copper_boots"}) {
            IDS.add(ResourceLocation.parse(piece));
        }
        for (String material : materials) {
            for (String type : new String[] {"pike", "greataxe", "handaxe", "glaive"}) {
                IDS.add(ResourceLocation.fromNamespaceAndPath("vtaw_mw", material + "_" + type));
            }
            IDS.add(ResourceLocation.fromNamespaceAndPath("basicweapons", material + "_dagger"));
        }
    }

    private RemovedItems() {
    }

    public static boolean isRemoved(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && IDS.contains(id);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().offhand, player.getInventory().armor)) {
            for (int i = 0; i < list.size(); i++) {
                if (!list.get(i).isEmpty() && isRemoved(list.get(i))) {
                    ResourceLocation other = INSTEAD.get(ForgeRegistries.ITEMS.getKey(list.get(i).getItem()));
                    list.set(i, other == null ? ItemStack.EMPTY : new ItemStack(ForgeRegistries.ITEMS.getValue(other), list.get(i).getCount()));
                }
            }
        }
    }

    /** Fuera de la pestaña creativa (y por lo tanto del buscador del creativo). */
    @EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD)
    public static final class CreativeHider {
        private CreativeHider() {
        }

        @SubscribeEvent
        public static void onTabContents(BuildCreativeModeTabContentsEvent event) {
            List<ItemStack> toRemove = new ArrayList<>();
            for (var entry : event.getEntries()) {
                if (isRemoved(entry.getKey())) {
                    toRemove.add(entry.getKey());
                }
            }
            toRemove.forEach(stack -> event.getEntries().remove(stack));
        }
    }
}
