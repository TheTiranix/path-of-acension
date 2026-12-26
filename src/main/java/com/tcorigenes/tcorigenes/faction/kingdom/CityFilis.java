// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Filis, cerezos y costa: Japon feudal. Castillo de cinco pisos con foso, pagoda, santuario con torii, estanques y arrozales. */
final class CityFilis {
    private static final String BASE = "cobblestone*4|stone_bricks*2|polished_andesite*2|mossy_cobblestone";
    private static final String WHITE = "white_concrete*4|calcite";
    private static final String WOOD = "dark_oak_planks";
    private static final String POST = "stripped_dark_oak_log[axis=y]";
    private static final String RED = "red_concrete*3|red_terracotta";
    private static final String STREET = "dirt_path*5|gravel*2|packed_mud";
    private static final String STONEWAY = "smooth_stone*3|polished_andesite*2|stone_bricks";

    private CityFilis() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        if (size == 2) {
            k.shape(1, 0, 0, -101, -108, 101, -108, 101, 112, -101, 112);
        } else if (size == 1) {
            k.shape(1, 0, 0, -76, -62, 72, -62, 72, 80, -76, 80);
        } else {
            k.shape(1, 0, 0, -42, -34, 46, -34, 46, 48, -42, 48);
        }
        k.ground(radius, "natural");
        if (size == 2) {
            Kit castle = k.at(0, 0, -44, 0).take(-42, -44, 42, 42);
            Kit pagoda = k.at(64, 0, -30, 1).take(-11, -22, 11, 6);
            Kit shrine = k.at(-62, 0, -30, 3).take(-14, -32, 14, 8);
            Kit lake = k.at(56, 0, 58, 0);
            for (int x = -30; x <= 30; x++) {
                for (int z = -26; z <= 26; z++) {
                    if (inLake(x, z, 27, 22)) {
                        k.bp.take(lake.wx(x, z), lake.wz(x, z));
                    }
                }
            }
            streets(k, 104, STONEWAY);
            k.outlineRoad(109, 3, STREET, Kit::closed);
            for (int z : new int[] {-62, 20, 88}) {
                k.path(-98, z, 98, z, 1.6, STREET);
            }
            k.path(-98, 54, 26, 54, 1.6, STREET);
            k.path(-98, -4, -52, -4, 1.6, STREET);
            k.path(56, -4, 98, -4, 1.6, STREET);
            k.path(-52, -106, -52, 20, 1.6, STREET);
            k.path(56, -106, 56, 38, 1.6, STREET);
            k.path(-34, 20, -34, 110, 1.6, STREET);
            k.path(-68, 20, -68, 110, 1.6, STREET);
            k.path(26, 20, 26, 110, 1.6, STREET);
            k.path(62, 82, 62, 110, 1.6, STREET);
            castle(castle);
            pagoda(pagoda, 5);
            shrine(shrine);
            lake(lake, 27, 22, true);
            greatTorii(k.at(0, 0, 100, 0), 7, 13);
            romon(k.at(0, 0, 66, 0));
            k.fillStreets(108, 3, 2, STREET, new Lot(12, 24, 6, CityFilis::mansion), new Lot(6, 13, 4, c -> house(c, 6, 13, 2)),
                    new Lot(4, 11, 16, c -> house(c, 4, 11, 2)), new Lot(4, 9, 14, c -> house(c, 4, 9, 1)), new Lot(3, 8, 14, c -> house(c, 3, 8, 2)));
            paddies(k, 106, 7);
        } else if (size == 1) {
            Kit pagoda = k.at(0, 0, -30, 0).take(-11, -22, 11, 6);
            Kit shrine = k.at(-36, 0, 8, 3).take(-14, -32, 14, 8);
            Kit lake = k.at(40, 0, 30, 0).take(-22, -18, 22, 18);
            streets(k, 76, STONEWAY);
            k.path(0, -24, 0, 10, 2, STONEWAY);
            k.path(-66, 30, 18, 30, 1.6, STREET);
            k.path(-28, 8, 0, 8, 1.6, STREET);
            k.path(-44, -24, 60, -24, 1.6, STREET);
            k.path(40, -24, 40, 12, 1.6, STREET);
            k.path(0, 0, 66, 0, 1.6, STREET);
            pagoda(pagoda, 4);
            shrine(shrine);
            lake(lake, 20, 16, false);
            greatTorii(k.at(0, 0, 62, 0), 6, 11);
            k.fillStreets(77, 3, 2, STREET, new Lot(12, 24, 2, CityFilis::mansion), new Lot(6, 13, 2, c -> house(c, 6, 13, 2)),
                    new Lot(4, 11, 7, c -> house(c, 4, 11, 2)), new Lot(4, 9, 8, c -> house(c, 4, 9, 1)));
            paddies(k, 76, 7);
        } else {
            Kit lake = k.at(-22, 0, -18, 0).take(-15, -13, 15, 13);
            streets(k, 46, STREET);
            k.path(-34, 6, 40, 6, 1.6, STREET);
            lake(lake, 13, 11, false);
            greatTorii(k.at(0, 0, 34, 0), 5, 9);
            k.fillStreets(42, 3, 2, STREET, new Lot(6, 13, 1, c -> house(c, 6, 13, 2)), new Lot(4, 11, 3, c -> house(c, 4, 11, 2)), new Lot(4, 9, 5, c -> house(c, 4, 9, 1)));
            paddies(k, 46, 4);
        }
        trim(k, size);
        k.crowd(radius - 8, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 5, 3, 8 + size * 12, CityFilis::cherry);
        k.scatter(radius - 5, 4, 6 + size * 8, CityFilis::cherry);
        k.scatter(radius - 5, 2, 4 + size * 6, CityFilis::bamboo);
        k.streetLights(radius - 3, 10, CityFilis::toro);
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, null, true, 2, 0, null,
                List.of(new Landmark(14, k -> pagoda(k.at(0, 0, 8, 0), 4)), new Landmark(22, k -> lake(k, 20, 16, false)), new Landmark(20, k -> shrine(k.at(0, 0, 12, 0))),
                        new Landmark(15, k -> lake(k, 13, 11, false))),
                new Lot[] {new Lot(12, 24, n / 4, CityFilis::mansion), new Lot(6, 13, n / 2, c -> house(c, 6, 13, 2)), new Lot(4, 11, n * 2, c -> house(c, 4, 11, 2)),
                        new Lot(4, 9, n * 2, c -> house(c, 4, 9, 1)), new Lot(3, 8, n, c -> house(c, 3, 8, 2))},
                (k, count) -> paddies(k, k.bp.radius - 2, count), k -> trim(k, size));
    }

    private static void streets(Kit k, int length, String main) {
        k.path(0, -4, 0, length + 8, 2.6, main);
    }

    /** Farol de piedra. */
    private static void toro(Kit k) {
        k.b(0, 1, 0, "cobblestone_wall");
        k.b(0, 2, 0, "polished_andesite");
        k.b(0, 3, 0, "lantern[hanging=false]");
        k.b(0, 4, 0, "polished_andesite_slab[type=bottom]");
    }

    // ------------------------------------------------------------------ techos

    /** Bloque entero que va con cada juego de escaleras de techo. */
    private static String block(String roof) {
        return switch (roof) {
            case "deepslate_tile" -> "deepslate_tiles";
            case "dark_prismarine" -> roof;
            default -> roof + "_planks";
        };
    }

    /** Alero de teja con las puntas levantadas; devuelve la altura siguiente. */
    private static int eaves(Kit k, int x0, int z0, int x1, int z1, int y, int over, int layers, String roof) {
        String block = block(roof);
        int next = k.hip(x0, z0, x1, z1, y, over, layers, roof, block);
        for (int x : new int[] {x0 - over, x1 + over}) {
            for (int z : new int[] {z0 - over, z1 + over}) {
                int sx = x < x0 ? 1 : -1;
                int sz = z < z0 ? 1 : -1;
                k.b(x, y, z, block);
                k.b(x, y + 1, z, roof + "_slab[type=bottom]");
                k.b(x + sx, y, z, block);
                k.b(x, y, z + sz, block);
            }
        }
        return next;
    }

    /** Techo irimoya: faldon a cuatro aguas y arriba dos aguas con hastial. */
    private static void irimoya(Kit k, int x0, int z0, int x1, int z1, int y, boolean gold, String roof) {
        String block = block(roof);
        eaves(k, x0, z0, x1, z1, y, 2, 3, roof);
        boolean wide = x1 - x0 >= z1 - z0;
        int a = x0 + 1;
        int b = x1 - 1;
        int c = z0 + 1;
        int d = z1 - 1;
        k.box(a, y + 2, c, b, y + 2, d, block);
        if (wide) {
            k.gableX(a, c, b, d, y + 3, 0, 1, roof, block, WHITE);
            int top = y + 3 + (d - c) / 2;
            for (int x : new int[] {a, b}) {
                k.b(x, top + 1, (c + d) / 2, gold ? "gold_block" : "deepslate_tile_wall");
            }
        } else {
            k.gable(a, c, b, d, y + 3, 0, 1, roof, block, WHITE);
            int top = y + 3 + (b - a) / 2;
            for (int z : new int[] {c, d}) {
                k.b((a + b) / 2, top + 1, z, gold ? "gold_block" : "deepslate_tile_wall");
            }
        }
    }

    // ------------------------------------------------------------------ castillo

    private static void castle(Kit k) {
        k.place("castillo", 0, 1, 42);
        // foso, recinto con muralla blanca y torre central; el frente mira al sur
        for (int x = -40; x <= 40; x++) {
            for (int z = -42; z <= 40; z++) {
                boolean moat = Math.abs(x) > 31 || z < -33 || z > 31;
                if (moat) {
                    boolean rim = Math.abs(x) == 40 || Math.abs(x) == 32 || z == -42 || z == 40 || z == -34 && Math.abs(x) <= 32 || z == 32 && Math.abs(x) <= 32;
                    k.box(x, -5, z, x, -5, z, "gravel*3|clay|mud");
                    k.box(x, -4, z, x, 0, z, rim ? BASE : "air");
                    if (!rim) {
                        k.box(x, -4, z, x, -1, z, "water[level=0]");
                        if (k.rnd.nextInt(26) == 0) {
                            k.b(x, 0, z, "lily_pad");
                        }
                    }
                } else {
                    k.box(x, 0, z, x, 1, z, BASE);
                    k.b(x, 2, z, Math.abs(x) < 3 || Math.abs(z - 14) < 2 ? STONEWAY : "gravel*4|grass_block[snowy=false]*3|moss_block");
                }
            }
        }
        // muralla: base de piedra, tapial blanco con troneras y tejadillo
        k.walls(-31, 1, -33, 31, 5, 31, BASE);
        k.walls(-31, 6, -33, 31, 8, 31, WHITE);
        for (int i = -28; i <= 28; i += 7) {
            k.b(i, 7, 31, "dark_oak_fence");
            k.b(i, 7, -33, "dark_oak_fence");
            k.b(-31, 7, i, "dark_oak_fence");
            k.b(31, 7, i, "dark_oak_fence");
        }
        k.hipRing(-31, -33, 31, 31, 9, "deepslate_tile", "deepslate_tiles");
        for (int x : new int[] {-29, 29}) {
            for (int z : new int[] {-31, 29}) {
                turret(k.at(x, 2, z, 0), 4, 2);
            }
        }
        // puerta y puente
        Kit g = k.at(0, 2, 31, 0);
        g.box(-6, -2, -5, 6, 9, 1, BASE);
        g.box(-6, 5, -5, 6, 9, 1, WHITE);
        g.posts(-6, -5, 6, 1, 1, 9, POST);
        g.box(-6, 5, 2, 6, 5, 2, "dark_oak_slab[type=top]");
        g.air(-2, 1, -5, 2, 4, 1);
        g.box(-2, -2, -5, 2, 0, 1, STONEWAY);
        for (int x : new int[] {-4, 0, 4}) {
            g.box(x - 1, 7, 1, x + 1, 7, 1, "dark_oak_fence");
        }
        irimoya(g, -6, -5, 6, 1, 10, false, "deepslate_tile");
        for (int z = 32; z <= 42; z++) {
            int y = z < 36 ? 2 : z < 39 ? 1 : 0;
            k.box(-2, y, z, 2, y, z, "dark_oak_planks*3|spruce_planks");
            for (int x : new int[] {-3, 3}) {
                k.b(x, y, z, "dark_oak_planks");
                k.b(x, y + 1, z, "dark_oak_fence");
            }
            if (z == 36 || z == 39) {
                k.box(-2, y, z, 2, y, z, "dark_oak_stairs[facing=north,half=bottom]");
            }
        }
        g.watch(-3, 1, -7);
        g.watch(3, 1, -7);
        tenshu(k.at(0, 2, -10, 0));
        for (int s : new int[] {-1, 1}) {
            turret(k.at(s * 21, 2, -18, 0), 4, 3);
            // galeria que une la torre con las menores
            Kit w = k.at(s * 15, 2, -18, 0);
            w.box(s < 0 ? -2 : -1, 1, -1, s < 0 ? 1 : 2, 6, 1, WHITE);
            cherry(k.at(s * 20, 2, 6, 0));
            cherry(k.at(s * 12, 2, 24, 0));
        }
        zen(k.at(-20, 2, 20, 0), 6, 4);
        zen(k.at(20, 2, 20, 0), 6, 4);
        k.person(-6, 3, 10, true);
        k.person(6, 3, 10, true);
    }

    /** Torre menor sobre zocalo de piedra. */
    private static void turret(Kit k, int half, int floors) {
        for (int i = 0; i < 4; i++) {
            int e = half + 2 - i / 2;
            k.box(-e, 1 + i, -e, e, 1 + i, e, BASE);
        }
        int y = 5;
        for (int f = 0; f < floors; f++) {
            int e = half - f / 2;
            k.walls(-e, y, -e, e, y + 3, e, WHITE);
            k.air(-e + 1, y, -e + 1, e - 1, y + 3, e - 1);
            k.box(-e + 1, y - 1, -e + 1, e - 1, y - 1, e - 1, WOOD);
            k.posts(-e, -e, e, e, y, y + 3, POST);
            for (int d = 0; d < 4; d++) {
                k.at(0, 0, 0, d).box(-1, y + 1, e, 1, y + 2, e, "dark_oak_fence");
            }
            k.b(0, y + 3, 0, "lantern[hanging=true]");
            k.b(0, y + 4, 0, WOOD);
            k.archers(0, y, 0, e - 1, "dark_oak_slab");
            if (f < floors - 1) {
                eaves(k, -e, -e, e, e, y + 4, 1, 2, "deepslate_tile");
                y += 5;
            }
        }
        int e = half - (floors - 1) / 2;
        irimoya(k, -e, -e, e, e, y + 4, false, "deepslate_tile");
    }

    /** Torre del castillo: zocalo concavo de piedra y cinco pisos blancos que se achican. */
    private static void tenshu(Kit k) {
        k.wing(Blueprint.Wing.ROYAL, -17, 0, -14, 17, 50, 18);
        int bh = 9;
        for (int y = 1; y <= bh; y++) {
            int inset = (int) Math.round(5 * (1 - Math.pow(1 - (double) y / bh, 1.7)));
            k.box(-17 + inset, y, -14 + inset, 17 - inset, y, 14 - inset, BASE);
        }
        // escalinata exterior y entrada
        k.steps(-2, 2, 18, 1, bh, "stone_brick", "stone_bricks");
        // almacenes y cuartos en el zocalo de piedra
        k.suite(-10, 10, -8, 7, 1, 5, 6, 14, 7, "polished_andesite", "spruce");
        k.air(-2, bh + 1, 8, 2, bh + 4, 12);
        int y = bh + 1;
        int hx = 12;
        int hz = 9;
        int[] h = {5, 5, 4, 4, 4};
        for (int f = 0; f < 5; f++) {
            k.box(-hx, y - 1, -hz, hx, y - 1, hz, f == 0 ? "polished_andesite" : WOOD);
            k.walls(-hx, y, -hz, hx, y + h[f] - 1, hz, WHITE);
            k.air(-hx + 1, y, -hz + 1, hx - 1, y + h[f] - 1, hz - 1);
            k.walls(-hx, y, -hz, hx, y, hz, "stripped_dark_oak_log[axis=y]|dark_oak_planks*3");
            for (int x = -hx; x <= hx; x += 4) {
                k.box(x, y, hz, x, y + h[f] - 1, hz, POST);
                k.box(x, y, -hz, x, y + h[f] - 1, -hz, POST);
                if (x < hx) {
                    k.box(x + 1, y + 1, hz, x + 3, y + 2, hz, f == 4 ? "air" : "dark_oak_fence");
                    k.box(x + 1, y + 1, -hz, x + 3, y + 2, -hz, f == 4 ? "air" : "dark_oak_fence");
                }
            }
            for (int z = -hz + 2; z <= hz - 2; z += 4) {
                k.box(-hx, y + 1, z, -hx, y + 2, z + 1, "dark_oak_fence");
                k.box(hx, y + 1, z, hx, y + 2, z + 1, "dark_oak_fence");
            }
            k.box(-hx + 1, y + h[f], -hz + 1, hx - 1, y + h[f], hz - 1, WOOD);
            for (int x : new int[] {-hx / 2, hx / 2}) {
                k.b(x, y + h[f] - 1, 0, "lantern[hanging=true]");
                k.box(x, y, -hz / 2, x, y + h[f] - 1, -hz / 2, POST);
            }
            // escalera de mano entre pisos
            for (int i = y; i <= y + h[f]; i++) {
                k.b(f % 2 == 0 ? 3 - f / 2 : -2, i, -hz + 1, "ladder[facing=south]");
            }
            k.person(1, y, 1, f < 2);
            if (f == 4) {
                k.walls(-hx - 1, y - 1, -hz - 1, hx + 1, y - 1, hz + 1, WOOD);
                k.walls(-hx - 1, y, -hz - 1, hx + 1, y, hz + 1, "mangrove_fence");
                irimoya(k, -hx, -hz, hx, hz, y + h[f], true, "deepslate_tile");
                k.chest(2, y, -hz + 1);
                break;
            }
            eaves(k, -hx, -hz, hx, hz, y + h[f], 2, 4, "deepslate_tile");
            // hastiales decorativos en los faldones
            if (f % 2 == 0) {
                for (int d = 0; d < 4; d += 2) {
                    dormer(k.at(0, 0, 0, d), hz + 2, y + h[f] + 1, f == 0 ? 5 : 3);
                }
            } else {
                for (int d = 1; d < 4; d += 2) {
                    dormer(k.at(0, 0, 0, d), hx + 2, y + h[f] + 1, 3);
                }
                for (int d = 0; d < 4; d += 2) {
                    dormer(k.at(-5, 0, 0, d), hz + 2, y + h[f] + 1, 2);
                    dormer(k.at(5, 0, 0, d), hz + 2, y + h[f] + 1, 2);
                }
            }
            y += h[f] + 2;
            hx -= 2;
            hz -= f == 0 ? 1 : f == 3 ? 1 : 2;
        }
        k.b(0, bh + 1, 12, "air");
        k.box(-1, bh + 1, 9, 1, bh + 3, 9, "air");
        k.door(0, bh + 1, 9, "dark_oak");
        k.box(-1, bh + 1, 9, -1, bh + 3, 9, POST);
        k.box(1, bh + 1, 9, 1, bh + 3, 9, POST);
        k.b(0, bh + 3, 9, WOOD);
        k.chest(-4, bh + 1, -8);
        k.person(-3, bh + 1, 7, true);
        k.person(4, bh + 1, 7, true);
    }

    /** Hastial chico que sobresale del faldon (chidori hafu); z = borde del alero. */
    private static void dormer(Kit k, int z, int y, int half) {
        for (int i = 0; i <= half; i++) {
            for (int zz = z - 3; zz <= z - 1; zz++) {
                k.b(-half + i, y + i, zz, i == half ? "deepslate_tiles" : Kit.stairs("deepslate_tile", "east"));
                k.b(half - i, y + i, zz, i == half ? "deepslate_tiles" : Kit.stairs("deepslate_tile", "west"));
            }
            for (int x = -half + i + 1; x < half - i; x++) {
                k.b(x, y + i, z - 2, i == 0 ? WOOD : WHITE);
            }
        }
        k.b(0, y + half + 1, z - 1, "deepslate_tile_slab[type=bottom]");
    }

    // ------------------------------------------------------------------ pagoda y santuario

    private static void pagoda(Kit k, int floors) {
        k.place("pagoda", 0, 1, 2);
        k.wing(Blueprint.Wing.SACRED, -11, 0, -22, 11, 60, 6);
        Kit p = k.at(0, 0, -10, 0);
        p.box(-9, 1, -9, 9, 1, 9, "polished_andesite");
        p.box(-8, 2, -8, 8, 2, 8, "smooth_stone");
        for (int d = 0; d < 4; d++) {
            p.at(0, 0, 0, d).steps(-1, 1, 10, 1, 2, "stone_brick", "stone_bricks");
        }
        int y = 3;
        int e = 6;
        for (int f = 0; f < floors; f++) {
            p.box(-e - 1, y - 1, -e - 1, e + 1, y - 1, e + 1, WOOD);
            p.walls(-e, y, -e, e, y + 4, e, WHITE);
            p.air(-e + 1, y, -e + 1, e - 1, y + 4, e - 1);
            for (int d = 0; d < 4; d++) {
                Kit s = p.at(0, 0, 0, d);
                for (int x = -e; x <= e; x += e / 2) {
                    s.box(x, y, e, x, y + 4, e, RED);
                }
                s.box(-e, y + 4, e, e, y + 4, e, RED);
                s.box(-1, y, e, 1, y + 2, e, f == 0 ? "air" : "dark_oak_fence");
                if (f > 0) {
                    s.box(-e - 1, y, e + 1, e + 1, y, e + 1, "mangrove_fence");
                }
                s.b(e / 2 + 1, y + 3, e + 1, "lantern[hanging=true]");
                s.b(-e / 2 - 1, y + 3, e + 1, "lantern[hanging=true]");
                s.b(e / 2 + 1, y + 4, e + 1, "dark_oak_slab[type=top]");
                s.b(-e / 2 - 1, y + 4, e + 1, "dark_oak_slab[type=top]");
            }
            p.box(-e + 1, y + 5, -e + 1, e - 1, y + 5, e - 1, WOOD);
            p.box(0, y, 0, 0, y + 5, 0, "stripped_dark_oak_log[axis=y]");
            p.b(1, y + 4, 0, "lantern[hanging=true]");
            for (int i = y; i <= y + 5; i++) {
                p.b(f % 2 == 0 ? 2 : -2, i, -e + 1, "ladder[facing=south]");
            }
            if (f == floors - 1) {
                p.air(-2, y + 5, -e + 1, 2, y + 5, -e + 1);
                p.box(-2, y + 5, -e + 1, 2, y + 5, -e + 1, WOOD);
            }
            eaves(p, -e, -e, e, e, y + 5, 3, f == floors - 1 ? 10 : 4, "dark_prismarine");
            y += 7;
            if (f % 2 == 1) {
                e--;
            }
        }
        int top = y + 6;
        p.box(0, top - 3, 0, 0, top + 6, 0, "waxed_oxidized_cut_copper");
        for (int i = 0; i < 4; i++) {
            p.ring(0, 0, 1, 1, top + i * 2, top + i * 2, "waxed_oxidized_cut_copper_slab[type=bottom]");
        }
        p.b(0, top + 7, 0, "gold_block");
        p.b(0, top + 8, 0, "lightning_rod[facing=up]");
        p.b(0, 3, -2, "gold_block");
        p.b(-1, 3, -2, "candle[candles=4,lit=true]");
        p.b(1, 3, -2, "candle[candles=4,lit=true]");
        p.chest(4, 3, -4);
        p.person(2, 3, 2, false);
        p.person(-3, 3, 7, true);
    }

    /** Santuario: camino de torii rojos, linternas y salon elevado. El frente es el primer torii. */
    private static void shrine(Kit k) {
        k.place("santuario", 0, 1, 7);
        k.wing(Blueprint.Wing.SACRED, -14, 0, -32, 14, 30, 8);
        k.box(-2, 0, -12, 2, 0, 6, STONEWAY);
        for (int z = 5; z >= -10; z -= 3) {
            torii(k.at(0, 0, z, 0), 3, 5);
        }
        for (int z = 4; z >= -9; z -= 6) {
            toro(k.at(-6, 0, z, 0));
            toro(k.at(6, 0, z, 0));
        }
        Kit s = k.at(0, 0, -13, 0);
        s.box(-10, 1, -16, 10, 1, -1, BASE);
        s.box(-9, 2, -15, 9, 2, -2, "dark_oak_planks*3|spruce_planks");
        s.steps(-2, 2, 0, 1, 2, "stone_brick", "stone_bricks");
        s.walls(-9, 3, -15, 9, 3, -2, "mangrove_fence");
        s.air(-2, 3, -2, 2, 3, -2);
        s.walls(-6, 3, -13, 6, 7, -5, WHITE);
        for (int x = -6; x <= 6; x += 3) {
            s.box(x, 3, -5, x, 7, -5, RED);
            s.box(x, 3, -13, x, 7, -13, RED);
            s.box(x, 3, -2, x, 7, -2, Math.abs(x) == 6 ? RED : "air");
        }
        for (int x : new int[] {-9, 9}) {
            for (int z = -15; z <= -2; z += 13) {
                s.box(x, 3, z, x, 7, z, RED);
            }
        }
        s.box(-1, 3, -5, 1, 6, -5, "air");
        s.box(-5, 4, -5, -4, 5, -5, "dark_oak_fence");
        s.box(4, 4, -5, 5, 5, -5, "dark_oak_fence");
        s.box(-8, 8, -14, 8, 8, -3, WOOD);
        irimoya(s, -8, -14, 8, -3, 9, true, "dark_prismarine");
        s.box(-1, 7, -2, 1, 7, -2, "white_wool|hay_block");
        s.b(0, 6, -2, "bell[attachment=ceiling,facing=north]");
        s.b(0, 7, -2, WOOD);
        s.box(-2, 3, -12, 2, 3, -11, "smooth_quartz");
        s.b(0, 4, -12, "gold_block");
        s.b(-2, 4, -12, "potted_cherry_sapling");
        s.b(2, 4, -12, "potted_cherry_sapling");
        s.chest(4, 3, -12);
        s.b(-3, 7, -9, "lantern[hanging=true]");
        s.b(3, 7, -9, "lantern[hanging=true]");
        s.person(2, 3, -8, false);
        s.person(-4, 3, -3, true);
    }

    private static void torii(Kit k, int half, int h) {
        k.box(-half, 1, 0, -half, h, 0, RED);
        k.box(half, 1, 0, half, h, 0, RED);
        k.b(-half, 1, 0, "black_concrete");
        k.b(half, 1, 0, "black_concrete");
        k.box(-half - 1, h - 1, 0, half + 1, h - 1, 0, RED);
        k.box(-half - 1, h + 1, 0, half + 1, h + 1, 0, RED);
        k.b(0, h, 0, RED);
        k.b(-half, h, 0, RED);
        k.b(half, h, 0, RED);
        for (int x = -half - 1; x <= half + 1; x++) {
            k.b(x, h + 2, 0, "blackstone_slab[type=bottom]");
        }
        k.b(-half - 2, h + 2, 0, "blackstone_slab[type=bottom]");
        k.b(half + 2, h + 2, 0, "blackstone_slab[type=bottom]");
    }

    private static void greatTorii(Kit k, int half, int h) {
        k.take(-half - 6, -5, half + 6, 6); // el techo es mas ancho que los postes: que no le construyan casas encima
        for (int s : new int[] {-1, 1}) {
            k.box(s * half - 1, 1, -1, s * half + 1, 2, 1, "black_concrete");
            k.box(s * half, 1, 0, s * half, h, 0, RED);
            k.box(s * half + (s < 0 ? 0 : -1), 1, 0, s * half + (s < 0 ? 1 : 0), h, 1, RED);
            k.box(s * half, 1, -3, s * half, h / 2, -3, RED);
            k.box(s * half, 1, 4, s * half, h / 2, 4, RED);
            k.box(s * half, h / 2 - 1, -3, s * half, h / 2 - 1, 4, RED);
        }
        k.box(-half - 2, h - 3, 0, half + 2, h - 2, 0, RED);
        k.box(-1, h - 1, 0, 1, h, 0, "black_concrete");
        k.b(0, h - 1, 1, "yellow_concrete");
        k.b(0, h, 1, "yellow_concrete");
        k.box(-half - 3, h + 1, 0, half + 3, h + 1, 1, RED);
        k.box(-half - 4, h + 2, -1, half + 4, h + 2, 2, "blackstone_slab[type=bottom]");
        for (int s : new int[] {-1, 1}) {
            k.box(s * (half + 4), h + 2, -1, s * (half + 4), h + 2, 2, "polished_blackstone");
            k.box(s * (half + 5), h + 3, -1, s * (half + 5), h + 3, 2, "blackstone_slab[type=bottom]");
        }
        k.b(-half + 2, h - 4, 0, "lantern[hanging=true]");
        k.b(half - 2, h - 4, 0, "lantern[hanging=true]");
    }

    /** Puerta de dos pisos sobre la avenida. */
    private static void romon(Kit k) {
        for (int x : new int[] {-6, -4, 4, 6}) {
            for (int z : new int[] {-3, 0, 3}) {
                k.box(x, 1, z, x, 6, z, RED);
            }
        }
        k.box(-6, 1, -1, -4, 5, 1, WHITE);
        k.box(4, 1, -1, 6, 5, 1, WHITE);
        k.box(-7, 7, -4, 7, 7, 4, WOOD);
        k.walls(-7, 8, -4, 7, 8, 4, "mangrove_fence");
        k.walls(-5, 8, -2, 5, 11, 2, WHITE);
        for (int x = -5; x <= 5; x += 2) {
            k.box(x, 8, 2, x, 11, 2, RED);
            k.box(x, 8, -2, x, 11, -2, RED);
        }
        k.box(-5, 12, -2, 5, 12, 2, WOOD);
        irimoya(k, -5, -2, 5, 2, 12, true, "deepslate_tile");
        for (int s : new int[] {-1, 1}) {
            k.b(s * 3, 6, 0, "lantern[hanging=true]");
            k.b(s * 5, 6, 4, "pink_wall_banner[facing=south]");
            k.person(s * 3, 1, 4, true);
            // muro bajo con tejadillo a los lados
            for (int x = 8; x <= 22; x++) {
                if (!k.bp.isRoad(k.wx(s * x, 0), k.wz(s * x, 0))) {
                    k.b(s * x, 1, 0, BASE);
                    k.box(s * x, 2, 0, s * x, 3, 0, WHITE);
                    k.b(s * x, 4, 0, "deepslate_tile_slab[type=bottom]");
                    k.bp.take(k.wx(s * x, 0), k.wz(s * x, 0));
                }
            }
        }
        k.take(-8, -5, 8, 5);
    }

    // ------------------------------------------------------------------ agua y jardines

    private static boolean inLake(int x, int z, double rx, double rz) {
        double a = Math.atan2(z / rz, x / rx);
        return Math.hypot(x / rx, z / rz) < 1 + 0.12 * Math.sin(a * 3 + 1) + 0.06 * Math.sin(a * 7);
    }

    /** Estanque con puente rojo arqueado, casa de te en una isla y, en la capital, un torii en el agua. */
    private static void lake(Kit k, int rx, int rz, boolean big) {
        for (int x = -rx - 5; x <= rx + 5; x++) {
            for (int z = -rz - 5; z <= rz + 5; z++) {
                if (!inLake(x, z, rx, rz)) {
                    continue;
                }
                double d = Math.hypot((double) x / rx, (double) z / rz);
                boolean rim = !inLake(x + 1, z, rx, rz) || !inLake(x - 1, z, rx, rz) || !inLake(x, z + 1, rx, rz) || !inLake(x, z - 1, rx, rz);
                boolean isle = Math.hypot(x + rx * 0.3, z) < 7.5;
                if (rim) {
                    k.b(x, 0, z, "mossy_cobblestone*2|cobblestone|moss_block*2");
                    if (k.rnd.nextInt(7) == 0) {
                        k.b(x, 1, z, "mossy_cobblestone_slab[type=bottom]|cobblestone_wall");
                    }
                } else if (isle) {
                    k.box(x, -4, z, x, -1, z, "dirt");
                    k.b(x, 0, z, "moss_block*3|grass_block[snowy=false]*2");
                } else {
                    int deep = d < 0.6 ? 4 : 2;
                    k.b(x, -deep - 1, z, "clay*2|gravel|mud");
                    k.box(x, -deep, z, x, 0, z, "water[level=0]");
                    int r = k.rnd.nextInt(40);
                    if (r < 2) {
                        k.b(x, 1, z, "lily_pad");
                    }
                }
            }
        }
        int ix = (int) Math.round(-rx * 0.3);
        teaHouse(k.at(ix, 0, 0, 3));
        // puente rojo desde la isla hasta la orilla este
        int x0 = ix + 6;
        int x1 = rx + 1;
        for (int x = x0; x <= x1; x++) {
            double t = (double) (x - x0) / (x1 - x0);
            int y = 1 + (int) Math.round(3 * Math.sin(t * Math.PI));
            for (int z = -1; z <= 1; z++) {
                k.box(x, 1, z, x, y - 1, z, "air");
                k.b(x, y, z, "mangrove_slab[type=top]");
            }
            for (int z : new int[] {-2, 2}) {
                k.b(x, y, z, "mangrove_planks");
                k.b(x, y + 1, z, "mangrove_fence");
                if ((x - x0) % 5 == 0) {
                    k.box(x, 0, z, x, y, z, "mangrove_planks");
                    k.b(x, y + 2, z, "lantern[hanging=false]");
                }
            }
        }
        k.box(x1 + 1, 0, -1, x1 + 2, 0, 1, STONEWAY);
        if (big) {
            greatTorii(k.at((int) (rx * 0.35), 0, rz * 2 / 3, 0), 4, 9);
        }
    }

    private static void teaHouse(Kit k) {
        k.place("casa_te", 0, 2, 0);
        k.box(-4, 1, -5, 4, 1, 3, "dark_oak_planks");
        k.posts(-4, -5, 4, 3, 0, 1, POST);
        k.walls(-3, 2, -4, 3, 4, 1, WHITE);
        k.posts(-3, -4, 3, 1, 2, 4, POST);
        k.box(-1, 2, 1, 1, 3, 1, "air");
        for (int s : new int[] {-1, 1}) {
            k.box(s * 3, 3, -3, s * 3, 3, 0, "dark_oak_fence");
        }
        k.box(-2, 2, -3, 2, 2, 0, "pink_carpet|white_carpet");
        k.b(0, 2, -2, "dark_oak_slab[type=bottom]");
        k.b(0, 3, -2, "potted_cherry_sapling");
        k.box(-3, 5, -4, 3, 5, 1, WOOD);
        irimoya(k, -3, -4, 3, 1, 5, false, "spruce");
        k.b(2, 4, -3, "lantern[hanging=true]");
        k.chest(-2, 2, -3);
        k.person(1, 2, 2, false);
    }

    /** Jardin seco: arena rastrillada con piedras. */
    private static void zen(Kit k, int hx, int hz) {
        k.walls(-hx, 0, -hz, hx, 0, hz, "polished_andesite");
        for (int x = -hx + 1; x < hx; x++) {
            k.box(x, 0, -hz + 1, x, 0, hz - 1, (x & 1) == 0 ? "smooth_sandstone" : "birch_planks");
        }
        for (int[] p : new int[][] {{-hx / 2, -1}, {hx / 2, 1}, {0, -hz / 2}}) {
            k.b(p[0], 1, p[1], "mossy_cobblestone");
            k.b(p[0], 0, p[1], "moss_block");
            k.b(p[0] + 1, 0, p[1], "moss_block");
            k.b(p[0], 0, p[1] + 1, "moss_block");
        }
    }

    static void cherry(Kit k) {
        int h = 5 + k.rnd.nextInt(3);
        String log = "cherry_log[axis=y]";
        String leaves = "cherry_leaves[persistent=true]";
        k.box(0, 1, 0, 0, h - 2, 0, log);
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + k.rnd.nextDouble();
            double x = Math.cos(a) * 3;
            double z = Math.sin(a) * 3;
            k.limb(0, h - 2, 0, x, h + 1, z, 0.1, 0.1, log);
            k.blob((int) Math.round(x), h + 2, (int) Math.round(z), 2.8, 1.7, leaves);
        }
        k.blob(0, h + 3, 0, 3, 1.8, leaves);
        for (int i = 0; i < 12; i++) {
            int x = k.rnd.nextInt(9) - 4;
            int z = k.rnd.nextInt(9) - 4;
            if (k.get(x, 0, z) == Blueprint.NATURAL && k.empty(x, 1, z)) {
                k.b(x, 1, z, "pink_petals[facing=north,flower_amount=4]|pink_petals[facing=east,flower_amount=2]");
            }
        }
    }

    private static void bamboo(Kit k) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (k.rnd.nextInt(3) != 0) {
                    int h = 5 + k.rnd.nextInt(5);
                    k.b(x, 0, z, "podzol[snowy=false]");
                    k.box(x, 1, z, x, h - 2, z, "bamboo[age=1,leaves=none,stage=1]");
                    k.b(x, h - 1, z, "bamboo[age=1,leaves=small,stage=1]");
                    k.b(x, h, z, "bamboo[age=1,leaves=large,stage=1]");
                }
            }
        }
    }

    /** Arrozal: cuadros inundados separados por bordos de barro. */
    private static void paddies(Kit k, double maxRadius, int count) {
        k.scatter(maxRadius - 4, 8, count, f -> {
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    boolean dike = Math.abs(x) == 8 || Math.abs(z) == 8 || x == 0 || z == 0;
                    if (dike) {
                        f.b(x, 0, z, "packed_mud*3|dirt_path");
                    } else if ((z & 1) == 0) {
                        f.b(x, 0, z, "farmland[moisture=7]");
                        f.b(x, 1, z, "wheat[age=6]|wheat[age=4]|wheat[age=7]");
                    } else {
                        f.b(x, 0, z, "water[level=0]");
                    }
                }
            }
            f.b(0, 1, 0, "hay_block");
            f.b(0, 2, 0, "carved_pumpkin[facing=south]");
        });
    }

    // ------------------------------------------------------------------ casas

    /** Machiya: celosia de madera al frente, cortina de tela y techo de teja. */
    private static void house(Kit k, int h, int d, int floors) {
        int back = 1 - d;
        String wood = k.rnd.nextBoolean() ? "dark_oak" : "spruce";
        String roof = new String[] {"deepslate_tile", "deepslate_tile", "spruce", "dark_prismarine"}[k.rnd.nextInt(4)];
        String cloth = new String[] {"pink", "red", "blue", "white", "purple"}[k.rnd.nextInt(5)];
        k.box(-h, 0, back, h, 0, 0, "polished_andesite");
        k.box(-h, 1, back, h, 1, 0, wood + "_planks");
        k.b(0, 1, 1, wood + "_stairs[facing=north,half=bottom]");
        for (int f = 0; f < floors; f++) {
            int y = 2 + f * 5;
            int e = f == 0 ? h : h - 1;
            int zb = f == 0 ? back : back + 1;
            int zf = f == 0 ? 0 : -1;
            k.walls(-e, y, zb, e, y + 3, zf, WHITE);
            k.air(-e + 1, y, zb + 1, e - 1, y + 3, zf - 1);
            for (int x = -e; x <= e; x += Math.max(2, e / 2)) {
                k.box(x, y, zf, x, y + 3, zf, "stripped_" + wood + "_log[axis=y]");
                k.box(x, y, zb, x, y + 3, zb, "stripped_" + wood + "_log[axis=y]");
            }
            k.posts(-e, zb, e, zf, y, y + 3, "stripped_" + wood + "_log[axis=y]");
            for (int x = -e + 1; x < e; x++) {
                if (k.bp.isFull(k.get(x, y + 1, zf)) && x != 0) {
                    k.box(x, y + 1, zf, x, y + 2, zf, wood + "_fence");
                }
            }
            for (int s : new int[] {-1, 1}) {
                k.box(s * e, y + 1, (zb + zf) / 2, s * e, y + 2, (zb + zf) / 2 + 1, wood + "_fence");
            }
            k.b(0, y + 3, (zb + zf) / 2, "lantern[hanging=true]");
            if (f < floors - 1) {
                eaves(k, -e, zb, e, zf, y + 4, 1, 2, roof);
                k.box(-e + 1, y + 4, zb + 1, e - 1, y + 4, zf - 1, wood + "_planks");
                // el piso de arriba esta un bloque retirado: la escalera va contra un poste, asi sale adentro y no en la pared
                k.box(e - 2, y, zb + 1, e - 2, y + 3, zb + 1, "stripped_" + wood + "_log[axis=y]");
            } else {
                k.box(-e, y + 4, zb, e, y + 4, zf, wood + "_planks");
                irimoya(k, -e, zb, e, zf, y + 4, false, roof);
                k.bed(-e + 1, y, zb + 2, "pink");
            }
        }
        if (floors == 2) {
            k.box(-h + 2, 6, back + 2, h - 2, 6, -2, wood + "_planks");
            for (int i = 2; i <= 6; i++) {
                k.b(h - 2, i, back + 2, "ladder[facing=south]");
            }
            k.box(h - 2, 7, back + 2, h - 2, 8, back + 2, "air");
        }
        k.air(0, 2, 0, 0, 3, 0);
        k.door(0, 2, 0, wood);
        k.b(-1, 4, 1, cloth + "_wall_banner[facing=south]");
        k.b(1, 4, 1, "lantern[hanging=true]");
        k.b(1, 5, 1, wood + "_slab[type=top]");
        if (k.rnd.nextInt(5) == 0) {
            k.chest(1, 2, back + 1);
        }
        k.person(0, 2, back / 2, false);
    }

    /** Mansion amurallada: porton, casa en L con galeria, jardin seco y cerezo. */
    private static void mansion(Kit k) {
        k.box(-12, 0, -23, 12, 0, 0, "gravel*3|grass_block[snowy=false]*3|moss_block");
        k.walls(-12, 1, -23, 12, 1, 0, BASE);
        k.walls(-12, 2, -23, 12, 3, 0, WHITE);
        k.walls(-12, 4, -23, 12, 4, 0, "deepslate_tile_slab[type=bottom]");
        k.box(-3, 1, 0, 3, 5, 0, WHITE);
        k.posts(-3, -1, 3, 1, 1, 5, POST);
        k.air(-1, 1, 0, 1, 3, 0);
        k.box(-3, 5, -1, 3, 5, 1, WOOD);
        irimoya(k, -3, -1, 3, 1, 6, false, "deepslate_tile");
        k.box(-1, 0, -9, 1, 0, 0, STONEWAY);
        wing(k.at(0, 0, -10, 0), 10, 11);
        wing(k.at(5, 0, -5, 1), 3, 6);
        zen(k.at(-7, 0, -5, 0), 3, 3);
        cherry(k.at(-9, 0, -8, 0));
        toro(k.at(3, 0, -3, 0));
        k.person(2, 1, -2, true);
        k.person(-2, 1, -4, false);
    }

    private static void wing(Kit k, int h, int d) {
        int back = 1 - d;
        k.box(-h, 1, back, h, 1, 0, "dark_oak_planks");
        k.walls(-h + 1, 2, back, h - 1, 5, -2, WHITE);
        k.air(-h + 2, 2, back + 1, h - 2, 5, -3);
        for (int x = -h + 1; x < h; x += 2) {
            k.box(x, 2, -2, x, 5, -2, POST);
            k.box(x, 2, back, x, 5, back, POST);
            if (x + 1 < h - 1) {
                k.box(x + 1, 3, -2, x + 1, 4, -2, "white_stained_glass_pane");
            }
        }
        for (int x = -h; x <= h; x += h) {
            k.box(x, 2, 0, x, 5, 0, POST);
        }
        k.box(-1, 2, -2, 1, 4, -2, "air");
        k.steps(-1, 1, 1, 1, 1, "dark_oak", "dark_oak_planks");
        k.box(-h, 6, back, h, 6, 0, WOOD);
        irimoya(k, -h, back, h, 0, 6, false, "deepslate_tile");
        k.b(0, 5, back / 2 - 1, "lantern[hanging=true]");
        k.bed(-h + 2, 2, back + 3, "pink");
        if (h > 5) {
            k.chest(2, 2, back + 1);
            k.b(-5, 5, back / 2 - 1, "lantern[hanging=true]");
            k.b(5, 5, back / 2 - 1, "lantern[hanging=true]");
        }
        k.person(0, 2, back / 2, false);
    }
}
