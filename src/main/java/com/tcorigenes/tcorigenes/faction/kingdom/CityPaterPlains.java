// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Pater I, llanuras: Europa medieval. Castillo, catedral gotica, muralla con torres, casas de entramado y molino. */
final class CityPaterPlains {
    private static final String STONE = "stone_bricks*9|cracked_stone_bricks*2|mossy_stone_bricks|cobblestone*2";
    private static final String PALE = "calcite*5|smooth_quartz*2|polished_diorite";
    private static final String TILES = "deepslate_tiles*7|cracked_deepslate_tiles*2|deepslate_bricks";
    private static final String SLATE = "blue_concrete*3|blue_wool*2";
    private static final String STREET = "cobblestone*5|polished_andesite*2|gravel*2|mossy_cobblestone";
    private static final String PLASTER = "calcite*4|white_concrete";

    private CityPaterPlains() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        k.shape(radius / 112.0, 6, 0, -34, -112, 34, -112, 78, -92, 96, -60, 112, -24, 112, 24, 88, 54, 84, 90, 38, 100, 18, 112, -18, 112,
                -56, 108, -74, 76, -108, 60, -112, 22, -112, -24, -86, -48, -70, -86);
        k.ground(radius, "natural");
        if (size == 2) {
            Kit castle = k.at(0, 0, -42, 0).take(-32, -48, 32, 5);
            Kit cathedral = k.at(-30, 0, 0, 3).take(-20, -56, 20, 1);
            Kit hall = k.at(27, 0, 0, 1).take(-11, -20, 11, 0);
            streets(k, 100, 19);
            k.outlineRoad(93, 3, STREET, Kit::closed);
            k.path(-82, 30, 80, 30, 1.6, STREET);
            k.path(-56, 64, 66, 64, 1.6, STREET);
            k.path(-44, 30, -44, 84, 1.6, STREET);
            k.path(46, -26, 46, 78, 1.6, STREET);
            k.path(78, -50, 78, 36, 1.6, STREET);
            k.path(44, -26, 90, -26, 1.6, STREET);
            k.path(58, -76, 58, -26, 1.6, STREET);
            k.path(-58, -72, -58, -28, 1.6, STREET);
            k.path(-36, -28, -80, -28, 1.6, STREET);
            k.path(-36, -28, 44, -26, 1.6, STREET);
            cityWall(k, 101);
            castle(castle);
            cathedral(cathedral);
            townHall(hall);
            market(k, 13);
            k.fillStreets(95, 3, 2, STREET, new Lot(6, 14, 5, CityPaterPlains::inn), new Lot(4, 11, 14, c -> house(c, 4, 11, 3)),
                    new Lot(3, 9, 12, c -> house(c, 3, 9, 3)), new Lot(4, 8, 20, c -> house(c, 4, 8, 2)), new Lot(3, 7, 20, c -> house(c, 3, 7, 2)));
            k.scatter(94, 4, 18, CityPaterPlains::garden);
        } else if (size == 1) {
            Kit church = k.at(-18, 0, 0, 3).take(-10, -34, 10, 0);
            Kit mill = k.at(-46, 0, -42, 0).take(-11, -8, 11, 11);
            streets(k, 78, 14);
            k.outlineRoad(56, 3, STREET, Kit::closed);
            keepTower(k.at(0, 0, -24, 0).take(-10, -20, 10, 0));
            church(church);
            windmill(mill);
            market(k, 9);
            k.fillStreets(66, 4, 3, STREET, new Lot(6, 14, 3, CityPaterPlains::inn), new Lot(4, 11, 6, c -> house(c, 4, 11, 2)),
                    new Lot(3, 9, 6, c -> house(c, 3, 9, 2)), new Lot(4, 8, 10, c -> house(c, 4, 8, 2)));
            farms(k, 78, 12);
            k.scatter(70, 4, 8, CityPaterPlains::garden);
        } else {
            streets(k, 46, 6);
            windmill(k.at(-25, 0, -25, 0).take(-11, -8, 11, 11));
            k.takeDisc(4);
            well(k);
            k.fillStreets(42, 4, 3, STREET, new Lot(4, 11, 2, c -> house(c, 4, 11, 2)), new Lot(4, 8, 4, c -> house(c, 4, 8, 2)), new Lot(3, 7, 4, c -> house(c, 3, 7, 1)));
            farms(k, 46, 7);
        }
        trim(k, size);
        k.crowd(radius - 6, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 4, 3, 14 + size * 14, c -> c.tree(5 + c.rnd.nextInt(2), 2.6, "oak_log", "oak"));
        k.scatter(radius - 3, 1, size * 10 + 6, c -> c.b(0, 1, 0, c.rnd.nextBoolean() ? "hay_block" : "barrel[facing=up]"));
        k.kerb("stone_bricks*4|mossy_stone_bricks|cracked_stone_bricks");
        k.streetLights(radius - 2, 8, CityPaterPlains::lamp);
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, null, false, 3, size == 2 ? 11 : 0, CityPaterPlains::cityWall,
                List.of(new Landmark(11, CityPaterPlains::windmill), new Landmark(6, CityPaterPlains::well)),
                new Lot[] {new Lot(6, 14, n / 3, CityPaterPlains::inn), new Lot(4, 11, n, c -> house(c, 4, 11, 2)), new Lot(3, 9, n, c -> house(c, 3, 9, 2)),
                        new Lot(4, 8, n * 2, c -> house(c, 4, 8, 2)), new Lot(3, 7, n * 2, c -> house(c, 3, 7, 1))},
                (k, count) -> farms(k, k.bp.radius - 2, count), k -> trim(k, size));
    }

    private static void streets(Kit k, int length, int plaza) {
        k.plaza(-plaza, -plaza, plaza, plaza, STREET);
        k.path(0, 0, 0, length + 10, 2.6, STREET);
        k.path(0, 0, 0, -length - 10, 2.6, STREET);
        k.path(0, 0, length + 10, 0, 2.6, STREET);
        k.path(0, 0, -length - 10, 0, 2.6, STREET);
    }

    /** Farol de la calle: poste con dos brazos de losa y un farol colgando de cada uno. */
    private static void lamp(Kit k) {
        k.b(0, 1, 0, "cobblestone_wall");
        k.box(0, 2, 0, 0, 4, 0, "spruce_fence");
        k.b(0, 5, 0, "spruce_slab[type=bottom]");
        for (int s : new int[] {-1, 1}) {
            k.b(s, 4, 0, "spruce_slab[type=top]");
            k.b(s, 3, 0, "lantern[hanging=true]");
        }
    }

    // ------------------------------------------------------------------ fortificaciones

    static void roundTower(Kit k, int x, int z, int r, int h, int cone, String wall, String roof) {
        k.cyl(x, z, r, 0, 0, "stone_bricks");
        k.ring(x, z, r + 1, 1, 0, 2, wall);
        k.ring(x, z, r, 1.2, 1, h, wall);
        k.cyl(x, z, r - 1, 1, h, "air");
        for (int y = 6; y < h; y += 6) {
            k.cyl(x, z, r - 1, y, y, "spruce_planks");
        }
        for (int y = 3; y < h - 2; y += 6) {
            for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
                k.box(x + d[0], y, z + d[1], x + d[0], y + 1, z + d[1], "iron_bars");
            }
        }
        k.ring(x, z, r + 1, 1, h, h + 1, wall);
        k.cyl(x, z, r, h, h, "spruce_planks");
        k.crown(x, z, r + 1, h + 2, "stone_bricks");
        if (cone > 0) {
            k.ring(x, z, r, 1, h + 1, h + 3, wall);
            k.cone(x, z, r + 1.6, h + 4, cone, roof);
            k.cyl(x, z, r - 1, h + 4, h + 4, "spruce_planks");
            k.b(x, h + 4 + cone, z, "lightning_rod[facing=up]");
        }
        // escalera de mano por dentro
        for (int y = 1; y <= h; y++) {
            k.b(x, y, z - r + 1, "ladder[facing=south]");
        }
        k.b(x, h - 1, z + 1, "lantern[hanging=true]");
        k.b(x, 5, z + 1, "lantern[hanging=true]");
        for (int y = 6; y < h - 2; y += 6) {
            k.archers(x, y + 1, z, r - 1, "stone_brick_slab");
        }
        if (cone == 0) {
            k.archers(x, h + 1, z, r, "stone_brick_slab");
        }
    }

    private static void cityWall(Kit k, int r) {
        k.band(r, 3, 1, 9, STONE);
        k.band(r - 1, 1, 9, 9, "smooth_stone");
        k.band(r + 1, 1, 1, 2, STONE);
        k.rampartCrown(r, 10, STONE, Kit::closed);
        k.rampartCrown(r, 11, "stone_bricks", Kit::closed);
        k.takeBand(r - 4, r + 5, Kit::closed);
        k.towers(r, 34, 24, Kit::closed, (c, i) -> roundTower(c, 0, 0, 4, 15, i % 2 == 0 ? 11 : 0, STONE, SLATE), 0, 1, 2, 3);
        k.gates(r, g -> gatehouse(g.at(0, 0, 2, 0), 4, true), 0, 1, 2, 3);
    }

    /** Puerta entre dos torres redondas; el pasillo va de z=0 a z=-7. */
    private static void gatehouse(Kit k, int r, boolean roofs) {
        k.box(-5, 1, -7, 5, 13, 0, STONE);
        k.air(-4, 9, -6, 4, 12, -1);
        k.battlement(-5, -7, 5, 0, 14, STONE);
        roundTower(k, -8, -3, r, 16, roofs ? 12 : 0, STONE, SLATE);
        roundTower(k, 8, -3, r, 16, roofs ? 12 : 0, STONE, SLATE);
        // sala de guardia sobre el paso
        for (int x : new int[] {-3, 0, 3}) {
            k.loophole(x, 9, -1, "stone_brick_slab");
        }
        k.box(-4, 9, -6, -4, 10, -6, "barrel[facing=up]");
        k.b(4, 9, -6, "fletching_table");
        k.b(4, 9, -5, "target");
        k.arch(0, 2, 1, 6, -7, 0, "air");
        k.box(-2, 6, -2, 2, 6, -2, "iron_bars");
        k.box(-2, 0, -7, 2, 0, 0, STREET);
        for (int x : new int[] {-3, 3}) {
            k.b(x, 5, 1, "blue_wall_banner[facing=south]");
            k.b(x, 3, 1, "wall_torch[facing=south]");
        }
        k.b(0, 8, 1, "yellow_wall_banner[facing=south]");
        k.watch(-3, 1, 2);
        k.watch(3, 1, 2);
    }

    private static void castle(Kit k) {
        k.place("castillo", 0, 1, 3);
        // recinto de 53 x 43 con cuatro torres y barbacana; adentro la torre del homenaje y el gran salon
        k.box(-26, 0, -41, 26, 0, 0, "cobblestone*3|gravel*2|polished_andesite|stone_bricks");
        k.box(-3, 0, 0, 3, 0, 3, STREET);
        for (int i = 0; i < 3; i++) {
            k.walls(-26 + i, 1, -41 + i, 26 - i, 11, -i, STONE);
        }
        k.walls(-24, 11, -39, 24, 11, -2, "smooth_stone");
        k.walls(-25, 11, -40, 25, 11, -1, "smooth_stone");
        k.battlement(-26, -41, 26, 0, 12, "stone_bricks");
        k.battlement(-26, -41, 26, 0, 13, "stone_bricks");
        for (int x : new int[] {-26, 26}) {
            for (int z : new int[] {-41, 0}) {
                roundTower(k, x, z, 5, 20, 14, STONE, SLATE);
            }
            roundTower(k, x, -20, 4, 16, 0, STONE, SLATE);
        }
        gatehouse(k.at(0, 0, 1, 0), 4, true);
        keep(k.at(0, 0, -19, 0));
        // caballerizas y cuartel contra los muros
        for (int side : new int[] {-1, 1}) {
            Kit s = k.at(side * 23, 0, -16, side < 0 ? 3 : 1);
            s.box(-5, 0, -1, 5, 0, 4, "spruce_planks");
            s.box(-5, 1, 4, 5, 3, 4, "spruce_planks");
            for (int x = -5; x <= 5; x += 5) {
                s.box(x, 1, 4, x, 4, 4, "spruce_log[axis=y]");
            }
            for (int z = -1; z <= 5; z++) {
                s.box(-6, 4 + (z + 1) / 3, z, 6, 4 + (z + 1) / 3, z, "spruce_slab[type=" + (z % 3 == 2 ? "bottom" : z % 3 == 0 ? "bottom" : "top") + "]");
            }
        }
        yard(k);
        k.person(0, 1, -10, true);
        k.person(8, 1, -9, true);
        k.person(-8, 1, -12, false);
    }

    /** Patio de armas: el pozo, los muñecos de practica, canteros y la carga de las caballerizas. */
    private static void yard(Kit k) {
        well(k.at(-13, 0, -9, 0));
        k.box(9, 0, -14, 17, 0, -8, "coarse_dirt*3|gravel");
        k.walls(9, 1, -14, 17, 1, -8, "spruce_fence");
        k.b(13, 1, -8, "spruce_fence_gate[facing=south]");
        for (int x : new int[] {11, 13, 15}) {
            k.b(x, 1, -13, "hay_block[axis=y]");
            k.b(x, 2, -13, "target");
        }
        for (int s : new int[] {-1, 1}) {
            // cantero con un arbol y un banco a cada lado de la torre
            Kit bed = k.at(s * 18, 0, -31, 0);
            bed.walls(-2, 1, -2, 2, 1, 2, "stone_brick_slab[type=bottom]");
            bed.box(-1, 1, -1, 1, 1, 1, "grass_block[snowy=false]");
            bed.b(-1, 2, 1, "poppy");
            bed.b(1, 2, 1, "cornflower");
            bed.b(-1, 2, -1, "cornflower");
            bed.b(1, 2, -1, "poppy");
            bed.box(0, 2, 0, 0, 5, 0, "oak_log[axis=y]");
            bed.blob(0, 6, 0, 2.6, 1.9, "oak_leaves[persistent=true]");
            for (int x = -1; x <= 1; x++) {
                bed.b(x, 1, 4, "spruce_stairs[facing=north,half=bottom]");
            }
            // pesebres y herramientas bajo los aleros
            Kit stable = k.at(s * 23, 0, -16, s < 0 ? 3 : 1);
            for (int x : new int[] {-4, -1, 1, 4}) {
                stable.b(x, 1, 3, "hay_block[axis=x]");
            }
            stable.b(-3, 1, 3, "water_cauldron[level=3]");
            stable.b(3, 1, 3, "water_cauldron[level=3]");
            stable.b(-2, 1, 3, "barrel[facing=up]");
            stable.b(2, 1, 3, "barrel[facing=up]");
            stable.b(-2, 2, 3, "lantern[hanging=false]");
            stable.b(2, 2, 3, "lantern[hanging=false]");
        }
    }

    private static void keep(Kit k) {
        k.wing(Blueprint.Wing.ROYAL, -12, 0, -19, 12, 27, 1);
        int h = 27;
        k.box(-11, 0, -18, 11, 0, 0, "polished_andesite*2|stone_bricks");
        k.walls(-12, 1, -19, 12, 3, 1, STONE);
        k.walls(-11, 1, -18, 11, h, 0, STONE);
        k.walls(-10, 1, -17, 10, h, -1, STONE);
        for (int x : new int[] {-6, 0, 6}) {
            k.box(x, 1, 1, x, h - 3, 1, x == 0 ? "air" : STONE);
            k.box(x, 1, -19, x, h - 3, -19, STONE);
        }
        for (int y : new int[] {12, 19, h - 1}) {
            k.box(-9, y, -16, 9, y, -2, "spruce_planks*4|dark_oak_planks");
            for (int x = -9; x <= 9; x += 6) {
                k.box(x, y - 1, -16, x, y - 1, -2, "dark_oak_log[axis=z]");
            }
        }
        for (int[] y : new int[][] {{5, 10}, {14, 17}, {21, 24}}) {
            for (int x : new int[] {-8, -3, 3, 8}) {
                k.box(x, y[0], -1, x, y[1], 0, "air");
                k.box(x, y[0], -18, x, y[1], -17, "air");
                k.box(x, y[0], 0, x, y[1], 0, y[0] == 5 ? "yellow_stained_glass_pane" : "glass_pane");
                k.box(x, y[0], -18, x, y[1], -18, y[0] == 5 ? "blue_stained_glass_pane" : "glass_pane");
            }
            for (int z : new int[] {-13, -5}) {
                for (int x : new int[] {-11, 11}) {
                    k.box(x > 0 ? 10 : -11, y[0], z, x > 0 ? 11 : -10, y[1], z, "air");
                    k.box(x, y[0], z, x, y[1], z, "glass_pane");
                }
            }
        }
        k.walls(-12, h, -19, 12, h + 1, 1, STONE);
        k.walls(-11, h, -18, 11, h, 0, "smooth_stone");
        k.battlement(-12, -19, 12, 1, h + 2, "stone_bricks");
        k.box(-9, h, -16, 9, h, -2, "smooth_stone");
        int top = k.hip(-8, -15, 8, -3, h + 1, 0, 12, "deepslate_tile", "deepslate_tiles");
        k.b(0, top, -9, "yellow_banner[rotation=0]");
        for (int x : new int[] {-11, 11}) {
            for (int z : new int[] {-18, 0}) {
                roundTower(k, x, z, 3, h + 6, 11, STONE, SLATE);
            }
        }
        k.arch(0, 2, 1, 6, -1, 1, "air");
        k.doubleDoor(0, 1, 0, "dark_oak");
        k.box(-2, 1, 0, -2, 4, 0, "dark_oak_planks");
        k.box(2, 1, 0, 2, 4, 0, "dark_oak_planks");
        k.box(-1, 3, 0, 1, 4, 0, "dark_oak_planks");
        // salon del trono
        k.box(-1, 1, -13, 1, 1, -2, "blue_carpet");
        k.box(-4, 1, -16, 4, 1, -14, "polished_andesite");
        k.box(-2, 2, -16, 2, 2, -15, "chiseled_stone_bricks");
        k.b(0, 3, -16, "gold_block");
        k.b(0, 3, -15, "quartz_stairs[facing=north,half=bottom]");
        k.box(-1, 3, -16, -1, 5, -16, "blue_wool");
        k.box(1, 3, -16, 1, 5, -16, "blue_wool");
        k.box(0, 4, -16, 0, 6, -16, "yellow_wool");
        for (int x : new int[] {-6, 6}) {
            for (int z = -14; z <= -4; z += 5) {
                k.box(x, 1, z, x, 10, z, "polished_andesite");
                k.b(x, 1, z, "chiseled_stone_bricks");
                k.b(x, 6, z + 1, "wall_torch[facing=south]");
            }
        }
        k.hang(0, 11, -5, 2, "lantern");
        k.hang(0, 11, -10, 2, "lantern");
        k.chest(-5, 1, -13);
        k.person(-2, 2, -14, true);
        k.person(2, 2, -14, true);
        k.person(0, 2, -14, false);
        // aposentos
        for (int y = 1; y < h; y++) {
            k.b(9, y, -16, "ladder[facing=south]");
        }
        k.bed(-3, 20, -14, "blue");
        k.chest(5, 20, -12);
        k.hang(0, 19, -9, 1, "lantern");
        k.hang(0, h - 1, -9, 1, "lantern");
        k.person(0, 13, -8, false);
    }

    /** Torre fortificada de la villa. */
    private static void keepTower(Kit k) {
        k.place("torreon", 0, 1, 1);
        k.wing(Blueprint.Wing.ROYAL, -7, 0, -15, 7, 22, -1);
        k.box(-6, 0, -14, 6, 0, -2, "stone_bricks");
        k.walls(-7, 1, -15, 7, 3, -1, STONE);
        k.walls(-6, 1, -14, 6, 22, -2, STONE);
        for (int y : new int[] {7, 14, 21}) {
            k.box(-5, y, -13, 5, y, -3, "spruce_planks");
            k.b(0, y - 1, -8, "lantern[hanging=true]");
        }
        k.walls(-7, 22, -15, 7, 23, -1, STONE);
        k.battlement(-7, -15, 7, -1, 24, "stone_bricks");
        k.hip(-5, -13, 5, -3, 23, 0, 9, "deepslate_tile", "deepslate_tiles");
        for (int x : new int[] {-3, 3}) {
            for (int y : new int[] {4, 10, 17}) {
                k.box(x, y, -2, x, y + 2, -2, "glass_pane");
                k.box(x, y, -14, x, y + 2, -14, "glass_pane");
            }
            k.b(x, 20, -1, "blue_wall_banner[facing=south]");
        }
        k.arch(0, 1, 1, 4, -2, -1, "air");
        for (int s : new int[] {-1, 1}) { // el arco mide tres: sin esto la puerta queda suelta en el medio
            k.box(s, 1, -2, s, 3, -2, STONE);
        }
        k.box(0, 3, -2, 0, 4, -2, "glass_pane");
        k.door(0, 1, -2, "dark_oak");
        k.redone(-1, 1, -2, 1, 4, -2);
        k.box(-1, 0, -1, 1, 0, 0, STREET);
        for (int y = 1; y <= 21; y++) {
            k.b(5, y, -13, "ladder[facing=south]");
        }
        k.bed(0, 15, -11, "blue");
        k.chest(-3, 15, -11);
        // troneras en las cuatro esquinas de los pisos altos
        for (int y : new int[] {8, 15}) {
            for (int d = 0; d < 4; d++) {
                Kit s = k.at(0, y, -8, d);
                s.loophole(-4, 0, 5, "stone_brick_slab");
                s.loophole(4, 0, 5, "stone_brick_slab");
            }
        }
        k.b(5, 8, -3, "fletching_table");
        k.b(-5, 8, -3, "target");
        k.person(0, 1, -7, true);
        k.person(2, 8, -7, false);
        k.person(-3, 1, 0, true);
    }

    // ------------------------------------------------------------------ catedral

    private static void cathedral(Kit k) {
        k.place("catedral", 0, 1, 3);
        k.wing(Blueprint.Wing.SACRED, -18, 0, -53, 18, 42, 1);
        k.box(-10, 0, -50, 10, 0, 0, "polished_andesite|polished_diorite|smooth_stone");
        k.box(-17, 0, -38, 17, 0, -28, "polished_andesite|polished_diorite|smooth_stone");
        // naves laterales, nave central y crucero
        nave(k, -9, 9, -46, -1, 11);
        k.at(0, 0, -33, 1).box(-5, 1, -17, 5, 21, 17, PALE);
        k.box(-6, 1, -46, 6, 21, -1, PALE);
        k.air(-5, 1, -45, 5, 21, -2);
        k.air(-16, 1, -37, 16, 21, -29);
        k.air(-8, 1, -45, 8, 10, -2);
        k.gable(-6, -46, 6, -1, 22, 1, 2, "deepslate_tile", "deepslate_tiles", PALE);
        k.gableX(-17, -38, 17, -28, 22, 1, 2, "deepslate_tile", "deepslate_tiles", PALE);
        // abside
        k.ring(0, -46, 6, 1, 1, 21, PALE);
        k.box(-5, 1, -46, 5, 21, -45, "air");
        k.revolve(0, -46, 22, 12, t -> 7 * (1 - t), TILES);
        k.box(-6, 22, -45, 6, 22, -45, PALE);
        k.cyl(0, -46, 5, 0, 0, "polished_diorite");
        for (int i = -2; i <= 2; i++) {
            double a = i * 0.6;
            int x = (int) Math.round(Math.sin(a) * 6);
            int z = -46 - (int) Math.round(Math.cos(a) * 6);
            k.box(x, 6, z, x, 16, z, i % 2 == 0 ? "blue_stained_glass" : "yellow_stained_glass");
        }
        // columnas entre naves, vitrales y arbotantes
        for (int z = -5; z >= -44; z -= 5) {
            if (z < -27 && z > -39) {
                continue;
            }
            for (int s : new int[] {-1, 1}) {
                k.box(s * 6, 1, z, s * 6, 21, z, "polished_diorite");
                k.b(s * 5, 14, z, "wall_torch[facing=" + (s < 0 ? "east" : "west") + "]");
                k.box(s * 9, 1, z, s * 10, 11, z, "stone_bricks");
                k.box(s * 11, 1, z, s * 12, 14, z, "stone_bricks");
                k.b(s * 12, 15, z, "stone_brick_wall");
                k.b(s * 11, 15, z, "stone_bricks");
                k.b(s * 10, 16, z, "stone_bricks");
                k.b(s * 9, 17, z, "stone_bricks");
                k.b(s * 8, 18, z, "stone_bricks");
                k.b(s * 7, 19, z, "stone_bricks");
            }
        }
        for (int z = -7; z >= -44; z -= 5) {
            if (z < -26 && z > -40) {
                continue;
            }
            String glass = (z & 1) == 0 ? "blue_stained_glass_pane" : "yellow_stained_glass_pane";
            for (int s : new int[] {-1, 1}) {
                k.at(s * 6, 0, z, 1).arch(0, 1, 1, 9, -1, 1, "air");
                k.box(s * 9, 4, z - 1, s * 9, 8, z, glass);
                k.box(s * 6, 14, z - 1, s * 6, 19, z, glass);
            }
        }
        k.box(-6, 1, -37, -6, 20, -29, "air");
        k.box(6, 1, -37, 6, 20, -29, "air");
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-36, -33, -30}) {
                k.box(s * 17, 6, z, s * 17, 16, z, z == -33 ? "red_stained_glass" : "blue_stained_glass");
            }
        }
        // techo interior abovedado
        k.box(-5, 21, -45, 5, 21, -2, "calcite*3|smooth_quartz");
        k.box(-16, 21, -37, 16, 21, -29, "calcite*3|smooth_quartz");
        // aguja del crucero
        k.box(-3, 22, -36, 3, 36, -30, PALE);
        k.air(-2, 23, -35, 2, 35, -31);
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, -33, d).box(-1, 28, 3, 1, 33, 3, "iron_bars");
        }
        k.cone(0, -33, 4.6, 37, 22, TILES);
        k.box(0, 58, -33, 0, 60, -33, "gold_block");
        // fachada con dos torres
        for (int s : new int[] {-1, 1}) {
            Kit t = k.at(s * 9, 0, -3, 0);
            t.box(-4, 0, -4, 4, 40, 4, PALE);
            t.air(-3, 1, -3, 3, 39, 3);
            t.posts(-4, -4, 4, 4, 1, 42, "polished_diorite");
            for (int y : new int[] {12, 22, 31, 40}) {
                t.walls(-5, y, -5, 5, y, 5, "stone_brick_slab[type=bottom]");
                t.box(-3, y, -3, 3, y, 3, "spruce_planks");
            }
            for (int d = 0; d < 4; d++) {
                Kit f = t.at(0, 0, 0, d);
                f.box(-1, 14, 4, 1, 19, 4, "blue_stained_glass_pane");
                f.box(-2, 24, 4, -1, 29, 4, "iron_bars");
                f.box(1, 24, 4, 2, 29, 4, "iron_bars");
                f.box(-2, 33, 4, 2, 38, 4, "air");
                f.box(0, 33, 4, 0, 38, 4, "polished_diorite");
            }
            t.b(0, 38, 0, "bell[attachment=ceiling,facing=north]");
            t.b(0, 39, 0, "spruce_planks");
            t.battlement(-5, -5, 5, 5, 41, "stone_brick_wall");
            t.cone(0, 0, 4.8, 41, 20, TILES);
            t.box(0, 60, 0, 0, 62, 0, "gold_block");
            for (int y = 1; y <= 40; y++) {
                t.b(0, y, -3, "ladder[facing=south]");
            }
        }
        k.box(-4, 1, -1, 4, 26, 0, PALE);
        k.arch(0, 3, 1, 9, -1, 1, "air");
        k.box(-3, 5, -1, 3, 9, -1, PALE);
        k.box(-3, 1, -1, 3, 4, -1, "dark_oak_planks");
        k.doubleDoor(0, 1, -1, "dark_oak");
        k.ring2(0, 16, 1, 4, "smooth_quartz");
        k.rose(0, 16, 0);
        k.box(-4, 26, 0, 4, 26, 1, "stone_brick_slab[type=top]");
        k.battlement(-4, 0, 4, 0, 27, "stone_brick_wall");
        // interior
        k.box(-1, 1, -40, 1, 1, -2, "blue_carpet");
        for (int z = -6; z >= -26; z -= 3) {
            k.box(-4, 1, z, -2, 1, z, "spruce_stairs[facing=south,half=bottom]");
            k.box(2, 1, z, 4, 1, z, "spruce_stairs[facing=south,half=bottom]");
        }
        k.box(-4, 1, -46, 4, 1, -42, "smooth_quartz");
        k.box(-1, 2, -45, 1, 2, -45, "quartz_block");
        k.b(0, 3, -45, "gold_block");
        k.b(-1, 3, -45, "candle[candles=3,lit=true]");
        k.b(1, 3, -45, "candle[candles=3,lit=true]");
        k.chest(3, 2, -45);
        for (int z = -8; z >= -44; z -= 9) {
            k.hang(0, 21, z, 5, "lantern");
        }
        k.person(0, 2, -43, false);
        k.person(-3, 1, -33, false);
        k.person(4, 1, -33, false);
    }

    private static void nave(Kit k, int x0, int x1, int z0, int z1, int h) {
        k.box(x0, 1, z0, x1, h, z1, PALE);
        for (int i = 0; i < 4; i++) {
            k.box(x0 - 1 + i, h + 1 + i, z0, x0 - 1 + i, h + 1 + i, z1, "deepslate_tile_stairs[facing=east,half=bottom]");
            k.box(x1 + 1 - i, h + 1 + i, z0, x1 + 1 - i, h + 1 + i, z1, "deepslate_tile_stairs[facing=west,half=bottom]");
            k.box(x0 + i, h + 1 + i - 1, z0, x0 + i, h + i, z1, "deepslate_tiles");
            k.box(x1 - i, h + 1 + i - 1, z0, x1 - i, h + i, z1, "deepslate_tiles");
        }
    }

    /** Iglesia de la villa. */
    private static void church(Kit k) {
        k.place("iglesia", 0, 1, 2);
        k.wing(Blueprint.Wing.SACRED, -7, 0, -31, 7, 26, 1);
        k.box(-6, 0, -30, 6, 0, 0, "polished_andesite|smooth_stone");
        k.walls(-6, 1, -30, 6, 10, -5, PALE);
        k.posts(-6, -30, 6, -5, 1, 10, "stone_bricks");
        k.gable(-6, -30, 6, -5, 11, 1, 2, "deepslate_tile", "deepslate_tiles", PALE);
        for (int z = -9; z >= -27; z -= 6) {
            for (int s : new int[] {-1, 1}) {
                k.box(s * 6, 4, z - 1, s * 6, 8, z, "blue_stained_glass_pane");
                k.box(s * 7, 1, z + 3, s * 7, 7, z + 3, "stone_bricks");
                k.b(s * 7, 8, z + 3, "stone_brick_slab[type=bottom]");
            }
        }
        k.box(-1, 4, -30, 1, 11, -30, "yellow_stained_glass");
        k.box(-3, 1, -6, 3, 25, 0, PALE);
        k.air(-2, 1, -7, 2, 24, -1);
        k.posts(-3, -6, 3, 0, 1, 26, "stone_bricks");
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, -3, d).box(-1, 18, 3, 1, 22, 3, "air");
        }
        k.walls(-4, 25, -7, 4, 25, 1, "stone_brick_slab[type=bottom]");
        k.cone(0, -3, 4, 26, 15, TILES);
        k.box(0, 41, -3, 0, 42, -3, "gold_block");
        k.b(0, 24, -3, "spruce_planks");
        k.b(0, 23, -3, "bell[attachment=ceiling,facing=north]");
        k.arch(0, 1, 1, 4, 0, 0, "air");
        k.door(0, 1, 0, "dark_oak");
        k.b(-1, 1, 0, "stone_bricks");
        k.b(1, 1, 0, "stone_bricks");
        k.b(-1, 2, 0, "stone_bricks");
        k.b(1, 2, 0, "stone_bricks");
        k.air(-1, 1, -6, 1, 4, -5);
        for (int z = -9; z >= -22; z -= 3) {
            k.box(-4, 1, z, -2, 1, z, "spruce_stairs[facing=south,half=bottom]");
            k.box(2, 1, z, 4, 1, z, "spruce_stairs[facing=south,half=bottom]");
        }
        k.box(-1, 1, -28, 1, 1, -28, "quartz_block");
        k.b(0, 2, -28, "gold_block");
        k.chest(3, 1, -28);
        k.box(-6, 10, -14, 6, 10, -14, "dark_oak_log[axis=x]");
        k.box(-6, 10, -22, 6, 10, -22, "dark_oak_log[axis=x]");
        k.hang(0, 10, -14, 2, "lantern");
        k.hang(0, 10, -22, 2, "lantern");
        k.person(0, 1, -25, false);
        k.person(1, 1, -10, false);
    }

    // ------------------------------------------------------------------ edificios civiles

    private static void townHall(Kit k) {
        k.place("ayuntamiento", 0, 1, 2);
        house(k.at(0, 0, 0, 0), 8, 15, 3);
        Kit t = k.at(0, 0, -7, 0);
        t.box(-2, 13, -2, 2, 27, 2, PLASTER);
        t.air(-1, 13, -1, 1, 26, 1);
        t.posts(-2, -2, 2, 2, 13, 28, "dark_oak_log[axis=y]");
        for (int d = 0; d < 4; d++) {
            Kit f = t.at(0, 0, 0, d);
            f.box(-1, 22, 3, 1, 24, 3, "smooth_quartz");
            f.b(0, 23, 3, "gold_block");
        }
        t.walls(-3, 27, -3, 3, 27, 3, "dark_oak_slab[type=bottom]");
        t.cone(0, 0, 3, 28, 10, TILES);
    }

    /** Casa de entramado: planta baja de piedra, pisos altos salientes de yeso con vigas. */
    static void house(Kit k, int h, int d, int floors) {
        String[][] roofs = {{"brick", "bricks"}, {"spruce", "spruce_planks"}, {"dark_oak", "dark_oak_planks"}, {"brick", "bricks"}, {"deepslate_tile", "deepslate_tiles"}};
        String[] roof = roofs[k.rnd.nextInt(roofs.length)];
        String beam = k.rnd.nextInt(3) == 0 ? "stripped_dark_oak_log" : "dark_oak_log";
        String plaster = new String[] {PLASTER, PLASTER, "smooth_sandstone", "white_terracotta"}[k.rnd.nextInt(4)];
        int back = 1 - d;
        k.box(-h, 0, back, h, 0, 0, "cobblestone");
        k.box(-h + 1, 0, back + 1, h - 1, 0, -1, "spruce_planks");
        k.walls(-h, 1, back, h, 3, 0, "cobblestone*4|stone_bricks*2|mossy_cobblestone");
        k.posts(-h, back, h, 0, 1, 3, "stone_bricks");
        for (int f = 1; f < floors; f++) {
            int y = f * 4;
            k.box(-h, y, back, h, y, 1, "spruce_planks");
            k.box(-h, y, 1, h, y, 1, beam + "[axis=x]");
            k.box(-h, y, back, h, y, back, beam + "[axis=x]");
            k.walls(-h, y + 1, back, h, y + 3, 1, plaster);
            for (int x = -h; x <= h; x += h) {
                k.box(x, y + 1, 1, x, y + 3, 1, beam + "[axis=y]");
                k.box(x, y + 1, back, x, y + 3, back, beam + "[axis=y]");
            }
            for (int z = back + 4; z < 0; z += 4) {
                k.box(-h, y + 1, z, -h, y + 3, z, beam + "[axis=y]");
                k.box(h, y + 1, z, h, y + 3, z, beam + "[axis=y]");
            }
            for (int x : new int[] {-h + 1 + (h > 3 ? 1 : 0), h - 1 - (h > 3 ? 1 : 0)}) {
                k.box(x, y + 2, 1, x, y + 3, 1, "glass_pane");
                k.b(x, y + 2, back, "glass_pane");
                k.b(x, y + 1, 2, "spruce_trapdoor[facing=south,half=top,open=true]");
            }
            k.b(0, y + 3, back / 2, "lantern[hanging=true]");
        }
        int y = floors * 4;
        int front = floors > 1 ? 1 : 0;
        k.box(-h, y, back, h, y, front, "spruce_planks");
        k.box(-h, y, front, h, y, front, beam + "[axis=x]");
        k.gable(-h, back, h, front, y + 1, 1, h > 5 ? 1 : 1 + k.rnd.nextInt(2), roof[0], roof[1], plaster);
        k.box(0, y + 2, front, 0, y + 3, front, "glass_pane");
        for (int x : new int[] {-h + 1 + (h > 3 ? 1 : 0), h - 1 - (h > 3 ? 1 : 0)}) {
            k.b(x, 2, 0, "glass_pane");
            k.b(x, 2, back, "glass_pane");
        }
        k.b(-h, 2, back / 2, "glass_pane");
        k.b(h, 2, back / 2, "glass_pane");
        k.door(0, 1, 0, "spruce");
        for (int i = 1; i <= y; i++) {
            k.b(h - 1, i, back + 1, "ladder[facing=south]");
        }
        // chimenea
        k.box(-h, 1, back + 2, -h, y + h + 3, back + 2, "bricks");
        k.b(-h + 1, 1, back + 2, "campfire[facing=east,lit=true]");
        k.b(-h, y + h + 4, back + 2, "brick_wall");
        k.b(0, 3, back / 2, "lantern[hanging=true]");
        int top = (floors - 1) * 4 + 1;
        k.bed(h - 2, top, back + 3, new String[] {"red", "blue", "white", "yellow"}[k.rnd.nextInt(4)]);
        if (k.rnd.nextInt(4) == 0) {
            k.chest(0, top, back + 1);
        }
        k.person(0, 1, back / 2, false);
    }

    private static void inn(Kit k) {
        k.place("posada", 0, 1, 2);
        house(k, 6, 14, 3);
        k.box(-5, 3, 1, 5, 3, 1, "spruce_slab[type=top]");
        k.b(3, 2, 1, "oak_wall_sign[facing=south]");
        k.b(-3, 1, 1, "barrel[facing=up]");
        k.b(-4, 1, 1, "barrel[facing=up]");
    }

    private static void market(Kit k, int d) {
        k.place("mercado", d - 3, 1, 0);
        well(k);
        String[] wool = {"red", "blue", "yellow", "white", "green", "orange", "light_blue", "purple"};
        int i = 0;
        for (int[] p : new int[][] {{-d, -d}, {d, -d}, {-d, d}, {d, d}, {-d, 0}, {d, 0}}) {
            Kit s = k.at(p[0], 0, p[1], p[0] < 0 ? 3 : 1);
            if (!s.empty(0, 1, 0)) {
                continue;
            }
            String c = wool[i++ % wool.length];
            s.posts(-2, -1, 2, 1, 1, 3, "spruce_fence");
            for (int x = -2; x <= 2; x++) {
                s.box(x, 4, -1, x, 4, 1, (x & 1) == 0 ? c + "_wool" : "white_wool");
            }
            s.b(-1, 1, 1, "barrel[facing=up]");
            s.b(0, 1, 1, "spruce_slab[type=top]");
            s.b(1, 1, 1, "hay_block");
            s.b(-1, 2, 1, "potted_poppy");
            s.b(0, 3, 0, "lantern[hanging=true]");
            s.person(0, 1, 0, false);
        }
    }

    private static void well(Kit k) {
        k.cyl(0, 0, 2, -3, 0, "stone_bricks");
        k.box(-1, -2, -1, 1, 0, 1, "water[level=0]");
        k.walls(-2, 1, -2, 2, 1, 2, "stone_brick_wall");
        k.posts(-2, -2, 2, 2, 2, 5, "spruce_fence");
        k.hip(-2, -2, 2, 2, 5, 1, 5, "spruce", "spruce_planks");
        // travesaño con la polea y el balde
        k.box(-1, 5, 0, 1, 5, 0, "spruce_log[axis=x]");
        k.box(-2, 5, -1, -2, 5, 1, "spruce_log[axis=z]");
        k.box(2, 5, -1, 2, 5, 1, "spruce_log[axis=z]");
        k.b(0, 4, 0, "chain[axis=y]");
        k.b(0, 3, 0, "lantern[hanging=true]");
    }

    private static void windmill(Kit k) {
        k.place("molino", 0, 1, 7);
        k.cyl(0, 0, 5, 0, 0, "cobblestone");
        k.revolve(0, 0, 1, 16, t -> 5 - 1.8 * t, "cobblestone*2|stone_bricks");
        for (int y = 5; y < 17; y++) {
            k.ring(0, 0, 5 - 1.8 * (y - 0.5) / 16, 1, y, y, PLASTER);
        }
        k.cyl(0, 0, 3, 16, 16, "spruce_planks");
        k.cone(0, 0, 4.4, 17, 7, "dark_oak_planks*3|spruce_planks");
        k.cyl(0, 0, 3, 6, 6, "spruce_planks");
        k.cyl(0, 0, 3, 11, 11, "spruce_planks");
        for (int y = 1; y <= 16; y++) {
            k.b(0, y, -3, "ladder[facing=south]");
            k.soft(0, y, -4, "stone_bricks");
        }
        k.box(0, 14, 3, 0, 14, 7, "stripped_spruce_log[axis=z]");
        for (int i = 1; i <= 9; i++) {
            for (int s : new int[] {-1, 1}) {
                k.b(s * i, 14 + i, 7, "spruce_fence");
                k.b(-s * i, 14 + s * i, 7, "spruce_fence");
                if (i > 2) {
                    k.b(i, 14 + i - 1, 7, "white_wool");
                    k.b(-i, 14 - i + 1, 7, "white_wool");
                    k.b(i - 1, 14 - i, 7, "white_wool");
                    k.b(-i + 1, 14 + i, 7, "white_wool");
                }
            }
            k.b(i, 14 - i, 7, "spruce_fence");
            k.b(-i, 14 - i, 7, "spruce_fence");
            k.b(-i, 14 + i, 7, "spruce_fence");
        }
        k.air(0, 1, 4, 0, 2, 6);
        k.door(0, 1, 5, "spruce");
        k.box(0, 1, 4, 0, 2, 4, "air");
        k.b(0, 5, 0, "lantern[hanging=true]");
        k.b(0, 10, 0, "lantern[hanging=true]");
        k.b(2, 1, 0, "hay_block");
        k.b(2, 2, 0, "hay_block");
        k.b(-2, 1, 0, "grindstone[face=floor,facing=north]");
        k.chest(2, 7, 0);
        k.person(0, 1, 1, false);
    }

    private static void garden(Kit k) {
        k.walls(-3, 1, -3, 3, 1, 3, "oak_leaves[persistent=true]");
        k.b(0, 1, 3, "oak_fence_gate[facing=south]");
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x != 0) {
                    k.b(x, 1, z, "poppy|cornflower|oxeye_daisy|dandelion|allium|air*2");
                }
            }
        }
        k.b(0, 1, -2, "bee_nest[facing=south]");
    }

    /** Campos sembrados con acequia, donde quede lugar. */
    private static void farms(Kit k, double maxRadius, int count) {
        k.scatter(maxRadius - 4, 6, count, f -> {
            String crop = new String[] {"wheat[age=7]", "wheat[age=5]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"}[f.rnd.nextInt(5)];
            f.walls(-5, 0, -5, 5, 0, 5, "spruce_log[axis=y]");
            f.box(-4, 0, -4, 4, 0, 4, "farmland[moisture=7]");
            f.box(-4, 1, -4, 4, 1, 4, crop);
            f.box(0, 0, -4, 0, 0, 4, "water[level=0]");
            f.air(0, 1, -4, 0, 1, 4);
            f.b(0, 1, 5, "composter");
        });
    }
}
