// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/**
 * El primer reino de Nythros: una ciudad helada con forma de ojo, levantada alrededor de un archivo donde se guarda lo que los otros dioses mandaron olvidar.
 * El segundo es la ciudad flotante de Pater hecha de memoria y a oscuras (CityPaterSky con la paleta de Regional), en el End.
 */
final class CityNythros {
    private static final String TILE = "deepslate_tiles*6|cracked_deepslate_tiles|deepslate_bricks*2";
    private static final String SEA = "dark_prismarine*5|prismarine_bricks";
    private static final String ICE = "packed_ice*4|blue_ice";
    private static final String PILLAR = "polished_basalt[axis=y]";
    private static final String STREET = "polished_deepslate*3|deepslate_tiles*2|cobbled_deepslate*2";
    /** Nieve pisada: el piso de toda la ciudad. */
    private static final String FROST = "snow_block*14|packed_ice|cobbled_deepslate|polished_deepslate";
    private static final String GLASS = "light_blue_stained_glass";
    private static final String BOOKS = "bookshelf*9|dark_oak_planks";
    private static final String FLOOR = "polished_deepslate*4|dark_prismarine";

    private CityNythros() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        double w = size == 2 ? 108 : size == 1 ? 78 : 46, h = size == 2 ? 101 : size == 1 ? 72 : 42;
        double[] eye = new double[32];
        for (int i = 0; i < 16; i++) { // el contorno de un ojo: dos arcos que se encuentran en punta
            double a = i * Math.PI / 8, c = Math.cos(a), s = Math.sin(a);
            eye[i * 2] = w * Math.signum(c) * Math.pow(Math.abs(c), 0.85);
            eye[i * 2 + 1] = h * Math.signum(s) * Math.pow(Math.abs(s), 1.15);
        }
        k.shape(1, 0, 0, eye);
        k.ground(radius, "natural");
        k.ground(radius - 9, FROST);
        if (size == 2) {
            Kit archive = k.at(0, 0, 0, 0);
            archive.takeDisc(36);
            Kit observatory = k.at(-76, 0, -22, 0);
            observatory.takeDisc(14);
            Kit pool = k.at(77, 0, 21, 0);
            pool.takeDisc(16);
            for (int d = 0; d < 4; d++) {
                k.at(0, 0, 0, d).path(0, 34, 0, 112, d == 0 ? 3.6 : 2.4, STREET);
            }
            k.ringRoad(39, 5, STREET);
            k.outlineRoad(94, 3, STREET, Kit::closed);
            for (int s : new int[] {-1, 1}) { // un cuadrado de calles alrededor del archivo, con dos que salen de cada esquina
                k.path(s * 57, -57, s * 57, 57, 2, STREET);
                k.path(-57, s * 57, 57, s * 57, 2, STREET);
                k.path(s * 28, -100, s * 28, -57, 1.6, STREET);
                k.path(s * 28, 57, s * 28, 100, 1.6, STREET);
            }
            k.path(-76, -10, -76, 0, 2, STREET);
            k.path(77, 5, 77, 0, 2, STREET);
            wall(k, 102);
            archive(archive);
            tower(observatory, 8, 30, true);
            stillPool(pool, 15);
            k.fillStreets(94, 3, 2, STREET, new Lot(7, 24, 5, c -> hall(c, true)), new Lot(7, 24, 4, c -> hall(c, false)), new Lot(6, 13, 6, CityNythros::seer),
                    new Lot(4, 10, 20, c -> house(c, 4, 10)), new Lot(3, 8, 24, c -> house(c, 3, 8)));
        } else if (size == 1) {
            Kit keep = k.at(0, 0, -12, 0);
            keep.takeDisc(19);
            Kit pool = k.at(36, 0, 26, 0);
            pool.takeDisc(12);
            k.path(0, 6, 0, 80, 3, STREET);
            k.path(0, -30, 0, -80, 2, STREET);
            k.path(-80, 0, -18, 0, 2, STREET);
            k.path(18, 0, 80, 0, 2, STREET);
            k.path(-40, -40, -40, 0, 2, STREET);
            k.path(40, -40, 40, 0, 2, STREET);
            k.path(-52, 28, 20, 28, 2, STREET);
            k.path(-52, -36, 52, -36, 2, STREET);
            wall(k, 71);
            tower(keep, 9, 28, true);
            stillPool(pool, 11);
            k.fillStreets(63, 3, 2, STREET, new Lot(7, 24, 1, c -> hall(c, true)), new Lot(7, 24, 1, c -> hall(c, false)), new Lot(6, 13, 3, CityNythros::seer),
                    new Lot(4, 10, 7, c -> house(c, 4, 10)), new Lot(3, 8, 8, c -> house(c, 3, 8)));
        } else {
            Kit keep = k.at(0, 0, -16, 0);
            keep.takeDisc(12);
            k.path(0, -4, 0, 50, 2.4, STREET);
            k.path(-40, 8, 40, 8, 2, STREET);
            tower(keep, 6, 17, false);
            k.fillStreets(42, 3, 2, STREET, new Lot(6, 13, 1, CityNythros::seer), new Lot(4, 10, 4, c -> house(c, 4, 10)), new Lot(3, 8, 5, c -> house(c, 3, 8)));
        }
        trim(k, size);
        k.crowd(radius - 14, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 12, 2, 6 + size * 9, CityNythros::monolith);
        k.scatter(radius - 12, 3, 5 + size * 7, CityNythros::frozenTree);
        k.scatter(radius - 12, 2, 4 + size * 6, CityNythros::readingStand);
        k.kerb("polished_deepslate");
        k.streetLights(radius - 4, 9, c -> { // linterna de mar y no de alma: la de alma alumbra dos tercios y las calles quedaban a oscuras
            c.b(0, 1, 0, "polished_deepslate_wall");
            c.b(0, 2, 0, "polished_deepslate_wall");
            c.b(0, 3, 0, "sea_lantern");
            c.b(0, 4, 0, "deepslate_tile_slab[type=bottom]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, FROST, false, 2, size == 2 ? 10 : size == 1 ? 9 : 0, CityNythros::wall,
                List.of(new Landmark(13, k -> stillPool(k, 11)), new Landmark(12, k -> tower(k, 6, 17, false))),
                new Lot[] {new Lot(7, 24, n / 4, c -> hall(c, true)), new Lot(6, 13, n / 2, CityNythros::seer), new Lot(4, 10, n * 2, c -> house(c, 4, 10)),
                        new Lot(3, 8, n * 3, c -> house(c, 3, 8))},
                (k, count) -> k.scatter(k.bp.radius - 12, 3, count, CityNythros::frozenTree), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ piezas

    /** Un ojo que mira para los cuatro lados: blanco de calcita, iris que alumbra y la pupila parada. */
    private static void eye(Kit k, int x, int y, int z, int r) {
        k.limb(x, y, z, x, y + 0.1, z, r, r, "calcite*5|smooth_quartz");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(x, 0, z, d);
            int iris = Math.max(1, r / 2);
            for (int u = -iris; u <= iris; u++) {
                for (int v = -iris; v <= iris; v++) {
                    if (u * u + v * v <= iris * iris + 1) {
                        int out = (int) Math.floor(Math.sqrt(Math.max(1, r * r - u * u - v * v)) + 0.35);
                        s.b(u, y + v, out, u == 0 && Math.abs(v) < iris ? "black_concrete" : "sea_lantern");
                    }
                }
            }
        }
    }

    private static void wall(Kit k, int r) {
        k.takeBand(r - 5, r + 6, Kit::closed);
        k.band(r, 4, 0, 10, TILE);
        k.band(r + 1, 1, 0, 3, "polished_deepslate*2|deepslate_bricks");
        k.band(r, 1, 7, 7, SEA);
        k.rampartCrown(r, 11, TILE, Kit::closed);
        k.rampartCrown(r, 12, "deepslate_tile_wall", Kit::closed);
        k.towers(r, 34, 21, Kit::closed, (c, i) -> {
            c.cyl(0, 0, 5, 0, 15, TILE);
            c.ring(0, 0, 5.8, 1, 13, 15, SEA);
            c.crown(0, 0, 5.8, 16, "deepslate_tile_wall");
            for (int d = 0; d < 4; d++) { // cuatro varas que sostienen el ojo
                Kit s = c.at(0, 0, 0, d);
                s.limb(4, 15, 4, 2, 23, 2, 0.5, 0.4, PILLAR);
            }
            eye(c, 0, 25, 0, 3);
            c.archers(0, 16, 0, 4, "polished_deepslate_slab");
        }, 0, 1, 2, 3);
        k.gates(r, g -> {
            g.box(-9, 0, -5, 9, 15, 2, TILE);
            g.arch(0, 4, 1, 11, -5, 2, "air");
            g.box(-4, 0, -5, 4, 0, 4, STREET);
            for (int x : new int[] {-9, -6, 6, 9}) {
                g.box(x, 1, 3, x, 17, 3, PILLAR);
                g.b(x, 18, 3, "soul_lantern[hanging=false]");
            }
            g.box(-9, 14, 3, 9, 14, 3, SEA);
            for (int s : new int[] {-1, 1}) { // los parpados del ojo que hay sobre la puerta
                g.limb(0, 19, 0, s * 7, 16, 0, 1.0, 0.8, SEA);
                g.b(s * 5, 5, 4, "soul_wall_torch[facing=south]");
                g.watch(s * 5, 1, 4);
            }
            eye(g, 0, 17, 0, 2);
            g.battlement(-9, -5, 9, 2, 16, "deepslate_tile_wall");
        }, 0, 1, 2, 3);
    }

    // ------------------------------------------------------------------ el archivo

    /** Una rotonda con tres pisos de libros, una columna de hielo que la cruza y, arriba de la cupula abierta, el ojo. */
    private static void archive(Kit k) {
        k.place("biblioteca", 0, 1, 35);
        k.wing(Blueprint.Wing.ROYAL, -34, 0, -34, 34, 60, 34);
        k.cyl(0, 0, 35, 0, 0, STREET);
        for (int i = 0; i < 4; i++) {
            k.cyl(0, 0, 32 - i, 1 + i, 1 + i, TILE);
        }
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).steps(-5, 5, 35, 1, 4, "deepslate_tile", "deepslate_tiles");
            k.at(0, 0, 0, d).box(-5, 4, 26, 5, 4, 31, STREET);
        }
        k.cyl(0, 0, 25, 4, 4, FLOOR);
        for (int d = 0; d < 4; d += 2) { // depositos en el zocalo, a los costados de las escalinatas del frente y del fondo
            Kit s = k.at(0, 0, 0, d);
            s.suite(-20, -7, 3, 22, 1, 3, -12, 32, 9, FLOOR, "dark_oak");
            s.suite(7, 20, 3, 22, 1, 3, 12, 32, 9, FLOOR, "dark_oak");
        }
        k.ring(0, 0, 26, 2, 5, 30, TILE);
        k.ring(0, 0, 26.8, 1, 17, 17, SEA);
        k.ring(0, 0, 27.4, 1.6, 30, 31, SEA);
        for (int i = 0; i < 32; i++) {
            double a = (i + 0.5) * Math.PI / 16, s = Math.sin(a), c = Math.cos(a);
            if (i % 2 == 0) { // contrafuertes, y un arbotante en cada uno
                k.box((int) Math.round(s * 27), 5, (int) Math.round(c * 27), (int) Math.round(s * 27), 29, (int) Math.round(c * 27), PILLAR);
                k.limb(s * 31, 5, c * 31, s * 27, 16, c * 27, 0.8, 0.5, TILE);
            } else {
                for (double r = 23.5; r <= 26.4; r += 0.5) {
                    k.box((int) Math.round(s * r), 8, (int) Math.round(c * r), (int) Math.round(s * r), 14, (int) Math.round(c * r), GLASS);
                    k.box((int) Math.round(s * r), 20, (int) Math.round(c * r), (int) Math.round(s * r), 27, (int) Math.round(c * r), GLASS);
                }
            }
        }
        k.dome(0, 0, 26, 32, 17, SEA);
        k.dome(0, 0, 24, 32, 15, "air");
        for (int i = 0; i < 8; i++) { // las costillas de la cupula
            double a = i * Math.PI / 4, s = Math.sin(a), c = Math.cos(a), px = s * 26, py = 32, pz = c * 26;
            for (int j = 1; j <= 6; j++) {
                double t = j * Math.PI / 14, nx = s * 26 * Math.cos(t), ny = 32 + 17.6 * Math.sin(t), nz = c * 26 * Math.cos(t);
                k.limb(px, py, pz, nx, ny, nz, 0.9, 0.8, TILE);
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        k.cyl(0, 0, 6, 40, 52, "air");
        k.ring(0, 0, 8, 2, 48, 49, "polished_deepslate|dark_prismarine");
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).limb(0, 49, 7.5, 0, 58, 3.5, 0.9, 0.6, PILLAR);
        }
        eye(k, 0, 61, 0, 6);
        // adentro: galerias de estantes en los tres pisos, con una escalera de mano en cada esquina
        for (int y : new int[] {12, 21}) {
            k.ring(0, 0, 24, 6, y, y, "dark_oak_planks*4|polished_deepslate");
            k.ring(0, 0, 18.6, 1, y + 1, y + 1, "dark_oak_fence");
        }
        for (int y : new int[] {5, 13, 22}) {
            for (int i = 0; i < 28; i++) {
                double a = (i + 0.5) * Math.PI / 14, s = Math.sin(a), c = Math.cos(a);
                if (y == 5 && Math.min(Math.abs(s), Math.abs(c)) < 0.3) {
                    continue; // las puertas
                }
                for (double r = 21; r <= 23; r += 0.5) {
                    k.box((int) Math.round(s * r), y, (int) Math.round(c * r), (int) Math.round(s * r), y + 3, (int) Math.round(c * r), BOOKS);
                }
            }
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(-5, 5, 24, 5, 15, 28, TILE);
            s.arch(0, 3, 5, 9, 20, 28, "air");
            s.box(-5, 16, 28, 5, 16, 28, SEA);
            for (int x : new int[] {-5, 5}) {
                s.box(x, 5, 29, x, 15, 29, PILLAR);
                s.b(x, 16, 29, "soul_lantern[hanging=false]");
                s.person(x > 0 ? 4 : -4, 5, 30, true);
            }
            s.box(12, 5, 13, 12, 22, 13, TILE); // de donde se agarra la escalera
            s.box(12, 5, 12, 12, 21, 12, "ladder[facing=north]");
            for (int y : new int[] {12, 21}) {
                s.box(11, y, 13, 14, y, 15, "dark_oak_planks");
                s.air(11, y + 1, 13, 14, y + 2, 15);
            }
            s.box(12, 5, 13, 12, 20, 13, TILE);
            s.b(0, 5, 11, "lectern[facing=north]");
            s.b(6, 5, 9, "lectern[facing=north]");
            s.box(-7, 5, 10, -5, 5, 10, "dark_oak_slab[type=top]");
            s.b(-6, 6, 10, "blue_candle[candles=3,lit=true]");
            s.person(3, 5, 13, false);
            s.hang(9, 36, 9, 12, "soul_lantern");
        }
        k.cyl(0, 0, 4, 5, 5, "polished_deepslate");
        k.cyl(0, 0, 2, 6, 64, ICE); // sale por el oculo y llega hasta adentro del ojo, como un nervio
        for (int y = 6; y < 55; y++) { // una espiral de luz en la columna de hielo
            k.b((int) Math.round(2.2 * Math.sin(y * 0.55)), y, (int) Math.round(2.2 * Math.cos(y * 0.55)), "sea_lantern");
        }
        k.chest(-8, 22, -20);
        k.chest(8, 13, -20);
        k.chest(20, 13, 8);
        k.person(0, 13, 20, false);
        k.person(20, 22, 0, true);
    }

