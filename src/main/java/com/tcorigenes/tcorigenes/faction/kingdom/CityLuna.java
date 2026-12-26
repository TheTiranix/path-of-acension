// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;
import java.util.function.BiPredicate;

/** Luna, bosque oscuro: Samarcanda nocturna. Plaza con tres academias, mausoleo, observatorio, bazar de cupulas y jardines con canales. */
final class CityLuna {
    private static final String BRICK = "smooth_sandstone*5|cut_sandstone*2|sandstone";
    private static final String TURQUOISE = "cyan_concrete*3|warped_planks|cyan_terracotta";
    private static final String NIGHT = "purple_concrete*3|purple_terracotta|blue_terracotta";
    private static final String TILE = "cyan_glazed_terracotta[facing=north]|light_blue_glazed_terracotta[facing=north]|cyan_terracotta*2|blue_terracotta*2";
    private static final String PANEL = "blue_terracotta*4|cyan_terracotta*2|light_blue_concrete|purple_terracotta*2";
    private static final String PAVE = "smooth_sandstone*3|cut_sandstone*2|light_gray_terracotta|white_terracotta";
    private static final String DUST = "packed_mud*4|smooth_sandstone*2|gravel*2|mud_bricks";
    private static final String STREET = "cut_sandstone*3|smooth_sandstone*3|light_gray_terracotta*2";

