// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.item.drink.Drinks;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lo que hay en los barriles: pan, galletas y algo de tomar cada tanto; la comida buena casi no se ve. Nada que se pueda plantar. Se llena al generar y no con una tabla de botin: con
 * tabla saldria la moneda (coinflip) por un pan.
 */
final class Pantry {
    private static final List<Item> PLAIN = List.of(Items.BREAD, Items.DRIED_KELP, Items.COD, Items.ROTTEN_FLESH, Items.COOKIE, Items.BREAD, Items.COOKED_COD, Items.BAKED_POTATO, Items.BREAD, Items.COOKIE, Items.APPLE);
    private static final List<String> DRINKS = List.of("purified_water_bottle", "purified_water_bottle", "apple_juice", "sweet_berry_juice", "melon_juice", "pumpkin_juice", "glow_berry_juice");
    private static final List<Item> GOOD = List.of(Items.COOKED_BEEF, Items.COOKED_CHICKEN, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE, Items.COOKED_MUTTON);
    private static final List<Item> JUNK = List.of(Items.STICK, Items.BOWL, Items.STRING, Items.PAPER, Items.COAL, Items.GLASS_BOTTLE, Items.LEATHER, Items.CLAY_BALL);

    /** Barriles con algo de comer en toda la ciudad, segun el tamaño. */
    private static final int[] MEALS = {18, 34, 54, 6, 10, 15};

    private Pantry() {
    }

    /** Hay ciudades con 30 barriles y otras con 2500: la comida se reparte entre todos, con un minimo por barril para que abrirlos valga la pena. */
    static void fill(Container barrel, int barrels, int size, RandomSource random) {
        float share = (float) MEALS[size] / Math.max(1, barrels);
        if (random.nextFloat() < Mth.clamp(share, 0.12F, 0.55F)) {
            put(barrel, random, PLAIN, 3);
        }
        if (random.nextFloat() < Mth.clamp(share * 0.6F, 0.07F, 0.35F)) {
            // la bebida es de Tough As Nails; sin el, una botella de agua
            Item drink = ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails", DRINKS.get(random.nextInt(DRINKS.size()))));
            barrel.setItem(random.nextInt(barrel.getContainerSize()), drink == null || drink == Items.AIR ? PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER) : new ItemStack(drink));
        }
        if (random.nextFloat() < Math.min(0.04F, share * 0.1F)) {
            put(barrel, random, GOOD, 2);
        }
        for (int i = random.nextInt(3); i > 0; i--) {
            put(barrel, random, JUNK, 4);
        }
        if (random.nextFloat() < Math.min(0.05F, share * 0.12F)) {
            barrel.setItem(random.nextInt(barrel.getContainerSize()), Drinks.any(random));
        }
    }

    private static void put(Container barrel, RandomSource random, List<Item> from, int most) {
        barrel.setItem(random.nextInt(barrel.getContainerSize()), new ItemStack(from.get(random.nextInt(from.size())), 1 + random.nextInt(most)));
    }
}
