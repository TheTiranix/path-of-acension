// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Deiros II, desierto y Nether: ciudadela infernal gotica. Agujas negras, foso de lava, forja, arena de pelea y muralla con garras. */
final class CityDeirosInferno {
    private static final String BLACK = "polished_blackstone_bricks*7|cracked_polished_blackstone_bricks*2|polished_blackstone";
    private static final String BLOOD = "red_nether_bricks*5|nether_bricks*2|cracked_nether_bricks";
    private static final String DARK = "nether_bricks*5|cracked_nether_bricks|chiseled_nether_bricks";
    private static final String BONE = "bone_block[axis=y]";
    private static final String PILLAR = "polished_basalt[axis=y]";
    private static final String SCORCH = "smooth_basalt*5|soul_soil*3|cobbled_deepslate*2|coarse_dirt";
    private static final String STREET = "polished_blackstone_bricks*3|cracked_polished_blackstone_bricks*2|gilded_blackstone|deepslate_bricks*3";
    private static final String GLOW = "magma_block*3|shroomlight";

    private CityDeirosInferno() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        double tip = size == 2 ? 109 : size == 1 ? 78 : 46;
        double waist = size == 2 ? 87 : size == 1 ? 70 : 35;
        double flat = size == 2 ? 19 : 14 - 4 * (1 - size);
        k.shape(1, 0, 0, -tip, -tip, -flat, -waist, flat, -waist, tip, -tip, waist, -flat, waist, flat, tip, tip, flat, waist, -flat, waist, -tip, tip,
                -waist, flat, -waist, -flat);
        k.ground(radius, "natural");
        k.ground(radius - 9, SCORCH);
        if (size == 2) {
            Kit citadel = k.at(0, 0, 0, 0);
            citadel.takeDisc(50);
            Kit arena = k.at(58, 0, 58, 0);
            arena.takeDisc(25);
            Kit forge = k.at(-54, 0, 43, 2).take(-24, -32, 24, 3);
            for (int d = 0; d < 4; d++) {
                k.at(0, 0, 0, d).path(0, 50, 0, 112, d == 0 ? 3.6 : 2.4, STREET);
            }
            k.outlineRoad(94, 3, STREET, Kit::closed);
            for (int s : new int[] {-1, 1}) {
                k.path(s * 38, -38, s * 88, -88, 2, STREET);
            }
            k.path(-38, 0, -72, 0, 2, STREET);
            wall(k, 102);
            moat(citadel, 47);
            citadel(citadel);
            arena(arena, 22);
            forge(forge);
            k.fillStreets(94, 3, 2, STREET, new Lot(7, 24, 5, CityDeirosInferno::barracks), new Lot(6, 13, 6, CityDeirosInferno::warlock),
                    new Lot(4, 10, 16, c -> house(c, 4, 10)), new Lot(3, 8, 18, c -> house(c, 3, 8)));
        } else if (size == 1) {
            Kit keep = k.at(0, 0, -14, 0);
            keep.takeDisc(26);
            Kit arena = k.at(38, 0, 38, 0);
            arena.takeDisc(21);
            Kit forge = k.at(-31, 0, 16, 2).take(-24, -34, 24, 3);
            k.path(0, 10, 0, 80, 3, STREET);
            k.path(0, -38, 0, -80, 2, STREET);
            k.path(-80, 0, -24, 0, 2, STREET);
            k.path(24, 0, 80, 0, 2, STREET);
            k.path(-46, -52, -46, 0, 2, STREET);
            k.path(46, -52, 46, 0, 2, STREET);
            wall(k, 71);
            spire(keep, 8, 26, 24, true);
            arena(arena, 18);
            forge(forge);
            k.fillStreets(63, 3, 2, STREET, new Lot(7, 24, 1, CityDeirosInferno::barracks), new Lot(6, 13, 3, CityDeirosInferno::warlock),
                    new Lot(4, 10, 7, c -> house(c, 4, 10)), new Lot(3, 8, 8, c -> house(c, 3, 8)));
        } else {
            Kit tower = k.at(0, 0, -18, 0);
            tower.takeDisc(14);
            k.path(0, -4, 0, 50, 2.4, STREET);
            k.path(-40, 8, 40, 8, 2, STREET);
            spire(tower, 5, 16, 16, false);
            k.fillStreets(42, 3, 2, STREET, new Lot(6, 13, 1, CityDeirosInferno::warlock), new Lot(4, 10, 4, c -> house(c, 4, 10)), new Lot(3, 8, 5, c -> house(c, 3, 8)));
        }
        trim(k, size);
        k.crowd(radius - 14, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 12, 2, 6 + size * 9, CityDeirosInferno::obelisk);
        k.scatter(radius - 12, 3, 4 + size * 6, CityDeirosInferno::deadTree);
        k.scatter(radius - 12, 3, 3 + size * 5, CityDeirosInferno::lavaPool);
        k.streetLights(radius - 4, 11, c -> {
            c.b(0, 1, 0, "polished_blackstone_brick_wall");
            c.b(0, 2, 0, "polished_blackstone_wall");
            c.b(0, 3, 0, "nether_brick_fence");
            c.b(0, 4, 0, "soul_lantern[hanging=false]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, SCORCH, false, 2, size == 2 ? 10 : size == 1 ? 9 : 0, CityDeirosInferno::wall,
                List.of(new Landmark(21, k -> arena(k, 18)), new Landmark(14, k -> spire(k, 5, 16, 16, false))),
                new Lot[] {new Lot(7, 24, n / 4, CityDeirosInferno::barracks), new Lot(6, 13, n / 2, CityDeirosInferno::warlock), new Lot(4, 10, n * 2, c -> house(c, 4, 10)),
                        new Lot(3, 8, n * 3, c -> house(c, 3, 8))},
                (k, count) -> k.scatter(k.bp.radius - 12, 3, count, CityDeirosInferno::lavaPool), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ piezas

    /** Aguja: cuerpo que se angosta y punta larga. */
    private static void needle(Kit k, int x, int z, double r, int y0, int h, int tip, String body) {
        k.revolve(x, z, y0, h, t -> r * (1 - 0.18 * t), body);
        k.ring(x, z, r + 0.8, 1.6, y0 + h, y0 + h + 1, "chiseled_polished_blackstone|polished_blackstone_bricks*2");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(x, 0, z, d);
            int e = (int) Math.round(r + 1);
            s.box(0, y0 + h - 2, e, 0, y0 + h + 3, e, PILLAR);
            s.b(0, y0 + h + 4, e, "polished_blackstone_brick_wall");
            for (int y = y0 + 5; y < y0 + h - 4; y += 7) {
                int in = (int) Math.round(r * (1 - 0.18 * (y - y0) / h));
                s.box(0, y, in, 0, y + 2, in, "red_stained_glass");
            }
        }
        k.revolve(x, z, y0 + h + 2, tip, t -> r * 0.86 * Math.pow(1 - t, 1.25), DARK);
        k.box(x, y0 + h + 2 + tip, z, x, y0 + h + 5 + tip, z, "nether_brick_wall");
        k.b(x, y0 + h + 6 + tip, z, "lightning_rod[facing=up]");
    }

    /** Cuerno o garra curva: arranca en (x, y, z) y se dobla hacia dx. */
    private static void claw(Kit k, double x, double y, double z, double dx, double dz, double h, double r, String spec) {
        double px = x;
        double py = y;
        double pz = z;
        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0;
            double out = Math.sin(t * Math.PI * 0.82) * 0.85;
            double nx = x - dx * out * h * 0.5;
            double nz = z - dz * out * h * 0.5;
            double ny = y + h * Math.pow(t, 0.85);
            k.limb(px, py, pz, nx, ny, nz, r * (1 - (i - 1) / 6.5), r * (1 - i / 6.5), spec);
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    private static void wall(Kit k, int r) {
        k.takeBand(r - 5, r + 6, Kit::closed);
        k.band(r, 4, 0, 10, BLACK);
        k.band(r + 1, 1, 0, 3, "polished_blackstone_bricks|smooth_basalt");
        k.band(r, 1, 7, 7, BLOOD);
        k.rampartCrown(r, 11, BLACK, Kit::closed);
        k.rampartCrown(r, 12, "polished_blackstone_brick_wall", Kit::closed);
        k.towers(r, 34, 21, Kit::closed, (c, i) -> {
            double a = Math.atan2(c.wx(0, 0), c.wz(0, 0));
            c.cyl(0, 0, 5, 0, 15, BLACK);
            c.ring(0, 0, 5.8, 1, 13, 15, BLOOD);
            c.crown(0, 0, 5.8, 16, "polished_blackstone_brick_wall");
            for (int j = 0; j < 4; j++) {
                double b = j * Math.PI / 2 + a;
                claw(c, Math.sin(b) * 5, 14, Math.cos(b) * 5, -Math.sin(b), -Math.cos(b), 11, 1.2, BONE);
            }
            c.b(0, 16, 0, "soul_campfire[lit=true]");
            c.archers(0, 16, 0, 4, "polished_blackstone_brick_slab");
        }, 0, 1, 2, 3);
        k.gates(r, g -> {
            g.box(-9, 0, -5, 9, 16, 2, BLACK);
            g.arch(0, 4, 1, 11, -5, 2, "air");
            g.box(-4, 0, -5, 4, 0, 4, STREET);
            for (int x = -9; x <= 9; x += 3) {
                if (Math.abs(x) > 4) {
                    g.box(x, 1, 3, x, 17, 3, PILLAR);
                }
            }
            // ojos y colmillos: el porton es una cara
            for (int s : new int[] {-1, 1}) {
                g.box(s * 4 - 1, 13, 2, s * 4 + 1, 14, 3, GLOW);
                g.b(s * 4 + s, 14, 3, "polished_blackstone_bricks");
                claw(g, s * 8, 16, -1, -s, 0, 17, 1.9, BONE);
                g.box(s * 3, 7, 2, s * 3, 8, 2, BONE);
                g.b(s * 3, 6, 2, "bone_block[axis=y]");
                g.b(s * 6, 5, 4, "soul_wall_torch[facing=south]");
                g.watch(s * 5, 1, 4);
            }
            g.battlement(-9, -5, 9, 2, 17, "polished_blackstone_brick_wall");
        }, 0, 1, 2, 3);
    }

    /** Foso de lava con cuatro puentes. */
    private static void moat(Kit k, int r) {
        k.ring(0, 0, r + 2, 11, 0, 0, BLACK);
        k.ring(0, 0, r, 7, -5, -5, "polished_blackstone_bricks");
        k.ring(0, 0, r + 1, 1.2, -5, 0, BLACK);
        k.ring(0, 0, r - 7, 1.2, -5, 0, BLACK);
        k.ring(0, 0, r, 7, -4, -2, "lava[level=0]");
        k.ring(0, 0, r, 7, -1, 0, "air");
        k.ring(0, 0, r + 1, 1, 1, 1, "polished_blackstone_brick_wall|nether_brick_wall");
        for (int d = 0; d < 4; d++) {
            Kit b = k.at(0, 0, 0, d);
            for (int z = r - 9; z <= r + 8; z++) {
                b.box(-3, 0, z, 3, 0, z, STREET);
                b.air(-3, 1, z, 3, 1, z);
                for (int s : new int[] {-1, 1}) {
                    if (z <= r + 1) {
                        b.b(s * 4, 0, z, "polished_blackstone_bricks");
                        b.b(s * 4, 1, z, "nether_brick_fence");
                    }
                    if (z == r + 1 || z == r - 8) {
                        b.box(s * 4, 1, z, s * 4, 4, z, PILLAR);
                        b.b(s * 4, 5, z, "soul_lantern[hanging=false]");
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ ciudadela

    private static void citadel(Kit k) {
        k.place("ciudadela", 0, 1, 38);
        k.wing(Blueprint.Wing.ROYAL, -38, 0, -38, 38, 60, 38);
        k.cyl(0, 0, 38, 0, 0, STREET);
        for (int i = 0; i < 4; i++) {
            k.cyl(0, 0, 33 - i, 1 + i, 1 + i, BLACK);
        }
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).steps(-5, 5, 36, 1, 4, "polished_blackstone_brick", "polished_blackstone_bricks");
            k.at(0, 0, 0, d).box(-5, 4, 28, 5, 4, 32, STREET);
        }
        // salas en el zocalo, a los costados de cada escalinata del frente y del fondo
        for (int d = 0; d < 4; d += 2) {
            Kit s = k.at(0, 0, 0, d);
            s.suite(-20, -7, 3, 22, 1, 3, -12, 33, 9, "polished_blackstone_bricks*3|red_nether_bricks", "crimson");
            s.suite(7, 20, 3, 22, 1, 3, 12, 33, 9, "polished_blackstone_bricks*3|red_nether_bricks", "crimson");
        }
        // cuerpo central en cruz y aguja mayor
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 4, 0, d);
            s.box(-7, 1, 0, 7, 24, 22, BLACK);
            s.gable(-7, 0, 7, 22, 25, 1, 2, "nether_brick", DARK, BLACK);
            for (int z = 12; z <= 20; z += 4) {
                for (int x : new int[] {-7, 7}) {
                    s.box(x, 6, z, x, 17, z + 1, "red_stained_glass");
                    s.b(x, 18, z, "red_stained_glass");
                    int o = x < 0 ? -1 : 1;
                    s.box(x + o, 1, z - 1, x + o * 2, 14, z - 1, BLACK);
                    s.box(x + o, 15, z - 1, x + o, 19, z - 1, BLACK);
                    s.b(x + o * 2, 15, z - 1, "polished_blackstone_brick_wall");
                }
            }
        }
        k.box(-11, 5, -11, 11, 42, 11, BLACK);
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            for (int x = -11; x <= 11; x += 11) {
                s.box(x, 5, 12, x, 44, 12, x == 0 ? BLACK : PILLAR);
            }
            for (int x : new int[] {-6, 6}) {
                s.box(x - 1, 32, 11, x + 1, 40, 11, "red_stained_glass");
                s.box(x, 41, 11, x, 41, 11, "red_stained_glass");
            }
            s.box(-12, 43, 12, 12, 44, 12, BLOOD);
            needle(k, (d & 1) == 0 ? 11 : -11, d < 2 ? 11 : -11, 3, 34, 16, 14, BLACK);
        }
        k.revolve(0, 0, 45, 12, t -> 10 - 3 * t, BLACK);
        k.ring(0, 0, 8, 1.5, 57, 58, BLOOD);
        k.crown(0, 0, 8, 59, BONE);
        k.revolve(0, 0, 58, 32, t -> 6.6 * Math.pow(1 - t, 1.15), DARK);
        k.box(0, 90, 0, 0, 94, 0, "nether_brick_wall");
        k.cyl(0, 0, 9, 45, 45, "polished_blackstone_bricks");
        k.b(0, 46, 0, "gold_block");
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            k.box((int) Math.round(Math.sin(a) * 9), 49, (int) Math.round(Math.cos(a) * 9), (int) Math.round(Math.sin(a) * 9), 53, (int) Math.round(Math.cos(a) * 9), GLOW);
        }
        // cuatro agujas exteriores unidas con arbotantes
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            needle(s, 22, 22, 5, 1, 34, 24, BLACK);
            s.limb(19, 30, 19, 11, 38, 11, 0.9, 0.9, BLACK);
            s.limb(19, 18, 19, 11, 25, 11, 0.9, 0.9, BLACK);
            s.cyl(22, 22, 3, 5, 5, "polished_blackstone_bricks");
            s.box(19, 5, 17, 19, 7, 17, "air");
        }
        // cara demoniaca del frente: puerta-boca, ojos y cuernos
        Kit f = k.at(0, 4, 22, 0);
        f.box(-8, 1, 1, 8, 22, 1, BLACK);
        f.arch(0, 4, 1, 10, 0, 1, "air");
        for (int s : new int[] {-1, 1}) {
            f.box(s * 5 - 1, 13, 1, s * 5 + 1, 15, 2, GLOW);
            f.b(s * 5 + s, 15, 2, "polished_blackstone_bricks");
            f.b(s * 5 - s, 13, 2, "polished_blackstone_bricks");
            f.box(s * 3, 7, 1, s * 3, 9, 1, BONE);
            f.box(s, 9, 1, s, 10, 1, BONE);
            claw(f, s * 8, 18, 1, -s, 0, 20, 2.3, BONE);
        }
        f.box(0, 11, 1, 0, 12, 2, "chiseled_polished_blackstone");
        // interior: sala del trono de un extremo al otro
        for (int d = 0; d < 4; d += 2) {
            k.at(0, 4, 0, d).air(-5, 1, 0, 5, 20, 21);
        }
        for (int d = 1; d < 4; d += 2) {
            k.at(0, 4, 0, d).air(-5, 1, 0, 5, 14, 20);
        }
        k.air(-9, 5, -9, 9, 28, 9);
        k.box(-9, 4, -9, 9, 4, 9, "polished_blackstone_bricks*3|red_nether_bricks");
        k.box(-2, 4, -14, 2, 4, 22, "red_nether_bricks*4|crimson_planks");
        for (int d = 0; d < 4; d += 2) {
            Kit s = k.at(0, 4, 0, d);
            for (int z = 12; z <= 20; z += 4) {
                for (int x : new int[] {-4, 4}) {
                    s.box(x, 1, z, x, 19, z, PILLAR);
                    s.b(x, 7, z - 1, "soul_wall_torch[facing=north]");
                }
            }
        }
        for (int x : new int[] {-8, 8}) {
            for (int z : new int[] {-8, 8}) {
                k.box(x - 1, 5, z - 1, x + 1, 28, z + 1, BLACK);
                k.box(x > 0 ? 6 : -6, 5, z, x > 0 ? 6 : -6, 5, z, "polished_blackstone_bricks");
                k.b(x > 0 ? 6 : -6, 6, z, "soul_campfire[lit=true]");
            }
        }
        for (int s : new int[] {-1, 1}) {
            // canales de lava a los costados del trono, encerrados en negro
            k.box(s * 4, 4, -19, s * 5, 4, -12, "polished_blackstone_bricks");
            k.box(s * 4, 5, -20, s * 5, 5, -12, "polished_blackstone_bricks");
            k.box(s * 5, 5, -18, s * 5, 5, -14, "lava[level=0]");
            k.box(s * 5, 4, -18, s * 5, 4, -14, "polished_blackstone_bricks");
        }
        k.box(-3, 5, -20, 3, 5, -14, BLOOD);
        k.box(-2, 6, -20, 2, 6, -16, BLOOD);
        k.box(-2, 5, -13, 2, 5, -13, "nether_brick_stairs[facing=north,half=bottom]");
        k.box(-1, 6, -15, 1, 6, -15, "nether_brick_stairs[facing=north,half=bottom]");
        k.b(0, 7, -18, "polished_blackstone_brick_stairs[facing=north,half=bottom]");
        k.box(-1, 7, -19, 1, 11, -19, BLACK);
        k.box(-1, 7, -18, -1, 8, -18, BONE);
        k.box(1, 7, -18, 1, 8, -18, BONE);
        k.b(0, 12, -19, "gold_block");
        claw(k, -2, 10, -19, 1, 0, 8, 0.9, BONE);
        claw(k, 2, 10, -19, -1, 0, 8, 0.9, BONE);
        k.chest(-2, 7, -18);
        k.chest(2, 7, -18);
        k.hang(0, 29, 0, 9, "soul_lantern");
        k.hang(4, 29, 4, 7, "soul_lantern");
        k.hang(-4, 29, -4, 7, "soul_lantern");
        k.person(0, 7, -17, false);
        k.person(-3, 5, -10, true);
        k.person(3, 5, -10, true);
        k.person(-3, 5, 18, true);
        k.person(3, 5, 18, true);
        k.person(-7, 5, 0, false);
    }

    /** Torre fuerte de villa o aldea: aguja con cuatro contrafuertes y puerta con cuernos. */
    private static void spire(Kit k, int r, int h, int tip, boolean big) {
        k.place("torreon", 0, 1, r + 6);
        k.cyl(0, 0, r + 4, 0, 1, BLACK);
        needle(k, 0, 0, r, 1, h, tip, BLACK);
        k.cyl(0, 0, r - 1, 1, 1, "polished_blackstone_bricks*3|red_nether_bricks");
        if (big) {
            for (int d = 0; d < 4; d++) {
                Kit s = k.at(0, 0, 0, d);
                needle(s, r + 7, r + 7, 3, 0, 18, 13, BLACK);
                s.limb(r + 5, 15, r + 5, r - 3, 21, r - 3, 0.8, 0.8, BLACK);
            }
        }
        k.arch(0, 1, 2, 5, r - 2, r + 1, "air");
        k.box(-1, 1, r - 2, 1, 1, r + 4, STREET);
        k.box(-1, 1, r + 5, 1, 1, r + 5, "polished_blackstone_brick_stairs[facing=north,half=bottom]");
        for (int s : new int[] {-1, 1}) {
            claw(k, s * 3, 6, r, -s, 0, 9, 1.1, BONE);
            k.b(s * 2, 4, r + 1, "soul_wall_torch[facing=south]");
            k.person(s * 3, 2, r + 3, true);
        }
        for (int y = 9; y < h - 2; y += 7) {
            k.cyl(0, 0, r - 2, y, y, "crimson_planks*3|polished_blackstone_bricks");
            k.b(1, y - 1, 1, "soul_lantern[hanging=true]");
        }
        int in = -r + 2;
        for (int y = 2; y < h - 4; y++) {
            k.b(0, y, in, "ladder[facing=south]");
            k.b(0, y, in - 1, "polished_blackstone_bricks");
        }
        k.chest(2, 2, 0);
        k.b(-2, 2, 0, "smithing_table");
        k.person(0, 2, 1, false);
    }

    // ------------------------------------------------------------------ arena y forja

    /** Foso de pelea hundido con gradas y jaulas. */
    private static void arena(Kit k, int r) {
        k.place("arena", 0, 1, r + 2);
        int pit = r - 11;
        k.cyl(0, 0, r, 0, 0, BLACK);
        k.cyl(0, 0, pit, -6, 0, "air");
        k.cyl(0, 0, pit, -7, -7, "soul_sand*3|soul_soil*2|bone_block[axis=y]");
        k.ring(0, 0, pit + 1, 1, -7, 1, BLOOD);
        k.crown(0, 0, pit + 1, 2, "iron_bars");
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z);
                if (d > pit + 1.4 && d <= r + 0.4) {
                    int h = Math.min(5, 1 + (int) (d - pit - 1.4) / 2);
                    k.box(x, 1, z, x, h, z, BLACK);
                    if (d > r - 1) {
                        k.box(x, h, z, x, 7, z, BLACK);
                    }
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            double a = (i + 0.5) * Math.PI / 5;
            claw(k, Math.sin(a) * r, 7, Math.cos(a) * r, -Math.sin(a), -Math.cos(a), 11, 1.3, i % 2 == 0 ? BONE : "polished_blackstone_bricks");
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(-1, 1, pit + 2, 1, 7, r, "air");
            s.box(-1, 0, pit + 2, 1, 0, r + 3, STREET);
            s.box(-1, -6, pit, 1, -4, pit + 1, "iron_bars");
            s.b(3, -3, pit - 1, "soul_wall_torch[facing=north]");
            s.box(3, -3, pit, 3, -3, pit, "polished_blackstone_bricks");
        }
        for (int y = -6; y <= 1; y++) {
            k.b(5, y, -pit + 1, "ladder[facing=south]");
            k.box(4, y, -pit, 6, y, -pit, BLOOD);
        }
        k.box(5, 2, -pit - 1, 5, 2, -pit, "air");
        k.person(-3, -6, 0, true);
        k.person(3, -6, 1, true);
        k.person(pit + 5, 3, 3, false);
        k.person(-pit - 5, 3, 3, false);
    }

