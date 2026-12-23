// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Random;

/** El plano de una avanzada: empalizada o muro, torre de vigia, dos carpas, fogon y el mastil con la bandera. */
final class OutpostPlan {
    static final int RADIUS = 15;
    /** Altura del mastil, en el centro; la bandera cuelga de arriba. */
    private static final int MAST = 9;

    /** wall: el cerco; post: postes; cloth: el color del reino. */
    private record Look(String wall, boolean stone, String post, String planks, String fence, String wood, String street, String cloth, String light) {
    }

    private OutpostPlan() {
    }

    /** El color con que se reconoce al que la tiene. */
    static String cloth(String kingdom) {
        return look(kingdom).cloth;
    }

    private static Look look(String kingdom) {
        return switch (kingdom) {
            case "pater_1" -> new Look("stone_bricks*4|cobblestone*2|cracked_stone_bricks", true, "spruce_log[axis=y]", "spruce_planks", "spruce_fence", "spruce", "cobblestone*3|gravel*2", "blue", "lantern[hanging=true]");
            case "pater_2" -> new Look("smooth_quartz*3|calcite*2", true, "quartz_pillar[axis=y]", "birch_planks", "birch_fence", "birch", "calcite*2|polished_diorite*2", "light_blue", "lantern[hanging=true]");
            case "filis" -> new Look("stripped_spruce_log[axis=y]*3|spruce_log[axis=y]", false, "stripped_dark_oak_log[axis=y]", "dark_oak_planks", "dark_oak_fence", "dark_oak", "dirt_path*4|gravel", "pink", "lantern[hanging=true]");
            case "deiros_1" -> new Look("smooth_sandstone*3|cut_sandstone*2|red_terracotta", true, "acacia_log[axis=y]", "acacia_planks", "acacia_fence", "acacia", "smooth_sandstone*3|cut_sandstone", "orange", "lantern[hanging=true]");
            case "deiros_2" -> new Look("polished_blackstone_bricks*4|cracked_polished_blackstone_bricks|smooth_basalt", true, "polished_basalt[axis=y]", "crimson_planks", "crimson_fence", "crimson", "polished_blackstone_bricks*2|smooth_basalt*2", "red", "soul_lantern[hanging=true]");
            case "luna" -> new Look("cut_sandstone*3|smooth_sandstone|purple_terracotta", true, "dark_oak_log[axis=y]", "dark_oak_planks", "dark_oak_fence", "dark_oak", "cut_sandstone*3|smooth_sandstone", "purple", "soul_lantern[hanging=true]");
            case "meidris_1" -> new Look("oak_log[axis=y]*3|stripped_oak_log[axis=y]|mossy_cobblestone", false, "oak_log[axis=y]", "oak_planks", "oak_fence", "oak", "dirt_path*4|coarse_dirt*2", "green", "lantern[hanging=true]");
            case "meidris_2" -> new Look("birch_log[axis=y]*2|stripped_birch_log[axis=y]*2|moss_block", false, "birch_log[axis=y]", "birch_planks", "birch_fence", "birch", "end_stone_bricks*3|moss_block", "lime", "lantern[hanging=true]");
            default -> new Look("spruce_log[axis=y]*3|stripped_spruce_log[axis=y]|dark_oak_log[axis=y]", false, "dark_oak_log[axis=y]", "spruce_planks", "spruce_fence", "spruce", "gravel*3|coarse_dirt*2", "black", "lantern[hanging=true]");
        };
    }

