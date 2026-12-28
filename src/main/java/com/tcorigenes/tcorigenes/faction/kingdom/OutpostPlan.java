// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Random;

/** El plano de una avanzada: cerco con adarve y porton techado, dos torres de vigia, la carpa del jefe y las de la tropa, patio de entrenamiento y la bandera. */
final class OutpostPlan {
    static final int RADIUS = 20;
    /** Donde va el cerco. */
    static final int WALL = 17;
    /** Altura del mastil, en el centro; la bandera cuelga de arriba. */
    static final int MAST = 13;

    private static final String CROSSBOW = "tcorigenes:heavy_crossbow_wood[facing=south]";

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
            case "nythros_1" -> new Look("deepslate_tiles*4|deepslate_bricks*2|cracked_deepslate_tiles", true, "polished_basalt[axis=y]", "dark_oak_planks", "dark_oak_fence", "dark_oak", "polished_deepslate*3|deepslate_tiles*2", "blue", "soul_lantern[hanging=true]");
            case "nythros_2" -> new Look("end_stone_bricks*3|deepslate_tiles*2", true, "purpur_pillar[axis=y]", "dark_oak_planks", "dark_oak_fence", "dark_oak", "end_stone_bricks*2|polished_deepslate", "purple", "soul_lantern[hanging=true]");
            case "deiros_1" -> new Look("smooth_sandstone*3|cut_sandstone*2|red_terracotta", true, "acacia_log[axis=y]", "acacia_planks", "acacia_fence", "acacia", "smooth_sandstone*3|cut_sandstone", "orange", "lantern[hanging=true]");
            case "deiros_2" -> new Look("polished_blackstone_bricks*4|cracked_polished_blackstone_bricks|smooth_basalt", true, "polished_basalt[axis=y]", "crimson_planks", "crimson_fence", "crimson", "polished_blackstone_bricks*2|smooth_basalt*2", "red", "soul_lantern[hanging=true]");
            case "luna" -> new Look("cut_sandstone*3|smooth_sandstone|purple_terracotta", true, "dark_oak_log[axis=y]", "dark_oak_planks", "dark_oak_fence", "dark_oak", "cut_sandstone*3|smooth_sandstone", "purple", "soul_lantern[hanging=true]");
            case "meidris_1" -> new Look("oak_log[axis=y]*3|stripped_oak_log[axis=y]|mossy_cobblestone", false, "oak_log[axis=y]", "oak_planks", "oak_fence", "oak", "dirt_path*4|coarse_dirt*2", "green", "lantern[hanging=true]");
            case "meidris_2" -> new Look("birch_log[axis=y]*2|stripped_birch_log[axis=y]*2|moss_block", false, "birch_log[axis=y]", "birch_planks", "birch_fence", "birch", "end_stone_bricks*3|moss_block", "lime", "lantern[hanging=true]");
            default -> new Look("spruce_log[axis=y]*3|stripped_spruce_log[axis=y]|dark_oak_log[axis=y]", false, "dark_oak_log[axis=y]", "spruce_planks", "spruce_fence", "spruce", "gravel*3|coarse_dirt*2", "black", "lantern[hanging=true]");
        };
    }

    /** Por donde se entra, del lado de afuera: el porton y la salida de atras, desde el centro. */
    static int[][] gates(long seed) {
        Kit k = new Kit(new Blueprint(1, 0, 1), new Random(0)).at(0, 0, 0, new Random(seed).nextInt(4));
        int far = WALL + 4;
        return new int[][] {{k.wx(0, far), k.wz(0, far)}, {k.wx(0, -far), k.wz(0, -far)}};
    }

    static Blueprint build(String kingdom, long seed) {
        Blueprint bp = new Blueprint(RADIUS, -4, 26);
        Random random = new Random(seed);
        Kit k = new Kit(bp, random).at(0, 0, 0, random.nextInt(4));
        Look s = look(kingdom);
        k.cyl(0, 0, 19, 0, 0, "natural");
        // calles de porton a porton, plaza y ronda por adentro del cerco
        k.ring(0, 0, 14.4, 1.6, 0, 0, s.street);
        k.cyl(0, 0, 5.4, 0, 0, s.street);
        k.box(-1, 0, -19, 1, 0, 19, s.street);
        k.box(-12, 0, -1, 12, 0, 1, s.street);
        wall(k, s);
        gatehouse(k.at(0, 0, WALL, 0), s);
        postern(k.at(0, 0, -WALL, 2), s);
        tower(k.at(-9, 0, 9, 0), s);
        tower(k.at(9, 0, -9, 2), s);
        crossbows(k, seed);
        tent(k.at(8, 0, 8, 1), s);
        tent(k.at(8, 0, 1, 1), s);
        tent(k.at(-8, 0, -1, 3), s);
        pavilion(k.at(-7, 0, -8, 3), s);
        mast(k, s);
        // fogon con troncos para sentarse
        k.box(3, 0, -7, 3, 0, -7, "cobblestone");
        k.b(3, 1, -7, "campfire[lit=true]");
        k.b(1, 1, -7, s.wood + "_stairs[facing=west,half=bottom]");
        k.b(5, 1, -7, s.wood + "_stairs[facing=east,half=bottom]");
        k.b(3, 1, -9, s.wood + "_stairs[facing=north,half=bottom]");
        k.b(3, 1, -5, s.wood + "_stairs[facing=south,half=bottom]");
        // patio de entrenamiento: blancos sobre fardos y armero
        for (int x : new int[] {-6, -4}) {
            k.b(x, 1, 13, "hay_block[axis=y]");
            k.b(x, 2, 13, "target");
        }
        k.b(5, 1, 13, "fletching_table");
        k.b(6, 1, 13, "barrel[facing=up]");
        k.b(6, 2, 13, s.wood + "_slab[type=bottom]");
        k.b(4, 1, 13, "grindstone[face=floor,facing=north]");
        // caballeriza: palenque, pasto y agua
        k.box(12, 1, -4, 12, 1, 4, "air");
        k.box(13, 1, -3, 13, 1, 3, s.fence);
        k.b(13, 2, -3, s.light.replace("true", "false"));
        k.b(13, 2, 3, s.light.replace("true", "false"));
        k.b(12, 1, -3, "hay_block[axis=x]");
        k.b(12, 1, 3, "water_cauldron[level=3]");
        // pertrechos contra el cerco
        for (int[] at : new int[][] {{-12, 4}, {-13, 5}, {5, -13}, {-4, -13}}) {
            k.b(at[0], 1, at[1], "barrel[facing=up]");
        }
        k.b(-12, 1, 5, "hay_block[axis=y]");
        k.b(-12, 2, 4, s.wood + "_pressure_plate");
        k.b(6, 1, -13, "hay_block[axis=z]");
        k.b(-5, 1, -13, "stonecutter[facing=south]");
        // faroles a los lados de las calles
        for (int[] at : new int[][] {{-3, 8}, {3, 8}, {-3, -12}, {3, -12}, {-11, 3}, {6, -2}}) {
            k.box(at[0], 1, at[1], at[0], 2, at[1], s.fence);
            k.b(at[0], 3, at[1], s.light.replace("true", "false"));
        }
        for (int[] at : new int[][] {{2, 3}, {-4, 6}, {1, -5}, {11, 0}}) {
            k.person(at[0], 1, at[1], true);
        }
        bp.connect();
        return bp;
    }

    /** Cerco con almenas de distinta altura, adarve por adentro con dos escaleras de mano, contrafuertes y estacas inclinadas por afuera. */
    private static void wall(Kit k, Look s) {
        for (int x = -RADIUS + 1; x < RADIUS; x++) {
            for (int z = -RADIUS + 1; z < RADIUS; z++) {
                double d = Math.hypot(x, z);
                boolean tall = (x * 3 + z * 5 & 1) == 0;
                double angle = Math.toDegrees(Math.atan2(z, x));
                if (d <= WALL + 0.45 && d > WALL - 0.55) {
                    k.box(x, 1, z, x, tall ? 5 : 4, z, s.wall);
                    if (s.stone && !tall) {
                        k.b(x, 5, z, s.fence);
                    }
                } else if (d <= WALL - 0.55 && d > WALL - 2.4 && Math.abs(x) > 3) { // adarve
                    k.b(x, 3, z, s.planks);
                    if (d <= WALL - 1.6 && Math.floorMod((int) Math.round(angle), 24) < 5) {
                        k.box(x, 1, z, x, 2, z, s.fence);
                    }
                } else if (d > WALL + 0.45 && d <= WALL + 1.5 && Math.floorMod((int) Math.round(angle), 30) < 5 && Math.abs(x) > 4) { // contrafuerte
                    k.box(x, 0, z, x, 2, z, s.stone ? s.wall : s.post);
                    k.b(x, 3, z, s.wood + "_slab[type=bottom]");
                } else if (d > WALL + 1.5 && d <= WALL + 2.5 && Math.floorMod((int) Math.round(angle), 10) < 3 && Math.abs(x) > 4) {
                    k.b(x, 1, z, s.fence);
                }
            }
        }
        for (int side : new int[] {-1, 1}) { // por donde se sube al adarve, y los que hacen la ronda ahi arriba
            k.box(side * 14, 1, 0, side * 14, 2, 0, "air");
            for (int y = 1; y <= 3; y++) {
                k.b(side * 15, y, side * 5, s.planks);
                k.b(side * 14, y, side * 5, "ladder[facing=" + (side > 0 ? "west" : "east") + "]");
            }
            k.archer(side * 15, 4, side * 2);
            k.archer(side * 11, 4, side * 11);
            k.archer(side * 6, 4, side * -15);
        }
    }

    /** La entrada: dos torreones con techo, un paso cubierto con antepecho y estandartes; dos de guardia afuera y uno arriba. */
    private static void gatehouse(Kit k, Look s) {
        for (int side : new int[] {-1, 1}) {
            k.box(side * 3, 1, -1, side * 5, 6, 1, s.stone ? s.wall : s.planks);
            for (int x : new int[] {3, 5}) {
                for (int z : new int[] {-1, 1}) {
                    k.box(side * x, 1, z, side * x, 8, z, s.post);
                }
            }
            k.box(side * 4, 7, 0, side * 4, 7, 0, "air");
            k.hip(side * 4 - 1, -1, side * 4 + 1, 1, 9, 1, 3, s.wood, s.planks);
            k.b(side * 4, 3, 2, s.cloth + "_wall_banner[facing=south]");
            k.b(side * 4, 5, 2, s.wood + "_trapdoor[facing=south,half=bottom,open=true]");
            k.person(side * 2, 1, 2, true);
        }
        k.box(-2, 5, -1, 2, 5, 1, s.planks);
        k.box(-2, 6, 1, 2, 6, 1, s.fence);
        k.box(-2, 6, -1, 2, 6, -1, s.fence);
        for (int side : new int[] {-1, 1}) {
            k.b(side * 2, 4, 1, s.wood + "_stairs[facing=" + (side > 0 ? "east" : "west") + ",half=top]");
            k.b(side * 2, 4, -1, s.wood + "_stairs[facing=" + (side > 0 ? "east" : "west") + ",half=top]");
        }
        k.b(0, 4, 0, s.light);
        k.box(-3, 1, 0, -2, 4, 0, "air");
        k.box(2, 1, 0, 3, 4, 0, "air");
        k.box(-2, 1, -1, 2, 3, 1, "air");
    }

    /** Salida de atras, angosta. */
    private static void postern(Kit k, Look s) {
        k.box(-1, 1, -2, 1, 3, 1, "air");
        for (int side : new int[] {-1, 1}) {
            k.box(side * 2, 1, 0, side * 2, 5, 0, s.post);
            k.b(side * 2, 6, 0, s.light.replace("true", "false"));
        }
        k.box(-1, 4, 0, 1, 5, 0, s.planks);
        k.person(1, 1, 2, true);
    }

    /** La bandera, sobre una tarima con escalones; de lejos se ve de quien es la avanzada. */
    private static void mast(Kit k, Look s) {
        k.box(-1, 0, -1, 1, 0, 1, s.planks);
        for (int side : new int[] {-1, 1}) {
            k.box(-1, 1, side * 2, 1, 1, side * 2, s.wood + "_stairs[facing=" + (side > 0 ? "north" : "south") + ",half=bottom]");
            k.box(side * 2, 1, -1, side * 2, 1, 1, s.wood + "_stairs[facing=" + (side > 0 ? "west" : "east") + ",half=bottom]");
        }
        k.box(-1, 1, -1, 1, 1, 1, s.planks);
        k.b(0, 1, 0, s.post);
        k.b(0, 2, 0, s.post);
        k.box(0, 3, 0, 0, MAST, 0, s.fence);
        k.box(1, MAST - 3, 0, 5, MAST, 0, s.cloth + "_wool");
        k.box(1, MAST - 2, 0, 3, MAST - 1, 0, "white_wool");
        k.b(5, MAST - 1, 0, "air");
        k.b(5, MAST - 2, 0, "air");
    }

    /** Cuatro postes con riostras, un piso a siete bloques con baranda, techo y escalera de mano. */
    private static void tower(Kit k, Look s) {
        k.box(-2, 0, -2, 2, 0, 2, s.planks);
        k.posts(-2, -2, 2, 2, 1, 11, s.post);
        k.box(-3, 7, -3, 3, 7, 3, s.planks);
        k.walls(-3, 8, -3, 3, 8, 3, s.fence);
        k.posts(-2, -2, 2, 2, 7, 11, s.post);
        for (int side : new int[] {-1, 1}) { // riostras y ménsulas
            for (int a : new int[] {-1, 1}) {
                k.b(a, 6, side * 2, s.wood + "_stairs[facing=" + (a > 0 ? "east" : "west") + ",half=top]");
                k.b(side * 2, 6, a, s.wood + "_stairs[facing=" + (a > 0 ? "south" : "north") + ",half=top]");
                k.b(a, 3, side * 2, s.fence);
                k.b(side * 2, 3, a, s.fence);
            }
            k.b(0, 3, side * 2, s.fence);
            k.b(side * 2, 3, 0, s.fence);
        }
        k.hip(-2, -2, 2, 2, 12, 1, 4, s.wood, s.planks);
        k.box(-1, 1, -2, 1, 6, -2, s.planks);
        for (int y = 1; y <= 7; y++) {
            k.b(0, y, -1, "ladder[facing=south]");
        }
        k.box(0, 12, 0, 0, 14, 0, s.fence);
        k.b(0, 11, 0, s.light);
        k.b(-1, 8, 1, "barrel[facing=up]");
        for (int side : new int[] {-1, 1}) {
            k.b(side * 2, 5, 3, s.cloth + "_wall_banner[facing=south]");
        }
        k.b(1, 1, 1, "barrel[facing=up]");
        k.b(-1, 1, 1, "hay_block[axis=y]");
        k.archer(1, 8, 1);
        k.archer(-1, 8, -1);
    }

    /** En lo alto de las torres, apuntando para afuera: de cada tres avanzadas, una tiene las dos y otra una sola. Con otro azar que el del plano, que tiene que salir igual que antes. */
    private static void crossbows(Kit k, long seed) {
        int kind = new Random(seed ^ 0xBA11E57AL).nextInt(3);
        if (kind > 0) {
            k.at(-9, 0, 9, 0).b(0, 8, 2, CROSSBOW);
        }
        if (kind > 1) {
            k.at(9, 0, -9, 2).b(0, 8, 2, CROSSBOW);
        }
    }

    /** La carpa del que manda: mas alta, con piso de tablas, mesa con mapas, cama y el cofre. */
    private static void pavilion(Kit k, Look s) {
        k.box(-3, 0, -3, 3, 0, 3, s.planks);
        k.posts(-3, -3, 3, 3, 1, 4, s.post);
        for (int i = -2; i <= 2; i++) {
            String cloth = (i & 1) == 0 ? s.cloth + "_wool" : "white_wool";
            k.box(i, 1, -3, i, 3, -3, cloth);
            k.box(-3, 1, i, -3, 3, i, cloth);
            k.box(3, 1, i, 3, 3, i, cloth);
            if (Math.abs(i) == 2) {
                k.box(i, 1, 3, i, 3, 3, cloth);
            }
            k.b(i, 4, 3, cloth);
            k.b(i, 4, -3, cloth);
            k.b(-3, 4, i, cloth);
            k.b(3, 4, i, cloth);
        }
        for (int layer = 0; layer < 3; layer++) {
            int r = 3 - layer;
            k.walls(-r, 5 + layer, -r, r, 5 + layer, r, (layer & 1) == 0 ? s.cloth + "_wool" : "white_wool");
        }
        k.b(0, 7, 0, s.cloth + "_wool");
        k.b(0, 8, 0, s.fence);
        k.b(0, 6, 0, s.fence);
        k.b(0, 5, 0, s.light);
        k.box(-1, 1, 3, 1, 3, 3, "air");
        k.box(-2, 1, -2, 2, 1, 2, "air");
        k.box(-1, 1, 0, 1, 1, 1, s.cloth + "_carpet");
        k.bed(-2, 1, -1, s.cloth);
        k.b(2, 1, -2, "tcorigenes:private_chest[facing=south,secret=false]");
        k.b(0, 1, -2, "cartography_table");
        k.b(1, 1, -2, "lectern[facing=south]");
        k.b(2, 1, 1, "barrel[facing=up]");
        for (int side : new int[] {-1, 1}) {
            k.b(side * 2, 3, 4, s.cloth + "_wall_banner[facing=south]");
        }
        k.person(0, 1, 5, true);
    }

    /** Carpa de lona a dos aguas para dos soldados. */
    private static void tent(Kit k, Look s) {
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
        k.bed(-1, 1, 0, s.cloth);
        k.bed(1, 1, 0, s.cloth);
        k.b(2, 1, 4, s.fence);
        k.b(2, 2, 4, s.light.replace("true", "false"));
    }
}