    /** Observatorio: un cuerpo redondo con pisos y arriba un aro enorme con el ojo adentro. */
    private static void tower(Kit k, int r, int h, boolean big) {
        k.place("observatorio", 0, 1, r + 5);
        k.cyl(0, 0, r + 3, 0, 1, TILE);
        k.revolve(0, 0, 1, h, t -> r * (1 - 0.12 * t), TILE);
        k.ring(0, 0, r + 0.8, 1.6, h, h + 1, SEA);
        k.revolve(0, 0, 2, h - 3, t -> r * (1 - 0.12 * t) - 2, "air");
        k.cyl(0, 0, r - 1, 1, 1, FLOOR);
        for (int y = 8; y < h - 2; y += 7) {
            k.cyl(0, 0, r - 2, y, y, "dark_oak_planks*3|polished_deepslate");
            k.b(1, y - 1, 1, "soul_lantern[hanging=true]");
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(r - 1, 1, r - 1, r - 1, h - 3, r - 1, PILLAR);
            for (int y = 4; y < h - 4; y += 7) {
                if (d != 0 || y > 6) {
                    s.box(-1, y, r - 3, 1, y + 2, r + 1, "air");
                    s.box(-1, y, r - 1, 1, y + 2, r - 1, GLASS);
                }
            }
            s.box(-3, 2, -r + 3, -2, 4, -r + 3, BOOKS);
        }
        k.cyl(0, 0, r - 1, h, h, FLOOR);
        k.crown(0, 0, r + 0.8, h + 2, "deepslate_tile_wall");
        int ring = big ? r + 3 : r, mid = h + ring + 2;
        for (int i = 0; i < 64; i++) { // el aro
            double a = i * Math.PI / 32;
            k.limb(ring * Math.cos(a), mid + ring * Math.sin(a), 0, ring * Math.cos(a + 0.1), mid + ring * Math.sin(a + 0.1), 0, big ? 1.1 : 0.7, big ? 1.1 : 0.7, i % 8 == 0 ? "sea_lantern" : SEA);
        }
        eye(k, 0, mid, 0, big ? 5 : 3);
        for (int s : new int[] {-1, 1}) {
            k.limb(s * (big ? 5 : 3), mid, 0, s * ring, mid, 0, 0.5, 0.5, PILLAR);
        }
        k.arch(0, 1, 2, 5, r - 2, r + 1, "air");
        k.box(-1, 1, r - 2, 1, 1, r + 3, STREET);
        k.box(-1, 1, r + 4, 1, 1, r + 4, "deepslate_tile_stairs[facing=north,half=bottom]");
        for (int s : new int[] {-1, 1}) {
            k.b(s * 2, 4, r + 1, "soul_wall_torch[facing=south]");
            k.person(s * 3, 2, r + 2, true);
        }
        int in = -r + 2;
        for (int y = 2; y <= h; y++) {
            k.b(0, y, in, "ladder[facing=south]");
            k.b(0, y, in - 1, "deepslate_tiles");
        }
        k.chest(2, 2, 0);
        k.b(-2, 2, 0, "cartography_table");
        k.b(2, 9, 0, "lectern[facing=north]");
        k.person(0, 2, 1, false);
        k.person(0, 9, 1, false);
    }

