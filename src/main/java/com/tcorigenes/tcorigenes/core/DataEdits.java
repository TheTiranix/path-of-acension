// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Cambios a las recetas y al botin de otros mods, hechos sobre el texto recien leido (ver DataEditsMixin): asi alcanza con el jar, sin depender de en que
 * orden se cargan los mods ni de los scripts del pack.
 */
public final class DataEdits {
    /** Recetas que ya no van. */
    private static final Set<String> GONE = Set.of("valoria:sapphire_block", "valoria:sapphire_from_block", "valoria:sapphire_gem_from_smelting",
            "valoria:sapphire_gem_from_blasting", "valoria:deepslate_sapphire_gem_from_smelting", "valoria:deepslate_sapphire_gem_from_blasting",
            "born_in_chaos_v1:nightmare_mask_k", "born_in_chaos_v1:nightmare_robe_k", "born_in_chaos_v1:nightmare_pantsk", "born_in_chaos_v1:nightmare_boots_k",
            "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate", "minecraft:chainmail_leggings", "minecraft:chainmail_boots"); // las de Ice and Fire, solo con cadenas
    /** Los sets de Iron's Spellbooks con receta propia nuestra (ver tools/gen_mage_sets.py). */
    private static final List<String> OWN_SETS = List.of("cryomancer_", "shadowwalker_", "pumpkin_", "wandering_magician_", "cultist_", "electromancer_", "archevoker_");
    /** Armas y herramientas de otros mods que van en las mesas de nivel 2 y 3, con la forma acomodada para que quede centrada y simetrica. */
    private static final Map<String, List<String>> CENTERED = new HashMap<>(Map.of(
            "aether:gravitite_axe", List.of(" # ", "#/#", " / "), "aether:zanite_axe", List.of(" # ", "#/#", " / "),
            "aether:gravitite_hoe", List.of("#/#", " / "), "aether:zanite_hoe", List.of("#/#", " / "),
            "born_in_chaos_v1:great_reaper_ax_k", List.of("aaa", "bab", " b "), "born_in_chaos_v1:intoxicating_dagger_k", List.of(" a ", "aba", " c "),
            "born_in_chaos_v1:nightmare_scythe_k", List.of("aba", " c ", " c ")));

    static {
        for (String tool : List.of("axe", "hoe", "pickaxe", "shovel", "sword")) {
            CENTERED.put("panascraftrpgmod:the_king_of_the_abyss_" + tool + "_recipe", List.of("cbc", "ada", " e "));
        }
        for (String metal : List.of("iceandfire:dragonsteel_ice", "iceandfire:dragonsteel_fire", "iceandfire:dragonsteel_lightning", "cataclysm:black_steel")) {
            boolean steel = metal.startsWith("cataclysm"); // cada mod llama distinto a los mismos lugares
            CENTERED.put(metal + "_axe", steel ? List.of(" X ", "X#X", " # ") : List.of(" M ", "MHM", " H "));
            CENTERED.put(metal + "_hoe", steel ? List.of("X#X", " # ") : List.of("MHM", " H "));
        }
        CENTERED.put("irons_spellbooks:amethyst_rapier", List.of(" A ", "CAC", " W "));
        CENTERED.put("irons_spellbooks:spellbreaker", List.of(" M ", "DMD", " W "));
        CENTERED.put("born_in_chaos_v1:frostbitten_blade_craft", List.of("aaa", "aba", " c "));
        CENTERED.put("born_in_chaos_v1:soul_saber_k", List.of(" b ", "aca", " d "));
    }

    private DataEdits() {
    }

    /** Lo que ahora se hace de otra forma. Las armas de netherite de Variant Tools y Basic Weapons ya no salen de las de diamante en la mesa de herreria: se hacen con las de dark metal. */
    private static boolean isReplaced(ResourceLocation id) {
        if (id.getNamespace().equals("irons_spellbooks")) {
            return OWN_SETS.stream().anyMatch(set -> List.of("helmet", "chestplate", "leggings", "boots").contains(id.getPath().replace(set, "")));
        }
        return (id.getNamespace().equals("vtaw_mw") || id.getNamespace().equals("basicweapons")) && id.getPath().startsWith("netherite_");
    }

    /** Nuestros cofres llevan cosas de muchos mods: lo de uno que no esta se saltea, en vez de perderse la tabla entera. */
    private static void prune(JsonArray entries) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            JsonObject entry = entries.get(i).getAsJsonObject();
            String type = entry.get("type").getAsString();
            if (type.equals("minecraft:item") && !ForgeRegistries.ITEMS.containsKey(ResourceLocation.parse(entry.get("name").getAsString()))
                    || !BuiltInRegistries.LOOT_POOL_ENTRY_TYPE.containsKey(ResourceLocation.parse(type))) {
                entries.remove(i);
            }
        }
    }

    public static void apply(String directory, Map<ResourceLocation, JsonElement> files) {
        boolean recipes = directory.equals("recipes");
        if (!recipes && !directory.equals("loot_tables")) {
            return;
        }
        if (recipes) {
            files.keySet().removeIf(id -> GONE.contains(id.toString()) || isReplaced(id));
        }
        if (!recipes) {
            files.forEach((id, json) -> {
                if (id.getNamespace().equals("tcorigenes") && json.isJsonObject() && json.getAsJsonObject().has("pools")) {
                    json.getAsJsonObject().getAsJsonArray("pools").forEach(pool -> prune(pool.getAsJsonObject().getAsJsonArray("entries")));
                }
            });
        }
        files.replaceAll((id, json) -> {
            List<String> centered = recipes ? CENTERED.get(id.toString()) : null;
            if (centered != null && json.isJsonObject() && json.getAsJsonObject().has("pattern")) {
                JsonArray rows = new JsonArray();
                centered.forEach(rows::add);
                json.getAsJsonObject().add("pattern", rows);
                return json;
            }
            if (id.getNamespace().equals("ars_nouveau") && id.getPath().startsWith("battlemage_")) {
                return JsonParser.parseString(json.toString().replace("\"minecraft:diamond_", "\"testamentodelacarne:sapphire_")); // tambien en el aparato va con zafiro
            }
            if (id.getNamespace().equals("ars_nouveau") && (id.getPath().startsWith("arcanist_") || id.getPath().startsWith("sorcerer_"))) {
                return JsonParser.parseString(json.toString().replace("\"ars_nouveau:magebloom_fiber\"", "\"testamentodelacarne:fragmento_de_memoria\"")); // como en la mesa
            }
            if (!recipes && id.toString().equals("born_in_chaos_v1:blocks/dark_metal_deposit")) {
                return JsonParser.parseString(json.toString().replace("\"born_in_chaos_v1:pieceofdarkmetal\"", "\"tcorigenes:raw_dark_metal\"")); // en bruto, como los metales comunes
            }
            if (!id.getNamespace().equals("valoria")) {
                return json;
            }
            String text = json.toString(); // el zafiro de Valoria ya no existe: todo usa el de Ice and Fire
            return text.contains("\"valoria:sapphire_gem\"") ? JsonParser.parseString(text.replace("\"valoria:sapphire_gem\"", "\"iceandfire:sapphire_gem\"")) : json;
        });
    }
}
