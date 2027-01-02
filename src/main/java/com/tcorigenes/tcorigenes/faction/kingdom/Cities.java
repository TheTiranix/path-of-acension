// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Random;

/** Arma el plano de cada reino. size: 0 aldea, 1 villa, 2 capital. */
public final class Cities {
    /** 112 + el borde de terreno (ver KingdomPiece) es casi el maximo: una estructura llega a 8 chunks de su inicio. */
    public static final int[] RADIUS = {48, 80, 112};
    /** Las listas por tamaño siguen con lo de un barrio de afuera de cada uno: tamaño + SUBURB. */
    static final int SUBURB = 3;

    private Cities() {
    }

    /** Tiene una muralla con puertas alrededor (Kit.gates), se haya armado ya su plano o no. */
    public static boolean isWalled(String id, int size) {
        return switch (id) {
            case "pater_1", "luna" -> size == 2;
            case "deiros_2", "meidris_1", "hereje", "nythros_1" -> size > 0;
            default -> false;
        };
    }

    public static Blueprint build(String id, int size, long seed) {
        Blueprint bp = new Blueprint(RADIUS[size], id.equals("pater_2") || id.equals("nythros_2") ? -46 : -14, 100);
        draw(bp, id, size, seed);
        if (size > 0 && bp.stair == null) {
            Random deep = new Random(seed * 17 + 3);
            switch (id) {
                case "deiros_1", "luna" -> Sewers.dig(bp, deep, "cut_sandstone*4|smooth_sandstone*3|sandstone", "smooth_sandstone", "water[level=0]", "lantern");
                case "deiros_2" -> Sewers.dig(bp, deep, "polished_blackstone_bricks*5|cracked_polished_blackstone_bricks*2", "polished_blackstone_brick", "lava[level=0]", "soul_lantern");
                case "nythros_1" -> Sewers.dig(bp, deep, "deepslate_bricks*4|cracked_deepslate_bricks|cobbled_deepslate*2", "deepslate_brick", "water[level=0]", "soul_lantern");
                case "meidris_1", "hereje" -> Sewers.dig(bp, deep, "cobblestone*4|mossy_cobblestone*3", "mossy_cobblestone", "water[level=0]", "lantern");
                default -> Sewers.dig(bp, deep, "stone_bricks*4|mossy_stone_bricks*3|cracked_stone_bricks*2", "mossy_stone_brick", "water[level=0]", "lantern");
            }
        }
        bp.armed = size > 0 || id.equals("pater_2") || id.equals("nythros_2"); // solo se salvan las aldeas sin muralla
        finish(bp, id, size, seed);
        return bp;
    }

    /** Un barrio de afuera (1 a 4, ver Town): el plano esta centrado en su cuadrante. */
    static Blueprint buildSuburb(String id, int size, long seed, int part, Town town) {
        Blueprint bp = Suburbs.draw(id, size, seed, part, town);
        finish(bp, id, size + SUBURB, seed + part);
        Suburbs.clip(bp, size, part, town);
        return bp;
    }

    /** El casco dibujado en una sola capa: alcanza para saber que columnas ocupa. */
    static Blueprint sketch(String id, int size, long seed) {
        Blueprint bp = new Blueprint(RADIUS[size], 0, 1);
        draw(bp, id, size, seed);
        return bp;
    }

    private static void draw(Blueprint bp, String id, int size, long seed) {
        // cada ciudad cae girada distinto; con semillas chicas (el visor) queda mirando al sur
        Kit k = new Kit(bp, new Random(seed)).at(0, 0, 0, (int) (seed >>> 33) & 3);
        bp.smithy = style(id);
        switch (id) {
            case "pater_1" -> CityPaterPlains.build(k, size);
            case "pater_2", "nythros_2" -> CityPaterSky.build(k, size); // el segundo de Nythros es el mismo, a oscuras: ver Regional
            case "nythros_1" -> CityNythros.build(k, size);
            case "filis" -> CityFilis.build(k, size);
            case "deiros_1" -> CityDeirosBadlands.build(k, size);
            case "deiros_2" -> CityDeirosInferno.build(k, size);
            case "luna" -> CityLuna.build(k, size);
            case "meidris_1" -> CityMeidrisForest.build(k, size);
            case "meidris_2" -> CityMeidrisElven.build(k, size);
            case "hereje" -> CityHeretic.build(k, size);
            default -> throw new IllegalArgumentException("reino desconocido: " + id);
        }
    }

    private static void finish(Blueprint bp, String id, int rank, long seed) {
        Finish.apply(bp, switch (id) {
            case "pater_2", "nythros_2", "meidris_2" -> "birch";
            case "deiros_1" -> "acacia";
            case "deiros_2" -> "crimson";
            case "meidris_1", "hereje" -> "spruce";
            default -> "dark_oak";
        }, id.equals("luna") || id.equals("deiros_2") || id.startsWith("nythros") ? "soul_lantern" : "lantern", style(id), new Random(seed * 31 + 7), rank);
        bp.connect();
    }