    /** Forja: nave con chimeneas, canal de lava y crisoles. */
    private static void forge(Kit k) {
        k.place("herreria", 0, 1, 3);
        k.box(-20, 0, -28, 20, 0, 0, "polished_blackstone_bricks*3|deepslate_bricks*2");
        k.walls(-20, 1, -28, 20, 12, 0, BLACK);
        k.walls(-20, 6, -28, 20, 6, 0, BLOOD);
        for (int x = -20; x <= 20; x += 8) {
            k.box(x, 1, 1, x, 13, 1, PILLAR);
            k.box(x, 1, -29, x, 13, -29, PILLAR);
            if (x < 20) {
                k.box(x + 3, 7, 0, x + 5, 10, 0, "orange_stained_glass");
                k.box(x + 3, 7, -28, x + 5, 10, -28, "orange_stained_glass");
            }
        }
        k.gableX(-20, -28, 20, 0, 13, 1, 1, "nether_brick", "nether_bricks", BLACK);
        k.arch(0, 3, 1, 8, 0, 1, "air");
        for (int s : new int[] {-1, 1}) {
            k.b(s * 5, 5, 1, "soul_wall_torch[facing=south]");
            // chimeneas gemelas en cada lado
            for (int z : new int[] {-22, -7}) {
                k.revolve(s * 22, z, 0, 30, t -> 3.6 - 1.4 * t, "bricks*2|nether_bricks*3|polished_blackstone_bricks*2");
                k.cyl(s * 22, z, 1, 24, 24, "polished_blackstone_bricks");
                k.b(s * 22, 25, z, "campfire[lit=true,signal_fire=true]");
                k.ring(s * 22, z, 3, 1, 29, 30, BLOOD);
            }
        }
        // canal de lava central y yunques
        k.box(-15, 0, -16, 15, 0, -12, "polished_blackstone_bricks");
        k.box(-14, -1, -15, 14, -1, -13, "polished_blackstone_bricks");
        k.box(-14, 0, -15, 14, 0, -13, "lava[level=0]");
        k.walls(-15, 1, -16, 15, 1, -12, "iron_bars");
        for (int x : new int[] {-8, 8}) {
            k.box(x - 1, 0, -16, x + 1, 1, -12, "polished_blackstone_bricks");
            k.air(x, 2, -16, x, 3, -12);
            k.box(x - 1, 1, -17, x + 1, 1, -17, "polished_blackstone_brick_stairs[facing=south,half=bottom]");
            k.box(x - 1, 1, -11, x + 1, 1, -11, "polished_blackstone_brick_stairs[facing=north,half=bottom]");
        }
        for (int x = -16; x <= 16; x += 8) {
            k.box(x, 1, -24, x + 1, 2, -24, "blast_furnace[facing=south,lit=true]");
            k.b(x, 1, -21, "anvil[facing=north]");
            k.b(x + 1, 1, -6, "smithing_table");
            k.b(x, 1, -6, "cauldron");
            k.b(x + 2, 1, -6, "grindstone[face=floor,facing=north]");
            k.hang(x, 13, -14, 3, "lantern");
            k.b(x, 13, -14, "nether_bricks");
        }
        k.box(-19, 13, -14, 19, 13, -14, "nether_bricks");
        k.chest(-18, 1, -26);
        k.chest(18, 1, -26);
        k.person(-7, 1, -20, false);
        k.person(1, 1, -20, false);
        k.person(9, 1, -20, false);
        k.person(-7, 1, -4, false);
        k.person(0, 1, -3, true);
    }