    static Blueprint build(String kingdom, long seed) {
        Blueprint bp = new Blueprint(RADIUS, -4, 26);
        Random random = new Random(seed);
        Kit k = new Kit(bp, random).at(0, 0, 0, random.nextInt(4));
        Look s = look(kingdom);
        k.cyl(0, 0, 14, 0, 0, "natural");
        k.cyl(0, 0, 4.4, 0, 0, s.street);
        k.box(-1, 0, 0, 1, 0, 13, s.street);
        // cerco con un porton al frente y una salida atras
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x, z);
                if (d <= 12.4 && d > 11.4 && Math.abs(x) > (z > 0 ? 2 : 1)) {
                    boolean tall = (x * 3 + z * 5 & 1) == 0;
                    k.box(x, 1, z, x, s.stone ? 3 : tall ? 4 : 3, z, s.wall);
                    if (s.stone && tall) {
                        k.b(x, 4, z, s.wall);
                    }
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            k.box(side * 3, 1, 12, side * 3, 5, 12, s.post);
            k.b(side * 3, 6, 12, s.fence);
            k.b(side * 3, 4, 13, s.cloth + "_wall_banner[facing=south]");
            k.person(side * 2, 1, 14, true);
        }
        k.box(-3, 6, 12, 3, 6, 12, s.planks);
        k.b(0, 5, 12, s.light);
        tower(k.at(-6, 0, -5, 0), s);
        tent(k.at(6, 0, -5, 1), s, true);
        tent(k.at(6, 0, 4, 1), s, false);
        // fogon con troncos para sentarse
        k.b(-5, 0, 4, "cobblestone");
        k.b(-5, 1, 4, "campfire[lit=true]");
        k.b(-7, 1, 4, s.wood + "_stairs[facing=west,half=bottom]");
        k.b(-3, 1, 4, s.wood + "_stairs[facing=east,half=bottom]");
        k.b(-5, 1, 6, s.wood + "_stairs[facing=south,half=bottom]");
        k.person(-6, 1, 6, true);
        // mastil
        k.box(-1, 0, -1, 1, 0, 1, s.planks);
        k.b(0, 1, 0, s.post);
        k.box(0, 2, 0, 0, MAST, 0, s.fence);
        k.box(1, MAST - 2, 0, 4, MAST, 0, s.cloth + "_wool");
        k.b(4, MAST - 1, 0, "air");
        k.person(2, 1, 2, true);
        // pertrechos
        k.b(8, 1, 8, "barrel[facing=up]");
        k.b(7, 1, 9, "hay_block[axis=y]");
        k.b(-9, 1, 3, "hay_block[axis=y]");
        k.b(-9, 2, 3, "target");
        k.b(3, 1, -9, "fletching_table");
        k.b(2, 1, -9, "barrel[facing=up]");
        bp.connect();
        return bp;
    }

    /** Cuatro postes, un piso a siete bloques con baranda, techo y escalera de mano. */
    private static void tower(Kit k, Look s) {
        k.box(-2, 0, -2, 2, 0, 2, s.planks);
        k.posts(-2, -2, 2, 2, 1, 11, s.post);
        k.box(-3, 7, -3, 3, 7, 3, s.planks);
        k.walls(-3, 8, -3, 3, 8, 3, s.fence);
        k.posts(-2, -2, 2, 2, 7, 11, s.post);
        k.hip(-2, -2, 2, 2, 12, 1, 4, s.wood, s.planks);
        k.box(-1, 1, -2, 1, 6, -2, s.planks);
        for (int y = 1; y <= 7; y++) {
            k.b(0, y, -1, "ladder[facing=south]");
        }
        k.box(0, 12, 0, 0, 14, 0, s.fence);
        k.b(0, 11, 0, s.light);
        k.b(-1, 8, 1, "barrel[facing=up]");
        k.b(2, 5, 3, s.cloth + "_wall_banner[facing=south]");
        k.box(2, 5, 2, 2, 5, 2, s.post);
        k.archer(1, 8, 1);
        k.archer(-1, 8, -1);
    }

    /** Carpa de lona a dos aguas; adentro duermen, y en la del jefe esta el cofre. */
    private static void tent(Kit k, Look s, boolean chief) {
        k.box(-2, 0, -2, 2, 0, 3, s.planks);
        for (int z = -2; z <= 3; z++) {
            for (int side : new int[] {-1, 1}) {
                k.b(side * 3, 1, z, s.cloth + "_wool");
                k.b(side * 2, 2, z, s.cloth + "_wool");
                k.b(side, 3, z, "white_wool");
            }
            k.b(0, 4, z, z == -2 || z == 3 ? s.cloth + "_wool" : "white_wool");
        }
        k.box(-2, 1, -2, 2, 1, -2, "white_wool");
        k.box(-1, 2, -2, 1, 2, -2, "white_wool");
        k.b(0, 3, -2, "white_wool");
        k.b(0, 3, 1, s.light);
        k.bed(-1, 1, -1, s.cloth);
        if (chief) {
            k.b(1, 1, -1, "tcorigenes:private_chest[facing=south,secret=false]");
        } else {
            k.bed(1, 1, -1, s.cloth);
        }
    }
}
