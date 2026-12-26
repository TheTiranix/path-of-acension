// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;
import java.util.function.BiPredicate;

/** Hereje, nieve y hielo: clan nordico sin dioses. Gran salon con dragones, torre de duelas, fortaleza circular, barcos y estatuas de dioses rotas. */
final class CityHeretic {
    private static final String TIMBER = "spruce_planks*4|dark_oak_planks*2|stripped_spruce_wood[axis=y]";
    private static final String LOG = "spruce_log[axis=y]";
    private static final String DARK = "dark_oak_log[axis=y]";
    private static final String STONE = "cobblestone*4|cobbled_deepslate*3|stone_bricks";
    private static final String TURF = "moss_block*3|podzol[snowy=false]*2|coarse_dirt";
    private static final String STREET = "spruce_planks*2|gravel*3|coarse_dirt*2|cobblestone";
    private static final String IDOL = "polished_diorite*3|calcite*2|smooth_quartz|cobblestone";
    private static final String[] STUFF = {"barrel[facing=up]", "crafting_table", "smoker[facing=@]", "white_wool", "hay_block", "loom[facing=@]",
            "furnace[facing=@]", "cauldron", "grindstone[face=floor,facing=north]", "spruce_stairs[facing=@,half=bottom]", "red_wool"};

    private CityHeretic() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        double scale = radius / 112.0;
        BiPredicate<Integer, Integer> shore = (x, z) -> x < -34 * scale && Math.abs(z) < 88 * scale;
        k.shape(scale, 5, 0, -56, -102, -16, -112, 40, -112, 90, -84, 112, -34, 112, 40, 84, 90, 36, 112, -18, 112, -56, 104);
        k.ground(radius, "natural");
        if (size == 2) {
            Kit hall = k.at(0, 0, -20, 0).take(-19, -66, 19, 5);
            Kit stave = k.at(50, 0, -40, 1);
            stave.at(0, 0, -11, 0).takeDisc(19);
            Kit gods = k.at(56, 0, 48, 0);
            gods.takeDisc(25);
            Kit pyre = k.at(0, 0, 10, 0);
            pyre.takeDisc(8);
            k.ringRoad(17, 5, STREET, 0, 10);
            k.path(0, 24, 0, 116, 2.6, STREET);
            k.path(14, 10, 112, 10, 2.4, STREET);
            k.path(-14, 10, -56, 10, 2.4, STREET);
            k.path(26, 10, 26, -90, 2, STREET);
            k.path(-26, 10, -26, -90, 2, STREET);
            k.path(48, -40, 26, -40, 2, STREET);
            k.path(24, 10, 24, 92, 2, STREET);
            k.path(-26, 10, -26, 92, 2, STREET);
            k.path(-50, 60, 24, 60, 2, STREET);
            k.path(24, 84, 66, 84, 2, STREET);
            k.path(86, -34, 86, 40, 2, STREET);
            fjord(k, scale, new int[] {-66, 10, 64}, 13);
            rampart(k, 101, shore);
            meadHall(hall, 12, 58);
            staveTower(stave);
            brokenGods(gods);
            pyre(pyre);
            k.fillStreets(104, 3, 2, STREET, new Lot(6, 24, 7, c -> longhouse(c, 5, 23)), new Lot(6, 13, 3, CityHeretic::smithy),
                    new Lot(5, 15, 9, c -> longhouse(c, 4, 14)), new Lot(4, 9, 14, CityHeretic::turfHouse));
        } else if (size == 1) {
            Kit hall = k.at(0, 0, -14, 0).take(-15, -46, 15, 5);
            Kit pyre = k.at(0, 0, 8, 0);
            pyre.takeDisc(7);
            k.ringRoad(15, 4, STREET, 0, 8);
            k.path(0, 20, 0, 84, 2.4, STREET);
            k.path(12, 8, 80, 8, 2, STREET);
            k.path(-12, 8, -40, 8, 2, STREET);
            k.path(-24, -60, -24, 62, 2, STREET);
            k.path(28, 8, 28, -56, 2, STREET);
            k.path(-24, 42, 50, 42, 2, STREET);
            k.path(56, -28, 56, 40, 2, STREET);
            fjord(k, scale, new int[] {-34, 26}, 10);
            rampart(k, 71, shore);
            meadHall(hall, 9, 40);
            pyre(pyre);
            k.fillStreets(74, 3, 2, STREET, new Lot(6, 24, 2, c -> longhouse(c, 5, 23)), new Lot(6, 13, 2, CityHeretic::smithy),
                    new Lot(5, 15, 5, c -> longhouse(c, 4, 14)), new Lot(4, 9, 8, CityHeretic::turfHouse));
        } else {
            Kit pyre = k.at(0, 0, -6, 0);
            pyre.takeDisc(7);
            k.ringRoad(13, 4, STREET, 0, -6);
            k.path(0, 4, 0, 50, 2, STREET);
            k.path(-24, 14, 42, 14, 2, STREET);
            fjord(k, scale, new int[] {14}, 0);
            pyre(pyre);
            k.fillStreets(43, 3, 2, STREET, new Lot(6, 24, 1, c -> longhouse(c, 5, 23)), new Lot(5, 15, 3, c -> longhouse(c, 4, 14)),
                    new Lot(4, 9, 5, CityHeretic::turfHouse));
        }
        trim(k, size);
        k.crowd(radius - 14, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 5, 2, 5 + size * 7, CityHeretic::runestone);
        k.scatter(radius - 5, 3, 7 + size * 11, c -> {
            int h = 7 + c.rnd.nextInt(5);
            c.box(0, 1, 0, 0, h, 0, LOG);
            for (int y = 3; y <= h + 1; y++) {
                double r = (h + 2 - y) * 0.36 + (y % 2 == 0 ? 0.9 : 0.1);
                for (int x = -3; x <= 3; x++) {
                    for (int z = -3; z <= 3; z++) {
                        if (Math.hypot(x, z) <= r) {
                            c.soft(x, y, z, "spruce_leaves[persistent=true]");
                        }
                    }
                }
            }
        });
        k.scatter(radius - 5, 3, 2 + size * 3, CityHeretic::fishRack);
        k.streetLights(radius - 3, 11, c -> {
            c.box(0, 1, 0, 0, 3, 0, "spruce_fence");
            c.b(0, 4, 0, "stripped_spruce_log[axis=y]");
            c.b(0, 5, 0, "campfire[lit=true]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, null, false, 2, size == 2 ? 11 : size == 1 ? 9 : 0, (k, r) -> rampart(k, r, Kit::closed),
                List.of(new Landmark(8, CityHeretic::pyre), new Landmark(25, CityHeretic::brokenGods), new Landmark(19, k -> staveTower(k.at(0, 0, 11, 0)))),
                new Lot[] {new Lot(6, 24, n / 3, c -> longhouse(c, 5, 23)), new Lot(6, 13, n / 3, CityHeretic::smithy), new Lot(5, 15, n * 2, c -> longhouse(c, 4, 14)),
                        new Lot(4, 9, n * 3, CityHeretic::turfHouse)},
                (k, count) -> k.scatter(k.bp.radius - 5, 3, count, CityHeretic::fishRack), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ defensa

    /** Muralla de tierra y duelas con camino de ronda, torres de vigia y puertas techadas; del lado del agua no hay. */
    private static void rampart(Kit k, int r, BiPredicate<Integer, Integer> open) {
        k.takeBand(r - 7, r + 6, open);
        k.rampart(r, 5, 1, 5, "dirt*3|coarse_dirt", open);
        k.rampart(r, 1, 1, 8, "spruce_log[axis=y]*3|stripped_spruce_log[axis=y]|dark_oak_log[axis=y]", open);
        k.rampart(r - 4, 1, 1, 5, "stripped_spruce_log[axis=y]*2|spruce_log[axis=y]", open);
        k.rampart(r - 1, 3, 5, 5, "spruce_planks", open);
        k.rampartCrown(r, 9, "spruce_fence", open);
        k.gates(r, g -> {
                g.box(-6, 1, -5, 6, 9, 1, TIMBER);
                for (int x : new int[] {-6, -3, 3, 6}) {
                    g.box(x, 1, 2, x, 12, 2, DARK);
                    g.box(x, 1, -6, x, 10, -6, DARK);
                }
                g.box(-2, 1, -6, 2, 5, 2, "air");
                g.box(-2, 0, -6, 2, 0, 3, STREET);
                g.gable(-6, -5, 6, 1, 10, 1, 1, "dark_oak", "dark_oak_planks", TIMBER);
                dragon(g.at(0, 17, 2, 0));
                for (int s : new int[] {-1, 1}) {
                    g.b(s * 4, 5, 2, "red_wall_banner[facing=south]");
                    g.b(s * 2, 5, 2, "wall_torch[facing=south]");
                    g.b(s * 2, 5, 1, TIMBER);
                    g.watch(s * 2, 1, 4);
                }
        }, 0, 2, 3);
        k.towers(r - 2, 44, 20, open, (t, i) -> {
                t.posts(-3, -3, 3, 3, 1, 15, LOG);
                t.box(-3, 6, -3, 3, 6, 3, "spruce_planks");
                t.box(-4, 12, -4, 4, 12, 4, "spruce_planks");
                t.walls(-4, 13, -4, 4, 13, 4, "spruce_fence");
                t.hip(-3, -3, 3, 3, 16, 1, 5, "dark_oak", "dark_oak_planks");
                t.box(-2, 7, -3, 2, 7, -3, "spruce_fence");
                for (int y = 1; y <= 12; y++) {
                    t.b(0, y, -2, "ladder[facing=south]");
                    t.b(0, y, -3, "stripped_spruce_log[axis=y]");
                }
                t.b(0, 15, 0, "lantern[hanging=true]");
                t.b(0, 16, 0, "spruce_planks");
                t.archers(0, 13, 0, 3, "spruce_slab");
                t.archers(0, 7, 0, 2, "spruce_slab");
        }, 0, 2, 3);
    }

    /** Cabeza de dragon tallada que mira al frente. */
    private static void dragon(Kit k) {
        k.box(0, 0, 0, 0, 1, 0, "dark_oak_planks");
        k.b(0, 2, 1, "dark_oak_planks");
        k.b(0, 2, 0, "dark_oak_planks");
        k.b(0, 3, 1, "dark_oak_planks");
        k.b(0, 3, 2, "dark_oak_stairs[facing=north,half=bottom]");
        k.b(0, 2, 2, "dark_oak_stairs[facing=north,half=top]");
        k.b(0, 4, 0, "dark_oak_fence");
        k.b(0, 3, 0, "dark_oak_stairs[facing=south,half=bottom]");
    }

    // ------------------------------------------------------------------ salones

    /** Techo de casa larga: paredes curvas como un casco y cumbrera que sube en las puntas. */
    private static void boatRoof(Kit k, int half, int d, int y, int rise, String stair, String block, String fill) {
        int back = 1 - d;
        for (int z = back - 1; z <= 1; z++) {
            double e = Math.abs((z - (back / 2.0)) / (d / 2.0 + 1));
            int lift = (int) Math.round(3.4 * Math.pow(e, 3));
            for (int i = 0; i <= half + 1; i++) {
                int x = half + 1 - i;
                int top = y + i * rise + (i > 1 ? lift : 0) + rise - 1;
                int low = i > 1 ? y + (i - 1) * rise + (i > 2 ? lift : 0) : y + i * rise;
                for (int s : new int[] {-1, 1}) {
                    k.box(s * x, Math.min(low, top), z, s * x, top - 1, z, block);
                    k.b(s * x, top, z, x == 0 || stair == null ? block : Kit.stairs(stair, s < 0 ? "east" : "west"));
                }
                if ((z == back || z == 0) && x > 0) {
                    k.box(-x + 1, y, z, x - 1, top, z, fill);
                }
            }
        }
    }

    private static void meadHall(Kit k, int h, int d) {
        k.place("salon_hidromiel", 0, 1, 4);
        k.wing(Blueprint.Wing.ROYAL, -h - 2, 0, -d - 2, h + 2, 30, 3);
        int back = 1 - d;
        k.box(-h - 2, 0, back - 2, h + 2, 0, 2, STONE);
        k.box(-h - 1, 1, back - 1, h + 1, 1, 1, STONE);
        k.box(-h + 1, 1, back + 1, h - 1, 1, -1, "spruce_planks*3|dark_oak_planks");
        k.steps(-3, 3, 2, 1, 1, "cobblestone", "cobblestone");
        k.walls(-h, 2, back, h, 6, 0, TIMBER);
        for (int z = 0; z >= back; z -= 5) {
            for (int s : new int[] {-1, 1}) {
                k.box(s * h, 2, z, s * h, 7, z, DARK);
                k.limb(s * (h + 2), 1, z, s * (h + 1), 6, z, 0.3, 0.3, "stripped_dark_oak_log[axis=y]");
                if (z < 0 && z - 3 > back) {
                    if (z / 5 % 3 == 0) {
                        k.b(s * (h + 1), 6, z - 2, "red_wall_banner[facing=" + (s < 0 ? "west" : "east") + "]");
                    }
                    k.redone(s * (h + 1), 4, z - 2, s * (h + 1), 6, z - 2);
                    k.b(s * h, 5, z - 3, "yellow_stained_glass");
                }
            }
        }
        boatRoof(k, h, d, 7, 2, "dark_oak", "dark_oak_planks*3|spruce_planks", TIMBER);
        int ridge = 7 + (h + 1) * 2 + 1 + 3;
        for (int z : new int[] {back - 1, 1}) {
            Kit g = k.at(0, 0, z, z > 0 ? 0 : 2);
            dragon(g.at(0, ridge, 1, 0));
            for (int s : new int[] {-1, 1}) {
                g.limb(s * (h + 1), 7, 1, 0, ridge + 1, 1, 0.3, 0.3, "stripped_dark_oak_log[axis=y]");
                g.limb(0, ridge, 1, s * 4, ridge + 4, 1, 0.3, 0.2, "stripped_dark_oak_log[axis=y]");
            }
        }
        // puertas talladas y escudos
        k.arch(0, 2, 2, 6, 0, 0, "air");
        k.box(-3, 2, 1, -3, 8, 1, "stripped_dark_oak_log[axis=y]");
        k.box(3, 2, 1, 3, 8, 1, "stripped_dark_oak_log[axis=y]");
        k.box(-3, 9, 1, 3, 9, 1, "stripped_dark_oak_log[axis=x]");
        for (int s : new int[] {-1, 1}) {
            k.b(s * (h - 3), 5, 1, "red_wall_banner[facing=south]");
            k.b(s * 4, 5, 1, "wall_torch[facing=south]");
            k.person(s * 4, 2, 1, true);
            // dos filas de pilares tallados
            for (int z = -6; z >= back + 6; z -= 6) {
                k.box(s * (h / 2), 2, z, s * (h / 2), 7 + h, z, "stripped_dark_oak_log[axis=y]*2|dark_oak_log[axis=y]");
                k.b(s * (h / 2), 5, z + 1, "wall_torch[facing=south]");
            }
            k.box(s * (h - 3), 2, back + 12, s * (h - 3), 2, -7, "spruce_slab[type=top]");
            k.box(s * (h - 2), 2, back + 12, s * (h - 2), 2, -7, "dark_oak_stairs[facing=" + (s < 0 ? "west" : "east") + ",half=bottom]");
            k.box(s * (h - 3), 3, back + 16, s * (h - 3), 3, -9, "air*5|lantern[hanging=false]|candle[candles=2,lit=true]");
        }
        for (int z = -6; z >= back + 6; z -= 6) {
            k.box(-h + 1, 7, z, h - 1, 7, z, "dark_oak_log[axis=x]");
        }
        // fogones largos y trono
        for (int z = -10; z >= back + 14; z -= 9) {
            k.box(-1, 1, z - 3, 1, 1, z, "cobblestone");
            k.box(0, 2, z - 3, 0, 2, z, "campfire[lit=true]");
            k.b(-1, 2, z - 1, "cobblestone_slab[type=bottom]");
            k.b(1, 2, z - 1, "cobblestone_slab[type=bottom]");
        }
        k.box(-4, 2, back + 1, 4, 2, back + 5, "dark_oak_planks");
        k.b(0, 3, back + 3, "dark_oak_stairs[facing=north,half=bottom]");
        k.box(-1, 3, back + 2, 1, 7, back + 2, "stripped_dark_oak_log[axis=y]|dark_oak_planks");
        k.b(0, 8, back + 2, "skeleton_skull[rotation=0]");
        k.b(-1, 8, back + 2, "bone_block[axis=y]");
        k.b(1, 8, back + 2, "bone_block[axis=y]");
        k.chest(-3, 3, back + 2);
        k.chest(3, 3, back + 2);
        k.person(1, 3, back + 4, false);
        k.person(-3, 2, back + 8, true);
        k.person(3, 2, back + 8, true);
        k.person(-2, 2, -6, false);
        k.person(2, 2, -16, false);
    }

    private static void longhouse(Kit k, int h, int d) {
        int back = 1 - d;
        boolean turf = k.rnd.nextBoolean();
        k.box(-h, 0, back, h, 0, 0, STONE);
        k.box(-h + 1, 0, back + 1, h - 1, 0, -1, "spruce_planks*2|packed_mud");
        k.walls(-h, 1, back, h, 1, 0, STONE);
        k.walls(-h, 2, back, h, 4, 0, TIMBER);
        for (int z = 0; z >= back; z -= 4) {
            k.box(-h, 1, z, -h, 4, z, LOG);
            k.box(h, 1, z, h, 4, z, LOG);
        }
        if (turf) {
            boatRoof(k, h, d, 5, 1, null, TURF, TIMBER);
        } else {
            boatRoof(k, h, d, 5, 1, "spruce", "spruce_planks", TIMBER);
        }
        int ridge = 5 + h + 1 + 3;
        for (int z : new int[] {back - 1, 1}) {
            for (int s : new int[] {-1, 1}) {
                k.limb(s, ridge + 1, z, s * 3, ridge + 3, z, 0.2, 0.2, "stripped_dark_oak_log[axis=y]");
            }
        }
        k.door(0, 1, 0, "spruce");
        k.b(-2, 3, 1, "wall_torch[facing=south]");
        k.b(2, 3, 1, "red_wall_banner[facing=south]");
        for (int z = back + 4; z < -2; z += 5) {
            k.b(-h, 3, z, "glass_pane");
            k.b(h, 3, z, "glass_pane");
        }
        for (int z = -5; z >= back + 4; z -= 7) {
            k.b(0, 1, z, "campfire[lit=true]");
            k.b(0, 0, z, "cobblestone");
            k.box(-h + 1, 5, z, h - 1, 5, z, "stripped_spruce_log[axis=x]");
            k.b(1, 4, z, "lantern[hanging=true]");
        }
        k.bed(-h + 2, 1, back + 4, "red");
        k.bed(h - 2, 1, back + 4, "white");
        if (d > 20 || k.rnd.nextInt(3) == 0) {
            k.chest(0, 1, back + 1);
        }
        k.person(-1, 1, -3, k.rnd.nextInt(3) == 0);
        if (d > 20) {
            k.person(1, 1, -14, false);
        }
    }

    /** Casa semienterrada cubierta de pasto. */
    private static void turfHouse(Kit k) {
        k.box(-4, 0, -8, 4, 0, -1, "spruce_planks|packed_mud");
        for (int i = 0; i < 5; i++) {
            k.box(-4 + i, 1 + i, -8, 4 - i, 1 + i, -1, TURF);
        }
        k.box(-3, 1, -7, 3, 2, -2, "air");
        k.box(-2, 3, -7, 2, 3, -2, "air");
        k.box(-3, 1, -1, 3, 3, -1, TIMBER);
        k.box(-2, 4, -1, 2, 4, -1, TIMBER);
        k.b(0, 5, -1, "dark_oak_planks");
        k.box(-2, 1, 0, -2, 3, 0, "stripped_spruce_log[axis=y]");
        k.box(2, 1, 0, 2, 3, 0, "stripped_spruce_log[axis=y]");
        k.box(-2, 4, 0, 2, 4, 0, "spruce_slab[type=bottom]");
        k.door(0, 1, -1, "spruce");
        k.b(-1, 2, -1, "glass_pane");
        k.b(1, 3, 0, "wall_torch[facing=south]");
        k.b(0, 3, -4, "lantern[hanging=true]");
        k.bed(-3, 1, -5, "white");
        k.b(3, 1, -6, "barrel[facing=up]");
        k.b(3, 1, -4, STUFF[k.rnd.nextInt(STUFF.length)].replace("@", "west"));
        k.b(1, 1, -7, STUFF[k.rnd.nextInt(STUFF.length)].replace("@", "south"));
        k.person(0, 1, -3, false);
    }

    private static void smithy(Kit k) {
        k.place("herreria", 0, 1, 1);
        k.box(-6, 0, -12, 6, 0, 0, STONE);
        for (int x = -6; x <= 6; x += 4) {
            k.box(x, 1, 0, x, 4, 0, LOG);
        }
        k.walls(-6, 1, -12, 6, 4, -5, TIMBER);
        k.box(-6, 1, -12, 6, 1, -12, STONE);
        k.posts(-6, -12, 6, -5, 1, 4, LOG);
        k.box(-1, 1, -5, 1, 3, -5, "air");
        k.gableX(-6, -12, 6, 0, 5, 1, 1, "dark_oak", "dark_oak_planks", TIMBER);
        k.box(3, 1, -4, 5, 14, -2, "cobbled_deepslate*2|cobblestone");
        k.b(4, 1, -1, "blast_furnace[facing=south,lit=true]");
        k.b(4, 2, -1, "cobblestone_slab[type=bottom]");
        k.air(4, 13, -3, 4, 14, -3);
        k.b(4, 12, -3, "campfire[lit=true]");
        k.b(0, 1, -2, "anvil[facing=north]");
        k.b(-2, 1, -3, "smithing_table");
        k.b(-4, 1, -2, "grindstone[face=floor,facing=north]");
        k.b(-5, 1, -4, "cauldron");
        k.b(-1, 4, -2, "lantern[hanging=true]");
        k.b(-1, 5, -2, "dark_oak_planks");
        k.bed(-3, 1, -9, "red");
        k.chest(3, 1, -11);
        k.b(0, 4, -8, "lantern[hanging=true]");
        k.b(0, 5, -8, "dark_oak_planks");
        k.person(1, 1, -3, false);
    }

    /** Torre de duelas: seis techos superpuestos con dragones, sin altar. Frente en z=0. */
    private static void staveTower(Kit k) {
        k.place("torre_dragones", 0, 1, 3);
        k.wing(Blueprint.Wing.SACRED, -9, 0, -20, 9, 60, 4);
        Kit c = k.at(0, 0, -11, 0);
        c.box(-11, 0, -11, 11, 1, 11, STONE);
        int[] e = {10, 7, 5, 3, 2};
        int y = 2;
        for (int f = 0; f < e.length; f++) {
            int h = f == 0 ? 5 : f == 1 ? 7 : 4;
            c.walls(-e[f], y, -e[f], e[f], y + h - 1, e[f], TIMBER);
            c.posts(-e[f], -e[f], e[f], e[f], y, y + h - 1, DARK);
            for (int d = 0; d < 4; d++) {
                Kit s = c.at(0, 0, 0, d);
                for (int x = -e[f] + 2; x < e[f]; x += 3) {
                    s.box(x, y, e[f], x, y + h - 1, e[f], "stripped_dark_oak_log[axis=y]");
                    if (f > 0 && x + 1 < e[f]) {
                        s.b(x + 1, y + h - 2, e[f], "yellow_stained_glass");
                    }
                }
            }
            int next = f + 1 < e.length ? e[f + 1] : 0;
            int layers = e[f] + 1 - next;
            if (f == e.length - 1) {
                c.revolve(0, 0, y + h, 12, t -> 3.6 * (1 - t), "dark_oak_planks*3|spruce_planks");
                c.b(0, y + h + 12, 0, "lightning_rod[facing=up]");
            } else {
                for (int i = 0; i < layers; i++) {
                    int q = e[f] + 1 - i;
                    c.walls(-q, y + h + i * 2 - 1, -q, q, y + h + i * 2 - 1, q, "dark_oak_planks");
                    for (int j = -q; j <= q; j++) {
                        c.b(j, y + h + i * 2, -q, Kit.stairs("dark_oak", "south"));
                        c.b(j, y + h + i * 2, q, Kit.stairs("dark_oak", "north"));
                        c.b(-q, y + h + i * 2, j, Math.abs(j) == q ? "dark_oak_planks" : Kit.stairs("dark_oak", "east"));
                        c.b(q, y + h + i * 2, j, Math.abs(j) == q ? "dark_oak_planks" : Kit.stairs("dark_oak", "west"));
                    }
                }
                if (f < 3) {
                    for (int d = 0; d < 4; d++) {
                        Kit g = c.at(0, y + h, 0, d);
                        g.gable(-2, e[f] - 1, 2, e[f] + 1, 0, 0, 1, "dark_oak", "dark_oak_planks", TIMBER);
                        dragon(g.at(0, 3, e[f] + 1, 0));
                    }
                }
                y += h + layers * 2 - 1;
            }
        }
        // interior abierto de dos alturas con mastiles
        c.box(-9, 1, -9, 9, 1, 9, "spruce_planks*3|dark_oak_planks");
        c.box(-9, 2, -9, 9, 6, 9, "air");
        for (int x : new int[] {-5, 0, 5}) {
            for (int z : new int[] {-5, 5}) {
                c.box(x, 2, z, x, 18, z, "stripped_dark_oak_log[axis=y]");
                c.b(x, 5, z > 0 ? z - 1 : z + 1, "wall_torch[facing=" + (z > 0 ? "north" : "south") + "]");
            }
        }
        c.box(-1, 2, 7, 1, 5, 10, "air");
        c.box(-1, 1, 11, 1, 1, 11, "cobblestone_stairs[facing=north,half=bottom]");
        c.box(-2, 2, 11, -2, 6, 11, DARK);
        c.box(2, 2, 11, 2, 6, 11, DARK);
        c.box(-2, 6, 11, 2, 6, 11, "stripped_dark_oak_log[axis=x]");
        c.box(-1, 2, -7, 1, 2, -6, "cobbled_deepslate");
        c.b(0, 3, -7, "polished_diorite");
        c.b(0, 4, -7, "skeleton_skull[rotation=0]");
        c.b(-1, 3, -7, "cobblestone_slab[type=bottom]");
        c.chest(-3, 2, -8);
        c.chest(3, 2, -8);
        for (int s : new int[] {-1, 1}) {
            for (int z = 4; z >= -3; z -= 2) {
                c.box(s * 7, 2, z, s * 8, 2, z, "spruce_stairs[facing=south,half=bottom]");
            }
            c.person(s * 3, 1, 13, true);
        }
        c.person(1, 2, -3, false);
    }

    // ------------------------------------------------------------------ dioses rotos

    /** Los colosos que tiraron abajo: un torso sin cabeza, una cabeza enterrada y una mano. */
    private static void brokenGods(Kit k) {
        k.place("dioses_rotos", 0, 1, 0);
        k.cyl(0, 0, 24, 0, 0, "gravel*2|cobblestone*2|coarse_dirt*2|natural*2");
        // torso de pie, cortado en diagonal
        k.box(-12, 1, -16, -2, 3, -8, STONE);
        k.revolve(-7, -12, 4, 15, t -> 4.6 - 1.6 * t, IDOL);
        k.revolve(-7, -12, 19, 8, t -> 3.4 + 0.8 * t, IDOL);
        for (int x = -12; x <= -2; x++) {
            for (int z = -17; z <= -7; z++) {
                k.air(x, 22 + Math.floorMod(x * 2 + z, 5) + (x + 12) / 3, z, x, 34, z);
            }
        }
        k.limb(-10, 23, -12, -15, 17, -9, 1.3, 1.1, IDOL);
        for (int i = 0; i < 5; i++) {
            k.limb(-6, 21 - i, -15, 4 + i, 26 - i * 3, -17, 0.8, 0.5, i % 2 == 0 ? "smooth_quartz|calcite" : IDOL);
        }
        // cabeza caida
        for (int x = -6; x <= 6; x++) {
            for (int y = -3; y <= 9; y++) {
                for (int z = -6; z <= 6; z++) {
                    double d = x * x / 25.0 + (y - 3) * (y - 3) / 36.0 + z * z / 27.0;
                    if (d <= 1 && d > 0.45) {
                        k.b(9 + x, y, 2 + z, IDOL);
                    }
                }
            }
        }
        k.box(6, 4, 7, 7, 5, 8, "air");
        k.box(11, 4, 7, 12, 5, 8, "air");
        k.box(9, 1, 7, 9, 4, 8, IDOL);
        k.box(7, 0, 6, 11, 1, 8, "air");
        k.ring(9, 2, 5, 1, 7, 8, "yellow_concrete|yellow_terracotta*2");
        k.b(9, 1, 2, "campfire[lit=true]");
        k.b(9, 0, 2, "cobblestone");
        // mano que sale del suelo
        Kit m = k.at(-13, 0, 10, 0);
        m.box(-2, 0, -1, 2, 4, 1, IDOL);
        for (int i = 0; i < 4; i++) {
            m.limb(-2 + i * 1.4, 5, 0, -2.6 + i * 1.7, i == 1 ? 11 : 8, 1, 0.4, 0.4, IDOL);
        }
        m.limb(2, 2, 0, 5, 5, 1, 0.5, 0.4, IDOL);
        // andamios, sogas y pintadas
        for (int s : new int[] {-1, 1}) {
            k.box(-7 + s * 6, 1, -6, -7 + s * 6, 12, -6, "spruce_fence");
        }
        k.box(-13, 13, -7, -1, 13, -5, "spruce_slab[type=bottom]");
        k.box(-13, 6, -7, -1, 6, -5, "spruce_slab[type=bottom]");
        for (int i = 0; i < 26; i++) {
            int x = k.rnd.nextInt(40) - 20;
            int z = k.rnd.nextInt(40) - 20;
            if (Math.hypot(x, z) < 22 && k.empty(x, 1, z)) {
                k.b(x, 1, z, IDOL + "|polished_diorite_slab[type=bottom]*3|cobblestone_stairs[facing=east,half=bottom]");
            }
        }
        k.chest(9, 1, 0);
        k.b(9, 0, 0, "cobblestone");
        k.person(0, 1, 16, true);
        k.person(3, 1, 10, false);
    }

    // ------------------------------------------------------------------ puerto

    /** El fiordo que cierra el lado oeste, con costanera de tablones, muelles y barcos (ship: medio largo, 0 si van a lo largo). */
    private static void fjord(Kit k, double scale, int[] piers, int ship) {
        int radius = k.bp.radius;
        int shore = (int) Math.round(-56 * scale);
        k.place("muelles", shore + 3, 1, piers[0]);
        double cx = -84 * scale;
        double rx = 27 * scale;
        double rz = 100 * scale;
        for (int x = -radius; x <= shore; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.pow(Math.pow(Math.abs(x - cx) / rx, 4) + Math.pow(Math.abs(z) / rz, 4), 0.25) + (x < cx ? 0.05 * Math.sin(z * 0.17) + 0.03 * Math.sin(z * 0.43) : 0);
                if (k.far(x, z) <= radius) {
                    continue;
                }
                if (d <= 1 || x > shore - 3 && Math.abs(z) < rz * 0.97) {
                    int deep = d < 0.8 ? 6 : 2;
                    k.b(x, -deep - 1, z, "gravel*3|clay");
                    k.box(x, -deep, z, x, 0, z, "water[level=0]");
                    if (d > 0.8 && x < cx && k.rnd.nextInt(3) == 0) {
                        k.b(x, 0, z, "packed_ice");
                    }
                } else if (d <= 1.12) {
                    k.b(x, 0, z, "gravel*3|cobblestone|snow_block");
                }
            }
        }
        for (int z = -radius; z <= radius; z++) {
            for (int x = shore - 1; x <= shore + 3; x++) {
                if (k.far(shore + 2, z) <= radius - 1) {
                    k.b(x, 0, z, "spruce_planks*3|dark_oak_planks");
                    k.bp.take(k.wx(x, z), k.wz(x, z));
                    if (x == shore - 1 && z % 5 == 0) {
                        k.box(x, -4, z, x, 1, z, LOG);
                    }
                }
            }
        }
        for (int i = 0; i < piers.length; i++) {
            Kit p = k.at(shore, 0, piers[i], 0);
            int len = (int) (40 * scale);
            for (int x = -len; x <= -1; x++) {
                p.box(x, 1, -1, x, 1, 1, "spruce_planks*3|dark_oak_planks");
                if (x % 5 == 0) {
                    for (int z : new int[] {-2, 2}) {
                        p.box(x, -6, z, x, 2, z, LOG);
                        if (x % 10 == 0) {
                            p.b(x, 3, z, "lantern[hanging=false]");
                        }
                    }
                }
            }
            p.box(0, 1, -1, 0, 1, 1, "spruce_stairs[facing=west,half=bottom]");
            p.b(-4, 2, 1, "barrel[facing=up]");
            p.b(-5, 2, 1, "barrel[facing=up]");
            p.b(-7, 2, -1, "hay_block");
            p.person(-3, 2, 0, false);
            if (ship > 0) {
                drakkar(p.at(-(int) (24 * scale), 0, -9, 1), ship, i % 2 == 0 ? "red" : "blue");
                if (scale > 0.9) {
                    drakkar(p.at(-(int) (24 * scale), 0, 10, 1), ship, i % 2 == 0 ? "blue" : "red");
                }
            } else {
                drakkar(p.at(-12, 0, -16, 0), 9, "red");
            }
        }
    }

    /** Barco largo con proa de dragon, vela a rayas y escudos. Largo en z. */
    private static void drakkar(Kit k, int n, String color) {
        for (int z = -n; z <= n; z++) {
            double t = Math.abs((double) z / n);
            int half = (int) Math.round(3.2 * Math.sqrt(Math.max(0, 1 - Math.pow(t, 3))));
            int lift = (int) Math.round(5 * Math.pow(t, 5));
            k.box(-half, lift, z, half, lift, z, "dark_oak_planks");
            for (int s : new int[] {-1, 1}) {
                k.box(s * half, lift, z, s * half, lift + 1, z, "dark_oak_planks");
                k.box(s * (half + (half > 0 ? 1 : 0)), lift + 1, z, s * (half + (half > 0 ? 1 : 0)), lift + 2, z, "spruce_planks");
                if (z % 3 == 0 && t < 0.7) {
                    k.b(s * (half + 2), 2, z, (z % 2 == 0 ? color : "white") + "_wall_banner[facing=" + (s < 0 ? "west" : "east") + "]");
                }
            }
            if (t < 0.75) {
                k.air(-half + 1, 1, z, half - 1, 3, z);
                if (z % 4 == 0 && z != 0) {
                    k.box(-half + 1, 1, z, half - 1, 1, z, "spruce_slab[type=bottom]");
                }
            }
        }
        for (int e : new int[] {-1, 1}) {
            Kit p = k.at(0, 0, 0, e > 0 ? 0 : 2);
            p.box(0, 5, n, 0, 8, n + 1, "dark_oak_planks");
            dragon(p.at(0, 9, n + 1, 0));
        }
        k.box(0, 1, 0, 0, 15, 0, "stripped_spruce_log[axis=y]");
        k.box(-6, 14, 0, 6, 14, 0, "stripped_spruce_log[axis=x]");
        for (int x = -6; x <= 6; x++) {
            for (int y = 6; y <= 13; y++) {
                k.b(x, y, y < 8 || y > 12 ? 1 : 2, Math.floorMod(x, 4) < 2 ? color + "_wool" : "white_wool");
            }
        }
        // de la borda al agua: escala de cada lado y escalones por adentro
        for (int s : new int[] {-1, 1}) {
            String out = s < 0 ? "west" : "east";
            k.box(s * 5, 1, 2, s * 5, 2, 2, "ladder[facing=" + out + "]");
            k.b(s * 2, 1, 2, "spruce_stairs[facing=" + out + ",half=bottom]");
            k.b(s * 3, 2, 2, "spruce_stairs[facing=" + out + ",half=bottom]");
        }
        k.chest(0, 1, -4);
        k.person(1, 1, 5, true);
    }

    // ------------------------------------------------------------------ detalles

    private static void pyre(Kit k) {
        k.cyl(0, 0, 6, 0, 0, STONE);
        k.ring(0, 0, 5, 1, 1, 1, "cobblestone_wall|cobbled_deepslate_wall");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.b(0, 1, 5, "air");
            s.limb(2, 1, 2, 0, 7, 0, 0.4, 0.3, LOG);
            s.b(4, 1, 4, "stripped_spruce_log[axis=y]");
            s.b(4, 2, 4, "skeleton_skull[rotation=6]");
        }
        k.cyl(0, 0, 1, 1, 1, "campfire[lit=true,signal_fire=true]");
        k.cyl(0, 0, 1, 0, 0, "hay_block");
    }

    private static void runestone(Kit k) {
        int h = 3 + k.rnd.nextInt(2);
        k.box(-1, 1, 0, 1, 1, 0, "cobbled_deepslate");
        k.box(0, 2, 0, 0, h, 0, "chiseled_deepslate|polished_deepslate*2");
        k.box(-1, 2, 0, -1, h - 1, 0, "polished_deepslate");
        k.b(0, h + 1, 0, "polished_deepslate_slab[type=bottom]");
        k.b(1, 2, 0, "cobbled_deepslate_wall");
    }

    private static void fishRack(Kit k) {
        k.box(-2, 1, 0, -2, 3, 0, "spruce_fence");
        k.box(2, 1, 0, 2, 3, 0, "spruce_fence");
        k.box(-2, 4, 0, 2, 4, 0, "stripped_spruce_log[axis=x]");
        k.b(-1, 3, 0, "chain[axis=y]");
        k.b(1, 3, 0, "chain[axis=y]");
        k.b(0, 1, 2, "barrel[facing=up]");
        k.b(1, 1, 2, "composter");
    }
}
