// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Meidris II, selva, pantano y Twilight Forest: ciudad elfica. Palacio de torres de loto sobre el agua, arboles gigantes con casas en la copa y puentes colgantes. */
final class CityMeidrisElven {
    private static final String IVORY = "end_stone_bricks*6|birch_planks|smooth_sandstone";
    private static final String COPPER = "waxed_oxidized_cut_copper*4|waxed_oxidized_copper*2|waxed_weathered_cut_copper";
    private static final String BARK = "birch_wood[axis=y]*2|stripped_birch_wood[axis=y]*4|stripped_oak_wood[axis=y]";
    private static final String LEAVES = "azalea_leaves[persistent=true]*3|oak_leaves[persistent=true]*3|flowering_azalea_leaves[persistent=true]";
    private static final String STREET = "end_stone_bricks*3|moss_block|mossy_cobblestone|mossy_stone_bricks";
    private static final String POST = "stripped_birch_log[axis=y]";
    private static final String GLOW = "shroomlight";
    private static final String[] STUFF = {"bookshelf", "barrel[facing=up]", "flowering_azalea", "potted_flowering_azalea_bush", "loom[facing=@]", "lime_wool",
            "birch_stairs[facing=@,half=bottom]", "lectern[facing=@]", "brewing_stand", "fletching_table"};

