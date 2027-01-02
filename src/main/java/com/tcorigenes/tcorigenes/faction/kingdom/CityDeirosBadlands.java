// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Deiros I, badlands: ciudad mesoamericana. Piramides escalonadas, palacio con torre, juego de pelota, cenote y calzadas blancas. */
final class CityDeirosBadlands {
    private static final String RED = "smooth_red_sandstone*4|cut_red_sandstone*2|red_sandstone";
    private static final String CREAM = "smooth_sandstone*4|cut_sandstone";
    private static final String PAINT = "red_terracotta*3|red_concrete";
    private static final String JADE = "warped_planks|cyan_terracotta|waxed_oxidized_cut_copper*2";
    private static final String SACBE = "smooth_sandstone*4|calcite*2|cut_sandstone";
    private static final String THATCH = "hay_block[axis=x]";

    private CityDeirosBadlands() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        if (size == 1) {
            k.shape(1, 0, 2, -34, -80, 34, -80, 40, -54, 72, -52, 76, -10, 80, 24, 62, 46, 58, 72, 16, 80, -16, 80, -40, 70, -78, 62, -80, -4, -58, -20, -60, -58, -40, -58);
        } else {
            k.shape(radius / 112.0, 8, 2, -46, -112, 46, -112, 56, -84, 98, -90, 110, -48, 88, -32, 112, -26, 112, 32, 92, 52, 100, 94, 62, 108, 22, 112, -22, 112,
                    -66, 106, -74, 84, -112, 62, -112, -12, -88, -26, -112, -48, -96, -90, -56, -84);
        }
        k.ground(radius, "natural");
        if (size == 2) {
            Kit great = k.at(0, 0, -62, 0).take(-38, -38, 38, 38);
            Kit steep = k.at(44, 0, 4, 1).take(-18, -58, 18, 2);
            Kit palace = k.at(-44, 0, 4, 3).take(-24, -44, 24, 3);
            Kit court = k.at(-34, 0, 68, 1).take(-13, -28, 13, 28);
            Kit warriors = k.at(38, 0, 46, 2).take(-23, -38, 23, 2);
            Kit cenote = k.at(76, 0, -58, 0);
            cenote.takeDisc(13);
            k.plaza(-36, -20, 36, 36, SACBE);
            k.path(0, 36, 0, 116, 3.5, SACBE);
            k.path(-104, -34, -40, -34, 2.2, SACBE);
            k.path(40, -34, 104, -34, 2.2, SACBE);
            k.path(-104, 40, 104, 40, 2.2, SACBE);
            k.path(-40, -34, -36, -18, 2.2, SACBE);
            k.path(40, -34, 36, -18, 2.2, SACBE);
            k.path(-60, -84, -60, -34, 1.8, SACBE);
            k.path(58, -84, 58, -34, 1.8, SACBE);
            k.path(-70, 40, -70, 78, 1.8, SACBE);
            k.path(68, 40, 68, 80, 1.8, SACBE);
            k.path(0, 92, 48, 92, 1.8, SACBE);
            k.path(0, 92, -48, 92, 1.8, SACBE);
            k.path(-96, -34, -96, 40, 1.8, SACBE);
            pyramid(great, 33, 8);
            steepTemple(steep, 7);
            palace(palace);
            ballCourt(court);
            warriors(warriors);
            cenote(cenote, 10);
            skullRack(k.at(-22, 0, 24, 0).take(-9, -4, 9, 4));
            altar(k.at(22, 0, 24, 0).take(-5, -5, 5, 5));
            for (int x = -28; x <= 28; x += 8) {
                if (Math.abs(x) > 6) {
                    stela(k.at(x, 0, -14, 0).take(-1, -1, 1, 1));
                }
            }
            for (int s : new int[] {-1, 1}) {
                gate(k.at(0, 0, 104, 0), s);
            }
            k.fillStreets(108, 3, 2, SACBE, new Lot(9, 20, 5, CityDeirosBadlands::nobles), new Lot(5, 9, 14, c -> hut(c, 5, 9, true)),
                    new Lot(4, 7, 16, c -> hut(c, 4, 7, false)), new Lot(3, 6, 14, c -> hut(c, 3, 6, false)));
        } else if (size == 1) {
            Kit steep = k.at(0, 0, -12, 0).take(-18, -54, 18, 2);
            Kit court = k.at(-40, 0, 38, 1).take(-13, -28, 13, 28);
            Kit cenote = k.at(44, 0, -30, 0);
            cenote.takeDisc(12);
            k.plaza(-20, -10, 20, 20, SACBE);
            k.path(0, 20, 0, 84, 2.6, SACBE);
            k.path(-74, 14, 74, 14, 2, SACBE);
            k.path(-40, -44, -40, 14, 1.8, SACBE);
            k.path(44, -16, 44, 56, 1.8, SACBE);
            k.path(0, 60, 44, 56, 1.8, SACBE);
            steepTemple(steep, 6);
            ballCourt(court);
            cenote(cenote, 9);
            skullRack(k.at(-11, 0, 4, 0).take(-9, -4, 9, 4));
            altar(k.at(11, 0, 4, 0).take(-5, -5, 5, 5));
            k.fillStreets(74, 3, 2, SACBE, new Lot(9, 20, 3, CityDeirosBadlands::nobles), new Lot(5, 9, 8, c -> hut(c, 5, 9, true)),
                    new Lot(4, 7, 10, c -> hut(c, 4, 7, false)));
        } else {
            Kit small = k.at(0, 0, -22, 0).take(-17, -17, 17, 17);
            k.plaza(-10, -3, 10, 12, SACBE);
            k.path(0, 10, 0, 50, 2, SACBE);
            k.path(-42, 8, 42, 8, 1.8, SACBE);
            pyramid(small, 12, 3);
            altar(k.at(-5, 0, 5, 0).take(-4, -4, 4, 4));
            k.fillStreets(43, 3, 2, SACBE, new Lot(5, 9, 4, c -> hut(c, 5, 9, true)), new Lot(4, 7, 6, c -> hut(c, 4, 7, false)));
        }
        trim(k, size);
        k.crowd(radius - 8, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 4, 5, 3 + size * 3, CityDeirosBadlands::milpa);
        k.scatter(radius - 4, 2, 8 + size * 10, c -> {
            c.b(0, 0, 0, "red_sand");
            c.box(0, 1, 0, 0, 1 + c.rnd.nextInt(3), 0, "cactus");
        });
        k.scatter(radius - 4, 3, 5 + size * 7, CityDeirosBadlands::acacia);
        k.streetLights(radius - 3, 11, c -> {
            c.b(0, 1, 0, "cut_sandstone");
            c.b(0, 2, 0, "red_sandstone_wall");
            c.b(0, 3, 0, "chiseled_red_sandstone");
            c.b(0, 4, 0, "campfire[lit=true]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(SACBE, null, false, 2, 0, null,
                List.of(new Landmark(17, k -> pyramid(k, 12, 3)), new Landmark(12, k -> cenote(k, 9)), new Landmark(5, CityDeirosBadlands::altar)),
                new Lot[] {new Lot(9, 20, n / 3, CityDeirosBadlands::nobles), new Lot(5, 9, n * 2, c -> hut(c, 5, 9, true)), new Lot(4, 7, n * 2, c -> hut(c, 4, 7, false)),
                        new Lot(3, 6, n * 2, c -> hut(c, 3, 6, false))},
                (k, count) -> k.scatter(k.bp.radius - 4, 5, count, CityDeirosBadlands::milpa), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ piramides

    /** Un cuerpo de la piramide: talud rojo, tablero con marco claro y grecas. */
    private static void terrace(Kit k, int hx, int hz, int y, int h) {
        k.box(-hx, y, -hz, hx, y + h - 1, hz, RED);
        for (int x = -hx; x <= hx; x++) {
            for (int z : new int[] {-hz, hz}) {
                k.b(x, y + h - 1, z, "smooth_sandstone");
                if (h > 2 && Math.floorMod(x, 4) < 2) {
                    k.b(x, y + 1, z, Math.floorMod(x, 8) < 4 ? PAINT : JADE);
                }
            }
        }
        for (int z = -hz; z <= hz; z++) {
            for (int x : new int[] {-hx, hx}) {
                k.b(x, y + h - 1, z, "smooth_sandstone");
                if (h > 2 && Math.floorMod(z, 4) < 2) {
                    k.b(x, y + 1, z, Math.floorMod(z, 8) < 4 ? PAINT : JADE);
                }
            }
        }
    }

    /** Escalinata con alfardas y cabezas de serpiente; z = primer escalon, sube h. */
    private static void stairway(Kit k, int half, int z, int h) {
        k.steps(-half, half, z, 1, h, "sandstone", "smooth_sandstone");
        for (int s : new int[] {-1, 1}) {
            for (int i = 0; i < h; i++) {
                k.box(s * (half + 1), 1, z - i, s * (half + 1), 2 + i, z - i, i % 6 < 3 ? RED : CREAM);
            }
            serpent(k.at(s * (half + 1), 0, z + 1, 0));
        }
    }

    private static void serpent(Kit k) {
        k.box(-1, 1, 0, 1, 2, 3, JADE);
        k.box(-1, 3, 0, 1, 3, 2, "waxed_oxidized_cut_copper");
        k.box(0, 1, 3, 0, 1, 4, "red_concrete");
        k.b(-1, 3, 2, "yellow_concrete");
        k.b(1, 3, 2, "yellow_concrete");
        k.b(-1, 2, 4, "sandstone_wall");
        k.b(1, 2, 4, "sandstone_wall");
        k.box(0, 4, 0, 0, 5, 0, PAINT);
    }

    private static void pyramid(Kit k, int half, int terraces) {
        k.place("piramide", 0, 1, half + 5);
        k.wing(Blueprint.Wing.SACRED, -half, 0, -half, half, 60, half);
        int h = terraces * 3;
        int top = half - terraces * 3;
        for (int t = 0; t < terraces; t++) {
            terrace(k, half - t * 3, half - t * 3, 1 + t * 3, 3);
        }
        int w = terraces > 4 ? 4 : 2;
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            stairway(s, w, half + 3, h);
            s.box(-w, h, top, w, h, half + 3 - h, "smooth_sandstone");
        }
        // templo de arriba
        int e = Math.min(top - 1, 7);
        if (e >= 4) {
            k.box(-e, h + 1, -e, e, h + 1, e, CREAM);
            k.walls(-e + 1, h + 2, -e + 1, e - 1, h + 6, e - 1, CREAM);
            k.box(-e, h + 7, -e, e, h + 8, e, RED);
            k.walls(-e, h + 7, -e, e, h + 7, e, "smooth_sandstone");
            k.box(-e + 1, h + 9, -e + 1, e - 1, h + 9, e - 1, "smooth_sandstone");
            for (int d = 0; d < 4; d++) {
                Kit s = k.at(0, 0, 0, d);
                s.box(-1, h + 2, e - 1, 1, h + 5, e - 1, "air");
                s.box(-1, h + 1, e, 1, h + 1, e, "sandstone_stairs[facing=north,half=bottom]");
                s.box(-e + 2, h + 6, e - 1, e - 2, h + 6, e - 1, PAINT);
                s.box(-1, h + 8, e, 1, h + 8, e, JADE);
                s.b(0, h + 8, e, "gold_block");
            }
            comb(k, e - 2, h + 10, 6, 0);
            k.b(0, h + 2, 0, "chiseled_red_sandstone");
            k.b(0, h + 3, 0, "campfire[lit=true]");
            k.chest(2, h + 2, -2);
            k.person(-2, h + 2, 2, false);
            k.person(2, h + 2, 3, true);
        }
        if (half >= 12 && terraces < 6) {
            // camaras bajo la piramide: se entra por un costado de la escalinata
            k.suite(-half + 4, half - 4, -half + 4, half - 4, 1, 4, w + 4, half + 3, 8, "smooth_sandstone", "acacia");
        }
        if (terraces < 6) {
            k.chest(e - 2, h + (e >= 4 ? 2 : 1), 0);
            return;
        }
        k.suite(9, half - 4, -half + 5, half - 5, 1, 5, 17, half + 3, 8, "smooth_sandstone", "acacia");
        k.at(0, 0, 0, 2).suite(9, half - 4, -half + 5, half - 5, 1, 5, 17, half + 3, 8, "smooth_sandstone", "acacia");
        // tunel norte hasta la camara funeraria
        k.box(-1, 1, -half - 3, 1, 3, -6, "air");
        k.box(-1, 0, -half - 3, 1, 0, -6, "smooth_sandstone");
        for (int z = -half; z < -6; z += 6) {
            k.b(-1, 3, z, "wall_torch[facing=east]");
        }
        k.box(-7, 0, -6, 7, 0, 7, "smooth_sandstone|red_terracotta");
        k.air(-7, 1, -6, 7, 6, 7);
        for (int x : new int[] {-5, 5}) {
            for (int z : new int[] {-4, 1, 6}) {
                k.box(x, 1, z, x, 6, z, "chiseled_red_sandstone|cut_red_sandstone*3");
                k.b(x, 4, z - 1, "wall_torch[facing=north]");
            }
        }
        k.box(-1, 1, 1, 1, 1, 4, JADE);
        k.box(-1, 2, 1, 1, 2, 4, "smooth_red_sandstone_slab[type=bottom]");
        k.b(0, 3, 4, "gold_block");
        k.b(0, 2, 4, "red_concrete");
        k.chest(-3, 1, 6);
        k.chest(3, 1, 6);
        k.box(-4, 1, 7, 4, 1, 7, "skeleton_skull[rotation=0]|bone_block[axis=y]*2|decorated_pot[facing=north]");
        k.person(2, 1, -4, true);
    }

    /** Cresteria calada sobre el templo. */
    private static void comb(Kit k, int half, int y, int h, int z) {
        for (int i = 0; i < h; i++) {
            int e = Math.max(1, half - i / 2);
            for (int x = -e; x <= e; x++) {
                boolean hole = i % 3 == 1 && Math.floorMod(x, 2) == 1 && Math.abs(x) < e;
                if (!hole) {
                    k.b(x, y + i, z, i % 3 == 2 ? JADE : CREAM);
                    k.b(x, y + i, z - 1, CREAM);
                }
            }
        }
        k.b(0, y + h, z, "gold_block");
    }

    /** Templo empinado al estilo de Tikal: frente en z=0, una sola escalinata y cresteria alta. */
    private static void steepTemple(Kit k, int bodies) {
        k.place("templo_alto", 0, 1, 2);
        k.wing(Blueprint.Wing.SACRED, -18, 0, -58, 18, 80, 2);
        int h = bodies * 4;
        int cz = -h - 10;
        for (int t = 0; t < bodies; t++) {
            terrace(k.at(0, 0, cz, 0), 8 + (bodies - t), 8 + (bodies - t), 1 + t * 4, 4);
        }
        // salas en el basamento: se entra por atras
        k.at(0, 0, cz, 2).suite(-10, 10, -10, 10, 1, 4, 0, 8 + bodies + 3, 9, "smooth_sandstone", "acacia");
        stairway(k, 3, -1, h);
        k.box(-3, h, cz + 8, 3, h, -1 - h, "smooth_sandstone");
        Kit t = k.at(0, h, cz, 0);
        t.box(-7, 1, -7, 7, 1, 6, CREAM);
        t.box(-6, 2, -6, 6, 7, 4, CREAM);
        t.air(-4, 2, -4, 4, 6, 3);
        t.box(-4, 2, -1, 4, 6, -1, CREAM);
        t.box(-1, 2, -1, 1, 5, -1, "air");
        t.box(-1, 2, 3, 1, 5, 4, "air");
        t.box(-5, 6, 5, 5, 6, 5, PAINT);
        t.box(-7, 8, -7, 7, 9, 5, RED);
        t.walls(-7, 9, -7, 7, 9, 5, "smooth_sandstone");
        t.box(-5, 8, 6, 5, 8, 6, JADE);
        t.b(0, 8, 6, "gold_block");
        t.box(-1, 1, 6, 1, 1, 6, "sandstone_stairs[facing=north,half=bottom]");
        comb(t, 6, 10, 11, -2);
        t.b(0, 2, -3, "chiseled_red_sandstone");
        t.b(0, 3, -3, "gold_block");
        t.chest(2, 2, -4);
        t.b(-3, 4, -2, "wall_torch[facing=north]");
        t.b(3, 4, 0, "wall_torch[facing=south]");
        t.person(0, 2, 1, false);
        t.person(3, 2, 2, true);
    }

    // ------------------------------------------------------------------ edificios publicos

    /** Palacio sobre plataforma: cuatro galerias alrededor de un patio y torre de cuatro pisos. */
    private static void palace(Kit k) {
        k.wing(Blueprint.Wing.ROYAL, -24, 0, -44, 24, 40, 3);
        terrace(k.at(0, 0, -21, 0), 22, 19, 1, 4);
        stairway(k, 6, 1, 4);
        k.suite(-19, -4, -37, -5, 1, 3, -11, 0, 9, "smooth_sandstone", "acacia");
        k.suite(4, 19, -37, -5, 1, 3, 11, 0, 9, "smooth_sandstone", "acacia");
        k.redone(-22, 4, -41, 22, 9, 2);
        gallery(k.at(0, 4, -4, 0), 20, 7);
        gallery(k.at(0, 4, -39, 2).at(0, 0, 0, 0), 20, 7);
        gallery(k.at(-21, 4, -21, 1).at(0, 0, 0, 0), 8, 7);
        gallery(k.at(21, 4, -21, 3).at(0, 0, 0, 0), 8, 7);
        k.box(-1, 5, -11, 1, 7, -4, "air");
        k.box(-12, 4, -30, 12, 4, -12, SACBE);
        Kit t = k.at(6, 4, -21, 0);
        for (int f = 0; f < 4; f++) {
            int y = 1 + f * 6;
            t.walls(-4, y, -4, 4, y + 4, 4, CREAM);
            t.air(-3, y, -3, 3, y + 4, 3);
            t.box(-5, y + 5, -5, 5, y + 5, 5, f == 3 ? RED : "smooth_sandstone");
            for (int d = 0; d < 4; d++) {
                t.at(0, 0, 0, d).box(-1, y, 4, 1, y + 3, 4, "air");
                t.at(0, 0, 0, d).box(-3, y + 4, 4, 3, y + 4, 4, PAINT);
            }
            for (int i = y; i <= y + 5 && f < 3; i++) {
                t.b(-3, i, -3, "ladder[facing=south]");
                t.b(-3, i, -4, CREAM);
            }
            t.b(2, y + 4, -2, "lantern[hanging=true]");
        }
        for (int i = 0; i < 4; i++) {
            t.box(-4 + i, 25 + i, -4 + i, 4 - i, 25 + i, 4 - i, i % 2 == 0 ? RED : "smooth_sandstone");
        }
        t.b(0, 29, 0, "gold_block");
        t.chest(2, 19, 2);
        t.person(0, 19, 0, true);
        k.b(-7, 5, -21, "chiseled_red_sandstone");
        k.b(-7, 6, -21, "campfire[lit=true]");
        k.person(-9, 5, -18, false);
        k.person(-4, 5, -26, false);
        k.person(-8, 5, -3, true);
        k.person(8, 5, -3, true);
    }

    /** Galeria larga de pared cerrada, con una entrada en el medio y otra a cada lado si da el largo, y techo de mansarda pintado. */
    private static void gallery(Kit k, int half, int d) {
        int back = 1 - d;
        k.walls(-half, 1, back, half, 5, 0, CREAM);
        k.air(-half + 1, 1, back + 1, half - 1, 5, -1);
        k.box(-half, 5, 0, half, 5, 0, PAINT);
        for (int x : half > 12 ? new int[] {-12, 0, 12} : new int[] {0}) {
            k.box(x - 1, 1, 0, x + 1, 3, 0, "air");
            for (int s : new int[] {-1, 1}) {
                k.box(x + s * 2, 1, 1, x + s * 2, 4, 1, "chiseled_sandstone|cut_sandstone*2");
                k.b(x + s * 2, 4, -1, "wall_torch[facing=north]");
            }
            k.box(x - 1, 4, 1, x + 1, 4, 1, JADE);
        }
        for (int i = 0; i < 3; i++) {
            k.box(-half - 1 + i, 6 + i, back - 1 + i, half + 1 - i, 6 + i, 1 - i, i == 0 ? "smooth_sandstone" : RED);
        }
        for (int x = -half + 2; x <= half - 2; x += 4) {
            k.box(x, 9, back + 3, x + 1, 11, back + 3, x % 8 == 0 ? JADE : CREAM);
        }
        k.person(half / 2, 1, back / 2, false);
    }

    /** Juego de pelota en forma de I, con aros de piedra y gradas. Centrado en el origen, largo en z. */
    private static void ballCourt(Kit k) {
        k.place("juego_pelota", 0, 1, 0);
        k.box(-11, 0, -26, 11, 0, 26, SACBE);
        k.box(-3, 0, -18, 3, 0, 18, "orange_terracotta*3|smooth_red_sandstone");
        for (int s : new int[] {-1, 1}) {
            for (int i = 0; i < 3; i++) {
                k.box(Math.min(s * (4 + i), s * 11), 1 + i, -18, Math.max(s * (4 + i), s * 11), 1 + i, 18, RED);
                for (int z = -18; z <= 18; z++) {
                    k.b(s * (4 + i), 1 + i, z, "red_sandstone_stairs[facing=" + (s > 0 ? "east" : "west") + ",half=bottom]");
                }
            }
            k.box(Math.min(s * 7, s * 11), 4, -18, Math.max(s * 7, s * 11), 7, 18, RED);
            k.box(s * 7, 7, -18, s * 7, 7, 18, "smooth_sandstone");
            for (int z = -16; z <= 16; z += 4) {
                k.b(s * 7, 5, z, z % 8 == 0 ? JADE : PAINT);
            }
            // aro
            Kit ring = k.at(s * 6, 0, 0, s > 0 ? 1 : 3);
            ring.b(0, 5, 0, "smooth_sandstone");
            ring.b(0, 7, 0, "smooth_sandstone");
            for (int y = 5; y <= 7; y++) {
                k.b(s * 6, y, -1, "smooth_sandstone");
                k.b(s * 6, y, 1, "smooth_sandstone");
            }
            k.b(s * 6, 6, 0, "air");
            for (int i = 0; i < 3; i++) {
                k.box(Math.min(s * (9 + i), s * 11), 8 + i, -18, Math.max(s * (9 + i), s * 11), 8 + i, 18, "smooth_sandstone");
            }
            k.box(Math.min(s * 11, s * 12), 1, -18, Math.max(s * 11, s * 12), 10, 18, RED);
            // por afuera: columnas cada seis, guarda de colores entre una y otra, zocalo y cornisa
            String in = s > 0 ? "west" : "east";
            for (int z = -18; z <= 18; z++) {
                int step = Math.floorMod(z, 6);
                k.b(s * 12, 3, z, "smooth_sandstone");
                k.b(s * 12, 8, z, "smooth_sandstone");
                k.box(s * 12, 5, z, s * 12, 6, z, step == 3 ? JADE : step == 2 || step == 4 ? PAINT : CREAM);
                k.b(s * 13, 10, z, "smooth_sandstone_stairs[facing=" + in + ",half=top]");
                if (step == 0) {
                    k.box(s * 13, 1, z, s * 13, 9, z, CREAM);
                    k.b(s * 13, 1, z, "chiseled_red_sandstone");
                    k.b(s * 13, 9, z, "chiseled_red_sandstone");
                }
            }
            k.redone(s * 12, 1, -18, s * 13, 10, 18);
            // muros de los extremos y templete
            k.box(-12, 1, s * 27, 12, 3, s * 27, RED);
            k.box(s * 12, 1, Math.min(s * 19, s * 27), s * 12, 3, Math.max(s * 19, s * 27), RED);
            k.box(-s * 12, 1, Math.min(s * 19, s * 27), -s * 12, 3, Math.max(s * 19, s * 27), RED);
            k.box(-1, 1, s * 27, 1, 3, s * 27, "air");
            for (int x = -12; x <= 12; x += 4) {
                if (x != 0) {
                    k.box(x, 1, s * 28, x, 3, s * 28, CREAM);
                    k.b(x, 4, s * 27, "chiseled_red_sandstone");
                    k.b(x, 4, s * 28, "smooth_sandstone_slab[type=bottom]");
                }
            }
            k.redone(-12, 1, s * 27, 12, 4, s * 28);
            for (int x : new int[] {-10, 10}) {
                k.b(x, 1, s * 25, "chiseled_red_sandstone");
                k.b(x, 2, s * 25, "campfire[lit=true]");
            }
            k.person(s * 2, 1, s * 8, false);
            k.person(-s, 1, s * 5, false);
            k.person(s * 9, 9, s * 6, false);
        }
    }

    /** Templo de los guerreros: escalinata, atlantes gigantes y sala de las mil columnas. */
    private static void warriors(Kit k) {
        k.place("templo_guerreros", 0, 1, 2);
        k.wing(Blueprint.Wing.MILITARY, -23, 0, -38, 23, 20, 2);
        k.box(-22, 0, -37, 22, 0, 0, SACBE);
        for (int x = -20; x <= 20; x += 5) {
            for (int z = -2; z >= -12; z -= 5) {
                if (x == 0) {
                    continue; // el medio queda libre: es el paso a la escalinata
                }
                k.box(x, 1, z, x, 6, z, x % 10 == 0 ? RED : CREAM);
                k.b(x, 3, z, PAINT);
                k.b(x, 7, z, "smooth_sandstone");
            }
        }
        for (int z = -2; z >= -12; z -= 5) {
            k.box(-20, 8, z, 20, 8, z, "stripped_acacia_log[axis=x]");
        }
        for (int x = -20; x <= 20; x += 2) {
            k.box(x, 9, -13, x, 9, -1, "acacia_slab[type=bottom]");
        }
        terrace(k.at(0, 0, -27, 0), 17, 10, 1, 4);
        terrace(k.at(0, 0, -27, 0), 14, 8, 5, 3);
        stairway(k, 3, -12, 7);
        k.box(-3, 7, -20, 3, 7, -18, "smooth_sandstone");
        for (int x : new int[] {-9, -4, 4, 9}) {
            atlante(k.at(x, 7, -24, 0));
        }
        k.b(0, 8, -28, "chiseled_red_sandstone");
        k.b(0, 9, -28, "gold_block");
        k.box(-2, 8, -32, 2, 11, -32, PAINT);
        k.chest(-1, 8, -31);
        k.chest(1, 8, -31);
        k.person(0, 8, -22, true);
        k.person(-7, 1, -4, true);
        k.person(8, 1, -8, true);
    }

    /** Guerrero de piedra de 9 bloques. */
    private static void atlante(Kit k) {
        k.box(-1, 1, -1, 1, 1, 1, CREAM);
        k.box(-1, 2, 0, -1, 4, 0, RED);
        k.box(1, 2, 0, 1, 4, 0, RED);
        k.box(-1, 5, -1, 1, 7, 0, RED);
        k.box(-1, 6, 1, 1, 6, 1, JADE);
        k.box(-2, 5, 0, -2, 7, 0, CREAM);
        k.box(2, 5, 0, 2, 7, 0, CREAM);
        k.box(-1, 8, -1, 1, 9, 0, CREAM);
        k.b(0, 8, 1, PAINT);
        k.box(-1, 10, -1, 1, 11, -1, JADE);
        k.box(-1, 10, 0, 1, 10, 0, "gold_block|yellow_concrete*4");
    }

    private static void skullRack(Kit k) {
        k.box(-8, 1, -3, 8, 2, 3, RED);
        k.walls(-8, 2, -3, 8, 2, 3, "smooth_sandstone");
        for (int x = -8; x <= 8; x += 2) {
            k.b(x, 1, 3, "bone_block[axis=z]");
            k.b(x, 1, -3, "bone_block[axis=z]");
        }
        for (int x = -7; x <= 7; x += 7) {
            k.box(x, 3, 0, x, 7, 0, "stripped_acacia_log[axis=y]");
        }
        for (int y : new int[] {4, 6}) {
            k.box(-6, y - 1, 0, 6, y - 1, 0, "acacia_fence");
            for (int x = -6; x <= 6; x += 2) {
                if (x != 0) {
                    k.b(x, y, 0, "skeleton_skull[rotation=0]");
                }
            }
        }
    }

    private static void altar(Kit k) {
        k.cyl(0, 0, 4, 1, 1, CREAM);
        k.cyl(0, 0, 3, 2, 2, RED);
        k.cyl(0, 0, 1, 3, 3, JADE);
        k.b(0, 4, 0, "campfire[lit=true]");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            for (int x = -1; x <= 1; x++) {
                s.b(x, 1, 4, "sandstone_stairs[facing=north,half=bottom]");
                s.b(x, 2, 3, "red_sandstone_stairs[facing=north,half=bottom]");
            }
            s.b(1, 3, 1, "red_sandstone_wall");
            s.b(1, 4, 1, "gold_block");
            s.b(1, 5, 1, "orange_candle[candles=3,lit=true]");
            s.box(3, 2, 3, 3, 3, 3, "cut_red_sandstone");
            s.b(3, 4, 3, "shroomlight");
            s.b(2, 3, 0, "decorated_pot[facing=south]");
        }
    }

    private static void stela(Kit k) {
        k.box(-1, 1, 0, 1, 1, 0, CREAM);
        k.box(0, 2, 0, 0, 5, 0, "chiseled_red_sandstone|cut_red_sandstone");
        k.b(0, 4, 0, "chiseled_sandstone");
        k.b(0, 6, 0, "smooth_red_sandstone_slab[type=bottom]");
    }

    /** Porton de la calzada: dos torreones con cabezas de serpiente. */
    private static void gate(Kit k, int s) {
        Kit t = k.at(s * 9, 0, 0, 0);
        terrace(t, 4, 4, 1, 4);
        terrace(t, 3, 3, 5, 4);
        t.box(-2, 9, -2, 2, 12, 2, CREAM);
        t.box(-3, 13, -3, 3, 13, 3, RED);
        t.b(0, 14, 0, "campfire[lit=true]");
        serpent(t.at(0, 0, 5, 0));
        t.watch(-s * 5, 1, 2);
        t.take(-5, -5, 5, 10);
    }

    /** Pozo natural de agua con terraza, enredaderas y escalera. */
    private static void cenote(Kit k, int r) {
        k.place("cenote", 0, 1, r + 4);
        k.ring(0, 0, r + 2, 3, 0, 0, CREAM);
        k.ring(0, 0, r + 1, 1.5, -13, 0, "smooth_red_sandstone*3|orange_terracotta*2|terracotta*2|yellow_terracotta");
        k.cyl(0, 0, r, -14, -14, "clay|gravel");
        k.cyl(0, 0, r, -13, -8, "water[level=0]");
        k.cyl(0, 0, r, -7, 0, "air");
        k.ring(0, 0, r, 3, -8, -8, "moss_block|smooth_red_sandstone*2");
        for (int d = 0; d < 4; d++) {
            for (int x = -4; x <= 4; x += 2) {
                Kit s = k.at(0, 0, 0, d);
                int len = 2 + k.rnd.nextInt(4);
                for (int i = 0; i < len; i++) {
                    if (s.empty(x, -1 - i, r) && !s.empty(x, -1 - i, r + 1)) {
                        s.b(x, -1 - i, r, "vine[south=true]");
                    }
                }
            }
        }
        for (int y = -8; y <= 0; y++) {
            k.b(0, y, -r, "ladder[facing=south]");
            k.b(0, y, -r - 1, "smooth_red_sandstone");
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.4;
            int x = (int) Math.round(Math.cos(a) * (r + 2));
            int z = (int) Math.round(Math.sin(a) * (r + 2));
            k.box(x, 1, z, x, 2, z, i % 2 == 0 ? "red_sandstone_wall" : "smooth_sandstone");
            if (i % 2 == 0) {
                k.b(x, 3, z, "lantern[hanging=false]");
            }
        }
        k.person(0, 1, r + 1, false);
    }

    // ------------------------------------------------------------------ casas

    /** Choza de adobe con techo de paja empinado sobre plataforma baja. */
    private static void hut(Kit k, int h, int d, boolean good) {
        int back = 1 - d;
        int y = good ? 2 : 1;
        k.box(-h, 0, back, h, y - 1, 0, good ? CREAM : "packed_mud");
        if (good) {
            k.b(0, 1, 1, "sandstone_stairs[facing=north,half=bottom]");
        }
        String wall = good ? CREAM : k.rnd.nextBoolean() ? "packed_mud*3|mud_bricks" : "orange_terracotta*3|terracotta";
        k.walls(-h + 1, y, back + 1, h - 1, y + 3, good ? 0 : -1, wall);
        int front = good ? 0 : -1;
        k.box(-h + 1, y + 3, front, h - 1, y + 3, front, good ? PAINT : "stripped_acacia_log[axis=x]");
        k.gableX(-h + 1, back + 1, h - 1, front, y + 4, 1, 1 + k.rnd.nextInt(2), null, THATCH, good ? CREAM : "stripped_acacia_log[axis=y]");
        k.posts(-h + 1, back + 1, h - 1, front, y, y + 3, good ? RED : "stripped_acacia_log[axis=y]");
        k.box(0, y, front, 0, y + 1, front, "air");
        k.door(0, y, front, "acacia");
        for (int s : new int[] {-1, 1}) {
            k.b(s * (h - 1), y + 1, back / 2, "air");
        }
        k.bed(-h + 2, y, back + 3, "orange");
        k.b(0, y + 3, back / 2, "lantern[hanging=true]");
        k.b(0, y + 4, back / 2, "stripped_acacia_log[axis=x]");
        k.person(0, y, back / 2, false);
        if (good && k.rnd.nextInt(4) == 0) {
            k.chest(h - 2, y, back + 2);
        }
    }

    /** Casa de nobles: tres pabellones alrededor de un patio elevado. */
    private static void nobles(Kit k) {
        terrace(k.at(0, 0, -10, 0), 9, 9, 1, 2);
        k.box(-8, 2, -18, 8, 2, -2, SACBE);
        k.steps(-2, 2, 0, 1, 2, "sandstone", "smooth_sandstone");
        pavilion(k.at(0, 2, -13, 0), 7);
        pavilion(k.at(-4, 2, -7, 3), 3);
        pavilion(k.at(4, 2, -7, 1), 3);
        k.b(0, 3, -9, "chiseled_red_sandstone");
        k.b(0, 4, -9, "campfire[lit=true]");
        k.person(0, 3, -5, false);
    }

    private static void pavilion(Kit k, int h) {
        k.walls(-h, 1, -4, h, 4, 0, CREAM);
        k.box(-h, 4, 0, h, 4, 0, PAINT);
        k.box(-1, 1, 0, 1, 3, 0, "air");
        k.box(-h - 1, 5, -5, h + 1, 5, 1, "smooth_sandstone");
        k.box(-h, 6, -4, h, 7, 0, RED);
        k.box(-h, 8, -4, h, 8, 0, "smooth_sandstone");
        for (int x = -h + 1; x < h; x += 3) {
            k.b(x, 6, 0, JADE);
        }
        k.b(h - 1, 4, -2, "lantern[hanging=true]");
        if (h > 4) {
            k.bed(-3, 1, -2, "red");
            k.chest(3, 1, -3);
            k.person(0, 1, -2, false);
        }
    }

    /** Milpa: hileras de maiz y calabazas. */
    private static void milpa(Kit k) {
        k.walls(-5, 0, -5, 5, 0, 5, CREAM);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (x == 0) {
                    k.b(x, 0, z, "water[level=0]");
                } else {
                    k.b(x, 0, z, "farmland[moisture=7]");
                    k.b(x, 1, z, Math.abs(x) % 2 == 1 ? "wheat[age=7]" : "potatoes[age=7]|carrots[age=5]|wheat[age=5]");
                }
            }
        }
    }

    private static void acacia(Kit k) {
        int h = 4 + k.rnd.nextInt(2);
        k.box(0, 1, 0, 0, h, 0, "acacia_log[axis=y]");
        k.limb(0, h, 0, 2, h + 2, 1, 0.1, 0.1, "acacia_log[axis=y]");
        k.cyl(2, 1, 3, h + 3, h + 3, "acacia_leaves[persistent=true]");
        k.cyl(2, 1, 1, h + 4, h + 4, "acacia_leaves[persistent=true]");
        k.cyl(-1, -1, 2, h + 1, h + 1, "acacia_leaves[persistent=true]");
    }
}
