// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Los tomos: que objetos enseña a hacer cada uno. Salen de data/tcorigenes/saberes.json (ver tools/gen_tomos.py). Lo que no esta en ninguno lo sabe hacer
 * todo el mundo: es lo que se arma con madera, piedra, lana, comida y lo demas que se junta sin fundir metales.
 */
public final class Tomes {
    /** En el orden en que aparecen en el modo creativo. */
    public static final List<String> IDS = List.of("metalurgia_1", "metalurgia_2", "metalurgia_3", "metalurgia_4", "botanica_1", "botanica_2", "construccion", "mecanica_1", "mecanica_2", "ferrocarril",
            "ingenieria", "viajero", "arcana_1", "arcana_2", "caza", "carne", "abismo", "celestial");
    /** Los colores no cambian la receta: el que sabe hacer uno sabe hacerlos todos. */
    private static final List<String> COLORS = List.of("light_blue", "light_gray", "white", "orange", "magenta", "yellow", "lime", "pink", "gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    /** Cada tomo son cinco libros: el numero va en el objeto y, donde se guarda un nombre, despues de este signo. Sin numero (los de antes) es el tomo entero. */
    public static final int VOLUMES = 5;
    private static final String VOLUME = "#";

    /** nivel: 0 a 3, que tan lejos hay que ir para encontrarlo. esquema: filas de objetos, con ">" y "+" en el medio. */
    public record Tome(int nivel, int textos, List<List<String>> esquema, List<String> recetas, List<String> objetos) {
    }

    private static Map<String, Tome> all;
    private static Map<Item, String> owner;
    private static Map<String, List<Item>> families;

    private Tomes() {
    }

    private static synchronized void load() {
        if (owner != null) {
            return;
        }
        Map<String, Tome> read = Map.of();
        try (var in = Tomes.class.getResourceAsStream("/data/tcorigenes/saberes.json"); var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            read = new Gson().fromJson(reader, new TypeToken<LinkedHashMap<String, Tome>>() { }.getType());
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("[tcorigenes] No se pudieron leer los tomos: nadie va a tener que aprender recetas", e);
        }
        Map<Item, String> owners = new IdentityHashMap<>();
        Map<String, List<Item>> byFamily = new HashMap<>();
        read.forEach((id, tome) -> {
            for (String name : tome.objetos()) {
                Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(name));
                if (item != null && item != Items.AIR) {
                    owners.put(item, id);
                    byFamily.computeIfAbsent(family(name), k -> new ArrayList<>()).add(item);
                }
            }
        });
        all = read;
        families = byFamily;
        owner = owners;
    }

    private static String family(String name) {
        String out = "_" + name.replace(":", ":_") + "_";
        for (String color : COLORS) {
            out = out.replace("_" + color + "_", "_*_");
        }
        return out;
    }

    /** El tomo que enseña a hacer eso, o null si no hace falta que nadie lo enseñe. */
    @Nullable
    public static String teaching(Item item) {
        load();
        return owner.get(item);
    }

    /** Todo lo que hay para aprender. */
    public static Set<Item> subjects() {
        load();
        return Collections.unmodifiableSet(owner.keySet());
    }

    public static String name(String id, int volume) {
        return volume == 0 ? id : id + VOLUME + volume;
    }

    @Nullable
    public static Tome get(String id) {
        load();
        return all.get(id);
    }

    /** Lo que enseña un tomo entero o, si el nombre trae numero, ese libro: su quinta parte. */
    public static List<Item> taughtBy(String name) {
        int mark = name.indexOf(VOLUME), volume = mark < 0 ? 0 : Integer.parseInt(name.substring(mark + 1));
        Tome tome = get(mark < 0 ? name : name.substring(0, mark));
        List<Item> items = tome == null ? List.of() : tome.objetos().stream().map(item -> ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(item))).filter(item -> item != null && item != Items.AIR).toList();
        return volume == 0 ? items : items.subList(items.size() * (volume - 1) / VOLUMES, items.size() * volume / VOLUMES);
    }

    /** Ese objeto y los que son iguales en otro color. */
    public static List<Item> family(Item item) {
        load();
        return families.getOrDefault(family(ForgeRegistries.ITEMS.getKey(item).toString()), List.of(item));
    }
}
