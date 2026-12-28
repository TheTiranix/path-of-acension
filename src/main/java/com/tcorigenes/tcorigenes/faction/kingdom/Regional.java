// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Los materiales de cada reino segun el bioma donde cayo la ciudad: la misma arquitectura, con la madera y la piedra de la zona. El bioma que no
 * figura usa los materiales de siempre. Cada cambio es "familia vieja>familia nueva" y vale para todas las piezas (tablas, escaleras, losas, cercas...).
 */
public final class Regional {
    private static final String[] QUALIFIERS = {"", "stripped_", "cracked_", "chiseled_", "mossy_", "smooth_", "cut_", "polished_", "cobbled_"};
    private static final Map<String, String> CHANGES = Map.ofEntries(
            // Pater: el gotico de las llanuras
            Map.entry("pater_1/sunflower_plains", "dark_oak>oak spruce>birch deepslate_tile>mud_brick cracked_deepslate_tile>mud_brick deepslate_brick>mud_brick blue_concrete>yellow_concrete blue_wool>yellow_wool"),
            Map.entry("pater_1/meadow", "dark_oak>spruce oak>spruce cobblestone>cobbled_deepslate brick>deepslate_tile white_terracotta>light_gray_terracotta"),
            // Pater: la ciudad del cielo
            Map.entry("pater_2/snowy_slopes", "blue_concrete>light_blue_concrete blue_wool>light_blue_wool yellow_concrete>white_concrete honeycomb_block>snow_block birch>spruce sandstone>quartz"),
            Map.entry("pater_2/frozen_peaks", "blue_concrete>light_blue_concrete blue_wool>light_blue_wool yellow_concrete>packed_ice honeycomb_block>packed_ice birch>spruce"),
            Map.entry("pater_2/jagged_peaks", "blue_concrete>cyan_concrete blue_wool>cyan_wool birch>spruce sandstone>polished_andesite"),
            Map.entry("pater_2/windswept_hills", "blue_concrete>green_concrete blue_wool>green_wool birch>oak"),
            Map.entry("pater_2/windswept_gravelly_hills", "blue_concrete>gray_concrete blue_wool>gray_wool birch>spruce sandstone>polished_andesite"),
            Map.entry("pater_2/skyroot_grove", "blue_concrete>yellow_concrete blue_wool>yellow_wool"),
            Map.entry("pater_2/skyroot_forest", "blue_concrete>green_concrete blue_wool>lime_wool birch>oak"),
            Map.entry("pater_2/skyroot_woodland", "blue_concrete>purple_concrete blue_wool>purple_wool birch>dark_oak"),
            // Filis
            Map.entry("filis/beach", "dark_oak>oak spruce>birch gravel>sand moss_block>sand coarse_dirt>sand dark_prismarine>prismarine_brick stone_brick>sandstone cobblestone>sandstone"),
            Map.entry("filis/flower_forest", "spruce>cherry dark_oak>mangrove deepslate_tile>purpur"),
            Map.entry("filis/birch_forest", "spruce>birch dark_oak>spruce dark_prismarine>deepslate_brick"),
            Map.entry("filis/old_growth_birch_forest", "spruce>birch dark_oak>oak deepslate_tile>mud_brick"),
            // Deiros: badlands y sabana
            Map.entry("deiros_1/savanna", "red_sandstone>sandstone red_terracotta>brown_terracotta red_concrete>orange_concrete calcite>smooth_sandstone orange_terracotta>yellow_terracotta"),
            Map.entry("deiros_1/savanna_plateau", "red_sandstone>mud_brick red_terracotta>white_terracotta red_concrete>white_concrete orange_terracotta>brown_terracotta"),
            Map.entry("deiros_1/eroded_badlands", "sandstone>red_sandstone red_sandstone>sandstone red_concrete>black_concrete red_terracotta>black_terracotta"),
            Map.entry("deiros_1/wooded_badlands", "acacia>dark_oak packed_mud>mossy_cobblestone red_sandstone>brick red_terracotta>green_terracotta red_concrete>green_concrete"),
            // Deiros: el Nether
            Map.entry("deiros_2/desert", "polished_blackstone_brick>red_sandstone polished_blackstone>red_sandstone crimson>acacia nether_brick>brick"),
            Map.entry("deiros_2/soul_sand_valley", "crimson>warped red_nether_brick>nether_brick red_concrete>cyan_concrete red_wool>cyan_wool"),
            Map.entry("deiros_2/basalt_deltas", "nether_brick>polished_deepslate red_nether_brick>deepslate_brick crimson>dark_oak"),
            // Luna
            Map.entry("luna/taiga", "dark_oak>spruce purple_concrete>blue_concrete purple_terracotta>blue_terracotta purple_wool>blue_wool purple_stained_glass>blue_stained_glass"),
            Map.entry("luna/old_growth_spruce_taiga", "dark_oak>spruce purple_concrete>black_concrete purple_terracotta>gray_terracotta purple_wool>black_wool deepslate_brick>mossy_stone_brick"),
            Map.entry("luna/archwood_forest", "dark_oak>cherry purple_concrete>magenta_concrete purple_terracotta>magenta_terracotta purple_wool>magenta_wool"),
            // Meidris
            Map.entry("meidris_1/windswept_forest", "oak>spruce dark_oak>spruce cobblestone>cobbled_deepslate stone_brick>deepslate_brick"),
            Map.entry("meidris_1/old_growth_pine_taiga", "oak>spruce spruce>dark_oak cobblestone>mossy_cobblestone stone_brick>mossy_stone_brick"),
            Map.entry("meidris_2/jungle", "birch>jungle oak>jungle"),
            Map.entry("meidris_2/sparse_jungle", "birch>acacia oak>jungle"),
            Map.entry("meidris_2/bamboo_jungle", "birch>jungle dark_oak>mangrove"),
            Map.entry("meidris_2/swamp", "birch>oak smooth_quartz>polished_andesite"),
            Map.entry("meidris_2/mangrove_swamp", "birch>mangrove oak>mangrove"),
            Map.entry("meidris_2/dense_forest", "birch>dark_oak"),
            Map.entry("meidris_2/enchanted_forest", "birch>cherry"),
            Map.entry("meidris_2/oak_savannah", "birch>acacia"),
            // Herejes
            Map.entry("hereje/snowy_taiga", "oak>spruce dark_oak>spruce mossy_cobblestone>cobblestone"),
            Map.entry("hereje/grove", "oak>spruce cobblestone>polished_andesite"),
            Map.entry("hereje/ice_spikes", "cobblestone>packed_ice dark_oak>spruce"),
            Map.entry("hereje/glacier", "cobblestone>packed_ice dark_oak>spruce"),
            Map.entry("hereje/snowy_forest", "oak>birch dark_oak>oak"),
            Map.entry("hereje/warped_forest", "oak>warped dark_oak>crimson spruce>warped cobblestone>polished_blackstone_brick stone_brick>polished_blackstone_brick"));

