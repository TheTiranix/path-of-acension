// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item.drink;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Cuanto tiene y cuanto pega cada bebida con alcohol: las de Valoria y las nuestras (Drinks). */
public record Drink(Vessel vessel, boolean strong) {
    /** calm: cordura que devuelve, de 0 a 1. Cuenta ademas como la parte de una botella que es. */
    public enum Vessel {
        BOTTLE(1.0F), FLASK(0.6F), CUP(0.3F);

        public final float calm;

        Vessel(float calm) {
            this.calm = calm;
        }
    }

    /** Las once variantes, con las que pegan fuerte. */
    static final List<String> KINDS = List.of("akvavit", "cognac", "kvass", "liquor", "mead", "rum", "sake", "whiskey", "red_wine", "white_wine", "beer");
    static final List<String> STRONG = List.of("akvavit", "cognac", "liquor", "rum", "whiskey");
    private static final Map<String, Drink> VALORIA = Map.ofEntries(bottle("akvavit"), bottle("cognac"), bottle("kvass"), bottle("liquor"), bottle("mead"), bottle("rum"), bottle("sake"), bottle("whiskey"), bottle("wine"),
            Map.entry("beer_cup", new Drink(Vessel.CUP, false)), Map.entry("rum_cup", new Drink(Vessel.CUP, true)));

    private static Map.Entry<String, Drink> bottle(String kind) {
        return Map.entry(kind + "_bottle", new Drink(Vessel.BOTTLE, STRONG.contains(kind)));
    }

    /** Si no tiene alcohol, null. */
    @Nullable
    public static Drink of(ItemStack stack) {
        if (stack.getItem() instanceof DrinkItem own) {
            return own.drink();
        }
        if (stack.getItem() instanceof PlaceableWine) {
            return PlaceableWine.DRINK;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("valoria") ? VALORIA.get(id.getPath()) : null;
    }
}