    // ------------------------------------------------------------------ casas

    /** Casa angosta de techo muy empinado con cuernos en la cumbrera. */
    private static void house(Kit k, int h, int d) {
        int back = 1 - d;
        boolean red = k.rnd.nextInt(3) == 0;
        String wall = red ? BLOOD : BLACK;
        String trim = red ? "crimson_stem[axis=y]" : PILLAR;
        k.box(-h, 0, back, h, 0, 0, "polished_blackstone_bricks|deepslate_bricks");
        k.walls(-h, 1, back, h, 5, 0, wall);
        k.posts(-h, back, h, 0, 1, 6, trim);
        k.box(-h + 1, 5, back + 1, h - 1, 5, -1, "crimson_planks");
        String[] roof = k.rnd.nextBoolean() ? new String[] {"nether_brick", "nether_bricks"} : new String[] {"deepslate_tile", "deepslate_tiles"};
        k.gable(-h, back, h, 0, 6, 1, 2, roof[0], roof[1], wall);
        k.box(-1, 7, 0, 1, 8, 0, "red_stained_glass");
        k.b(0, 9, 0, "red_stained_glass");
        claw(k, -1, 6 + h * 2, 0, 1, 0, 6, 0.6, BONE);
        claw(k, 1, 6 + h * 2, 0, -1, 0, 6, 0.6, BONE);
        k.door(0, 1, 0, "crimson");
        k.b(0, 3, 1, "red_wall_banner[facing=south]");
        for (int s : new int[] {-1, 1}) {
            k.b(s * 2, 3, 1, "soul_wall_torch[facing=south]");
            k.box(s * h, 2, back / 2, s * h, 3, back / 2, "red_stained_glass_pane");
        }
        k.bed(-h + 1, 1, back + 3, "black");
        for (int y = 1; y <= 5; y++) {
            k.b(h - 1, y, back + 1, "ladder[facing=south]");
        }
        k.b(0, 4, back / 2, "soul_lantern[hanging=true]");
        k.b(0, 6, back + 2, "barrel[facing=up]");
        if (k.rnd.nextInt(4) == 0) {
            k.chest(-1, 6, back + 2);
        }
        k.person(0, 1, back / 2, false);
    }

