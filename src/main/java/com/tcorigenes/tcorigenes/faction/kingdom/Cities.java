// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Random;

/** Arma el plano de cada reino. size: 0 aldea, 1 villa, 2 capital. */
public final class Cities {
    /** 112 + el borde de terreno (ver KingdomPiece) es casi el maximo: una estructura llega a 8 chunks de su inicio. */
    public static final int[] RADIUS = {48, 80, 112};

    private Cities() {
    }

    public static Blueprint build(String id, int size, long seed) {
        Blueprint bp = new Blueprint(RADIUS[size], id.equals("pater_2") ? -46 : -14, 100);
        // cada ciudad cae girada distinto; con semillas chicas (el visor) queda mirando al sur
        Kit k = new Kit(bp, new Random(seed)).at(0, 0, 0, (int) (seed >>> 33) & 3);
        switch (id) {
            case "pater_1" -> CityPaterPlains.build(k, size);
            case "pater_2" -> CityPaterSky.build(k, size);
            case "filis" -> CityFilis.build(k, size);
            case "deiros_1" -> CityDeirosBadlands.build(k, size);
            case "deiros_2" -> CityDeirosInferno.build(k, size);
            case "luna" -> CityLuna.build(k, size);
            case "meidris_1" -> CityMeidrisForest.build(k, size);
            case "meidris_2" -> CityMeidrisElven.build(k, size);
            case "hereje" -> CityHeretic.build(k, size);
            default -> throw new IllegalArgumentException("reino desconocido: " + id);
        }
        if (size > 0 && bp.stair == null) {
            Random deep = new Random(seed * 17 + 3);
            switch (id) {
                case "deiros_1", "luna" -> Sewers.dig(bp, deep, "cut_sandstone*4|smooth_sandstone*3|sandstone", "smooth_sandstone", "water[level=0]", "lantern");
                case "deiros_2" -> Sewers.dig(bp, deep, "polished_blackstone_bricks*5|cracked_polished_blackstone_bricks*2", "polished_blackstone_brick", "lava[level=0]", "soul_lantern");
                case "meidris_1", "hereje" -> Sewers.dig(bp, deep, "cobblestone*4|mossy_cobblestone*3", "mossy_cobblestone", "water[level=0]", "lantern");
                default -> Sewers.dig(bp, deep, "stone_bricks*4|mossy_stone_bricks*3|cracked_stone_bricks*2", "mossy_stone_brick", "water[level=0]", "lantern");
            }
        }
        Finish.apply(bp, switch (id) {
            case "pater_2", "meidris_2" -> "birch";
            case "deiros_1" -> "acacia";
            case "deiros_2" -> "crimson";
            case "meidris_1", "hereje" -> "spruce";
            default -> "dark_oak";
        }, id.equals("luna") || id.equals("deiros_2") ? "soul_lantern" : "lantern", style(id), new Random(seed * 31 + 7), size);
        bp.connect();
        return bp;
    }

    /** Con que se arman las salas de adentro: madera de los muebles, tabiques y color del reino. */
    private static Interiors.Style style(String id) {
        return switch (id) {
            case "pater_1" -> new Interiors.Style("dark_oak", "stone_bricks*5|cracked_stone_bricks", "blue", "yellow", "polished_andesite*3|smooth_stone",
                    new String[] {"polished_diorite", "blue_concrete", "dark_oak_planks"}, "dark_oak", "brick", "glass_pane");
            case "pater_2" -> new Interiors.Style("birch", "smooth_quartz*4|quartz_bricks", "light_blue", "yellow", "smooth_quartz*3|polished_diorite",
                    new String[] {"smooth_quartz", "light_blue_concrete", "quartz_bricks"}, "quartz", "stone_brick", "light_blue_stained_glass_pane");
            case "filis" -> new Interiors.Style("spruce", "white_concrete*4|calcite", "pink", "white", "polished_andesite*3|stone_bricks",
                    new String[] {"bamboo_planks", "bamboo_mosaic", "spruce_planks"}, "spruce", "deepslate_brick", "dark_oak_fence");
            case "deiros_1" -> new Interiors.Style("acacia", "smooth_sandstone*3|cut_sandstone", "orange", "red", "smooth_sandstone*3|cut_sandstone",
                    new String[] {"cut_red_sandstone", "smooth_sandstone", "orange_terracotta"}, "smooth_red_sandstone", "mud_brick", "acacia_fence");
            case "deiros_2" -> new Interiors.Style("crimson", "polished_blackstone_bricks*5|cracked_polished_blackstone_bricks", "red", "black",
                    "polished_blackstone_bricks*3|red_nether_bricks", new String[] {"polished_blackstone", "red_nether_bricks", "crimson_planks"}, "polished_blackstone_brick", "nether_brick", "red_stained_glass_pane");
            case "luna" -> new Interiors.Style("dark_oak", "cut_sandstone*3|smooth_sandstone", "purple", "yellow", "smooth_sandstone*3|cut_sandstone",
                    new String[] {"purpur_block", "smooth_sandstone", "blue_terracotta"}, "purpur", "mud_brick", "purple_stained_glass_pane");
            case "meidris_1" -> new Interiors.Style("oak", "spruce_planks", "green", "brown", "oak_planks*3|spruce_planks",
                    new String[] {"oak_planks", "dark_oak_planks", "moss_block"}, "oak", "stone_brick", "oak_fence");
            case "meidris_2" -> new Interiors.Style("birch", "end_stone_bricks*4|birch_planks", "lime", "white", "end_stone_bricks*3|birch_planks",
                    new String[] {"end_stone_bricks", "birch_planks", "moss_block"}, "birch", "stone_brick", "lime_stained_glass_pane");
            default -> new Interiors.Style("spruce", "spruce_planks*3|dark_oak_planks", "red", "white", "spruce_planks*3|dark_oak_planks",
                    new String[] {"spruce_planks", "dark_oak_planks", "stripped_dark_oak_log[axis=y]"}, "spruce", "deepslate_brick", "spruce_fence");
        };
    }
}