    private CityMeidrisElven() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        k.shape(radius / 112.0, 0, 1, 0, -120, 40, -100, 78, -72, 102, -34, 110, 6, 96, 44, 66, 78, 30, 102, 0, 122, -30, 102, -66, 78, -96, 44, -110, 6, -102, -34,
                -78, -72, -40, -100);
        k.ground(radius, "natural");
        if (size == 2) {
            Kit palace = k.at(0, 0, -26, 0);
            palace.takeDisc(56);
            int[][] trees = {{-80, 32}, {-49, 58}, {-22, 74}, {80, 32}, {49, 58}, {22, 74}};
            for (int[] t : trees) {
                k.at(t[0], 0, t[1], 0).takeDisc(8);
            }
            Kit spireA = k.at(-86, 0, -20, 0);
            spireA.takeDisc(9);
            Kit spireB = k.at(86, 0, -20, 0);
            spireB.takeDisc(9);
            k.path(0, 30, 0, 116, 3, STREET);
            // calles como las nervaduras de una hoja
            for (int s : new int[] {-1, 1}) {
                k.path(0, 38, s * 104, 0, 2, STREET);
                k.path(0, 62, s * 72, 36, 2, STREET);
                k.path(0, 96, s * 58, 74, 2, STREET);
                k.path(s * 56, -26, s * 92, -40, 2, STREET);
                k.path(s * 44, -64, s * 72, -76, 2, STREET);
            }
            palace(palace);
            for (int i = 0; i < trees.length; i++) {
                giantTree(k.at(trees[i][0], 0, trees[i][1], i % 4), 44, 20);
            }
            for (int s = 0; s < 6; s += 3) {
                bridge(k, trees[s][0], trees[s][1], trees[s + 1][0], trees[s + 1][1], 21, 9);
                bridge(k, trees[s + 1][0], trees[s + 1][1], trees[s + 2][0], trees[s + 2][1], 21, 9);
            }
            bridge(k, trees[2][0], trees[2][1], trees[5][0], trees[5][1], 21, 9);
            tower(spireA, 5, 34);
            tower(spireB, 5, 34);
            k.fillStreets(108, 3, 4, STREET, new Lot(7, 22, 5, c -> hall(c, 7, 22)), new Lot(6, 13, 4, c -> tower(c.at(0, 0, -6, 0), 4, 22)),
                    new Lot(5, 11, 14, c -> pod(c, 5)), new Lot(4, 9, 16, c -> pod(c, 4)));
        } else if (size == 1) {
            Kit shrine = k.at(0, 0, -28, 0);
            shrine.takeDisc(26);
            int[][] trees = {{-42, 31}, {-17, 48}, {42, 31}};
            for (int[] t : trees) {
                k.at(t[0], 0, t[1], 0).takeDisc(8);
            }
            k.path(0, -2, 0, 84, 2.4, STREET);
            for (int s : new int[] {-1, 1}) {
                k.path(0, 12, s * 72, -12, 2, STREET);
                k.path(0, 34, s * 60, 12, 2, STREET);
                k.path(0, 64, s * 34, 54, 2, STREET);
            }
            lotusShrine(shrine);
            for (int i = 0; i < trees.length; i++) {
                giantTree(k.at(trees[i][0], 0, trees[i][1], i), 38, 17);
            }
            bridge(k, trees[0][0], trees[0][1], trees[1][0], trees[1][1], 18, 9);
            k.fillStreets(77, 3, 4, STREET, new Lot(7, 22, 2, c -> hall(c, 7, 22)), new Lot(6, 13, 2, c -> tower(c.at(0, 0, -6, 0), 4, 20)),
                    new Lot(5, 11, 7, c -> pod(c, 5)), new Lot(4, 9, 7, c -> pod(c, 4)));
        } else {
            k.at(0, 0, -18, 0).takeDisc(8);
            k.path(0, -8, 0, 50, 2, STREET);
            k.path(0, 8, 42, -6, 1.8, STREET);
            k.path(0, 8, -42, -6, 1.8, STREET);
            k.path(0, 28, 28, 18, 1.8, STREET);
            k.path(0, 28, -28, 18, 1.8, STREET);
            giantTree(k.at(0, 0, -18, 0), 34, 15);
            k.fillStreets(46, 3, 4, STREET, new Lot(7, 22, 1, c -> hall(c, 7, 22)), new Lot(5, 11, 3, c -> pod(c, 5)), new Lot(4, 9, 4, c -> pod(c, 4)));
        }
        trim(k, size);
        k.crowd(radius - 8, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 5, 4, 5 + size * 7, CityMeidrisElven::pond);
        k.scatter(radius - 5, 3, 6 + size * 9, c -> {
            c.box(0, 1, 0, 0, 5, 0, "birch_log[axis=y]");
            c.blob(0, 6, 0, 2.6, 2.2, LEAVES);
        });
        k.streetLights(radius - 3, 11, c -> {
            c.box(0, 1, 0, 0, 3, 0, "birch_fence");
            c.b(0, 4, 0, "stripped_birch_log[axis=y]");
            c.b(0, 5, 0, GLOW);
            c.b(0, 6, 0, "waxed_oxidized_cut_copper_slab[type=bottom]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, null, false, 4, 0, null,
                List.of(new Landmark(9, k -> giantTree(k, 34, 15)), new Landmark(26, CityMeidrisElven::lotusShrine)),
                new Lot[] {new Lot(7, 22, n / 3, c -> hall(c, 7, 22)), new Lot(6, 13, n / 3, c -> tower(c.at(0, 0, -6, 0), 4, 20)), new Lot(5, 11, n * 2, c -> pod(c, 5)),
                        new Lot(4, 9, n * 3, c -> pod(c, 4))},
                (k, count) -> k.scatter(k.bp.radius - 5, 4, count, CityMeidrisElven::pond), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ torres

    /** Torre de loto: capullo por gajos que termina en punta. */
    private static void lotus(Kit k, int x, int z, double r, int y, int h) {
        for (int i = 0; i < h; i++) {
            double t = (i + 0.5) / h;
            double rad = r * Math.pow(1 - t, 0.62) * (1 + 0.1 * Math.sin(t * Math.PI));
            double band = i % 5 == 4 ? 0.7 : 0;
            double next = r * Math.pow(Math.max(0, 1 - t - 1.0 / h), 0.62);
            int n = (int) Math.ceil(rad) + 2;
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    double d = Math.hypot(dx, dz);
                    double petal = 0.5 * Math.abs(Math.cos(Math.atan2(dz, dx) * 4));
                    if (d <= rad + band + petal && d > next - 1.5) {
                        k.b(x + dx, y + i, z + dz, i % 5 == 4 ? COPPER : IVORY);
                    }
                }
            }
        }
        k.box(x, y + h, z, x, y + h + 1, z, "waxed_oxidized_cut_copper");
        k.b(x, y + h + 2, z, GLOW);
        k.b(x, y + h + 3, z, "lightning_rod[facing=up]");
    }

    /** Aguja esbelta con balcones y techo en forma de hoja. */
    private static void tower(Kit k, int r, int h) {
        k.cyl(0, 0, r + 1, 0, 0, STREET);
        k.revolve(0, 0, 1, h, t -> r * (1 - 0.35 * t + 0.25 * t * t * t), IVORY);
        for (int y = 1; y <= h; y += 1) {
            if (y % 8 == 0 && y < h - 3) {
                k.cyl(0, 0, r - 1.6, y, y, "birch_planks");
                k.ring(0, 0, r - 0.3, 1, y, y, COPPER);
            }
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            for (int y = 10; y < h - 4; y += 8) {
                int e = (int) Math.round(r * 0.8);
                s.box(0, y, e - 1, 0, y + 2, e + 1, "air");
                s.box(-1, y - 1, e, 1, y - 1, e + 1, "birch_slab[type=top]");
            }
            s.limb(0, h - 4, r - 1, 0, h + 2, r + 2, 0.5, 0.4, POST);
        }
        k.cyl(0, 0, r + 2, h + 1, h + 1, "birch_planks|end_stone_bricks*2");
        k.ring(0, 0, r + 2, 1, h + 2, h + 2, "birch_fence");
        k.ring(0, 0, r - 1, 1, h + 2, h + 5, IVORY);
        for (int d = 0; d < 4; d++) {
            k.at(0, 0, 0, d).box(0, h + 2, r - 2, 0, h + 4, r, "air");
        }
        k.revolve(0, 0, h + 6, r * 4, t -> (r + 1.2) * (t < 0.12 ? 0.85 + t * 1.2 : Math.pow(Math.cos((t - 0.12) / 0.88 * Math.PI / 2), 1.25)), COPPER);
        k.b(0, h + 6 + r * 4, 0, GLOW);
        k.b(0, h + 7 + r * 4, 0, "lightning_rod[facing=up]");
        k.arch(0, 1, 1, 4, r - 1, r + 1, "air");
        k.box(-1, 0, r, 1, 0, r + 2, STREET);
        int lz = -(int) Math.round(r * 0.72) + 2;
        for (int y = 1; y <= h + 1; y++) {
            k.b(0, y, lz, "ladder[facing=south]");
            k.b(0, y, lz - 1, IVORY);
        }
        k.b(1, 4, 0, "lantern[hanging=true]");
        k.b(1, 5, 0, "birch_planks");
        k.b(1, h + 5, 0, "birch_planks");
        k.b(1, h + 4, 0, "lantern[hanging=true]");
        k.b(-1, 1, 0, "bookshelf");
        k.b(-1, 9, 0, "lectern[facing=east]");
        k.chest(1, h + 2, 0);
        k.person(1, 1, 1, false);
        for (int d = 0; d < 4; d++) {
            k.at(0, h + 2, 0, d).loophole(0, 0, r + 1, "birch_slab");
        }
        for (int y = 8; y < h - 3; y += 8) {
            k.archers(0, y + 1, 0, (int) Math.round(r * 0.8) - 2, "birch_slab");
        }
    }

    // ------------------------------------------------------------------ palacio

    /** Palacio de cinco torres de loto sobre tres terrazas, rodeado de agua con puentes. */
    private static void palace(Kit k) {
        k.wing(Blueprint.Wing.ROYAL, -27, 0, -27, 27, 40, 27);
        k.ring(0, 0, 53, 17, -3, -3, "clay|mud|moss_block");
        k.ring(0, 0, 53, 16, -2, 0, "water[level=0]");
        k.ring(0, 0, 54, 1.4, -3, 0, "mossy_cobblestone|mossy_stone_bricks|end_stone_bricks*2");
        k.cyl(0, 0, 37, -3, 0, "end_stone_bricks*3|mossy_stone_bricks|moss_block");
        for (int i = 0; i < 260; i++) {
            double a = k.rnd.nextDouble() * Math.PI * 2;
            double d = 40 + k.rnd.nextDouble() * 11;
            k.b((int) (Math.cos(a) * d), 1, (int) (Math.sin(a) * d), "lily_pad");
        }
        int y = 0;
        for (int i = 0; i < 3; i++) {
            int e = 26 - i * 5;
            k.box(-e, y + 1, -e, e, y + 3, e, IVORY);
            k.walls(-e, y + 1, -e, e, y + 1, e, "mossy_stone_bricks|end_stone_bricks*2");
            k.walls(-e - 1, y + 3, -e - 1, e + 1, y + 3, e + 1, COPPER);
            k.walls(-e, y + 4, -e, e, y + 4, e, "birch_fence");
            y += 3;
        }
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.steps(-3, 3, 30, 1, 9, "end_stone_brick", "end_stone_bricks");
            s.box(-3, 1, 26, 3, 3, 26, IVORY);
            // la escalinata cruza las terrazas de un tiron
            for (int i = 0; i < 9; i++) {
                s.air(-3, 2 + i, 30 - i, 3, 13, 30 - i);
            }
            s.box(-3, 9, 14, 3, 9, 21, "end_stone_bricks");
            s.air(-3, 10, 16, 3, 13, 21);
            for (int side : new int[] {-1, 1}) {
                for (int i = 0; i < 9; i++) {
                    s.box(side * 4, 1, 30 - i, side * 4, 2 + i, 30 - i, "end_stone_bricks*3|mossy_stone_bricks");
                }
                s.box(side * 4, 1, 31, side * 4, 4, 31, POST);
                s.b(side * 4, 5, 31, GLOW);
            }
            // puente sobre el agua
            for (int z = 36; z <= 56; z++) {
                int up = (int) Math.round(3 * Math.sin((z - 36) / 20.0 * Math.PI));
                s.box(-2, up, z, 2, up, z, "end_stone_bricks*2|birch_planks");
                s.air(-2, up + 1, z, 2, up + 1, z);
                for (int side : new int[] {-1, 1}) {
                    s.b(side * 3, up, z, "end_stone_bricks");
                    s.b(side * 3, up + 1, z, "end_stone_brick_wall");
                    if (z == 38 || z == 46 || z == 54) {
                        s.box(side * 3, up + 1, z, side * 3, up + 3, z, POST);
                        s.b(side * 3, up + 4, z, GLOW);
                    }
                }
            }
            // torres de esquina con galeria de arcos entre ellas
            lotus(s, 21, 21, 5.4, 4, 26);
            s.arch(21, 1, 4, 4, 13, 18, "air");
            s.cyl(21, 21, 3, 4, 7, "air");
            s.cyl(21, 21, 3, 3, 3, "moss_block|end_stone_bricks*2");
            s.b(21, 7, 21, "lantern[hanging=true]");
            s.b(21, 8, 21, IVORY);
            for (int x = -15; x <= 15; x += 3) {
                if (Math.abs(x) > 4) {
                    s.box(x, 4, 24, x, 8, 24, POST);
                    s.b(x, 7, 25, "birch_stairs[facing=north,half=top]");
                }
            }
            for (int side : new int[] {-1, 1}) {
                s.box(Math.min(side * 5, side * 16), 9, 22, Math.max(side * 5, side * 16), 9, 25, COPPER);
                s.box(Math.min(side * 5, side * 16), 10, 23, Math.max(side * 5, side * 16), 10, 24, "waxed_oxidized_cut_copper_slab[type=bottom]");
            }
        }
        // salas en las terrazas, con dos entradas al costado de la escalinata del frente
        for (int side : new int[] {-1, 1}) {
            Kit in = k.at(side * 12, 0, 0, 0);
            in.suite(-7, 7, -18, 18, 1, 4, 0, 26, 8, "end_stone_bricks*3|moss_block", "birch");
        }
        // santuario central
        k.box(-11, 10, -11, 11, 21, 11, IVORY);
        k.air(-9, 10, -9, 9, 20, 9);
        k.box(-9, 9, -9, 9, 9, 9, "moss_block|end_stone_bricks*4|birch_planks");
        k.walls(-12, 21, -12, 12, 21, 12, COPPER);
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(-4, 10, 11, 4, 22, 13, IVORY);
            s.gable(-4, 11, 4, 13, 22, 1, 2, "waxed_oxidized_cut_copper", "waxed_oxidized_cut_copper", IVORY);
            s.arch(0, 2, 10, 9, 9, 13, "air");
            for (int side : new int[] {-1, 1}) {
                s.arch(side * 7, 1, 12, 7, 10, 11, "lime_stained_glass");
                s.box(side * 8, 10, 8, side * 8, 20, 8, POST);
            }
            lotus(s, 9, 9, 3.6, 22, 17);
        }
        lotus(k, 0, 0, 8.6, 22, 38);
        k.cyl(0, 0, 5, 21, 27, "air");
        k.ring(0, 0, 3, 1, 9, 9, "end_stone_bricks");
        k.cyl(0, 0, 2, 9, 9, "water[level=0]");
        k.cyl(0, 0, 2, 8, 8, GLOW);
        k.b(0, 9, 0, "moss_block");
        k.b(0, 10, 0, "flowering_azalea");
        for (int x : new int[] {-6, 6}) {
            k.hang(x, 21, 0, 4, "lantern");
            k.hang(0, 21, x, 4, "lantern");
            k.b(x, 21, 0, IVORY);
            k.b(0, 21, x, IVORY);
        }
        k.box(-1, 10, -8, 1, 10, -7, "birch_planks");
        k.b(0, 11, -8, "birch_stairs[facing=north,half=bottom]");
        k.box(-1, 11, -9, 1, 14, -9, "flowering_azalea_leaves[persistent=true]|stripped_birch_wood[axis=y]");
        k.chest(-3, 10, -8);
        k.chest(3, 10, -8);
        k.person(0, 11, -7, false);
        k.person(-4, 10, 4, false);
        k.person(4, 10, 5, false);
        k.person(-3, 10, 15, true);
        k.person(3, 10, 15, true);
        k.person(-7, 4, 25, true);
    }

    /** Santuario de la villa: una torre de loto en un estanque. */
    private static void lotusShrine(Kit k) {
        k.place("santuario", 0, 1, 26);
        k.wing(Blueprint.Wing.SACRED, -12, 0, -12, 12, 40, 12);
        k.ring(0, 0, 24, 10, -3, -3, "clay|mud");
        k.ring(0, 0, 24, 9, -2, 0, "water[level=0]");
        k.ring(0, 0, 25, 1.4, -3, 0, "mossy_cobblestone|end_stone_bricks*2");
        k.cyl(0, 0, 15, -3, 0, "end_stone_bricks*3|moss_block");
        k.cyl(0, 0, 13, 1, 1, IVORY);
        k.cyl(0, 0, 11, 2, 2, IVORY);
        lotus(k, 0, 0, 8, 3, 34);
        k.cyl(0, 0, 5, 3, 9, "air");
        k.cyl(0, 0, 5, 2, 2, "moss_block|end_stone_bricks*3");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.arch(0, 1, 3, 5, 4, 10, "air");
            s.steps(-1, 1, 14, 1, 2, "end_stone_brick", "end_stone_bricks");
            lotus(s, 9, 9, 2.6, 2, 12);
            if (d % 2 == 0) {
                for (int z = 15; z <= 26; z++) {
                    s.box(-1, 0, z, 1, 0, z, "end_stone_bricks|birch_planks");
                    s.b(-2, 0, z, "end_stone_bricks");
                    s.b(2, 0, z, "end_stone_bricks");
                    s.b(-2, 1, z, "end_stone_brick_wall");
                    s.b(2, 1, z, "end_stone_brick_wall");
                }
            }
        }
        for (int d = 0; d < 4; d++) { // la azalea de siempre, en un cantero con ofrendas por los cuatro lados
            Kit s = k.at(0, 0, 0, d);
            s.b(0, 3, 1, "end_stone_brick_stairs[facing=north,half=top]");
            s.b(0, 4, 1, Altar.MEIDRIS.candle());
            s.b(1, 3, 1, "end_stone_brick_slab[type=top]");
            s.b(1, 4, 1, "potted_azalea_bush");
            s.b(3, 3, 3, Altar.MEIDRIS.candle());
        }
        k.b(0, 3, 0, "moss_block");
        k.b(0, 4, 0, "birch_log[axis=y]");
        k.b(0, 5, 0, Altar.MEIDRIS.relic());
        k.b(3, 9, 0, "lantern[hanging=true]");
        k.b(3, 10, 0, IVORY);
        k.b(-3, 9, 0, "lantern[hanging=true]");
        k.b(-3, 10, 0, IVORY);
        k.chest(-4, 3, -1);
        k.person(2, 3, 2, false);
        k.person(-1, 3, 11, true);
    }

    // ------------------------------------------------------------------ arboles habitados

    /** Arbol gigante con escalera caracol, casa en la plataforma y copa enorme. y = altura de la plataforma. */
    private static void giantTree(Kit k, int h, int y) {
        k.place("arbol_gigante", 0, 1, 9);
        k.limb(0, -2, 0, 0, h * 0.5, 0, 4.2, 3, BARK);
        k.limb(0, h * 0.5, 0, 0, h, 0, 3, 1.8, BARK);
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.4;
            k.limb(Math.cos(a) * 3, 4, Math.sin(a) * 3, Math.cos(a) * 7.5, 0, Math.sin(a) * 7.5, 1.2, 0.5, BARK);
        }
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4 + 0.5;
            double len = 7 + i % 3 * 3;
            double y0 = h * (0.7 + 0.03 * i);
            k.limb(0, y0, 0, Math.cos(a) * len, y0 + 5, Math.sin(a) * len, 1.3, 0.5, BARK);
            k.blob((int) (Math.cos(a) * len), (int) y0 + 6, (int) (Math.sin(a) * len), 6, 3.6, LEAVES);
        }
        k.blob(0, h + 3, 0, 8, 5, LEAVES);
        // plataforma con baranda y casa anular alrededor del tronco
        k.ring(0, 0, 9, 6, y, y, "birch_planks*4|stripped_birch_wood[axis=x]");
        k.ring(0, 0, 9, 1, y + 1, y + 1, "birch_fence");
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.limb(0, y - 5, 3, 0, y - 1, 8, 0.5, 0.5, POST);
            s.b(0, y + 1, 9, "air");
            s.b(6, y + 1, 6, "birch_fence");
            s.b(6, y + 2, 6, GLOW);
        }
        k.ring(0, 0, 6, 1, y + 1, y + 4, "birch_planks|stripped_birch_wood[axis=y]*3");
        k.revolve(0, 0, y + 5, 7, t -> 7.6 * Math.pow(1 - t, 0.8) + 2.2 * t, COPPER);
        for (int d = 0; d < 4; d++) {
            Kit s = k.at(0, 0, 0, d);
            s.box(0, y + 1, 6, 0, y + 2, 6, "air");
            s.box(4, y + 2, 4, 5, y + 3, 5, "lime_stained_glass_pane|birch_planks");
        }
        k.soft(4, y + 1, -2, "bookshelf");
        k.soft(-4, y + 1, 2, "fletching_table");
        k.soft(-4, y + 1, -2, "barrel[facing=up]");
        k.b(4, y + 4, 2, "lantern[hanging=true]");
        k.b(4, y + 5, 2, "birch_planks");
        k.b(-4, y + 4, -2, "lantern[hanging=true]");
        k.b(-4, y + 5, -2, "birch_planks");
        if (k.rnd.nextBoolean()) {
            k.b(-4, y + 1, -1, "chest[facing=west]"); // del otro lado del hueco de la escalera
        }
        k.person(0, y + 1, 5, false);
        k.person(1, y + 1, -8, true);
        // escalera caracol pegada al tronco
        int steps = y * 2;
        for (int i = 0; i <= steps; i++) {
            double a = i * 0.21 + Math.PI / 2 - steps * 0.21;
            int sy = 1 + i / 2;
            for (double rr = 4.6; rr <= 6.4; rr += 0.6) {
                int x = (int) Math.round(Math.cos(a) * rr);
                int z = (int) Math.round(Math.sin(a) * rr);
                if (sy < y) {
                    k.b(x, sy, z, i % 2 == 0 ? "birch_slab[type=bottom]" : "birch_slab[type=top]");
                } else {
                    k.b(x, y, z, "birch_slab[type=top]");
                }
                for (int c = sy + 1; c <= sy + 3; c++) {
                    if (c <= y && c > sy) {
                        k.b(x, c, z, "air");
                    }
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            int x = k.rnd.nextInt(19) - 9;
            int z = k.rnd.nextInt(19) - 9;
            for (int yy = y + 12; yy < h + 9; yy++) {
                if (!k.empty(x, yy, z)) {
                    int len = 2 + k.rnd.nextInt(4);
                    boolean open = true;
                    for (int c = 1; c <= len; c++) {
                        open &= k.empty(x, yy - c, z);
                    }
                    for (int c = 1; c <= len && open; c++) {
                        k.b(x, yy - c, z, c == len ? "cave_vines[age=25,berries=true]" : "cave_vines_plant[berries=true]|cave_vines_plant[berries=false]");
                    }
                    break;
                }
            }
        }
    }

    /** Puente colgante entre dos plataformas de altura y; edge = radio de la plataforma. */
    private static void bridge(Kit k, int x0, int z0, int x1, int z1, int y, int edge) {
        double len = Math.hypot(x1 - x0, z1 - z0);
        double ux = (x1 - x0) / len;
        double uz = (z1 - z0) / len;
        int top = y - 1;
        for (double s = edge - 1; s <= len - edge + 1; s += 0.35) {
            double t = (s - edge) / (len - edge * 2);
            double sag = 2 * 1.6 * Math.sin(Math.max(0, Math.min(1, t)) * Math.PI);
            int half = (int) Math.round(sag);
            int by = top - half / 2;
            String slab = half % 2 == 0 ? "birch_slab[type=top]" : "birch_slab[type=bottom]";
            for (double w = -1.6; w <= 1.6; w += 0.4) {
                int x = (int) Math.round(x0 + ux * s - uz * w);
                int z = (int) Math.round(z0 + uz * s + ux * w);
                if (Math.abs(w) > 1.3) {
                    if (k.empty(x, by, z)) {
                        k.b(x, by, z, "birch_planks");
                    }
                    if (k.empty(x, by + 1, z)) {
                        k.b(x, by + 1, z, "birch_fence");
                    }
                }
            }
            for (double w = -0.9; w <= 0.9; w += 0.45) {
                int x = (int) Math.round(x0 + ux * s - uz * w);
                int z = (int) Math.round(z0 + uz * s + ux * w);
                k.b(x, by, z, slab);
                k.air(x, by + 1, z, x, by + 2, z);
            }
        }
    }

    // ------------------------------------------------------------------ casas

    /** Techo de hoja: seccion en ojiva con la cumbrera que se levanta en las puntas. Largo en z. */
    private static void leafRoof(Kit k, int half, int z0, int z1, int y, int h) {
        for (int z = z0; z <= z1; z++) {
            double e = Math.abs((z - (z0 + z1) / 2.0) / ((z1 - z0) / 2.0));
            int lift = (int) Math.round(3 * Math.pow(e, 4));
            int prev = -1;
            for (int x = half; x >= 0; x--) {
                int top = (int) Math.round(h * Math.pow(1 - Math.pow((double) x / (half + 0.6), 1.7), 0.9)) + lift;
                for (int yy = prev < 0 ? lift : prev; yy <= top; yy++) {
                    k.b(x, y + yy, z, COPPER);
                    k.b(-x, y + yy, z, COPPER);
                }
                prev = Math.max(0, top);
            }
        }
    }

    private static void hall(Kit k, int h, int d) {
        int back = 1 - d;
        k.box(-h + 1, 0, back + 1, h - 1, 0, -1, "end_stone_bricks|birch_planks*2");
        k.box(-h + 1, 1, back + 2, h - 1, 1, -2, "end_stone_bricks");
        k.walls(-h + 1, 2, back + 2, h - 1, 5, -2, IVORY);
        k.air(-h + 2, 2, back + 3, h - 2, 9, -3);
        for (int z = -2; z >= back + 2; z -= 4) {
            for (int s : new int[] {-1, 1}) {
                k.box(s * (h - 1), 1, z, s * (h - 1), 6, z, POST);
                k.limb(s * h, 1, z, s * (h - 1), 6, z, 0.3, 0.3, POST);
                if (z - 2 > back + 2) {
                    k.box(s * (h - 1), 3, z - 2, s * (h - 1), 4, z - 2, "lime_stained_glass_pane");
                }
            }
        }
        leafRoof(k, h, back, 0, 6, 8);
        for (int z : new int[] {back + 2, -2}) {
            for (int x = -h + 2; x <= h - 2; x++) {
                int top = 5 + (int) (8 * Math.pow(1 - Math.pow(Math.abs(x) / (h + 0.6), 1.7), 0.9));
                k.box(x, 6, z, x, top, z, IVORY);
            }
            k.arch(0, 2, 6, 6, z, z, "lime_stained_glass");
        }
        k.arch(0, 1, 2, 4, -2, -2, "air");
        k.box(-1, 1, -1, 1, 1, -1, "end_stone_brick_stairs[facing=north,half=bottom]");
        for (int z = -6; z >= back + 5; z -= 6) {
            k.hang(0, 13, z, 3, "lantern");
        }
        k.box(-1, 2, -12, 1, 2, -8, "birch_slab[type=top]");
        k.b(0, 3, -10, "potted_flowering_azalea_bush");
        k.bed(-h + 3, 2, back + 6, "lime");
        k.chest(0, 2, back + 3);
        k.person(3, 2, -8, false);
        k.person(-3, 2, -12, false);
    }

    /** Casa capullo: cuerpo redondeado, puerta en arco y punta de hoja. */
    private static void pod(Kit k, int r) {
        Kit c = k.at(0, 0, -r, 0);
        c.cyl(0, 0, r, 0, 0, "birch_planks*3|end_stone_bricks");
        c.revolve(0, 0, 1, 5, t -> r * (0.9 + 0.12 * Math.sin(t * Math.PI)), IVORY);
        c.cyl(0, 0, r - 1.5, 1, 5, "air");
        c.ring(0, 0, r + 0.4, 1, 5, 5, COPPER);
        c.revolve(0, 0, 6, r * 2, t -> (r + 0.8) * Math.pow(Math.cos(t * Math.PI / 2), 0.8) * (1 - 0.25 * t), COPPER);
        c.b(0, 6 + r * 2, 0, "lightning_rod[facing=up]");
        for (int d = 1; d < 4; d++) {
            c.at(0, 0, 0, d).box(0, 2, r - 1, 0, 3, r, "lime_stained_glass");
        }
        c.box(0, 1, r - 1, 0, 2, r, "air");
        c.box(-1, 1, r, -1, 3, r, POST);
        c.box(1, 1, r, 1, 3, r, POST);
        c.box(0, 3, r - 1, 0, 3, r, "stripped_birch_wood[axis=x]");
        c.door(0, 1, r - 1, "birch");
        c.b(1, 5, 0, "lantern[hanging=true]");
        c.b(1, 6, 0, "birch_planks");
        int e = r - 2;
        c.soft(-e, 1, 0, STUFF[c.rnd.nextInt(STUFF.length)].replace("@", "east"));
        c.soft(e, 1, 0, STUFF[c.rnd.nextInt(STUFF.length)].replace("@", "west"));
        c.soft(e, 1, -1, STUFF[c.rnd.nextInt(STUFF.length)].replace("@", "west"));
        c.bed(0, 1, -e + 1, "lime");
        if (c.rnd.nextInt(4) == 0) {
            c.chest(1, 1, -e);
        }
        c.b(-2, 1, r + 1, "flowering_azalea");
        c.person(0, 1, 1, false);
    }

    private static void pond(Kit k) {
        k.cyl(0, 0, 4, -2, 0, "moss_block*3|mossy_cobblestone|clay");
        k.cyl(0, 0, 3, -1, 0, "water[level=0]");
        k.b(0, 0, 0, "moss_block");
        k.b(0, 1, 0, "end_stone_brick_wall");
        k.b(0, 2, 0, GLOW);
        k.b(2, 1, 0, "lily_pad");
        k.b(-1, 1, 2, "lily_pad");
        for (int i = 0; i < 4; i++) {
            k.at(0, 0, 0, i).b(4, 1, 1, "fern|flowering_azalea|moss_carpet");
        }
    }
}
