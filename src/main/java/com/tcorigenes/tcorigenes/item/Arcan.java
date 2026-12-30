// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.RegistryObject;

/** El arcan, la moneda de los reinos: bronce, plata, oro, diamante y cosmisium. Nueve de una hacen una de la que sigue. Los precios se cuentan en monedas de bronce. */
public final class Arcan {
    public static final List<String> METALS = List.of("bronze", "silver", "gold", "diamond", "cosmisium");
    private static final int RATE = 9;

    private Arcan() {
    }

    private static List<Item> coins() {
        return ModItems.ARCANS.stream().map(RegistryObject::get).toList();
    }

    /** Ese valor en la menor cantidad de monedas, de la mas cara a la mas barata. */
    public static List<ItemStack> of(int value) {
        List<ItemStack> out = new ArrayList<>();
        List<Item> coins = coins();
        for (int i = coins.size() - 1, worth = (int) Math.pow(RATE, i); i >= 0; i--, worth /= RATE) {
            if (value >= worth) {
                out.add(new ItemStack(coins.get(i), value / worth));
                value %= worth;
            }
        }
        return out;
    }

    /** Lo que vale esa moneda, o cero si no es una. */
    private static int worth(ItemStack stack) {
        int i = coins().indexOf(stack.getItem());
        return i < 0 ? 0 : (int) Math.pow(RATE, i) * stack.getCount();
    }

    /** Todo lo que lleva encima. */
    public static long purse(Player player) {
        long total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            total += worth(player.getInventory().getItem(i));
        }
        return total;
    }

    public static void pay(Player player, int value) {
        of(value).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
    }

    /** Le cobra, con vuelto; false si no le alcanza. Empieza por las monedas mas chicas. */
    public static boolean charge(Player player, int value) {
        if (purse(player) < value) {
            return false;
        }
        Inventory bag = player.getInventory();
        int left = value;
        for (Item coin : coins()) {
            for (int i = 0; i < bag.getContainerSize() && left > 0; i++) {
                ItemStack stack = bag.getItem(i);
                if (stack.is(coin)) {
                    int one = worth(stack) / stack.getCount(), used = Math.min(stack.getCount(), (left + one - 1) / one);
                    stack.shrink(used);
                    left -= used * one;
                }
            }
        }
        if (left < 0) {
            pay(player, -left);
        }
        return true;
    }
}
