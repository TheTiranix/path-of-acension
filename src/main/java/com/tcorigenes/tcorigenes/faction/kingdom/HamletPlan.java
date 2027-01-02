// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Random;

/** El plano de una aldea sometida: cuatro ranchos de aldeanos, la huerta que trabajan y, alrededor, el cerco, la torre y la carpa de los que los vigilan. */
final class HamletPlan {
    static final int RADIUS = 24;
    private static final int WALL = 21;

    private HamletPlan() {
    }

    static Blueprint build(String kingdom, long seed) {
        Blueprint bp = new Blueprint(RADIUS, -4, 22);
        Random random = new Random(seed);
        Kit k = new Kit(bp, random).at(0, 0, 0, random.nextInt(4));
        OutpostPlan.Look s = OutpostPlan.look(kingdom);
        k.cyl(0, 0, WALL + 2, 0, 0, "natural");
        String path = "dirt_path*5|coarse_dirt*2|gravel";
        k.cyl(0, 0, 5.2, 0, 0, path);
        k.box(-1, 0, 0, 1, 0, WALL + 2, path);
        k.box(-10, 0, 0, 10, 0, 1, path);
        k.box(-8, 0, -9, 8, 0, -8, path);
        k.box(-1, 0, -12, 1, 0, 0, path);
        palisade(k, s);
        hut(k.at(-13, 0, 0, 3));
        hut(k.at(13, 0, 0, 1));
        hut(k.at(-10, 0, -10, 3));
        hut(k.at(10, 0, -10, 1));
        OutpostPlan.tower(k.at(0, 0, -16, 0), s);
        OutpostPlan.tent(k.at(12, 0, 11, 1), s);
        for (int side : new int[] {-1, 1}) {
            field(k.at(side * 5, 0, 12, 0), side < 0 ? "wheat[age=7]*3|wheat[age=4]" : "carrots[age=7]*2|potatoes[age=7]");
        }
        cage(k.at(-13, 0, 10, 3));
        pillory(k, s);
        // lo que se llevan los del reino
        for (int[] at : new int[][] {{8, 6}, {9, 6}, {8, 5}, {-9, 6}, {-9, 5}}) {
            k.b(at[0], 1, at[1], at[1] == 6 ? "hay_block[axis=y]" : "barrel[facing=up]");
        }
        k.b(9, 2, 6, "hay_block[axis=x]");
        for (int[] at : new int[][] {{-3, 7}, {3, 7}, {-4, -6}, {4, -6}}) {
            k.box(at[0], 1, at[1], at[0], 2, at[1], "oak_fence");
            k.b(at[0], 3, at[1], s.light().replace("true", "false"));
        }
        for (int[] at : new int[][] {{-5, 9}, {-5, 13}, {5, 9}, {5, 13}, {-3, 2}, {3, -3}, {-7, 1}, {7, 1}, {-5, -8}, {6, -8}}) {
            k.person(at[0], 1, at[1], false);
        }
        for (int[] at : new int[][] {{0, 8}, {2, -5}, {-8, 8}, {8, 9}}) {
            k.person(at[0], 1, at[1], true);
        }
        bp.connect();
        return bp;
    }

    /** Estacas de distinta altura y una sola salida, con los estandartes del que manda. */
    private static void palisade(Kit k, OutpostPlan.Look s) {
        for (int x = -RADIUS + 1; x < RADIUS; x++) {
            for (int z = -RADIUS + 1; z < RADIUS; z++) {
                double d = Math.hypot(x, z);
                if (d <= WALL + 0.45 && d > WALL - 0.55) {
                    k.box(x, 1, z, x, (x * 3 + z * 5 & 1) == 0 ? 4 : 3, z, s.wall());
                }
            }
        }
        Kit gate = k.at(0, 0, WALL, 0);
        gate.box(-1, 1, -1, 1, 4, 1, "air");
        for (int side : new int[] {-1, 1}) {
            gate.box(side * 2, 1, 0, side * 2, 5, 0, s.post());
            gate.b(side * 2, 4, 1, s.cloth() + "_wall_banner[facing=south]");
            gate.b(side * 2, 6, 0, s.light().replace("true", "false"));
            gate.person(side * 2, 1, 2, true);
        }
        gate.box(-1, 5, 0, 1, 5, 0, s.planks());
    }

    /** El rancho de una familia, de los de siempre: piedra abajo, roble arriba y dos camas. */
    private static void hut(Kit k) {
        k.box(-3, 0, -3, 3, 0, 3, "oak_planks");
        k.walls(-3, 1, -3, 3, 1, 3, "cobblestone*3|mossy_cobblestone");
        k.walls(-3, 2, -3, 3, 3, 3, "oak_planks*4|stripped_oak_log[axis=y]");
        k.posts(-3, -3, 3, 3, 1, 3, "oak_log[axis=y]");
        k.box(-2, 1, -2, 2, 3, 2, "air");
        k.gable(-3, -3, 3, 3, 4, 1, 1, "oak", "oak_planks", "oak_planks");
        for (int side : new int[] {-1, 1}) {
            k.b(side * 3, 2, 0, "glass_pane");
            k.bed(side * 2, 1, -1, "white");
        }
        k.b(0, 2, -3, "glass_pane");
        k.door(0, 1, 3, "oak");
        k.b(0, 0, 4, "dirt_path");
        k.b(-2, 1, 2, "crafting_table");
        k.b(2, 1, 2, "barrel[facing=up]");
        k.b(0, 1, -2, "cobweb");
        k.b(0, 4, 0, "lantern[hanging=true]");
    }

    /** Un cantero de cinco por siete con la acequia en el medio y una compostera, que es lo que les da oficio. */
    private static void field(Kit k, String crops) {
        k.box(-2, 0, -3, 2, 0, 3, "farmland[moisture=7]");
        k.box(-2, 1, -3, 2, 1, 3, crops);
        k.box(0, 1, -3, 0, 1, 3, "air");
        k.box(0, 0, -2, 0, 0, 2, "water");
        k.box(0, -1, -2, 0, -1, 2, "dirt");
        k.b(0, 0, -3, "dirt_path");
        k.b(0, 0, 3, "dirt_path");
        k.b(0, 1, 3, "composter");
    }

    /** El calabozo del que no cumple. */
    private static void cage(Kit k) {
        k.box(-2, 0, -2, 2, 0, 2, "cobblestone*2|mossy_cobblestone");
        k.walls(-2, 1, -2, 2, 2, 2, "iron_bars");
        k.posts(-2, -2, 2, 2, 1, 2, "cobblestone_wall");
        k.box(-2, 3, -2, 2, 3, 2, "cobblestone_slab[type=bottom]");
        k.b(-1, 1, -1, "hay_block[axis=x]");
        k.person(0, 1, 0, false);
    }

    /** En el medio, la campana de la aldea al lado del cepo. */
    private static void pillory(Kit k, OutpostPlan.Look s) {
        k.b(-2, 1, 0, "bell[attachment=floor,facing=north]");
        k.box(1, 1, -1, 1, 3, -1, s.post());
        k.box(3, 1, -1, 3, 3, -1, s.post());
        k.b(2, 3, -1, s.planks());
        k.b(2, 2, -1, "chain[axis=y]");
        k.b(2, 4, -1, s.fence());
        k.b(2, 3, 0, s.cloth() + "_wall_banner[facing=south]");
    }
}