    /** Un espejo de hielo hundido, con columnas alrededor: ahi se le pregunta a Nythros. */
    private static void stillPool(Kit k, int r) {
        k.place("santuario", 0, 1, r + 1);
        k.cyl(0, 0, r, 0, 0, STREET);
        k.cyl(0, 0, r - 4, -2, 0, "polished_deepslate");
        k.cyl(0, 0, r - 5, -1, 0, "air");
        k.cyl(0, 0, r - 5, -1, -1, "blue_ice*2|packed_ice");
        k.cyl(0, 0, 2, -2, -1, "black_concrete");
        k.ring(0, 0, 3.4, 1.4, -1, -1, "sea_lantern");
        int n = r > 12 ? 12 : 8;
        for (int i = 0; i < n; i++) {
            double a = (i + 0.5) * Math.PI * 2 / n;
            int x = (int) Math.round(Math.sin(a) * (r - 1.5)), z = (int) Math.round(Math.cos(a) * (r - 1.5)), h = i % 3 == 1 ? 5 : 9;
            k.box(x, 1, z, x, h, z, PILLAR);
            k.b(x, h + 1, z, h > 5 ? "soul_lantern[hanging=false]" : "deepslate_tile_slab[type=bottom]");
        }
        k.b(0, 1, -r + 3, "lectern[facing=south]");
        k.person(2, 1, -r + 3, false);
        k.person(-3, 1, r - 2, false);
        k.person(4, 1, r - 2, true);
    }

