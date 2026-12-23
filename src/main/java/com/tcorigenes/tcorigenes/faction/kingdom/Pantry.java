// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Lo que hay en los barriles: la comida escasea, y la buena casi no se ve. Nada que se pueda plantar. Se llena al generar y no con una tabla de botin: con
 * tabla saldria la moneda (coinflip) por un pan.
 */
final class Pantry {
    private static final List<Item> PLAIN = List.of(Items.BREAD, Items.DRIED_KELP, Items.COD, Items.ROTTEN_FLESH, Items.COOKIE, Items.BREAD, Items.COOKED_COD, Items.BAKED_POTATO);
    private static final List<Item> GOOD = List.of(Items.COOKED_BEEF, Items.COOKED_CHICKEN, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE, Items.COOKED_MUTTON);
    private static final List<Item> JUNK = List.of(Items.STICK, Items.BOWL, Items.STRING, Items.PAPER, Items.COAL, Items.GLASS_BOTTLE, Items.LEATHER, Items.CLAY_BALL);

    /** Barriles con algo de comer en toda la ciudad, segun el tamaño. */
    private static final int[] MEALS = {10, 18, 28, 3, 5, 8};

    private Pantry() {
    }

    /** Hay ciudades con 30 barriles y otras con 500: la comida es la misma en todas, repartida. */
    static void fill(Container barrel, int barrels, int size, RandomSource random) {
        float share = (float) MEALS[size] / Math.max(1, barrels);
        if (random.nextFloat() < Math.min(0.4F, share)) {
            put(barrel, random, PLAIN, 3);
        }
        if (random.nextFloat() < Math.min(0.04F, share * 0.1F)) {
            put(barrel, random, GOOD, 2);
        }
        for (int i = random.nextInt(3); i > 0; i--) {
            put(barrel, random, JUNK, 4);
        }
    }

    private static void put(Container barrel, RandomSource random, List<Item> from, int most) {
        barrel.setItem(random.nextInt(barrel.getContainerSize()), new ItemStack(from.get(random.nextInt(from.size())), 1 + random.nextInt(most)));
    }
}