    private CityLuna() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        // medialuna: el circulo de afuera menos la mordida del lago
        double out = size == 2 ? 110 : size == 1 ? 78 : 46;
        double bite = size == 2 ? 74 : size == 1 ? 50 : 28;
        double cut = size == 2 ? 112 : size == 1 ? 84 : 50;
        crescent(k, out, bite, cut);
        BiPredicate<Integer, Integer> shore = (x, z) -> Math.hypot(x, z - cut) - bite < out - Math.hypot(x, z + 2);
        k.ground(radius, "natural");
        k.ground(radius - 9, DUST);
        k.rampart(radius, 10, 0, 0, DUST, (x, z) -> !shore.test(x, z));
        lake(k, bite, cut);
        if (size == 2) {
            Kit north = k.at(0, 0, -36, 0).take(-26, -52, 26, 2);
            Kit west = k.at(-28, 0, -8, 3).take(-24, -52, 24, 2);
            Kit east = k.at(28, 0, -8, 1).take(-24, -52, 24, 2);
            Kit observatory = k.at(52, 0, -56, 0);
            observatory.takeDisc(19);
            Kit tomb = k.at(-51, 0, -53, 0);
            tomb.takeDisc(17);
            Kit bazaar = k.at(65, 0, 42, 0).take(-13, -19, 13, 19);
            Kit garden = k.at(-65, 0, 42, 0).take(-14, -19, 14, 19);
            k.plaza(-26, -34, 26, 16, PAVE);
            k.path(0, 16, 0, 40, 3.6, STREET);
            k.outlineRoad(94, 3, STREET, (x, z) -> z > 17);
            k.path(-89, 19, 89, 19, 2, STREET);
            k.path(-82, -34, -28, -34, 2, STREET);
            k.path(28, -34, 82, -34, 2, STREET);
            k.path(-51, -38, -51, -34, 2, STREET);
            k.path(52, -38, 52, -34, 2, STREET);
            cityWall(k, 102, shore);
            academy(north, 24, true);
            academy(west, 22, false);
            academy(east, 22, false);
            observatory(observatory);
            tomb(tomb);
            bazaar(bazaar, 1, 2);
            charbagh(garden, 13, 18);
            pool(k.at(0, 0, -8, 0), 5);
            k.fillStreets(108, 3, 2, STREET, new Lot(4, 8, 9, c -> house(c, 4, 8, true)), new Lot(4, 10, 8, c -> house(c, 4, 10, true)),
                    new Lot(4, 8, 6, c -> house(c, 4, 8, false)));
        } else if (size == 1) {
            Kit north = k.at(0, 0, -16, 0).take(-26, -52, 26, 2);
            Kit tomb = k.at(-46, 0, 24, 0);
            tomb.takeDisc(17);
            Kit bazaar = k.at(44, 0, 23, 0).take(-13, -12, 13, 12);
            k.plaza(-20, -14, 20, 16, PAVE);
            k.path(0, 14, 0, 36, 3, STREET);
            k.path(-76, 0, 76, 0, 2, STREET);
            k.path(-50, -46, -50, 0, 2, STREET);
            k.path(50, -46, 50, 0, 2, STREET);
            academy(north, 24, true);
            tomb(tomb);
            bazaar(bazaar, 1, 1);
            pool(k, 4);
            k.fillStreets(75, 3, 2, STREET, new Lot(12, 25, 2, CityLuna::caravanserai), new Lot(5, 12, 7, c -> house(c, 5, 12, true)),
                    new Lot(4, 10, 7, c -> house(c, 4, 10, true)), new Lot(4, 8, 7, c -> house(c, 4, 8, false)));
        } else {
            Kit tomb = k.at(0, 0, -20, 0);
            tomb.takeDisc(17);
            k.plaza(-8, -2, 8, 12, PAVE);
            k.path(0, 10, 0, 24, 2.2, STREET);
            k.path(-42, 8, 42, 8, 2, STREET);
            tomb(tomb);
            pool(k.at(0, 0, 4, 0), 3);
            k.fillStreets(43, 3, 2, STREET, new Lot(5, 12, 3, c -> house(c, 5, 12, true)), new Lot(4, 8, 6, c -> house(c, 4, 8, false)));
        }
        trim(k, size);
        k.crowd(radius - 14, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 12, 3, 4 + size * 7, c -> {
            c.walls(-2, 0, -2, 2, 0, 2, "cut_sandstone");
            c.box(-1, 0, -1, 1, 0, 1, "moss_block");
            c.box(-1, 1, -1, 1, 1, 1, "flowering_azalea_leaves[persistent=true]|azalea_leaves[persistent=true]");
            c.box(0, 1, 0, 0, 4, 0, "dark_oak_log[axis=y]");
            c.blob(0, 5, 0, 2.4, 1.8, "azalea_leaves[persistent=true]|flowering_azalea_leaves[persistent=true]");
        });
        k.scatter(radius - 12, 2, 4 + size * 6, CityLuna::crystal);
        k.streetLights(radius - 4, 11, c -> {
            c.b(0, 1, 0, "chiseled_sandstone");
            c.box(0, 2, 0, 0, 3, 0, "sandstone_wall");
            c.b(0, 4, 0, "purpur_block");
            c.b(0, 5, 0, "soul_lantern[hanging=false]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        // la misma medialuna del casco, al doble
        double out = size == 2 ? 220 : size == 1 ? 156 : 92;
        double bite = size == 2 ? 148 : size == 1 ? 100 : 56;
        double cut = size == 2 ? 224 : size == 1 ? 168 : 100;
        return new Suburbs.Style(STREET, DUST, false, 2, size == 2 ? 10 : 0,
                (k, r) -> cityWall(k, r, (x, z) -> Math.hypot(x, z - cut) - bite < out - Math.hypot(x, z + 4)),
                List.of(new Landmark(17, CityLuna::tomb), new Landmark(19, k -> charbagh(k, 13, 18)), new Landmark(14, k -> bazaar(k, 1, 1)), new Landmark(6, k -> pool(k, 4))),
                new Lot[] {new Lot(12, 25, n / 4, CityLuna::caravanserai), new Lot(5, 12, n, c -> house(c, 5, 12, true)), new Lot(4, 10, n, c -> house(c, 4, 10, true)),
                        new Lot(4, 8, n, c -> house(c, 4, 8, true)), new Lot(4, 8, n * 2, c -> house(c, 4, 8, false))},
                (k, count) -> k.scatter(k.bp.radius - 12, 2, count, CityLuna::crystal), k -> trim(k, size));
    }

    private static void crescent(Kit k, double out, double bite, double cut) {
        double tipZ = (out * out - bite * bite + cut * cut - 4) / (2 * (cut + 2));
        double a0 = Math.acos((tipZ + 2) / out);
        double b0 = Math.acos((cut - tipZ) / bite);
        double[] p = new double[2 * (40 + 18)];
        int n = 0;
        for (int i = 0; i < 40; i++) {
            double a = a0 + (Math.PI * 2 - a0 * 2) * i / 39;
            p[n++] = Math.sin(a) * out;
            p[n++] = Math.cos(a) * out - 2;
        }
        for (int i = 1; i <= 18; i++) {
            double b = -b0 + b0 * 2 * i / 19;
            p[n++] = Math.sin(b) * bite;
            p[n++] = cut - Math.cos(b) * bite;
        }
        k.shape(1, 0, 0, p);
    }

    /** El lago que llena la mordida, con baranda en la costanera, muelle y un templete en el medio. */
    private static void lake(Kit k, double bite, double cut) {
        int radius = k.bp.radius;
        double rx = radius * 0.62;
        double rz = radius * 0.32;
        double cz = radius * 0.63;
        for (int x = -radius; x <= radius; x++) {
            for (int z = 0; z <= radius; z++) {
                double e = Math.hypot(x / rx, (z - cz) / rz) + 0.03 * Math.sin(x * 0.3);
                boolean in = Math.hypot(x, z - cut) <= bite;
                if (in && e <= 1) {
                    int deep = e < 0.75 ? 5 : 2;
                    k.b(x, -deep - 1, z, "clay*2|gravel|mud");
                    k.box(x, -deep, z, x, 0, z, "water[level=0]");
                } else if (in && (e <= 1.08 || Math.hypot(x, z - cut) > bite - 2 && z < cz)) {
                    k.b(x, 0, z, "gravel*2|smooth_sandstone*2|clay");
                }
                double d = k.far(x, z);
                if (Math.hypot(x, z - cut) < bite + 3 && d <= radius + 0.4 && d > radius - 2) {
                    k.b(x, 0, z, "cut_sandstone");
                    if (d > radius - 0.7 && Math.abs(x) > 4) {
                        k.b(x, 1, z, "sandstone_wall");
                    }
                }
            }
        }
        int quay = (int) (cut - bite) - 2;
        int mid = (int) cz;
        for (int z = quay; z < mid; z++) {
            k.box(-2, 0, z, 2, 0, z, "cut_sandstone|smooth_sandstone");
            for (int s : new int[] {-1, 1}) {
                k.b(s * 3, 0, z, "cut_sandstone");
                k.b(s * 3, 1, z, "sandstone_wall");
                if ((z - quay) % 6 == 0) {
                    k.b(s * 3, 2, z, "chiseled_sandstone");
                    k.b(s * 3, 3, z, "soul_lantern[hanging=false]");
                }
            }
        }
        k.cyl(0, mid, 7, -6, 0, "cut_sandstone*3|smooth_sandstone");
        k.ring(0, mid, 7, 1, 1, 1, "sandstone_wall");
        k.box(-2, 1, mid - 7, 2, 1, mid - 6, "air");
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            k.box((int) Math.round(Math.sin(a) * 5), 1, mid + (int) Math.round(Math.cos(a) * 5), (int) Math.round(Math.sin(a) * 5), 5, mid + (int) Math.round(Math.cos(a) * 5),
                    "chiseled_sandstone|smooth_sandstone*3");
        }
        k.cyl(0, mid, 6, 6, 6, "cut_sandstone");
        k.dome(0, mid, 5, 7, 6, NIGHT);
        crescent(k, 0, 13, mid, 2);
        k.b(0, 5, mid, "soul_lantern[hanging=true]");
        k.b(0, 1, mid, "amethyst_block");
        k.b(0, 2, mid, "amethyst_cluster[facing=up]");
        k.person(2, 1, mid, false);
    }

    // ------------------------------------------------------------------ piezas

    /** Luna creciente de amatista sobre un mastil. */
    private static void crescent(Kit k, int x, int y, int z, int r) {
        k.box(x, y, z, x, y + 1, z, "gold_block");
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                if (Math.hypot(dx, dy) <= r + 0.3 && Math.hypot(dx - r * 0.45, dy - r * 0.35) > r * 0.82) {
                    k.b(x + dx, y + 2 + r + dy, z, r > 2 ? "smooth_quartz|calcite" : "calcite");
                }
            }
        }
    }

    /** Minarete que se angosta, con bandas de azulejos y farol. */
    private static void minaret(Kit k, int x, int z, double r, int h) {
        k.cyl(x, z, r + 1, 0, 1, "chiseled_sandstone|cut_sandstone*3");
        k.revolve(x, z, 1, h, t -> r * (1 - 0.3 * t), BRICK);
        for (int y = 5; y < h; y += 6) {
            k.ring(x, z, r * (1 - 0.3 * (y - 0.5) / h), 1, y, y + 1, y % 12 == 5 ? TURQUOISE : PANEL);
        }
        k.cyl(x, z, r + 0.6, h, h, "cut_sandstone");
        k.ring(x, z, r + 0.6, 1, h + 1, h + 1, "sandstone_wall");
        k.box(x, h + 1, z, x, h + 1, z, "smooth_sandstone");
        k.b(x, h + 2, z, "sea_lantern");
        k.posts(x - 1, z - 1, x + 1, z + 1, h + 1, h + 3, "chiseled_sandstone");
        k.onion(x, z, 2, h + 4, 5, TURQUOISE);
        k.b(x, h + 9, z, "gold_block");
        k.b(x, h + 10, z, "end_rod[facing=up]");
    }

    /** Portal monumental con nicho profundo, marco de azulejos y mosaico. Frente en z=0. */
    private static void portal(Kit k, int half, int h) {
        k.box(-half, 1, -7, half, h, 0, BRICK);
        k.box(-half + 1, 1, 0, half - 1, h - 1, 0, TILE);
        k.box(-half + 2, 1, 0, half - 2, h - 2, 0, PANEL);
        k.box(-half + 2, h - 3, 0, half - 2, h - 2, 0, NIGHT);
        for (int x = -half + 3; x <= half - 3; x += 2) {
            k.b(x, h - 2, 0, "yellow_concrete");
        }
        k.arch(0, half - 4, 1, h - 5, -5, 0, "air");
        // fondo del nicho: mosaico estrellado, ventana y puerta
        for (int x = -half + 4; x <= half - 4; x++) {
            for (int y = 1; y < h - 4; y++) {
                if (k.empty(x, y, -5) && !k.empty(x, y, -6)) {
                    int m = Math.floorMod(x, 4);
                    int n = Math.floorMod(y, 4);
                    k.b(x, y, -6, y < 3 ? "blue_terracotta" : m == 0 && n == 0 ? "yellow_concrete" : (m + n) % 4 == 0 || Math.floorMod(x - y, 4) == 0 ? "cyan_concrete" : "blue_terracotta|purple_terracotta");
                }
            }
        }
        k.box(-1, h / 2, -6, 1, h / 2 + 3, -6, "purple_stained_glass_pane");
        k.arch(0, 1, 1, 4, -7, -6, "air");
        k.walls(-half, h + 1, -7, half, h + 1, 0, "cut_sandstone");
        k.battlement(-half, -7, half, 0, h + 2, "sandstone_wall");
        k.box(-half + 4, 0, -5, half - 4, 0, 2, PAVE);
        k.b(-half + 4, 5, -4, "soul_wall_torch[facing=east]");
        k.b(half - 4, 5, -4, "soul_wall_torch[facing=west]");
    }

    private static void domeOn(Kit k, int x, int z, double r, int y, int drum, String color) {
        k.ring(x, z, r, 1.4, y, y + drum - 1, BRICK);
        k.ring(x, z, r, 1, y + drum / 2, y + drum / 2, PANEL);
        for (int d = 0; d < 4; d++) {
            k.at(x, 0, z, d).box(0, y + 1, (int) r, 0, y + drum - 2, (int) r, "purple_stained_glass");
        }
        k.ring(x, z, r + 0.7, 1, y + drum, y + drum, "yellow_concrete|cut_sandstone*3");
        int h = (int) Math.round(r * 1.45);
        k.onion(x, z, r + 0.4, y + drum + 1, h, color);
        k.box(x, y + drum + 1 + h, z, x, y + drum + 2 + h, z, "gold_block");
    }

    // ------------------------------------------------------------------ academias

    /** Academia: portal, dos minaretes, patio con estanque rodeado de celdas y sala con cupula al fondo. */
    private static void academy(Kit k, int half, boolean grand) {
        k.place("academia", 0, 1, 2);
        int d = 48;
        int h = grand ? 28 : 24;
        if (grand) {
            k.wing(Blueprint.Wing.ROYAL, -half, 0, -d, half, h, 2);
        }
        k.box(-half, 0, 1 - d, half, 0, 0, PAVE);
        k.box(-half, 1, 1 - d, half, 10, -2, BRICK);
        int in = half - 8;
        k.air(-in, 1, -36, in, 10, -10);
        k.walls(-half, 11, 1 - d, half, 11, -2, "cut_sandstone");
        k.battlement(-half, 1 - d, half, -2, 12, "sandstone_wall");
        // arcadas de dos pisos hacia el patio y hacia afuera
        for (int side = 0; side < 4; side++) {
            Kit s = k.at(0, 0, -23, side);
            int dist = side % 2 == 0 ? 13 : in;
            int len = side % 2 == 0 ? in : 13;
            for (int x = -len + 3; x <= len - 3; x += 5) {
                if (Math.abs(x) < 4) {
                    continue;
                }
                for (int f = 0; f < 2; f++) {
                    int y = 1 + f * 5;
                    s.arch(x, 1, y, 4, dist + 1, dist + 4, "air");
                    s.box(x - 1, y, dist + 4, x + 1, y, dist + 4, f == 0 ? "air" : "cut_sandstone");
                    s.box(x - 2, y + 3, dist + 1, x - 2, y + 3, dist + 1, TURQUOISE);
                    s.b(x, y + 2, dist + 4, "lantern[hanging=true]");
                    s.b(x, y + 3, dist + 4, BRICK);
                    s.b(x - 1, y, dist + 4, f == 0 ? "bookshelf" : "cut_sandstone");
                    s.b(x + 1, y, dist + 4, f == 0 ? "purple_carpet" : "cut_sandstone");
                    s.box(x - 1, y + 1, dist + 1, x + 1, y + 1, dist + 1, f == 1 ? "sandstone_wall" : "air");
                }
            }
            s.box(-len, 10, dist + 1, len, 10, dist + 1, PANEL);
            // iwan en el eje de cada lado
            if (side != 0) {
                s.box(-5, 1, dist + 1, 5, 15, dist + 3, BRICK);
                s.box(-4, 1, dist, 4, 14, dist + 1, PANEL);
                s.walls(-5, 16, dist + 1, 5, 16, dist + 3, "cut_sandstone");
                s.arch(0, 3, 1, 12, dist, dist + 5, "air");
                s.box(-3, 1, dist + 6, 3, 11, dist + 6, NIGHT);
                s.box(0, 3, dist + 6, 0, 8, dist + 6, "yellow_concrete|purple_concrete*2");
                s.person(1, 1, dist + 3, false);
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int z = -8; z >= -44; z -= 6) {
                k.at(s * half, 0, z, s < 0 ? 1 : 3).arch(0, 2, 2, 7, 0, 0, TILE);
                k.box(s * half, 3, z, s * half, 5, z, "purple_stained_glass_pane");
            }
        }
        Kit p = k.at(0, 0, 0, 0);
        portal(p, 11, h);
        k.arch(0, 2, 1, 5, -10, -6, "air");
        minaret(k, -half, -1, 3, h + 6);
        minaret(k, half, -1, 3, h + 6);
        minaret(k, -half, 1 - d, 2, h - 6);
        minaret(k, half, 1 - d, 2, h - 6);
        // sala del fondo con cupula
        k.box(-9, 11, 2 - d, 9, 15, -36, BRICK);
        k.air(-6, 1, 3 - d, 6, 14, -38);
        k.box(-6, 0, 3 - d, 6, 0, -38, "purple_terracotta|cut_sandstone*2");
        k.arch(0, 2, 1, 8, -38, -33, "air");
        k.cyl(0, -41, 6, 15, 15, "air");
        domeOn(k, 0, -41, 7, 16, 5, grand ? NIGHT : TURQUOISE);
        for (int x : new int[] {-half + 6, half - 6}) {
            k.box(x - 4, 11, -8, x + 4, 12, -3, BRICK);
            domeOn(k, x, -6, 4, 11, 3, TURQUOISE);
        }
        for (int s : new int[] {-1, 1}) {
            for (int y = 1; y <= 3; y++) {
                k.box(s * 6, y, 3 - d, s * 6, y, -40, "bookshelf");
                k.box(s, y, 3 - d, s * 5, y, 3 - d, "bookshelf*5|chiseled_sandstone");
            }
            k.b(s * 3, 1, -41, "lectern[facing=south]");
            k.b(s * 5, 6, -42, "soul_wall_torch[facing=" + (s < 0 ? "east" : "west") + "]");
            k.b(s * 6, 6, -42, BRICK);
        }
        k.chest(0, 1, 3 - d);
        if (grand) {
            k.b(0, 1, -42, "enchanting_table");
        }
        k.person(1, 1, -40, false);
        k.person(-2, 1, -40, false);
        // patio
        Kit c = k.at(0, 0, -23, 0);
        pool(c, 4);
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-8, 8}) {
                c.box(s * 9 - 1, 0, z - 1, s * 9 + 1, 0, z + 1, "moss_block");
                c.box(s * 9, 1, z, s * 9, 3, z, "dark_oak_log[axis=y]");
                c.blob(s * 9, 5, z, 2.3, 1.8, "azalea_leaves[persistent=true]|flowering_azalea_leaves[persistent=true]");
            }
        }
        k.person(-7, 1, -23, false);
        k.person(-half + 5, 1, 1, true);
        k.person(half - 5, 1, 1, true);
    }

    private static void pool(Kit k, int r) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d = Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 5 / 7);
                if (d == r) {
                    k.b(x, 1, z, "cut_sandstone_slab[type=bottom]");
                    k.b(x, 0, z, TILE);
                } else if (d < r) {
                    k.b(x, -1, z, "blue_terracotta|purple_terracotta");
                    k.b(x, 0, z, "water[level=0]");
                }
            }
        }
        k.b(0, 0, 0, "chiseled_sandstone");
        k.b(0, 1, 0, "sandstone_wall");
        k.b(0, 2, 0, "amethyst_block");
        k.b(0, 3, 0, "amethyst_cluster[facing=up]");
        k.take(-r, -r, r, r);
    }

    // ------------------------------------------------------------------ mausoleo y observatorio

    /** Mausoleo octogonal con gran cupula acanalada. */
    private static void tomb(Kit k) {
        k.place("mausoleo", 0, 1, 17);
        k.wing(Blueprint.Wing.SACRED, -16, 0, -16, 16, 60, 16);
        k.cyl(0, 0, 15, 0, 1, "cut_sandstone*3|smooth_sandstone");
        for (int y = 2; y <= 16; y++) {
            for (int x = -12; x <= 12; x++) {
                for (int z = -12; z <= 12; z++) {
                    int d = Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 5 / 7);
                    if (d <= 12) {
                        k.b(x, y, z, d > 9 ? y == 15 || y == 3 ? PANEL : BRICK : "air");
                    }
                }
            }
        }
        k.cyl(0, 0, 13, 17, 17, "cut_sandstone");
        k.cyl(0, 0, 8, 17, 17, "air");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(-6, 2, 11, 6, 19, 13, BRICK);
            s.box(-5, 2, 13, 5, 18, 13, PANEL);
            s.box(-5, 17, 13, 5, 17, 13, NIGHT);
            s.arch(0, 3, 2, 13, 11, 13, "air");
            s.box(-3, 2, 11, 3, 14, 11, NIGHT);
            s.box(-1, 7, 10, 1, 11, 11, "purple_stained_glass");
            s.box(-5, 0, 14, 5, 0, 16, PAVE);
            s.steps(-3, 3, 15, 1, 1, "sandstone", "cut_sandstone");
        }
        k.box(-1, 2, 10, 1, 4, 12, "air");
        // tambor con escritura geometrica y cupula acanalada
        k.ring(0, 0, 9, 1.4, 18, 26, BRICK);
        k.ring(0, 0, 9, 1, 20, 24, PANEL);
        k.ring(0, 0, 9, 1, 22, 22, "yellow_concrete|cyan_concrete*2");
        k.ring(0, 0, 9.7, 1, 26, 26, "cut_sandstone");
        int h = 16;
        for (int i = 0; i < h; i++) {
            double t = (i + 0.5) / h;
            double r = t < 0.3 ? 9.9 * (0.92 + 0.08 * Math.sin(t / 0.3 * Math.PI / 2)) : 9.9 * Math.pow(Math.cos((t - 0.3) / 0.7 * Math.PI / 2), 0.8);
            for (int x = -11; x <= 11; x++) {
                for (int z = -11; z <= 11; z++) {
                    double d = Math.hypot(x, z);
                    double rib = 0.45 * Math.cos(Math.atan2(z, x) * 16);
                    if (d <= r + rib && d > r - 2.6) {
                        k.b(x, 27 + i, z, rib > 0.1 ? "cyan_concrete" : "warped_planks|cyan_terracotta|blue_terracotta");
                    }
                }
            }
        }
        crescent(k, 0, 27 + h, 0, 2);
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            minaret(s, 13, 13, 2, 22);
        }
        // interior
        k.cyl(0, 0, 9, 1, 1, "purple_terracotta|cut_sandstone*2|cyan_terracotta");
        k.box(-1, 2, -1, 1, 2, 1, "purpur_block");
        k.box(0, 3, -1, 0, 3, 1, "polished_blackstone_slab[type=bottom]");
        k.b(0, 2, -4, "amethyst_block");
        k.b(0, 3, -4, "amethyst_cluster[facing=up]");
        k.chest(-3, 2, -5);
        k.chest(3, 2, -5);
        k.hang(0, 17, 6, 6, "soul_lantern");
        k.hang(6, 17, 0, 6, "soul_lantern");
        k.hang(-6, 17, 0, 6, "soul_lantern");
        k.box(-7, 17, 0, -4, 17, 0, "cut_sandstone");
        k.box(4, 17, 0, 7, 17, 0, "cut_sandstone");
        k.box(0, 17, 4, 0, 17, 7, "cut_sandstone");
        k.person(3, 2, 3, false);
        k.person(-2, 1, 16, true);
        k.person(2, 1, 16, true);
    }

    /** Observatorio: tambor de tres pisos, cuadrante gigante hundido, esfera y cupula abierta con telescopio. */
    private static void observatory(Kit k) {
        k.place("observatorio", 0, 1, 21);
        int r = 17;
        k.cyl(0, 0, r + 2, 0, 0, PAVE);
        k.cyl(0, 0, r + 2, 1, 1, "cut_sandstone");
        k.ring(0, 0, r, 3, 2, 19, BRICK);
        k.cyl(0, 0, r - 3, 2, 19, "air");
        for (int f = 0; f < 3; f++) {
            int y = 2 + f * 6;
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                for (int q = 0; q < 2; q++) {
                    int x = (int) Math.round(Math.sin(a) * (r - q));
                    int z = (int) Math.round(Math.cos(a) * (r - q));
                    k.box(x, y, z, x, y + 3, z, q == 0 ? "air" : f == 1 ? NIGHT : PANEL);
                }
            }
            k.ring(0, 0, r, 1, y + 5, y + 5, f == 1 ? TURQUOISE : TILE);
            if (f > 0) {
                k.ring(0, 0, r - 2, 6, y - 1, y - 1, "cut_sandstone|smooth_sandstone");
                k.ring(0, 0, r - 7, 1, y, y, "sandstone_wall");
            }
        }
        k.cyl(0, 0, r + 1, 20, 20, "cut_sandstone");
        k.ring(0, 0, r + 1, 1, 21, 21, "sandstone_wall");
        k.cyl(0, 0, 8, 20, 20, "tinted_glass|purple_stained_glass");
        // cuadrante: arco de marmol graduado que baja bajo el piso
        for (int z = -13; z <= 13; z++) {
            int depth = (int) Math.round(9 * Math.sqrt(1 - z * z / 196.0));
            k.box(-2, -depth, z, 2, 1, z, "air");
            k.box(-3, -depth, z, -3, 1, z, "cut_sandstone");
            k.box(3, -depth, z, 3, 1, z, "cut_sandstone");
            k.box(-2, -depth, z, 2, -depth, z, z % 3 == 0 ? "yellow_concrete" : "calcite|smooth_quartz");
            k.b(-3, 2, z, "sandstone_wall");
            k.b(3, 2, z, "sandstone_wall");
        }
        k.box(-3, 1, -14, 3, 1, -14, "cut_sandstone");
        k.box(-3, 1, 14, 3, 1, 14, "cut_sandstone");
        for (int y = -4; y <= 1; y++) {
            k.b(-2, y, -11, "ladder[facing=east]");
            k.b(-3, y, -11, "cut_sandstone");
        }
        for (int d = 1; d < 4; d++) {
        }
        // cupula nocturna abierta con telescopio, y luna creciente arriba
        for (int i = 0; i < 12; i++) {
            double rad = 11 * Math.sqrt(1 - Math.pow(i / 12.0, 2));
            double next = 11 * Math.sqrt(Math.max(0, 1 - Math.pow((i + 1) / 12.0, 2)));
            for (int x = -12; x <= 12; x++) {
                for (int z = -12; z <= 12; z++) {
                    double d = Math.hypot(x, z);
                    boolean slit = Math.abs(x) <= 2 && z > -2;
                    if (d <= rad + 0.35 && d > Math.min(next, rad) - 1 && !slit) {
                        k.b(x, 21 + i, z, (x * 7 + i * 5 + z * 3) % 13 == 0 ? "sea_lantern" : NIGHT);
                    }
                }
            }
        }
        k.box(-1, 21, -10, 1, 23, -10, "air");
        k.cyl(0, 0, 2, 21, 21, "cut_sandstone");
        k.box(0, 22, 0, 0, 23, 0, "polished_blackstone_wall");
        k.limb(0, 24, -4, 0, 33, 9, 1, 1.6, "waxed_copper_block|waxed_cut_copper*2");
        k.limb(0, 33, 9, 0, 34, 10, 1, 1, "tinted_glass");
        crescent(k, 0, 33, -3, 3);
        // esfera de anillos en la entrada
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            if (d == 0) {
                s.box(-6, 1, r - 2, 6, 22, r + 2, BRICK);
                s.box(-5, 2, r + 2, 5, 21, r + 2, PANEL);
                s.box(-5, 20, r + 2, 5, 20, r + 2, NIGHT);
                s.arch(0, 3, 2, 15, r - 2, r + 2, "air");
                s.steps(-3, 3, r + 3, 1, 1, "sandstone", "cut_sandstone");
                s.box(-6, 21, r - 2, 6, 21, r + 2, "cut_sandstone");
            }
        }
        for (int s : new int[] {-1, 1}) {
            minaret(k, s * 13, r - 1, 2, 24);
            k.person(s * 3, 1, r + 4, false);
        }
        for (int y = 2; y <= 20; y++) {
            k.b(10, y, 9, "ladder[facing=north]");
            k.b(10, y, 10, BRICK);
        }
        k.b(10, 21, 9, "air");
        k.chest(12, 14, 0);
        k.chest(-12, 14, 0);
        k.hang(6, 20, 0, 3, "soul_lantern");
        k.hang(-6, 20, 0, 3, "soul_lantern");
        k.person(9, 2, 5, false);
        k.person(-9, 2, 5, false);
        k.person(4, 21, -4, false);
    }

    // ------------------------------------------------------------------ bazar, jardin y caravasar

    /** Bazar techado: cuadricula de cupulas chicas sobre arcos, con puestos. */
    private static void bazaar(Kit k, int nx, int nz) {
        k.place("bazar", 0, 1, 0);
        for (int i = -nx; i <= nx; i++) {
            for (int j = -nz; j <= nz; j++) {
                Kit c = k.at(i * 8, 0, j * 7, 0);
                c.box(-4, 0, -3, 4, 0, 3, PAVE);
                c.box(-4, 7, -4, 4, 8, 4, BRICK);
                c.cyl(0, 0, 3, 7, 8, "air");
                c.posts(-4, -4, 4, 4, 1, 7, "cut_sandstone|smooth_sandstone");
                for (int d = 0; d < 4; d++) {
                    Kit s = c.at(0, 0, 0, d);
                    s.box(-3, 6, 4, 3, 6, 4, BRICK);
                    s.b(-3, 5, 4, "sandstone_stairs[facing=west,half=top]");
                    s.b(3, 5, 4, "sandstone_stairs[facing=east,half=top]");
                }
                boolean center = i == 0;
                c.ring(0, 0, 3.6, 1, 9, 9, center ? TILE : "cut_sandstone");
                c.dome(0, 0, 3.4, 9, center ? 5 : 4, (i + j & 1) == 0 ? TURQUOISE : NIGHT);
                c.b(0, center ? 14 : 13, 0, "gold_block|yellow_concrete*3");
                c.b(0, center ? 12 : 11, 0, "lantern[hanging=true]");
                if (i != 0) {
                    int s = i < 0 ? -1 : 1;
                    String cloth = new String[] {"purple", "cyan", "magenta", "blue", "yellow"}[k.rnd.nextInt(5)];
                    c.box(s * 3, 1, -2, s * 3, 1, 2, "barrel[facing=up]|bookshelf|decorated_pot[facing=north]|hay_block");
                    c.box(-s, 1, -1, -s, 1, 1, "cut_sandstone_slab[type=top]");
                    c.box(-s, 4, -2, -s, 4, 2, cloth + "_wool");
                    c.b(-s, 3, -2, "dark_oak_fence");
                    c.b(-s, 3, 2, "dark_oak_fence");
                    c.box(-s, 1, -2, -s, 2, -2, "dark_oak_fence");
                    c.box(-s, 1, 2, -s, 2, 2, "dark_oak_fence");
                    if (j % 2 == 0) {
                        c.person(s, 1, 0, false);
                    }
                }
            }
        }
        k.box(-12, 9, -nz * 7 - 4, 12, 9, -nz * 7 - 4, "sandstone_wall");
        k.box(-12, 9, nz * 7 + 4, 12, 9, nz * 7 + 4, "sandstone_wall");
        k.chest(-11, 1, 0);
        k.person(0, 1, 5, false);
        k.person(0, 1, -5, true);
    }

    /** Jardin de cuatro partes con canales, hileras de arboles y pabellon central. */
    private static void charbagh(Kit k, int hx, int hz) {
        k.place("jardines", 0, 1, 0);
        k.box(-hx, 0, -hz, hx, 0, hz, "cut_sandstone*2|smooth_sandstone");
        k.walls(-hx, 1, -hz, hx, 2, hz, BRICK);
        k.battlement(-hx, -hz, hx, hz, 3, "sandstone_slab[type=bottom]");
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                for (int x = 5; x <= hx - 3; x++) {
                    for (int z = 5; z <= hz - 3; z++) {
                        boolean edge = x == 5 || z == 5 || x == hx - 3 || z == hz - 3;
                        k.b(sx * x, 0, sz * z, "moss_block");
                        k.b(sx * x, 1, sz * z, edge ? "azalea_leaves[persistent=true]" : "azalea|flowering_azalea|moss_carpet*4|azalea_leaves[persistent=true]*2");
                    }
                }
                for (int[] p : new int[][] {{9, 9}, {16, 9}, {9, 14}, {16, 14}}) {
                    if (p[0] < hx - 3 && p[1] < hz - 3) {
                        k.box(sx * p[0], 1, sz * p[1], sx * p[0], 4, sz * p[1], "dark_oak_log[axis=y]");
                        k.blob(sx * p[0], 6, sz * p[1], 2.4, 2, "azalea_leaves[persistent=true]*2|flowering_azalea_leaves[persistent=true]");
                    }
                }
            }
        }
        for (int x = -hx + 2; x <= hx - 2; x++) {
            canal(k, x, 0, true);
        }
        for (int z = -hz + 2; z <= hz - 2; z++) {
            canal(k, 0, z, false);
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            int dist = d % 2 == 0 ? hz : hx;
            s.box(2, 1, dist, 3, 2, dist, "air");
            s.box(-4, 1, dist, -4, 5, dist, BRICK);
            s.box(4, 1, dist, 4, 5, dist, BRICK);
            s.box(-4, 6, dist, 4, 6, dist, PANEL);
            s.box(-1, 3, dist, 1, 5, dist, "air");
        }
        // pabellon
        k.box(-3, 0, -3, 3, 1, 3, "cut_sandstone");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(-3, 2, 3, -3, 6, 3, "chiseled_sandstone|smooth_sandstone*3");
            s.b(0, 1, 4, "sandstone_stairs[facing=north,half=bottom]");
        }
        k.box(-4, 7, -4, 4, 7, 4, "cut_sandstone");
        k.dome(0, 0, 3.6, 8, 5, NIGHT);
        k.b(0, 13, 0, "gold_block");
        k.b(0, 6, 0, "soul_lantern[hanging=true]");
        k.b(0, 2, 0, "purple_carpet");
        k.person(1, 2, 1, false);
        k.person(2, 1, hz - 3, false);
    }

    private static void canal(Kit k, int x, int z, boolean alongX) {
        for (int i = -1; i <= 1; i++) {
            int px = alongX ? x : i;
            int pz = alongX ? i : z;
            k.b(px, 0, pz, i == 0 ? "water[level=0]" : TILE);
            k.b(px, -1, pz, "blue_terracotta");
        }
    }

    private static void caravanserai(Kit k) {
        k.place("posada", 0, 1, 2);
        k.box(-12, 0, -24, 12, 0, 0, PAVE);
        k.box(-12, 1, -24, 12, 7, 0, "mud_bricks*3|packed_mud*2|smooth_sandstone");
        k.air(-7, 1, -19, 7, 7, -5);
        k.walls(-12, 8, -24, 12, 8, 0, "cut_sandstone");
        k.battlement(-12, -24, 12, 0, 9, "sandstone_wall");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, -12, d);
            for (int x : new int[] {-5, 0, 5}) {
                if (d == 0 && x == 0) {
                    continue;
                }
                s.arch(x, 1, 1, 4, 8, 10, "air");
                s.b(x, 3, 10, "lantern[hanging=true]");
                s.b(x, 4, 10, "cut_sandstone");
                s.b(x - 1, 1, 10, "barrel[facing=up]|hay_block|loom[facing=north]");
            }
            s.box(-7, 6, 8, 7, 6, 8, PANEL);
        }
        k.box(-5, 1, 0, 5, 12, 0, BRICK);
        k.box(-4, 1, 1, 4, 11, 1, PANEL);
        k.arch(0, 2, 1, 7, -4, 1, "air");
        k.walls(-5, 13, -2, 5, 13, 1, "cut_sandstone");
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {0, -24}) {
                k.cyl(s * 12, z, 3, 1, 10, "mud_bricks*3|packed_mud*2|smooth_sandstone");
                k.dome(s * 12, z, 3, 11, 3, TURQUOISE);
            }
        }
        pool(k.at(0, 0, -12, 0), 2);
        k.chest(-5, 1, -22);
        k.person(4, 1, -9, false);
        k.person(-4, 1, -15, false);
        k.person(1, 1, -2, true);
    }

    // ------------------------------------------------------------------ casas y muralla

    /** Casa de adobe con azotea, cupula chica o torre de viento y puerta de color. */
    private static void house(Kit k, int h, int d, boolean two) {
        int back = 1 - d;
        String wall = new String[] {BRICK, "mud_bricks*4|packed_mud", "white_terracotta*5|smooth_sandstone", "light_gray_terracotta*4|smooth_sandstone"}[k.rnd.nextInt(4)];
        String wood = k.rnd.nextBoolean() ? "warped" : "dark_oak";
        k.box(-h, 0, back, h, 0, 0, "cut_sandstone");
        k.walls(-h, 1, back, h, 4, 0, wall);
        k.box(-h, 5, back, h, 5, 0, "smooth_sandstone");
        k.box(-1, 1, 0, 1, 4, 0, PANEL);
        k.box(0, 3, 0, 0, 3, 0, "purple_stained_glass");
        k.door(0, 1, 0, wood);
        for (int s : new int[] {-1, 1}) {
            k.box(s * (h - 1), 2, 0, s * (h - 1), 3, 0, "purple_stained_glass_pane");
            k.box(s * h, 2, back / 2, s * h, 3, back / 2, "purple_stained_glass_pane");
        }
        k.b(0, 4, back / 2, "soul_lantern[hanging=true]");
        k.bed(-h + 1, 1, back + 3, k.rnd.nextBoolean() ? "purple" : "cyan");
        for (int y = 1; y <= 5; y++) {
            k.b(h - 1, y, back + 1, "ladder[facing=south]");
        }
        k.person(0, 1, back / 2, false);
        int f = two ? -4 : 0;
        if (two) {
            k.walls(-h, 6, f, h, 6, 0, "sandstone_wall");
            k.walls(-h, 6, back, h, 9, f, wall);
            k.box(-h, 10, back, h, 10, f, "smooth_sandstone");
            k.box(0, 6, f, 0, 7, f, "air");
            k.door(0, 6, f, wood);
            k.box(-h + 1, 9, f, h - 1, 9, f, PANEL);
            k.b(h, 8, (back + f) / 2, "purple_stained_glass_pane");
            k.b(-h, 8, (back + f) / 2, "purple_stained_glass_pane");
            k.b(0, 9, (back + f) / 2, "soul_lantern[hanging=true]");
            k.box(-h + 1, 6, -2, -h + 2, 6, -2, "purple_wool|cyan_wool");
            if (k.rnd.nextInt(4) == 0) {
                k.chest(0, 6, back + 1);
            }
        }
        int top = two ? 11 : 6;
        int zc = (back + f) / 2;
        k.walls(-h, top, back, h, top, f, "smooth_sandstone_slab[type=bottom]");
        if (k.rnd.nextInt(3) > 0) {
            double r = Math.min(h - 1, (f - back) / 2.0 - 0.6);
            k.ring(0, zc, r, 1, top, top, "cut_sandstone");
            k.dome(0, zc, r, top + 1, (int) Math.ceil(r + 0.6), k.rnd.nextBoolean() ? TURQUOISE : NIGHT);
        } else {
            // torre de viento
            k.box(-1, top, back + 1, 1, top + 5, back + 3, wall);
            for (int q = 0; q < 4; q++) {
                k.at(0, 0, back + 2, q).box(0, top + 2, 1, 0, top + 4, 1, "dark_oak_fence");
            }
            k.box(-1, top + 6, back + 1, 1, top + 6, back + 3, "smooth_sandstone_slab[type=bottom]");
        }
    }

    private static void cityWall(Kit k, int r, BiPredicate<Integer, Integer> open) {
        k.takeBand(r - 5, r + 6, open);
        String mud = "mud_bricks*4|packed_mud*2|smooth_sandstone";
        k.rampart(r, 4, 0, 9, mud, open);
        k.rampart(r + 1, 1, 0, 3, mud, open);
        k.rampart(r, 1, 8, 8, TURQUOISE, open);
        k.rampartCrown(r, 10, "smooth_sandstone", open);
        k.rampartCrown(r, 11, "sandstone_wall", open);
        k.towers(r, 38, 24, open, (c, i) -> {
            c.cyl(0, 0, 4, 1, 13, "air"); // la muralla pasa por adentro
            c.revolve(0, 0, 0, 14, t -> 6 - 1.4 * t, mud);
            c.cyl(0, 0, 4, 14, 14, "cut_sandstone");
            c.ring(0, 0, 5, 1, 12, 13, PANEL);
            // por dentro: escalera de mano y un piso de arqueros
            c.cyl(0, 0, 4, 7, 7, "smooth_sandstone");
            for (int y = 1; y <= 14; y++) {
                c.b(0, y, -4, "cut_sandstone");
                c.b(0, y, -3, "ladder[facing=south]");
            }
            c.archers(0, 8, 0, 4, "mud_brick_slab");
            c.dome(0, 0, 4.4, 15, 5, i % 2 == 0 ? NIGHT : TURQUOISE);
            c.b(0, 20, 0, "gold_block");
        }, 1, 2, 3);
        k.gates(r, gate -> {
            Kit g = gate.at(0, 0, 3, 0);
            portal(g, 8, 18);
            g.air(-4, 1, -8, 4, 6, 0);
            g.arch(0, 3, 1, 9, -9, 0, "air");
            g.box(-3, 0, -9, 3, 0, 1, STREET);
            for (int s : new int[] {-1, 1}) {
                minaret(g, s * 10, -3, 2, 22);
                g.watch(s * 4, 1, 2);
            }
        }, 1, 2, 3);
    }

    private static void crystal(Kit k) {
        k.cyl(0, 0, 1, 0, 0, "smooth_basalt|calcite");
        int h = 2 + k.rnd.nextInt(3);
        k.box(0, 1, 0, 0, h, 0, "amethyst_block");
        k.b(0, h + 1, 0, "amethyst_cluster[facing=up]");
        k.b(1, 1, 0, "amethyst_cluster[facing=east]");
        k.b(-1, 1, 0, "large_amethyst_bud[facing=west]");
        k.b(0, 1, 1, "medium_amethyst_bud[facing=south]");
    }
}