    // ------------------------------------------------------------------ casas

    private static void house(Kit k, int h, int d) {
        int back = 1 - d;
        boolean dark = k.rnd.nextInt(3) == 0;
        String wall = dark ? "dark_oak_planks*5|spruce_planks" : TILE;
        k.box(-h, 0, back, h, 0, 0, "polished_deepslate|deepslate_bricks");
        k.walls(-h, 1, back, h, 5, 0, wall);
        k.box(-h, 1, back, h, 1, back, TILE);
        k.posts(-h, back, h, 0, 1, 6, dark ? "stripped_dark_oak_log[axis=y]" : PILLAR);
        k.box(-h + 1, 5, back + 1, h - 1, 5, -1, "dark_oak_planks");
        String roof = k.rnd.nextBoolean() ? "dark_prismarine" : "deepslate_tile";
        k.gable(-h, back, h, 0, 6, 1, 2, roof, roof.equals("dark_prismarine") ? roof : "deepslate_tiles", wall);
        k.box(-1, 7, 0, 1, 8, 0, GLASS);
        k.b(0, 9, 0, GLASS);
        k.door(0, 1, 0, "dark_oak");
        for (int s : new int[] {-1, 1}) {
            k.b(s * 2, 3, 1, "soul_wall_torch[facing=south]");
            k.box(s * h, 2, back / 2, s * h, 3, back / 2, "light_blue_stained_glass_pane");
        }
        k.bed(-h + 1, 1, back + 3, "blue");
        k.box(h - 1, 1, back + 3, h - 1, 3, back + 4, BOOKS);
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

    /** Una nave larga: el cuartel, o la sala donde los copistas pasan los libros en limpio. */
    private static void hall(Kit k, boolean soldiers) {
        if (soldiers) {
            k.wing(Blueprint.Wing.MILITARY, -12, 0, -26, 12, 16, 4);
        } else {
            k.place("academia", 0, 1, 2);
            k.wing(Blueprint.Wing.SACRED, -12, 0, -26, 12, 16, 4);
        }
        k.box(-7, 0, -23, 7, 0, 0, FLOOR);
        k.walls(-7, 1, -23, 7, 8, 0, TILE);
        k.walls(-7, 7, -23, 7, 7, 0, SEA);
        k.gable(-7, -23, 7, 0, 9, 1, 1, "dark_prismarine", "dark_prismarine", TILE);
        for (int z = 0; z >= -23; z -= 5) {
            for (int s : new int[] {-1, 1}) {
                k.box(s * 8, 1, z, s * 8, 8, z, PILLAR);
                if (z < 0) {
                    k.box(s * 7, 3, z + 2, s * 7, 6, z + 3, soldiers ? "iron_bars" : GLASS);
                }
            }
        }
        k.arch(0, 1, 1, 4, 0, 0, "air");
        k.b(-2, 5, 1, "blue_wall_banner[facing=south]");
        k.b(2, 5, 1, "blue_wall_banner[facing=south]");
        k.b(0, 7, -6, "soul_lantern[hanging=true]");
        k.b(0, 7, -16, "soul_lantern[hanging=true]");
        k.box(-6, 8, -6, 6, 8, -6, "stripped_dark_oak_log[axis=x]");
        k.box(-6, 8, -16, 6, 8, -16, "stripped_dark_oak_log[axis=x]");
        for (int z = -4; z >= -20; z -= 4) {
            if (soldiers) {
                k.bed(-5, 1, z, "blue");
                k.bed(5, 1, z, "light_blue");
            } else {
                for (int s : new int[] {-1, 1}) {
                    k.box(s * 6, 1, z, s * 6, 3, z + 1, BOOKS);
                    k.b(s * 4, 1, z, "lectern[facing=" + (s > 0 ? "west" : "east") + "]");
                    k.b(s * 2, 1, z + 1, "dark_oak_slab[type=top]");
                    k.b(s * 2, 2, z + 1, "white_candle[candles=2,lit=true]");
                }
            }
        }
        k.chest(0, 1, -22);
        k.b(-2, 1, -22, soldiers ? "smithing_table" : "cartography_table");
        k.b(2, 1, -22, soldiers ? "target" : "enchanting_table");
        k.person(0, 1, -5, soldiers);
        k.person(0, 1, -11, soldiers);
        k.person(0, 1, -18, soldiers);
    }

    /** La torre de un vidente: angosta, con un techo en punta y un ojo chico que mira la calle. */
    private static void seer(Kit k) {
        k.place("torre_hechicero", 0, 1, 2);
        Kit c = k.at(0, 0, -6, 0);
        int h = 17;
        c.cyl(0, 0, 6, 0, 0, TILE);
        c.revolve(0, 0, 1, h, t -> 4.6 - 0.8 * Math.sin(t * Math.PI), TILE);
        c.revolve(0, 0, 1, h - 1, t -> 3.2 - 0.6 * Math.sin(t * Math.PI), "air");
        c.ring(0, 0, 5.6, 1.4, h, h, SEA);
        c.cone(0, 0, 5.6, h + 1, 13, SEA);
        c.box(0, h + 13, 0, 0, h + 16, 0, "deepslate_tile_wall");
        for (int f : new int[] {6, 12}) {
            c.cyl(0, 0, 3, f, f, "dark_oak_planks");
            c.b(1, f - 1, 0, "soul_lantern[hanging=true]");
        }
        for (int i = 1; i < 4; i++) {
            Kit s = c.at(0, 0, 0, i);
            s.box(0, 8, 2, 0, 10, 5, "air");
            s.box(0, 8, 3, 0, 10, 3, "light_blue_stained_glass_pane");
        }
        eye(c, 0, 9, 3, 2);
        for (int y = 1; y <= h - 3; y++) {
            c.b(0, y, -2, "ladder[facing=south]");
            c.b(0, y, -3, "deepslate_tiles");
        }
        c.box(-1, 1, 2, 1, 3, 5, "air");
        c.box(-1, 0, 3, 1, 0, 6, STREET);
        c.b(-2, 1, 0, "enchanting_table");
        c.b(2, 1, 0, "brewing_stand");
        c.b(2, 7, 0, "cauldron");
        c.b(-2, 7, 0, "crying_obsidian");
        c.b(-2, 8, 0, "amethyst_cluster[facing=up]");
        c.chest(1, 13, -1);
        c.person(0, 1, 1, false);
        c.person(0, 7, 1, false);
    }

    // ------------------------------------------------------------------ paisaje

    private static void monolith(Kit k) {
        int h = 5 + k.rnd.nextInt(6);
        k.box(-1, 0, -1, 1, 1, 1, TILE);
        k.box(0, 2, 0, 0, h, 0, k.rnd.nextInt(3) == 0 ? "crying_obsidian|obsidian*3" : "chiseled_deepslate|polished_deepslate*2");
        k.b(0, h + 1, 0, "sea_lantern");
        k.b(0, h + 2, 0, "deepslate_tile_slab[type=bottom]");
    }

    /** Un arbol que se congelo parado. */
    private static void frozenTree(Kit k) {
        int h = 5 + k.rnd.nextInt(4);
        k.limb(0, 0, 0, 0, h, 0, 0.9, 0.3, "spruce_wood[axis=y]*3|packed_ice");
        for (int i = 0; i < 6; i++) {
            double a = i * 1.1 + k.rnd.nextDouble();
            k.limb(0, h - i % 4, 0, Math.cos(a) * 3.2, h + 1 + i % 2, Math.sin(a) * 3.2, 0.2, 0.1, "packed_ice*2|spruce_wood[axis=y]");
        }
    }

    private static void readingStand(Kit k) {
        k.box(-1, 0, -1, 1, 0, 1, "polished_deepslate");
        k.b(0, 1, 0, "lectern[facing=south]");
        k.box(-1, 1, -1, 1, 2, -1, BOOKS);
        k.b(-1, 3, -1, "blue_candle[candles=2,lit=true]");
        k.b(1, 3, -1, "blue_candle[candles=3,lit=true]");
    }
}