    static Suburbs.Style suburb(String id, int size) {
        return switch (id) {
            case "pater_1" -> CityPaterPlains.suburb(size);
            case "pater_2", "nythros_2" -> CityPaterSky.suburb(size);
            case "nythros_1" -> CityNythros.suburb(size);
            case "filis" -> CityFilis.suburb(size);
            case "deiros_1" -> CityDeirosBadlands.suburb(size);
            case "deiros_2" -> CityDeirosInferno.suburb(size);
            case "luna" -> CityLuna.suburb(size);
            case "meidris_1" -> CityMeidrisForest.suburb(size);
            case "meidris_2" -> CityMeidrisElven.suburb(size);
            default -> CityHeretic.suburb(size);
        };
    }

    /** Con que se arman las salas de adentro: madera de los muebles, tabiques y color del reino. */
    private static Interiors.Style style(String id) {
        return switch (id) {
            case "pater_1" -> new Interiors.Style("dark_oak", "stone_bricks*5|cracked_stone_bricks", "blue", "yellow", "polished_andesite*3|smooth_stone",
                    new String[] {"polished_diorite", "blue_concrete", "dark_oak_planks"}, "dark_oak", "brick", "glass_pane", "gold_block");
            case "nythros_1" -> new Interiors.Style("dark_oak", "deepslate_tiles*5|deepslate_bricks*2", "blue", "light_blue", "polished_deepslate*4|dark_prismarine",
                    new String[] {"dark_prismarine", "polished_deepslate", "dark_oak_planks"}, "deepslate_tile", "deepslate_brick", "light_blue_stained_glass_pane", "sea_lantern");
            case "pater_2", "nythros_2" -> new Interiors.Style("birch", "smooth_quartz*4|quartz_bricks", "light_blue", "yellow", "smooth_quartz*3|polished_diorite",
                    new String[] {"smooth_quartz", "light_blue_concrete", "quartz_bricks"}, "quartz", "stone_brick", "light_blue_stained_glass_pane", id.equals("pater_2") ? "gold_block" : "sea_lantern");
            case "filis" -> new Interiors.Style("spruce", "white_concrete*4|calcite", "pink", "white", "polished_andesite*3|stone_bricks",
                    new String[] {"bamboo_planks", "bamboo_mosaic", "spruce_planks"}, "spruce", "deepslate_brick", "dark_oak_fence", "flowering_azalea_leaves[persistent=true]");
            case "deiros_1" -> new Interiors.Style("acacia", "smooth_sandstone*3|cut_sandstone", "orange", "red", "smooth_sandstone*3|cut_sandstone",
                    new String[] {"cut_red_sandstone", "smooth_sandstone", "orange_terracotta"}, "smooth_red_sandstone", "mud_brick", "acacia_fence", "shroomlight");
            case "deiros_2" -> new Interiors.Style("crimson", "polished_blackstone_bricks*5|cracked_polished_blackstone_bricks", "red", "black",
                    "polished_blackstone_bricks*3|red_nether_bricks", new String[] {"polished_blackstone", "red_nether_bricks", "crimson_planks"}, "polished_blackstone_brick", "nether_brick", "red_stained_glass_pane", "crying_obsidian");
            case "luna" -> new Interiors.Style("dark_oak", "cut_sandstone*3|smooth_sandstone", "purple", "yellow", "smooth_sandstone*3|cut_sandstone",
                    new String[] {"purpur_block", "smooth_sandstone", "blue_terracotta"}, "purpur", "mud_brick", "purple_stained_glass_pane", "amethyst_block");
            case "meidris_1" -> new Interiors.Style("oak", "spruce_planks", "green", "brown", "oak_planks*3|spruce_planks",
                    new String[] {"oak_planks", "dark_oak_planks", "moss_block"}, "oak", "stone_brick", "oak_fence", "flowering_azalea");
            case "meidris_2" -> new Interiors.Style("birch", "end_stone_bricks*4|birch_planks", "lime", "white", "end_stone_bricks*3|birch_planks",
                    new String[] {"end_stone_bricks", "birch_planks", "moss_block"}, "birch", "stone_brick", "lime_stained_glass_pane", "flowering_azalea");
            default -> new Interiors.Style("spruce", "spruce_planks*3|dark_oak_planks", "red", "white", "spruce_planks*3|dark_oak_planks",
                    new String[] {"spruce_planks", "dark_oak_planks", "stripped_dark_oak_log[axis=y]"}, "spruce", "deepslate_brick", "spruce_fence", "carved_pumpkin[facing=east]");
        };
    }
}