    private Regional() {
    }

    /** biome: solo el nombre, sin el mod. Devuelve null si ahi se usan los materiales de siempre. */
    /** La ciudad del cielo como la recuerda Nythros: pizarra, purpur y piedra del End donde habia marmol, y cristal donde habia arboles. */
    private static final String VOID = "quartz_pillar>purpur_pillar smooth_quartz>polished_deepslate quartz_bricks>deepslate_bricks chiseled_quartz_block>chiseled_deepslate quartz_block>deepslate_tiles"
            + " quartz>deepslate_tile calcite>end_stone_bricks polished_diorite>end_stone_bricks diorite>end_stone_brick sandstone>deepslate_tile cut_sandstone>polished_deepslate"
            + " yellow_concrete>purple_concrete honeycomb_block>amethyst_block gold_block>crying_obsidian blue_concrete>black_concrete blue_wool>black_wool light_blue>purple yellow>magenta"
            + " sea_lantern>shroomlight birch_leaves>purple_stained_glass spruce_leaves>purple_stained_glass spruce_log>purpur_pillar spruce_fence>end_stone_brick_wall birch>dark_oak moss_block>sculk grass_block>end_stone dirt>end_stone coarse_dirt>end_stone dripstone_block>obsidian"
            + " azure_bluet>air oxeye_daisy>air lily_of_the_valley>air white_tulip>air flowering_azalea>amethyst_block cobblestone>deepslate_tiles stone_bricks>deepslate_bricks stone_brick>deepslate_brick";

    public static String changes(String kingdom, String biome) {
        return kingdom.equals("nythros_2") ? VOID : CHANGES.get(kingdom + "/" + biome);
    }

    /** El bloque con los cambios aplicados; el mismo de antes si no le toca ninguno o si la pieza nueva no existe. */
    public static String apply(String state, String changes, Predicate<String> exists) {
        if (changes == null) {
            return state;
        }
        String base = Blueprint.base(state);
        for (String change : changes.split(" ")) {
            String from = change.substring(0, change.indexOf('>'));
            String to = change.substring(change.indexOf('>') + 1);
            for (String q : QUALIFIERS) {
                if (!base.startsWith(q + from)) {
                    continue;
                }
                String rest = base.substring(q.length() + from.length());
                if (!rest.isEmpty() && !rest.startsWith("_") && !rest.equals("s")) {
                    continue; // "oak" no es "oakum"
                }
                String plural = rest.startsWith("s") || rest.isEmpty() ? "s" : "";
                // los troncos del Nether se llaman de otra manera
                String trunk = switch (rest) {
                    case "_log" -> "_stem";
                    case "_stem" -> "_log";
                    case "_wood" -> "_hyphae";
                    case "_hyphae" -> "_wood";
                    default -> rest;
                };
                for (String name : new String[] {q + to + rest, q + to + trunk, to + rest, to + trunk, to, to + plural, to + "_block", to + "_bricks"}) {
                    if (exists.test(name) && (rest.length() < 2 || name.endsWith(rest) || name.endsWith(trunk))) {
                        String traits = state.substring(base.length());
                        // las hojas y el pasto tienen propiedades que un vidrio o una piedra no: con ellas el bloque no existe
                        boolean lost = traits.startsWith("[persistent=") && !name.endsWith("_leaves") || traits.startsWith("[snowy=") && !name.equals("podzol") && !name.equals("mycelium");
                        return lost ? name : name + traits;
                    }
                }
                return state;
            }
        }
        return state;
    }
}