    private static void barracks(Kit k) {
        k.wing(Blueprint.Wing.MILITARY, -12, 0, -26, 12, 16, 4);
        k.box(-7, 0, -23, 7, 0, 0, "polished_blackstone_bricks|deepslate_bricks");
        k.walls(-7, 1, -23, 7, 7, 0, BLACK);
        k.walls(-7, 4, -23, 7, 4, 0, BLOOD);
        k.gable(-7, -23, 7, 0, 8, 1, 1, "deepslate_tile", "deepslate_tiles", BLACK);
        for (int z = 0; z >= -23; z -= 5) {
            for (int s : new int[] {-1, 1}) {
                k.box(s * 8, 1, z, s * 8, 8, z, PILLAR);
                if (z % 10 == 0) {
                    claw(k, s * 8, 8, z, -s, 0, 7, 0.8, BONE);
                }
                if (z < 0) {
                    k.box(s * 7, 2, z + 2, s * 7, 3, z + 3, "iron_bars");
                }
            }
        }
        k.arch(0, 1, 1, 4, 0, 0, "air");
        k.b(-2, 6, 1, "red_wall_banner[facing=south]");
        k.b(2, 6, 1, "red_wall_banner[facing=south]");
        k.redone(-1, 6, 1, 1, 6, 1);
        for (int z = -4; z >= -20; z -= 4) {
            k.bed(-5, 1, z, "red");
            k.bed(5, 1, z, "black");
        }
        k.b(0, 6, -6, "soul_lantern[hanging=true]");
        k.b(0, 6, -16, "soul_lantern[hanging=true]");
        k.box(-6, 7, -6, 6, 7, -6, "crimson_stem[axis=x]");
        k.box(-6, 7, -16, 6, 7, -16, "crimson_stem[axis=x]");
        k.chest(0, 1, -22);
        k.b(-2, 1, -22, "smithing_table");
        k.b(2, 1, -22, "target");
        k.person(0, 1, -5, true);
        k.person(1, 1, -12, true);
        k.person(-1, 1, -18, true);
    }

