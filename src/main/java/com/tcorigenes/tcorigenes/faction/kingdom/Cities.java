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
            case "pater_1" -> new Interiors.Style("dark_oak", "stone_bricks*5|cracked_stone_bricks", "blue");
            case "pater_2" -> new Interiors.Style("birch", "smooth_quartz*4|quartz_bricks", "light_blue");
            case "filis" -> new Interiors.Style("spruce", "white_concrete*4|calcite", "pink");
            case "deiros_1" -> new Interiors.Style("acacia", "smooth_sandstone*3|cut_sandstone", "orange");
            case "deiros_2" -> new Interiors.Style("crimson", "polished_blackstone_bricks*5|cracked_polished_blackstone_bricks", "red");
            case "luna" -> new Interiors.Style("dark_oak", "cut_sandstone*3|smooth_sandstone", "purple");
            case "meidris_1" -> new Interiors.Style("oak", "spruce_planks", "green");
            case "meidris_2" -> new Interiors.Style("birch", "end_stone_bricks*4|birch_planks", "lime");
            default -> new Interiors.Style("spruce", "spruce_planks*3|dark_oak_planks", "red");
        };
    }
}
