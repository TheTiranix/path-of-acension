// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Pater II, montañas y Aether: ciudad griega y bizantina, blanca y dorada, sobre una isla flotante. */
final class CityPaterSky {
    private static final String MARBLE = "quartz_block*3|smooth_quartz*2|calcite";
    private static final String COLUMN = "quartz_pillar[axis=y]";
    private static final String GOLD = "yellow_concrete*5|honeycomb_block";
    private static final String BLUE = "blue_concrete*2|blue_wool";
    private static final String PAVE = "smooth_quartz*2|calcite*2|polished_diorite*3";
    private static final String ROCK = "calcite*7|polished_diorite*2|dripstone_block|moss_block";

    private CityPaterSky() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        if (size == 2) {
            k.shape(1, 5, 1, -38, -108, 38, -108, 46, -84, 50, -40, 64, -26, 102, -26, 111, 0, 108, 46, 84, 60, 40, 62, 24, 76, 24, 110, -24, 110,
                    -24, 76, -40, 62, -86, 60, -108, 48, -111, 4, -100, -22, -64, -28, -50, -40, -46, -84);
            islet(k, -82, -68, 28, 27);
            islet(k, 82, -68, 28, 27);
            islet(k, -66, 90, 34, 21);
            islet(k, 68, 90, 34, 21);
            island(k, 40, new int[] {68, 20, 82, -14});
            Kit acropolis = k.at(0, 0, -16, 0).take(-36, -74, 36, 9);
            Kit basilica = k.at(-54, 0, 12, 3).take(-20, -37, 20, 2);
            Kit theatre = k.at(56, 0, 12, 1).take(-28, -34, 28, 2);
            Kit stoaWest = k.at(-27, 0, 16, 3).take(-19, -10, 19, 0);
            Kit stoaEast = k.at(27, 0, 16, 1).take(-19, -10, 19, 0);
            Kit colossus = k.at(0, 0, 64, 0).take(-9, -9, 9, 9);
            bridge(k, -82, -62, 46);
            bridge(k, 82, -62, 42);
            bridge(k, -66, 50, 38);
            bridge(k, 68, 50, 38);
            k.plaza(-26, -5, 26, 38, PAVE);
            k.path(0, 38, 0, 96, 3.5, PAVE);
            k.path(-48, -8, 50, -8, 2, PAVE);
            k.path(-48, -16, -48, 48, 2, PAVE);
            k.path(50, -20, 50, 48, 2, PAVE);
            k.path(-94, -16, -48, -16, 2, PAVE);
            k.path(50, -20, 96, -20, 2, PAVE);
            k.path(-90, 48, 90, 48, 2, PAVE);
            for (int s : new int[] {-1, 1}) {
                k.path(s * 104, -66, s * 60, -66, 2, PAVE);
                k.path(s * 82, -88, s * 82, -62, 2, PAVE);
                k.path(s * 38, 88, s * 94, 88, 2, PAVE);
            }
            k.at(0, 0, 64, 0).ringRoad(15, 5, PAVE);
            acropolis(acropolis);
            basilica(basilica);
            theatre(theatre, 26);
            stoa(stoaWest, 18);
            stoa(stoaEast, 18);
            colossus(colossus);
            fountain(k.at(0, 0, 16, 0));
            k.fillStreets(radius - 4, 3, 2, PAVE, new Lot(9, 20, 6, CityPaterSky::villa), new Lot(5, 11, 14, c -> house(c, 5, 11, true)),
                    new Lot(4, 9, 16, c -> house(c, 4, 9, true)), new Lot(3, 7, 14, c -> house(c, 3, 7, false)));
        } else if (size == 1) {
            k.shape(1, 0, 1, -22, -76, 22, -76, 28, -34, 64, -32, 72, 0, 66, 26, 30, 32, 18, 44, 17, 78, -17, 78, -18, 44, -30, 32, -60, 28, -66, 0, -60, -26,
                    -28, -34);
            islet(k, -48, 58, 27, 18);
            islet(k, 50, 58, 27, 18);
            island(k, 32, new int[] {50, 0, 8, 0});
            bridge(k, -48, 18, 38);
            bridge(k, 50, 18, 38);
            k.path(-70, 56, -26, 56, 2, PAVE);
            k.path(28, 56, 72, 56, 2, PAVE);
            Kit temple = k.at(0, 0, -20, 0).take(-15, -42, 15, 3);
            Kit tholos = k.at(-38, 0, -8, 0).take(-10, -10, 10, 10);
            Kit theatre = k.at(34, 0, -4, 1).take(-18, -24, 18, 2);
            k.plaza(-16, -14, 16, 14, PAVE);
            k.path(0, 14, 0, 68, 2.5, PAVE);
            k.path(-60, 17, 62, 17, 2, PAVE);
            k.path(-38, 4, -38, 16, 2, PAVE);
            k.path(16, -4, 34, -4, 2, PAVE);
            temple(temple, 6, 9, 9);
            tholos(tholos);
            theatre(theatre, 17);
            fountain(k);
            k.fillStreets(radius - 4, 3, 2, PAVE, new Lot(9, 20, 3, CityPaterSky::villa), new Lot(5, 11, 6, c -> house(c, 5, 11, true)),
                    new Lot(4, 9, 8, c -> house(c, 4, 9, true)), new Lot(3, 7, 6, c -> house(c, 3, 7, false)));
        } else {
            k.shape(1, 0, 1, -16, -36, 16, -36, 24, -16, 45, -12, 47, 14, 24, 21, 13, 28, 13, 47, -13, 47, -13, 28, -24, 24, -44, 20, -47, -8, -24, -16);
            islet(k, 32, 35, 15, 12);
            island(k, 24, new int[] {32, 4, 4, 0});
            bridge(k, 32, 9, 26);
            Kit tholos = k.at(0, 0, -16, 0).take(-10, -10, 10, 10);
            k.plaza(-8, -5, 8, 10, PAVE);
            k.path(0, 0, 0, 40, 2, PAVE);
            k.path(-34, 6, 34, 6, 2, PAVE);
            tholos(tholos);
            fountain(k.at(0, 0, 3, 0));
            k.fillStreets(radius - 4, 3, 2, PAVE, new Lot(9, 20, 1, CityPaterSky::villa), new Lot(4, 9, 4, c -> house(c, 4, 9, true)), new Lot(3, 7, 4, c -> house(c, 3, 7, false)));
        }
        skyStair(k.at(0, 0, radius - 11, 0));
        trim(k, size);
        k.crowd(radius - 4, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 4, 3, 12 + size * 18, CityPaterSky::cypress);
        k.scatter(radius - 4, 4, 4 + size * 7, c -> c.tree(6, 3.2, "birch_log", "birch"));
        k.scatter(radius - 4, 2, 6 + size * 8, c -> {
            c.box(-1, 1, -1, 1, 1, 1, "azure_bluet|oxeye_daisy|lily_of_the_valley|white_tulip|air");
            c.b(0, 1, 0, "flowering_azalea");
        });
        k.kerb("smooth_sandstone*3|cut_sandstone");
        k.streetLights(radius - 3, 7, c -> {
            c.box(0, 1, 0, 0, 3, 0, COLUMN);
            c.b(0, 4, 0, "sea_lantern");
            c.b(0, 5, 0, "quartz_slab[type=bottom]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(PAVE, null, false, 2, 0, null,
                List.of(new Landmark(10, CityPaterSky::tholos), new Landmark(23, k -> temple(k.at(0, 0, 19, 0), 6, 9, 9)), new Landmark(18, k -> theatre(k.at(0, 0, 11, 0), 17)),
                        new Landmark(6, CityPaterSky::fountain)),
                new Lot[] {new Lot(9, 20, n / 3, CityPaterSky::villa), new Lot(5, 11, n, c -> house(c, 5, 11, true)), new Lot(4, 9, n * 2, c -> house(c, 4, 9, true)),
                        new Lot(3, 7, n, c -> house(c, 3, 7, false))},
                (k, count) -> k.scatter(k.bp.radius - 5, 4, count, c -> c.tree(6, 3.2, "birch_log", "birch")), k -> trim(k, size));
    }

    /** Una isla de afuera: como la del centro pero mas chata, con baranda en todo el borde. */
    static void outerIsle(Kit k) {
        int radius = k.bp.radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double in = radius - k.bp.far(x, z);
                if (in < 0 || !k.bp.isLand(x, z)) {
                    continue;
                }
                int down = 3 + (int) (9 * Math.pow(Math.min(1, in / (radius * 0.3)), 0.7) * (0.85 + 0.15 * Math.sin(x * 0.21) * Math.cos(z * 0.19)));
                for (int y = -down; y <= -1; y++) {
                    k.b(x, y, z, y >= -3 ? "dirt*5|coarse_dirt" : ROCK);
                }
                k.b(x, 0, z, "grass_block[snowy=false]");
                if (in < 1.5) {
                    k.b(x, 0, z, "smooth_quartz");
                    k.b(x, 1, z, "diorite_wall");
                    k.bp.take(x, z);
                }
            }
        }
    }

    /** El puente de una isla de afuera al casco (ver Town.bridgeOf); en las dos puntas pasa por encima de la baranda. */
    static void span(Kit k, int[] bridge) {
        int step = bridge[2] > bridge[1] ? 1 : -1;
        for (int t = bridge[1], i = 0; t != bridge[2] + step; t += step, i++) {
            for (int w = -3; w <= 3; w++) {
                int x = bridge[0] == 0 ? t : bridge[3] + w;
                int z = bridge[0] == 0 ? bridge[3] + w : t;
                double past = k.far(x, z) - k.bp.radius;
                boolean ground = past <= 0 || past >= Town.GAP;
                k.box(x, ground ? -4 : -1, z, x, -1, z, ground ? "dirt*5|coarse_dirt" : "smooth_quartz*3|quartz_bricks");
                k.b(x, 0, z, Math.abs(w) == 3 ? "smooth_quartz" : PAVE);
                k.air(x, 1, z, x, 4, z);
                if (Math.abs(w) < 3) {
                    k.bp.setRoad(k.wx(x, z), k.wz(x, z));
                } else if (!ground) {
                    k.b(x, 1, z, "diorite_wall");
                    if (i % 6 == 0) {
                        k.box(x, 1, z, x, 3, z, COLUMN);
                        k.b(x, 4, z, "sea_lantern");
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ isla

    /** Suma una isla chica de borde irregular al contorno. */
    private static void islet(Kit k, int cx, int cz, int rx, int rz) {
        double[] p = new double[20];
        for (int i = 0; i < 10; i++) {
            double r = 0.9 + k.rnd.nextDouble() * 0.2;
            p[i * 2] = cx + Math.cos(i * Math.PI / 5) * rx * r;
            p[i * 2 + 1] = cz + Math.sin(i * Math.PI / 5) * rz * r;
        }
        k.shape(1, 0, 1, p);
    }

    /** Roca flotante: pasto arriba, cono invertido irregular abajo, con baranda de marmol en el borde. falls: donde cae agua en cada lado. */
    private static void island(Kit k, int depth, int[] falls) {
        double p1 = k.rnd.nextDouble() * 6;
        double p2 = k.rnd.nextDouble() * 6;
        int radius = k.bp.radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double in = radius - k.far(x, z);
                if (in < 0) {
                    continue;
                }
                double noise = Math.sin(x * 0.21 + p1) * Math.cos(z * 0.19 + p2) + 0.5 * Math.sin(x * 0.47 + z * 0.39 + p2);
                int down = 3 + (int) Math.max(0, depth * Math.pow(Math.min(1, in / (radius * 0.45)), 0.7) * (0.82 + 0.2 * noise));
                for (int y = -down; y <= -1; y++) {
                    k.b(x, y, z, y >= -3 ? "dirt*5|coarse_dirt" : ROCK);
                }
                k.b(x, 0, z, "grass_block[snowy=false]");
                if (in < 1.5) {
                    k.b(x, 0, z, "smooth_quartz");
                    k.b(x, 1, z, "diorite_wall");
                    k.bp.take(k.wx(x, z), k.wz(x, z));
                }
            }
        }
        // cascadas que caen por los costados
        for (int i = 0; i < 4; i++) {
            Kit c = k.at(0, 0, 0, i).at(falls[i], 0, 0, 0);
            for (int z = radius - 1; z > 0; z--) {
                if (c.far(0, z) <= radius) {
                    c.take(-1, z - 4, 1, z);
                    c.box(-1, 1, z - 4, 1, 1, z, "air");
                    c.box(-1, 0, z - 4, 1, 0, z, "smooth_quartz");
                    c.b(-1, 1, z, "quartz_block");
                    c.b(1, 1, z, "quartz_block");
                    c.box(0, 0, z - 3, 0, 0, z, "water[level=0]");
                    c.box(0, k.bp.minY, z + 1, 0, 0, z + 1, "water[level=8]");
                    break;
                }
            }
        }
    }

    /** Puente de marmol entre dos islas, de z0 a z0 + len. */
    private static void bridge(Kit k, int x, int z0, int len) {
        Kit c = k.at(x, 0, z0, 0);
        int first = len;
        int last = 0;
        for (int z = 0; z <= len; z++) {
            if (c.far(0, z) > c.bp.radius - 1.5) {
                first = Math.min(first, z);
                last = Math.max(last, z);
            }
        }
        double mid = (first + last) / 2.0;
        double half = (last - first) / 2.0 + 1;
        for (int z = first - 2; z <= last + 2; z++) {
            int under = 1 + (int) Math.round(5 * Math.pow(Math.min(1, Math.abs(z - mid) / half), 3));
            for (int dx = -3; dx <= 3; dx++) {
                boolean gap = c.far(dx, z) > c.bp.radius;
                if (gap) {
                    c.box(dx, -under, z, dx, -1, z, "smooth_quartz*3|quartz_bricks");
                }
                c.b(dx, 0, z, Math.abs(dx) == 3 ? "smooth_quartz" : PAVE);
                c.air(dx, 1, z, dx, 3, z);
                if (Math.abs(dx) < 3) {
                    c.bp.setRoad(c.wx(dx, z), c.wz(dx, z));
                } else {
                    c.b(dx, 1, z, "diorite_wall");
                    if ((z - first) % 6 == 0) {
                        c.box(dx, 1, z, dx, 3, z, COLUMN);
                        c.b(dx, 4, z, "sea_lantern");
                    }
                }
            }
        }
    }

    /** Escalera caracol que baja de la isla; KingdomPiece repite este tramo de 16 bloques hasta tocar el suelo. */
    private static void skyStair(Kit k) {
        k.bp.stair = new int[]{k.wx(0, 0), k.wz(0, 0)};
        k.take(-7, -7, 7, 7);
        k.cyl(0, 0, 6, 0, 0, PAVE);
        k.cyl(0, 0, 6, k.bp.minY, -1, "air");
        for (int y = k.bp.minY; y <= 3; y++) {
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= 1.3) {
                        k.b(x, y, z, COLUMN);
                    } else if (d <= 4.4 && y <= 0 && stair(x, z) == Math.floorMod(y, 16)) {
                        k.b(x, y, z, "smooth_quartz");
                    } else if (d > 4.4 && d <= 5.4 && y <= 0 && (x == 0 || z == 0 || Math.abs(x) == Math.abs(z))) {
                        k.b(x, y, z, Math.floorMod(y, 8) == 0 ? "sea_lantern" : COLUMN);
                    } else if (d <= 5.4 && y == 0) {
                        k.b(x, y, z, stair(x, z) > 11 || stair(x, z) == 0 ? "air" : "smooth_quartz");
                    }
                }
            }
        }
        k.b(0, 4, 0, "sea_lantern");
        k.b(0, 5, 0, "quartz_slab[type=bottom]");
        k.person(0, 1, -6, true);
    }

    /** Altura (0 a 15) del escalon que le toca a esta columna. */
    private static int stair(int x, int z) {
        return (int) Math.floor((Math.atan2(z, x) / (Math.PI * 2) + 1.25) * 16) & 15;
    }

    // ------------------------------------------------------------------ templos

    private static void column(Kit k, int x, int z, int y0, int y1, boolean thick) {
        if (thick) {
            k.cyl(x, z, 1, y0, y1, COLUMN);
            k.box(x - 1, y0, z - 1, x + 1, y0, z + 1, "quartz_block");
            k.box(x - 1, y1, z - 1, x + 1, y1, z + 1, "chiseled_quartz_block|quartz_block");
        } else {
            k.box(x, y0, z, x, y1, z, COLUMN);
            k.b(x, y0, z, "chiseled_quartz_block");
            k.b(x, y1, z, "chiseled_quartz_block");
        }
    }

    /** Templo periptero con front columnas al frente y side a los lados, h de alto de columna. Frente en z=0. */
    private static void temple(Kit k, int front, int side, int h) {
        boolean thick = h > 10;
        int step = thick ? 5 : 4;
        int half = (front - 1) * step / 2;
        int back = -(side - 1) * step - 3;
        for (int i = 0; i < 3; i++) {
            k.box(-half - 4 + i, 1 + i, back - 4 + i, half + 4 - i, 1 + i, 1 - i, "quartz_block");
            int w = half + 4 - i;
            for (int x = -w; x <= w; x++) {
                k.b(x, 1 + i, 1 - i, "quartz_stairs[facing=north,half=bottom]");
                k.b(x, 1 + i, back - 4 + i, "quartz_stairs[facing=south,half=bottom]");
            }
            for (int z = back - 3 + i; z <= -i; z++) {
                k.b(-w, 1 + i, z, "quartz_stairs[facing=east,half=bottom]");
                k.b(w, 1 + i, z, "quartz_stairs[facing=west,half=bottom]");
            }
        }
        k.redone(-half - 4, 1, back - 4, half + 4, 3, back - 2);
        k.redone(-half - 4, 1, back - 1, -half - 2, 3, -2);
        k.redone(half + 2, 1, back - 1, half + 4, 3, -2);
        k.redone(-half - 4, 1, -1, half + 4, 3, 1);
        int y0 = 4;
        int y1 = y0 + h - 1;
        for (int i = 0; i < front; i++) {
            column(k, -half + i * step, -3, y0, y1, thick);
            column(k, -half + i * step, back, y0, y1, thick);
        }
        for (int i = 1; i < side - 1; i++) {
            column(k, -half, -3 - i * step, y0, y1, thick);
            column(k, half, -3 - i * step, y0, y1, thick);
        }
        // entablamento y techo
        k.box(-half - 1, y1 + 1, back - 1, half + 1, y1 + 1, -2, "smooth_quartz");
        k.walls(-half - 1, y1 + 2, back - 1, half + 1, y1 + 2, -2, BLUE + "|quartz_block*3");
        k.walls(-half - 2, y1 + 3, back - 2, half + 2, y1 + 3, -1, "quartz_block");
        k.box(-half - 1, y1 + 3, back - 1, half + 1, y1 + 3, -2, "smooth_quartz");
        int w = half + 2;
        for (int i = 0; i <= w; i += 2) {
            int y = y1 + 4 + i / 2;
            for (int z = back - 2; z <= -1; z++) {
                for (int s : new int[] {-1, 1}) {
                    k.b(s * (w - i), y, z, "quartz_slab[type=bottom]");
                    if (i < w) {
                        k.b(s * (w - i - 1), y, z, GOLD);
                    }
                }
            }
            for (int x = -w + i + 1; x <= w - i - 1; x++) {
                k.b(x, y, -2, Math.abs(x) < w - i - 3 ? BLUE : "quartz_block");
                k.b(x, y, back - 1, "quartz_block");
            }
        }
        int apex = y1 + 4 + w / 2;
        k.b(0, apex + 1, -1, "gold_block");
        k.b(0, apex - w / 4 - 1, -1, "gold_block");
        k.box(-1, apex - w / 4 - 2, -1, 1, apex - w / 4 - 2, -1, GOLD);
        // cella
        int in = half - step;
        int cb = back + step;
        k.walls(-in, y0, cb, in, y1, -3 - step, MARBLE);
        k.box(-in + 1, 3, cb + 1, in - 1, 3, -4 - step, "polished_diorite|smooth_quartz");
        k.arch(0, thick ? 3 : 1, y0, h - 1, -3 - step, -3 - step, "air");
        for (int z = cb + 4; z < -6 - step; z += 4) {
            for (int s : new int[] {-1, 1}) {
                if (thick) {
                    k.box(s * (in - 3), y0, z, s * (in - 3), y1, z, COLUMN);
                    k.b(s * (in - 4), y0 + 5, z, "end_rod[facing=" + (s < 0 ? "east" : "west") + "]");
                } else {
                    k.b(s * (in - 1), y0 + 3, z, "end_rod[facing=" + (s < 0 ? "east" : "west") + "]");
                }
            }
        }
        k.box(-1, y0, cb + (thick ? 14 : 8), 1, y0, -4 - step, "yellow_carpet");
        if (thick) {
            winged(k.at(0, y0, cb + 8, 0), 0.55);
        } else {
            k.box(-1, y0, cb + 2, 1, y0, cb + 3, "smooth_quartz");
            k.box(0, y0 + 1, cb + 2, 0, y0 + 3, cb + 2, "gold_block|yellow_concrete*2");
        }
        k.b(in - 2, y0, cb + 2, "chest[facing=south]");
        k.b(-in + 2, y0, cb + 2, "chest[facing=south]");
        k.person(-2, y0, -6 - step, true);
        k.person(2, y0, -6 - step, true);
        k.person(2, y0, cb + (thick ? 16 : 6), false);
    }

    private static void acropolis(Kit k) {
        k.place("acropolis", 0, 1, 4);
        k.wing(Blueprint.Wing.ROYAL, -35, 0, -73, 35, 7, 1);
        k.wing(Blueprint.Wing.SACRED, -35, 8, -73, 35, 45, 1);
        // terraza de 8 de alto con contrafuertes, escalinata y propileos
        k.box(-34, 0, -72, 34, 7, 0, MARBLE);
        k.box(-34, 8, -72, 34, 8, 0, "polished_diorite*2|smooth_quartz*2|calcite");
        k.walls(-35, 0, -73, 35, 1, 1, "smooth_quartz");
        k.walls(-35, 7, -73, 35, 7, 1, "quartz_block");
        for (int i = -34; i <= 34; i += 4) {
            k.box(i, 1, 1, i, 6, 1, COLUMN);
            k.box(i, 1, -73, i, 6, -73, COLUMN);
        }
        for (int z = -72; z <= 0; z += 4) {
            k.box(-35, 1, z, -35, 6, z, COLUMN);
            k.box(35, 1, z, 35, 6, z, COLUMN);
        }
        k.walls(-34, 9, -72, 34, 9, 0, "diorite_wall");
        k.air(-11, 9, 0, 11, 9, 0);
        k.steps(-11, 11, 8, 1, 8, "quartz", "smooth_quartz");
        for (int s : new int[] {-1, 1}) {
            k.box(s * 12, 1, 1, s * 12, 9, 8, "smooth_quartz");
            k.box(s * 12, 10, 8, s * 12, 13, 8, COLUMN);
            k.b(s * 12, 14, 8, "sea_lantern");
        }
        // salas adentro de la terraza, con una entrada a cada lado de la escalinata
        for (int s : new int[] {-1, 1}) {
            Kit in = k.at(s * 22, 0, 0, 0);
            in.suite(-9, 9, -44, -4, 1, 5, 0, 1, 9, "polished_diorite*2|smooth_quartz", "birch");
        }
        // propileos
        for (int x : new int[] {-10, -6, -2, 2, 6, 10}) {
            column(k, x, -2, 9, 16, false);
            column(k, x, -7, 9, 16, false);
        }
        k.box(-11, 17, -8, 11, 17, -1, "quartz_block");
        k.gable(-11, -7, 11, -2, 18, 0, 1, "quartz", GOLD, "smooth_quartz");
        temple(k.at(0, 8, -16, 0), 8, 9, 15);
        for (int s : new int[] {-1, 1}) {
            Kit t = k.at(s * 27, 8, -14, 0);
            for (int i = 0; i < 3; i++) {
                t.box(-3 + i, 1 + i, -3 + i, 3 - i, 1 + i, 3 - i, "quartz_block");
            }
            t.b(0, 4, 0, "gold_block");
            t.b(0, 5, 0, "soul_campfire[lit=true]");
            for (int z = -28; z >= -56; z -= 14) {
                cypress(k.at(s * 30, 8, z, 0));
            }
        }
        k.person(-9, 9, -4, true);
        k.person(9, 9, -4, true);
    }

    /** Templo circular con cupula azul. */
    private static void tholos(Kit k) {
        k.place("templo_cupula", 0, 1, 12);
        k.wing(Blueprint.Wing.SACRED, -10, 0, -10, 10, 30, 10);
        for (int i = 0; i < 3; i++) {
            k.cyl(0, 0, 10 - i, 1 + i, 1 + i, "quartz_block");
        }
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).steps(-2, 2, 10, 1, 3, "quartz", "quartz_block");
        }
        for (int i = 0; i < 12; i++) { // ninguna delante de una escalinata
            double a = (i + 0.5) * Math.PI / 6;
            int x = (int) Math.round(Math.sin(a) * 7);
            int z = (int) Math.round(Math.cos(a) * 7);
            k.box(x, 4, z, x, 11, z, COLUMN);
            k.b(x, 11, z, "chiseled_quartz_block");
        }
        k.redone(-8, 4, -8, 8, 11, 8);
        k.cyl(0, 0, 8, 12, 12, "smooth_quartz");
        k.ring(0, 0, 8, 1, 13, 13, GOLD);
        k.dome(0, 0, 7.5, 13, 8, BLUE);
        k.b(0, 21, 0, "gold_block");
        k.b(0, 22, 0, "end_rod[facing=up]");
        k.ring(0, 0, 4, 1, 4, 11, MARBLE);
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).box(-1, 4, 3, 1, 7, 5, "air");
        }
        k.b(0, 4, 0, "gold_block");
        k.b(0, 5, 0, "sea_lantern");
        k.chest(1, 4, -1);
        k.person(0, 4, 2, false);
        k.person(0, 4, 5, true);
    }

    /** Basilica con gran cupula dorada sobre tambor de ventanas, medias cupulas y torres en las esquinas. */
    private static void basilica(Kit k) {
        k.place("basilica", 0, 1, 2);
        k.box(-18, 0, -36, 18, 0, 0, PAVE);
        k.box(-17, 1, -35, 17, 14, -1, MARBLE);
        k.air(-15, 1, -33, 15, 13, -3);
        k.walls(-18, 14, -36, 18, 14, 0, "smooth_quartz");
        for (int s : new int[] {-1, 1}) {
            for (int z = -31; z <= -5; z += 5) {
                k.at(s * 16, 0, z, 1).arch(0, 1, 4, 7, -1, 1, "air");
                k.box(s * 17, 4, z - 1, s * 17, 10, z + 1, "light_blue_stained_glass_pane");
                k.air(s * 17, 9, z - 1, s * 17, 10, z - 1);
                k.box(s * 17, 9, z - 1, s * 17, 10, z - 1, "smooth_quartz");
            }
        }
        // cupula central y medias cupulas
        k.box(-13, 15, -31, 13, 17, -5, MARBLE);
        k.cyl(0, -18, 12, 14, 17, "air");
        k.ring(0, -18, 13, 1.6, 18, 21, "smooth_quartz");
        for (int i = 0; i < 24; i += 1) {
            double a = i * Math.PI / 12;
            int x = (int) Math.round(Math.sin(a) * 13);
            int z = -18 + (int) Math.round(Math.cos(a) * 13);
            k.box(x, 19, z, x, 20, z, "yellow_stained_glass");
        }
        k.dome(0, -18, 13, 22, 12, GOLD);
        k.box(0, 34, -18, 0, 36, -18, "gold_block");
        k.b(0, 37, -18, "end_rod[facing=up]");
        for (int s : new int[] {-1, 1}) {
            for (int z : new int[] {-33, -3}) {
                k.box(s * 18 - 2, 1, z - 2, s * 18 + 2, 22, z + 2, MARBLE);
                k.posts(s * 18 - 2, z - 2, s * 18 + 2, z + 2, 1, 22, COLUMN);
                k.walls(s * 18 - 3, 22, z - 3, s * 18 + 3, 22, z + 3, "smooth_quartz_slab[type=bottom]");
                k.dome(s * 18, z, 2.6, 23, 4, BLUE);
                k.b(s * 18, 27, z, "gold_block");
            }
        }
        // interior: cuatro pilares, suelo con dibujo, luces
        for (int sx : new int[] {-1, 1}) {
            for (int sz : new int[] {-1, 1}) {
                k.box(sx * 11 - 1, 1, -18 + sz * 11 - 1, sx * 11 + 1, 14, -18 + sz * 11 + 1, MARBLE);
                k.box(sx * 13, 1, -18 + sz * 4, sx * 13, 13, -18 + sz * 4, COLUMN);
            }
        }
        for (int r = 12; r > 0; r -= 3) {
            k.cyl(0, -18, r, 0, 0, r % 2 == 0 ? "smooth_quartz" : BLUE);
        }
        k.cyl(0, -18, 1, 0, 0, "gold_block|yellow_concrete*2");
        k.ring(0, -18, 7, 1, 16, 16, "chain[axis=y]|air*3");
        k.ring(0, -18, 7, 1, 15, 15, "sea_lantern|smooth_quartz_slab[type=top]*3");
        k.box(-4, 1, -33, 4, 1, -30, "smooth_quartz");
        k.box(-1, 2, -32, 1, 2, -32, "quartz_block");
        k.b(0, 3, -32, "gold_block");
        k.chest(3, 2, -32);
        k.chest(-3, 2, -32);
        // portico
        for (int x = -9; x <= 9; x += 3) {
            k.box(x, 1, 1, x, 7, 1, COLUMN);
        }
        k.box(-10, 8, -1, 10, 8, 2, "quartz_block");
        k.box(-10, 9, 0, 10, 9, 1, "smooth_quartz_slab[type=bottom]");
        k.arch(0, 2, 1, 6, -2, 0, "air");
        k.arch(-6, 1, 1, 5, -2, 0, "air");
        k.arch(6, 1, 1, 5, -2, 0, "air");
        k.person(0, 1, -27, false);
        k.person(-5, 1, -14, false);
        k.person(4, 1, -12, false);
        k.person(-2, 1, 0, true);
        k.person(2, 1, 0, true);
    }

    /** Teatro en semicirculo, abierto hacia el frente. */
    private static void theatre(Kit k, int r) {
        k.place("teatro", 0, 1, -4);
        int inner = 8;
        for (int x = -r; x <= r; x++) {
            for (int z = -r - 5; z <= -5; z++) {
                double d = Math.hypot(x, z + 5);
                if (d <= r + 0.4) {
                    int h = d < inner ? 0 : 1 + (int) (d - inner) / 2;
                    boolean aisle = Math.abs(x) < 1.5 || Math.abs(Math.abs(x) + z + 5) < 1.5;
                    k.box(x, 0, z, x, h, z, d < inner ? "polished_diorite|calcite" : MARBLE);
                    if (d >= inner && (int) (d - inner) % 2 == 1 && !aisle) {
                        k.b(x, h, z, "smooth_quartz_slab[type=top]");
                    }
                    if (d > r - 1) {
                        k.box(x, h + 1, z, x, h + 1, z, "quartz_block");
                        k.b(x, h + 2, z, "diorite_wall");
                    }
                }
            }
        }
        // escena
        int s = r - 6;
        k.box(-s, 0, -4, s, 0, 0, "smooth_quartz");
        k.box(-s, 1, -3, s, 1, -1, "smooth_quartz");
        k.walls(-s, 2, 0, s, 9, 0, MARBLE);
        for (int x = -s; x <= s; x += 4) {
            k.box(x, 2, -1, x, 8, -1, COLUMN);
        }
        k.box(-s, 9, -1, s, 9, 0, "quartz_block");
        for (int x : new int[] {-s / 2 - 1, 0, s / 2 + 1}) {
            k.arch(x, 1, 2, 5, -1, 0, "air");
            k.b(x, 1, 1, "quartz_stairs[facing=north,half=bottom]");
        }
        k.person(0, 2, -2, false);
        k.person(0, 1, -8, false);
    }

    /** Portico largo de dos pisos que enmarca el agora. */
    private static void stoa(Kit k, int half) {
        k.place("portico", 0, 1, 2);
        k.box(-half, 0, -9, half, 0, 0, PAVE);
        for (int f = 0; f < 2; f++) {
            int y = f * 7;
            k.walls(-half, y + 1, -9, half, y + 6, -9, MARBLE);
            for (int x = -half; x <= half; x += 3) {
                k.box(x, y + 1, 0, x, y + 6, 0, COLUMN);
                if (x % 6 == 0) {
                    k.box(x, y + 1, -5, x, y + 6, -5, COLUMN);
                    k.b(x, y + 5, -8, "end_rod[facing=south]");
                }
            }
            for (int x : new int[] {-half, half}) {
                k.box(x, y + 1, -9, x, y + 6, -6, MARBLE);
            }
            k.box(-half - 1, y + 7, -10, half + 1, y + 7, 1, "smooth_quartz");
            if (f == 1) {
                for (int x = -half + 1; x < half; x++) {
                    k.b(x, y + 1, 0, x % 3 == 0 ? COLUMN : "diorite_wall");
                }
            }
        }
        k.gableX(-half, -9, half, 0, 15, 1, 1, "dark_prismarine", BLUE, "smooth_quartz");
        k.steps(half - 9, half - 8, -1, 1, 7, "quartz", "smooth_quartz");
        k.redone(half - 11, 1, -8, half - 6, 8, -1);
        k.air(half - 9, 7, -6, half - 8, 7, -2);
        k.person(-half + 4, 1, -3, false);
        k.person(0, 1, -3, false);
        k.person(-6, 8, -3, false);
    }

    // ------------------------------------------------------------------ esculturas

    private static void colossus(Kit k) {
        k.place("coloso", 0, 1, 10);
        for (int i = 0; i < 4; i++) {
            k.box(-8 + i, 1 + i, -8 + i, 8 - i, 1 + i, 8 - i, i == 3 ? "polished_diorite" : "quartz_block");
        }
        winged(k.at(0, 5, 0, 0), 1);
    }

    /** Angel de marmol con alas doradas y espada en alto. s = escala (1 = 38 de alto). */
    private static void winged(Kit k, double s) {
        String skin = "smooth_quartz*3|calcite";
        k.revolve(0, 0, 0, (int) (15 * s), t -> (5 - 2.4 * t) * s, skin);
        k.revolve(0, 0, (int) (15 * s), (int) (9 * s), t -> (2.6 + 1.2 * t) * s, skin);
        k.ring(0, 0, 3 * s, 1, (int) (15 * s), (int) (15 * s), "yellow_concrete");
        k.revolve(0, 0, (int) (24 * s), Math.max(1, (int) (2 * s)), t -> 1.4 * s, skin);
        k.revolve(0, 0, (int) (26 * s), (int) (6 * s), t -> 2.5 * s * Math.sqrt(Math.max(0.05, 1 - Math.pow(2 * t - 0.9, 2))), skin);
        k.ring(0, 0, 3 * s, 1, (int) (33 * s), (int) (33 * s), "yellow_concrete");
        k.limb(3.5 * s, 22 * s, 0, 7 * s, 27 * s, 2 * s, 1.1 * s, 0.9 * s, skin);
        k.limb(7 * s, 27 * s, 2 * s, 7 * s, 42 * s, 2 * s, 0.4 * s, 0.2, "iron_block|light_gray_concrete*3");
        k.limb(5.5 * s, 30 * s, 2 * s, 8.5 * s, 30 * s, 2 * s, 0.3, 0.3, "yellow_concrete");
        k.limb(-3.5 * s, 22 * s, 0, -6 * s, 16 * s, 4 * s, 1.1 * s, 0.9 * s, skin);
        k.ring2((int) (-6 * s), (int) (15 * s), (int) (5 * s), 2.6 * s, "yellow_concrete");
        for (int side : new int[] {-1, 1}) {
            for (int f = 0; f < 17; f++) {
                double a = 0.1 + f * 0.11;
                double len = (18 - f * 0.55) * s;
                double x0 = side * (2 + f * 0.1) * s;
                double y0 = (21 - f * 0.25) * s;
                k.limb(x0, y0, -3 * s, x0 + side * Math.sin(a + 0.25) * len, y0 + Math.cos(a + 0.25) * len, -4.5 * s, 1.2 * s, 0.8 * s,
                        f % 4 == 0 ? "yellow_concrete" : "smooth_quartz");
            }
        }
    }

    private static void fountain(Kit k) {
        k.take(-6, -6, 6, 6);
        k.cyl(0, 0, 6, 0, 0, "smooth_quartz");
        k.ring(0, 0, 5, 1, 1, 1, "quartz_block");
        k.cyl(0, 0, 4, 1, 1, "water[level=0]");
        k.cyl(0, 0, 4, 0, 0, "blue_concrete|light_blue_concrete");
        k.box(0, 1, 0, 0, 4, 0, COLUMN);
        k.cyl(0, 0, 2, 4, 4, "smooth_quartz");
        k.ring(0, 0, 2, 1, 5, 5, "smooth_quartz_slab[type=bottom]");
        k.box(0, 5, 0, 0, 7, 0, COLUMN);
        k.b(0, 8, 0, "gold_block");
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).b(0, 3, 2, "sea_lantern");
        }
    }

    private static void cypress(Kit k) {
        int h = 7 + k.rnd.nextInt(4);
        k.revolve(0, 0, 2, h, t -> 1.5 * Math.sin(Math.PI * Math.min(1, t * 0.75 + 0.25)), "spruce_leaves[persistent=true]");
        k.box(0, 1, 0, 0, h - 1, 0, "spruce_log[axis=y]");
        k.b(0, h + 2, 0, "spruce_leaves[persistent=true]");
    }

    // ------------------------------------------------------------------ casas

    /** Casa cubica blanca con cupula azul o azotea con pergola. */
    private static void house(Kit k, int h, int d, boolean two) {
        int back = 1 - d;
        String wall = "calcite*4|white_concrete*2|smooth_quartz";
        String trim = k.rnd.nextInt(3) == 0 ? "yellow_concrete" : "blue_concrete";
        k.box(-h, 0, back, h, 0, 0, "smooth_quartz");
        k.walls(-h, 1, back, h, 4, 0, wall);
        k.box(-h, 5, back, h, 5, 0, "smooth_quartz");
        k.b(0, 4, back / 2, "lantern[hanging=true]");
        k.door(0, 1, 0, "warped");
        k.b(-1, 1, 1, "potted_oxeye_daisy");
        k.b(1, 3, 1, trim.replace("concrete", "wall_banner") + "[facing=south]");
        for (int s : new int[] {-1, 1}) {
            k.box(s * (h - 1), 2, 0, s * (h - 1), 3, 0, "light_blue_stained_glass_pane");
            k.box(s * h, 2, back / 2, s * h, 3, back / 2, "light_blue_stained_glass_pane");
        }
        k.bed(-h + 1, 1, back + 3, "light_blue");
        k.person(0, 1, back / 2, false);
        if (!two) {
            k.walls(-h, 6, back, h, 6, 0, "smooth_quartz_slab[type=bottom]");
            if (k.rnd.nextBoolean()) {
                k.dome(0, back / 2, h - 0.6, 6, h, BLUE);
                k.b(0, 6 + h, back / 2, "gold_block");
            }
            return;
        }
        // planta alta retirada con terraza y cupula
        int f = -3;
        k.walls(-h, 6, f, h, 6, 0, "diorite_wall");
        k.walls(-h + 1, 6, back, h, 9, f, wall);
        k.box(-h + 1, 10, back, h, 10, f, "smooth_quartz");
        k.air(-h + 2, 6, back + 1, h - 1, 9, f - 1);
        k.box(1, 6, f, 1, 7, f, "air");
        k.door(1, 6, f, "warped");
        k.b(h, 8, back / 2, "light_blue_stained_glass_pane");
        k.b(1, 9, back / 2 - 1, "lantern[hanging=true]");
        for (int y = 1; y <= 5; y++) {
            k.b(h - 1, y, back + 1, "ladder[facing=south]");
        }
        double r = Math.min(h - 1, (d - 4) / 2.0) - 0.3;
        k.dome(1, back + (d - 3) / 2, r, 11, (int) Math.ceil(r + 0.5), k.rnd.nextInt(4) == 0 ? GOLD : BLUE);
        k.posts(-h + 1, -2, h - 1, -1, 6, 8, "stripped_birch_log[axis=y]");
        k.box(-h, 9, -2, h, 9, -1, "birch_slab[type=bottom]|air|flowering_azalea_leaves[persistent=true]");
        if (k.rnd.nextInt(5) == 0) {
            k.chest(0, 1, back + 1);
        }
    }

    /** Villa con patio de columnas y estanque. */
    private static void villa(Kit k) {
        k.box(-9, 0, -19, 9, 0, 0, PAVE);
        k.walls(-9, 1, -19, 9, 5, 0, MARBLE);
        k.walls(-5, 1, -15, 5, 5, -4, "air");
        for (int x = -5; x <= 5; x += 5) {
            for (int z : new int[] {-15, -4}) {
                k.box(x, 1, z, x, 5, z, COLUMN);
            }
        }
        for (int z : new int[] {-11, -8}) {
            k.box(-5, 1, z, -5, 5, z, COLUMN);
            k.box(5, 1, z, 5, 5, z, COLUMN);
        }
        // techo en anillo con patio abierto
        for (int i = 0; i < 3; i++) {
            k.walls(-10 + i, 6 + i, -20 + i, 10 - i, 6 + i, 1 - i, BLUE);
            k.walls(-4 - i, 6 + i, -14 - i, 4 + i, 6 + i, -5 + i, BLUE);
        }
        k.walls(-7, 8, -17, 7, 8, -2, "gold_block|yellow_concrete*20");
        k.walls(-9, 6, -19, 9, 6, 0, MARBLE);
        k.box(-3, 0, -12, 3, 0, -7, "smooth_quartz");
        k.box(-2, 0, -11, 2, 0, -8, "water[level=0]");
        k.box(-2, -1, -11, 2, -1, -8, "light_blue_concrete");
        k.arch(0, 1, 1, 4, 0, 0, "air");
        for (int s : new int[] {-1, 1}) {
            k.box(s * 5, 1, 1, s * 5, 5, 1, COLUMN);
            k.box(s * 3, 2, 0, s * 3, 3, 0, "light_blue_stained_glass_pane");
            for (int z : new int[] {-15, -10, -5}) {
                k.box(s * 9, 2, z, s * 9, 3, z, "light_blue_stained_glass_pane");
                k.b(s * 8, 4, z, "end_rod[facing=" + (s < 0 ? "east" : "west") + "]");
            }
        }
        k.bed(-7, 1, -17, "white");
        k.bed(7, 1, -17, "yellow");
        k.chest(0, 1, -18);
        k.b(-4, 1, -13, "flowering_azalea");
        k.b(4, 1, -13, "flowering_azalea");
        k.person(0, 1, -3, false);
        k.person(-6, 1, -10, false);
    }
}