    /** Torre de hechicero: cuerpo retorcido con balcon y cupula de garras. */
    private static void warlock(Kit k) {
        k.place("torre_hechicero", 0, 1, 2);
        Kit c = k.at(0, 0, -6, 0);
        int h = 22;
        c.cyl(0, 0, 6, 0, 0, BLACK);
        for (int y = 1; y <= h; y++) {
            double a = y * 0.12;
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    double u = Math.abs(x * Math.cos(a) + z * Math.sin(a));
                    double v = Math.abs(-x * Math.sin(a) + z * Math.cos(a));
                    double m = Math.max(u, v);
                    if (m <= 3.6) {
                        c.b(x, y, z, m > 2.5 ? u > 2.7 && v > 2.7 ? PILLAR : BLACK : "air");
                    }
                }
            }
        }
        c.cyl(0, 0, 5, h + 1, h + 1, BLOOD);
        c.crown(0, 0, 5, h + 2, "nether_brick_fence");
        c.ring(0, 0, 3, 1, h + 2, h + 5, BLACK);
        for (int i = 0; i < 4; i++) {
            Kit s = c.at(0, 0, 0, i);
            s.box(0, h + 2, 3, 0, h + 3, 3, "air");
            s.box(-1, 9, 3, 1, 10, 4, "air");
            s.box(-1, 9, 3, 1, 10, 3, "red_stained_glass_pane");
            claw(s, 5, h + 1, 0, -1, 0, 13, 1, BONE);
        }
        c.cone(0, 0, 4, h + 6, 10, DARK);
        for (int f : new int[] {7, 14}) {
            c.cyl(0, 0, 2, f, f, "warped_planks");
            c.b(1, f - 1, 0, "soul_lantern[hanging=true]");
        }
        for (int y = 1; y <= h + 1; y++) {
            c.b(0, y, -2, "ladder[facing=south]");
            c.b(0, y, -3, "polished_blackstone_bricks");
        }
        c.box(-1, 1, 2, 1, 3, 5, "air");
        c.box(-1, 0, 3, 1, 0, 6, STREET);
        c.b(-2, 1, 0, "enchanting_table");
        c.b(2, 1, 0, "brewing_stand");
        c.b(2, 8, 0, "cauldron");
        c.b(-2, 8, 0, "crying_obsidian");
        c.chest(1, 15, -1);
        c.b(0, h + 2, 0, "crying_obsidian");
        c.b(0, h + 3, 0, "amethyst_cluster[facing=up]");
        c.person(0, 1, 1, false);
        c.person(0, 8, 1, false);
    }

    // ------------------------------------------------------------------ paisaje

    private static void obelisk(Kit k) {
        int h = 5 + k.rnd.nextInt(7);
        k.box(-1, 0, -1, 1, 1, 1, BLACK);
        k.box(0, 2, 0, 0, h, 0, k.rnd.nextInt(3) == 0 ? "crying_obsidian*2|obsidian*3" : PILLAR);
        k.b(0, h + 1, 0, "polished_blackstone_brick_wall");
        k.b(1, 2, 0, "skeleton_skull[rotation=4]");
    }

    private static void deadTree(Kit k) {
        int h = 5 + k.rnd.nextInt(4);
        String log = "crimson_stem[axis=y]|crimson_hyphae[axis=y]";
        k.limb(0, 0, 0, 0, h, 0, 0.9, 0.3, log);
        for (int i = 0; i < 5; i++) {
            double a = i * 1.3 + k.rnd.nextDouble();
            k.limb(0, h - i % 3, 0, Math.cos(a) * 3.4, h + 2 + i % 2, Math.sin(a) * 3.4, 0.2, 0.1, log);
        }
    }

    private static void lavaPool(Kit k) {
        k.cyl(0, 0, 3, -2, 0, "polished_blackstone_bricks|smooth_basalt*2");
        k.cyl(0, 0, 2, -1, 0, "lava[level=0]");
        k.ring(0, 0, 3, 1, 1, 1, "air*3|polished_blackstone_brick_slab[type=bottom]|bone_block[axis=x]");
    }
}
