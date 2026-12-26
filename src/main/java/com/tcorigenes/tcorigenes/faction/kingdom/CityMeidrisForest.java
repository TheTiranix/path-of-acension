// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.kingdom.Kit.Lot;
import com.tcorigenes.tcorigenes.faction.kingdom.Suburbs.Landmark;
import java.util.List;

/** Meidris I, bosques: castro celta y druida. Roble sagrado, gran salon redondo, torres de piedra seca, circulo de piedras, tumulo y casas sobre el lago. */
final class CityMeidrisForest {
    private static final String THATCH = "packed_mud*9|stripped_spruce_wood[axis=y]*3|moss_block";
    private static final String DRYSTONE = "cobblestone*4|mossy_cobblestone*4|mossy_stone_bricks|stone_bricks";
    private static final String MEGALITH = "mossy_cobblestone*2|cobblestone*3|polished_andesite*2|mossy_stone_bricks";
    private static final String WATTLE = "packed_mud*4|mud_bricks*2|stripped_oak_wood[axis=y]";
    private static final String STREET = "dirt_path*6|coarse_dirt*2|gravel";
    private static final String POST = "stripped_oak_log[axis=y]";
    private static final String[] STUFF = {"barrel[facing=up]", "crafting_table", "loom[facing=@]", "hay_block", "composter", "potted_fern", "furnace[facing=@]",
            "decorated_pot[facing=@]", "green_wool", "cauldron", "oak_stairs[facing=@,half=bottom]"};

    private CityMeidrisForest() {
    }

    static void build(Kit k, int size) {
        int radius = Cities.RADIUS[size];
        k.shape(radius / 112.0, 4, 2, -24, -112, 24, -112, 56, -108, 88, -82, 102, -48, 97, -18, 97, 18, 112, 48, 108, 94, 66, 112, 24, 98, -24, 98,
                -58, 104, -96, 86, -106, 50, -94, 18, -94, -18, -112, -48, -104, -88, -62, -112);
        k.ground(radius, "natural");
        if (size == 2) {
            Kit oak = k.at(0, 0, 0, 0);
            oak.takeDisc(15);
            Kit hall = k.at(0, 0, -38, 0);
            hall.at(0, 0, -21, 0).takeDisc(26);
            Kit broch = k.at(50, 0, -42, 1);
            broch.at(0, 0, -11, 0).takeDisc(17);
            Kit circle = k.at(-56, 0, -42, 0);
            circle.takeDisc(23);
            Kit mound = k.at(-34, 0, 44, 3);
            mound.at(0, 0, -20, 0).takeDisc(24);
            Kit lake = k.at(52, 0, 42, 0);
            lake.takeDisc(27);
            k.ringRoad(20, 4, STREET);
            k.path(0, 18, 0, 116, 2.4, STREET);
            k.path(0, -18, 0, -40, 2.4, STREET);
            k.path(18, 0, 110, 0, 2.2, STREET);
            k.path(-18, 0, -110, 0, 2.2, STREET);
            k.path(48, 0, 48, -42, 1.8, STREET);
            k.path(-56, 0, -56, -22, 1.8, STREET);
            k.path(-26, 0, -26, 46, 1.8, STREET);
            k.path(-26, 46, -16, 80, 1.8, STREET);
            k.path(-36, 80, 40, 80, 1.8, STREET);
            k.path(18, 10, 18, 80, 1.8, STREET);
            k.path(18, 36, 27, 36, 1.8, STREET);
            k.path(30, 0, 34, -78, 1.8, STREET);
            k.path(-30, 0, -36, -80, 1.8, STREET);
            k.path(81, 0, 81, -34, 1.8, STREET);
            rampart(k, 98);
            sacredOak(oak, 1);
            greatHall(hall, 19);
            broch(broch, 10, 27);
            stoneCircle(circle, 18);
            mound(mound, 19);
            crannog(lake, 25, 21);
            k.fillStreets(90, 3, 2, STREET, new Lot(5, 20, 5, CityMeidrisForest::longhouse), new Lot(7, 15, 8, c -> round(c, 6)),
                    new Lot(6, 13, 12, c -> round(c, 5)), new Lot(4, 8, 8, CityMeidrisForest::granary), new Lot(5, 11, 14, c -> round(c, 4)));
            pens(k, 90, 6);
        } else if (size == 1) {
            Kit oak = k.at(0, 0, -30, 0);
            oak.takeDisc(15);
            Kit broch = k.at(-30, 0, -24, 3);
            broch.at(0, 0, -9, 0).takeDisc(14);
            Kit circle = k.at(36, 0, -32, 0);
            circle.takeDisc(17);
            Kit lake = k.at(31, 0, 31, 0);
            lake.takeDisc(21);
            k.path(0, -14, 0, 84, 2.2, STREET);
            k.path(-84, 0, 84, 0, 2, STREET);
            k.path(-28, -24, -28, 0, 1.8, STREET);
            k.path(-28, 0, -28, 54, 1.8, STREET);
            k.path(36, 0, 36, -16, 1.8, STREET);
            k.path(-50, 34, 0, 34, 1.8, STREET);
            rampart(k, 70);
            sacredOak(oak, 0.8);
            broch(broch, 8, 20);
            stoneCircle(circle, 14);
            crannog(lake, 19, 17);
            k.fillStreets(62, 3, 2, STREET, new Lot(5, 20, 2, CityMeidrisForest::longhouse), new Lot(7, 15, 4, c -> round(c, 6)),
                    new Lot(6, 13, 6, c -> round(c, 5)), new Lot(4, 8, 4, CityMeidrisForest::granary));
            pens(k, 62, 4);
        } else {
            Kit circle = k.at(0, 0, -20, 0);
            circle.takeDisc(14);
            k.path(0, -4, 0, 50, 2, STREET);
            k.path(-40, 8, 40, 8, 1.8, STREET);
            stoneCircle(circle, 10);
            k.fillStreets(42, 3, 2, STREET, new Lot(7, 15, 2, c -> round(c, 6)), new Lot(6, 13, 4, c -> round(c, 5)), new Lot(4, 8, 2, CityMeidrisForest::granary));
            pens(k, 42, 2);
        }
        trim(k, size);
        k.crowd(radius - 14, size);
    }

    /** Los arboles, los faroles y lo que va suelto: igual en el casco y en los barrios de afuera. */
    private static void trim(Kit k, int size) {
        int radius = k.bp.radius;
        k.scatter(radius - 4, 2, 6 + size * 9, c -> {
            int h = 2 + c.rnd.nextInt(3);
            c.box(0, 1, 0, 0, h, 0, MEGALITH);
            c.b(0, h + 1, 0, "moss_carpet");
            c.b(1, 1, 0, "fern|moss_carpet|red_mushroom");
        });
        k.scatter(radius - 4, 4, 5 + size * 7, c -> c.tree(6 + c.rnd.nextInt(3), 3.4, "oak_log[axis=y]", "oak"));
        k.streetLights(radius - 3, 11, c -> {
            c.box(0, 1, 0, 0, 3, 0, "oak_fence");
            c.b(0, 4, 0, "stripped_oak_log[axis=y]");
            c.b(0, 5, 0, "lantern[hanging=false]");
        });
    }

    /** Los barrios de afuera: ver Suburbs. */
    static Suburbs.Style suburb(int size) {
        int n = new int[] {1, 3, 8}[size];
        return new Suburbs.Style(STREET, null, false, 2, size == 2 ? 14 : size == 1 ? 12 : 0, CityMeidrisForest::rampart,
                List.of(new Landmark(14, k -> stoneCircle(k, 10)), new Landmark(15, k -> sacredOak(k, 0.8)), new Landmark(24, k -> mound(k.at(0, 0, 20, 0), 19)),
                        new Landmark(14, k -> broch(k.at(0, 0, 9, 0), 8, 20))),
                new Lot[] {new Lot(5, 20, n / 3, CityMeidrisForest::longhouse), new Lot(7, 15, n, c -> round(c, 6)), new Lot(6, 13, n * 2, c -> round(c, 5)),
                        new Lot(4, 8, n / 2, CityMeidrisForest::granary), new Lot(5, 11, n * 2, c -> round(c, 4))},
                (k, count) -> pens(k, k.bp.radius - 6, count), k -> trim(k, size));
    }

    // ------------------------------------------------------------------ defensa

    /** Terraplen con empalizada, foso afuera y puertas de madera con torre. */
    private static void rampart(Kit k, int r) {
        int[] all = k.span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = k.far(x, z);
                if (d > r - 6 && d < r + 11) {
                    k.take(x, z, x, z);
                    boolean gate = Math.abs(x) < 5 || Math.abs(z) < 5;
                    if (gate) {
                        if (Math.min(Math.abs(x), Math.abs(z)) < 3) {
                            k.b(x, 0, z, STREET);
                        }
                        continue;
                    }
                    if (d <= r + 2) {
                        int h = (int) Math.round(Math.max(0, 4.4 - Math.abs(d - (r - 1.5)) * 1.2));
                        if (h > 0) {
                            k.box(x, 1, z, x, h, z, "dirt");
                            k.b(x, h, z, "grass_block[snowy=false]*4|moss_block|coarse_dirt");
                        }
                        if (d > r - 0.6 && d <= r + 0.4) {
                            k.box(x, h, z, x, h + 4 + (x * 3 + z * 5 & 1), z, "spruce_log[axis=y]*3|stripped_spruce_log[axis=y]");
                        }
                    } else if (d > r + 4 && d <= r + 8) {
                        int depth = d > r + 5 && d <= r + 7 ? 3 : 1;
                        k.box(x, -depth, z, x, 0, z, "air");
                        k.b(x, -depth - 1, z, "coarse_dirt*3|mud|moss_block");
                        if (depth == 3 && k.rnd.nextInt(9) == 0) {
                            k.b(x, -depth, z, "spruce_fence");
                        }
                    }
                }
            }
        }
        k.gates(r, g -> {
            for (int s : new int[] {-1, 1}) {
                // muros que se meten hacia adentro y forman el pasillo
                g.box(s * 4, 1, -10, s * 5, 4, 1, DRYSTONE);
                g.box(s * 4, 5, -10, s * 4, 6, 1, "spruce_log[axis=y]");
                g.box(s * 6, 1, -3, s * 6, 3, 1, "dirt");
                g.b(s * 3, 4, 2, "wall_torch[facing=south]");
                g.b(s * 4, 4, 1, "spruce_log[axis=y]");
                g.watch(s * 2, 1, 3);
            }
            g.box(-5, 7, -5, 5, 7, 1, "spruce_planks");
            g.posts(-5, -5, 5, 1, 1, 12, "spruce_log[axis=y]");
            g.walls(-5, 8, -5, 5, 8, 1, "spruce_fence");
            g.hip(-5, -5, 5, 1, 12, 1, 4, "spruce", "spruce_planks");
            g.box(-3, 7, 2, 3, 7, 2, "stripped_oak_log[axis=x]");
            g.b(0, 8, 2, "skeleton_skull[rotation=0]");
            g.b(0, 11, -2, "lantern[hanging=true]");
            g.b(0, 12, -2, "spruce_planks");
            for (int y = 1; y <= 7; y++) {
                g.b(-3, y, -4, "ladder[facing=east]");
            }
            g.person(0, 8, -2, true);
        }, 0, 1, 2, 3);
    }

    // ------------------------------------------------------------------ arbol sagrado

    private static void sacredOak(Kit k, double s) {
        k.place("roble_sagrado", 0, 1, (int) (14 * s));
        k.wing(Blueprint.Wing.SACRED, -15, 0, -15, 15, 50, 15);
        String bark = "oak_wood[axis=y]*5|stripped_oak_wood[axis=y]|mossy_cobblestone";
        int h = (int) (34 * s);
        k.cyl(0, 0, 13 * s, 0, 0, "moss_block*4|grass_block[snowy=false]*2|rooted_dirt");
        k.limb(0, 0, 0, 0, h * 0.55, 0, 5.4 * s, 3.8 * s, bark);
        k.limb(0, h * 0.55, 0, 1, h, 0, 3.8 * s, 2.6 * s, bark);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + 0.3;
            k.limb(Math.cos(a) * 4 * s, 5 * s, Math.sin(a) * 4 * s, Math.cos(a) * 12 * s, 0, Math.sin(a) * 12 * s, 1.5 * s, 0.6, bark);
        }
        String leaves = "oak_leaves[persistent=true]*6|azalea_leaves[persistent=true]*2|flowering_azalea_leaves[persistent=true]";
        for (int i = 0; i < 11; i++) {
            double a = i * 2.4;
            double len = (9 + i % 3 * 3.5) * s;
            double y0 = h * (0.5 + 0.045 * i);
            double x = Math.cos(a) * len;
            double z = Math.sin(a) * len;
            double y = y0 + 6 * s;
            k.limb(0, y0, 0, x, y, z, 1.7 * s, 0.7, bark);
            k.blob((int) x, (int) y + 2, (int) z, 7 * s, 4.4 * s, leaves);
        }
        k.blob(0, h + 3, 0, 9.5 * s, 6 * s, leaves);
        for (int i = 0; i < 26; i++) {
            int x = (int) ((k.rnd.nextDouble() - 0.5) * 30 * s);
            int z = (int) ((k.rnd.nextDouble() - 0.5) * 30 * s);
            for (int y = 8; y < h + 10; y++) {
                if (!k.empty(x, y, z)) {
                    if (k.empty(x, y - 1, z) && k.empty(x, y - 3, z)) {
                        k.b(x, y - 1, z, "chain[axis=y]");
                        k.b(x, y - 2, z, "lantern[hanging=true]");
                    }
                    break;
                }
            }
        }
        // capilla dentro del tronco
        int e = (int) Math.round(3 * s);
        k.cyl(0, 0, e, 1, 5, "air");
        k.cyl(0, 0, e, 0, 0, "moss_block|stripped_oak_wood[axis=y]");
        k.box(-1, 1, 0, 1, 3, 10, "air");
        k.box(-1, 0, 0, 1, 0, (int) (15 * s), STREET);
        k.b(0, 1, -e + 1, "mossy_stone_bricks");
        k.b(0, 2, -e + 1, "flowering_azalea");
        k.chest(1, 1, -e + 1);
        k.b(0, 5, 0, "lantern[hanging=true]");
        k.b(0, 6, 0, bark);
        k.person(-1, 1, 0, false);
        k.person(2, 1, (int) (14 * s), false);
    }

    // ------------------------------------------------------------------ edificios

    /** Casa redonda de barro con techo conico de paja; r es el radio del muro. Frente en z=0. */
    private static void round(Kit k, int r) {
        Kit c = k.at(0, 0, -r - 1, 0);
        c.cyl(0, 0, r, 0, 0, "packed_mud*3|coarse_dirt|dirt_path");
        c.ring(0, 0, r, 1, 1, 1, DRYSTONE);
        c.ring(0, 0, r, 1, 2, 3, WATTLE);
        c.cyl(0, 0, r - 1, 1, 3, "air");
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            c.box((int) Math.round(Math.sin(a) * r), 1, (int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), 4, (int) Math.round(Math.cos(a) * r), POST);
        }
        int h = (int) Math.round(r * 1.5) + 1;
        c.cone(0, 0, r + 1.6, 4, h, THATCH);
        c.b(0, 4 + h, 0, "oak_fence");
        // porche
        c.box(-1, 1, r, 1, 3, r + 1, WATTLE);
        c.box(0, 1, r - 1, 0, 2, r + 1, "air");
        c.box(-1, 4, r, 1, 4, r + 2, THATCH);
        c.box(-1, 1, r + 1, -1, 3, r + 1, POST);
        c.box(1, 1, r + 1, 1, 3, r + 1, POST);
        c.door(0, 1, r, "oak");
        c.b(0, 1, 0, "campfire[lit=true]");
        c.b(0, 0, 0, "cobblestone");
        c.b(2, 3, -1, "lantern[hanging=true]");
        c.b(2, 4, -1, THATCH);
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * (0.35 + i * 0.22);
            int x = (int) Math.round(Math.sin(a) * (r - 1.4));
            int z = (int) Math.round(Math.cos(a) * (r - 1.4));
            if (c.empty(x, 1, z) && (x != 0 || z < 0)) {
                c.b(x, 1, z, STUFF[c.rnd.nextInt(STUFF.length)].replace("@", "south"));
            }
        }
        c.bed(-r + 2, 1, 1, "green");
        if (c.rnd.nextInt(4) == 0) {
            c.chest(1, 1, -r + 2);
        }
        c.person(1, 1, 1, false);
    }

    /** Gran salon redondo: tres anillos de postes, fogon central y techo de 28 bloques. */
    private static void greatHall(Kit k, int r) {
        k.place("gran_salon", 0, 1, 2);
        k.wing(Blueprint.Wing.ROYAL, -r - 2, 0, -r * 2 - 6, r + 2, 40, 4);
        Kit c = k.at(0, 0, -r - 2, 0);
        c.cyl(0, 0, r + 2, 0, 0, "packed_mud*3|gravel|coarse_dirt");
        c.cyl(0, 0, r, 0, 0, "oak_planks*3|spruce_planks*2|packed_mud");
        c.ring(0, 0, r, 1.5, 1, 2, DRYSTONE);
        c.ring(0, 0, r, 1, 3, 6, WATTLE);
        c.cyl(0, 0, r - 2, 1, 6, "air");
        for (int i = 0; i < 20; i++) {
            double a = (i + 0.5) * Math.PI / 10;
            int x = (int) Math.round(Math.sin(a) * r);
            int z = (int) Math.round(Math.cos(a) * r);
            c.box(x, 1, z, x, 7, z, POST);
        }
        c.cone(0, 0, r + 3, 7, 26, THATCH);
        c.cone(0, 0, r * 0.45, 25, 12, "spruce_planks*2|packed_mud");
        for (int q = 0; q < 2; q++) {
            double rr = q == 0 ? r * 0.72 : r * 0.42;
            int n = q == 0 ? 14 : 8;
            int top = q == 0 ? 11 : 17;
            for (int i = 0; i < n; i++) {
                double a = (i + 0.5) * Math.PI * 2 / n;
                int x = (int) Math.round(Math.sin(a) * rr);
                int z = (int) Math.round(Math.cos(a) * rr);
                c.box(x, 1, z, x, top, z, "stripped_oak_log[axis=y]*3|oak_log[axis=y]");
                if (i % 2 == 0) {
                    c.b(x, 4, z + 1, "wall_torch[facing=south]");
                }
            }
        }
        // portico con mascaras talladas
        for (int s : new int[] {-1, 1}) {
            c.box(s * 3, 1, r - 1, s * 3, 9, r + 4, "stripped_spruce_log[axis=y]|spruce_planks*2");
            c.box(s * 3, 1, r + 4, s * 3, 11, r + 4, "stripped_oak_log[axis=y]");
            c.b(s * 3, 12, r + 4, "carved_pumpkin[facing=south]");
            c.b(s * 4, 5, r + 4, "green_wall_banner[facing=" + (s < 0 ? "west" : "east") + "]");
            c.person(s * 4, 1, r + 6, true);
        }
        c.gable(-3, r - 2, 3, r + 4, 8, 1, 1, null, THATCH, "spruce_planks");
        c.box(-2, 1, r - 3, 2, 6, r + 4, "air");
        // fogon y mesas
        c.cyl(0, 0, 3, 0, 0, "cobblestone|stone_bricks");
        c.ring(0, 0, 3, 1, 1, 1, "cobblestone_slab[type=bottom]|mossy_cobblestone_slab[type=bottom]");
        c.cyl(0, 0, 1, 1, 1, "campfire[lit=true]");
        for (int s : new int[] {-1, 1}) {
            c.box(s * 10, 1, -5, s * 10, 1, 5, "spruce_slab[type=top]");
            c.box(s * 11, 1, -5, s * 11, 1, 5, "oak_stairs[facing=" + (s < 0 ? "west" : "east") + ",half=bottom]");
            c.b(s * 10, 2, 0, "lantern[hanging=false]");
            c.b(s * 10, 2, 3, "potted_fern");
        }
        c.box(-3, 1, -r + 3, 3, 1, -r + 6, "oak_planks");
        c.b(0, 2, -r + 4, "dark_oak_stairs[facing=north,half=bottom]");
        c.box(0, 2, -r + 3, 0, 5, -r + 3, "stripped_dark_oak_log[axis=y]");
        c.b(0, 6, -r + 3, "carved_pumpkin[facing=south]");
        c.chest(-2, 2, -r + 4);
        c.chest(2, 2, -r + 4);
        c.person(0, 2, -r + 6, false);
        c.person(-3, 1, -r + 8, true);
        c.person(3, 1, -r + 8, true);
        c.person(6, 1, 4, false);
        c.person(-6, 1, 5, false);
    }

    /** Torre de piedra seca de doble muro, abierta arriba, con galerias. Frente en z=0. */
    private static void broch(Kit k, int r, int h) {
        k.place("torre_piedra", 0, 1, 2);
        k.wing(Blueprint.Wing.MILITARY, -r - 2, 0, -r * 2 - 4, r + 2, h, 3);
        Kit c = k.at(0, 0, -r - 1, 0);
        c.cyl(0, 0, r + 1, 0, 0, DRYSTONE);
        for (int y = 1; y <= h; y++) {
            double t = (double) y / h;
            double out = r * (1 - 0.3 * t + 0.08 * t * t);
            c.ring(0, 0, out, 3, y, y, DRYSTONE);
            c.cyl(0, 0, out - 3, y, y, "air");
        }
        double inner = r * 0.78 - 3;
        for (int y = 7; y < h - 2; y += 7) {
            c.ring(0, 0, r - 3 - y * 0.06, 2, y, y, "oak_planks");
            for (int d = 0; d < 4; d++) {
                c.at(0, 0, 0, d).box(0, y + 2, (int) (r * (1 - 0.3 * y / h)) - 2, 0, y + 3, r, "air");
            }
        }
        int top = (int) Math.round(r * 0.78);
        c.crown(0, 0, top, h + 1, "cobblestone_wall|mossy_cobblestone_wall");
        c.box(-1, 1, 1, 1, 3, r + 1, "air");
        c.box(-2, 4, r, 2, 4, r + 1, "stone_bricks");
        c.box(-1, 1, r - 1, 1, 1, r - 1, "oak_fence_gate[facing=south]"); // de pared a pared
        c.redone(-1, 1, r - 1, 1, 1, r - 1);
        c.b(0, 1, 0, "campfire[lit=true]");
        int lz = -(int) Math.floor(inner);
        for (int y = 1; y <= h - 6; y++) {
            c.b(0, y, lz, "ladder[facing=south]");
            c.b(0, y, lz - 1, "cobblestone");
        }
        c.b(2, 6, 0, "lantern[hanging=true]");
        c.b(2, 7, 0, "oak_planks");
        c.chest(-2, 1, -1);
        c.b(-2, 1, 1, "barrel[facing=up]");
        c.person(2, 1, 1, true);
        c.person(-2, 1, r + 3, true);
        c.box(0, h - 6, lz, 0, h - 6, lz, "oak_planks");
    }

    /** Circulo de piedras con dinteles y cinco trilitos alrededor de un altar. */
    private static void stoneCircle(Kit k, int r) {
        k.place("circulo_piedras", 0, 1, 5);
        k.cyl(0, 0, r - 2, 0, 0, "natural*5|moss_block*2|coarse_dirt");
        int n = r < 12 ? 10 : r < 16 ? 14 : 18;
        double prevX = 0;
        double prevZ = 0;
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            double x = Math.sin(a) * r;
            double z = Math.cos(a) * r;
            boolean fallen = i % 7 == 3;
            if (i < n) {
                k.limb(x, 0, z, x, fallen ? 3 : 6, z, 0.9, 0.8, MEGALITH);
            }
            if (i > 0 && !fallen && (i - 1) % 7 != 3) {
                k.limb(prevX, 7, prevZ, x, 7, z, 0.5, 0.5, MEGALITH);
            }
            prevX = x;
            prevZ = z;
        }
        for (int i = -2; i <= 2; i++) {
            if (r < 12 && i != 0) {
                continue;
            }
            double a = Math.PI + i * 0.75;
            Kit t = k.at((int) Math.round(Math.sin(a) * r * 0.55), 0, (int) Math.round(Math.cos(a) * r * 0.55), Math.abs(i) == 2 ? i < 0 ? 1 : 3 : 0);
            t.box(-3, 1, 0, -2, 9 - Math.abs(i), 1, MEGALITH);
            t.box(2, 1, 0, 3, 9 - Math.abs(i), 1, MEGALITH);
            t.box(-3, 10 - Math.abs(i), 0, 3, 11 - Math.abs(i), 1, MEGALITH);
            t.box(-3, 12 - Math.abs(i), 0, 3, 12 - Math.abs(i), 1, "moss_carpet|air");
        }
        k.box(-1, 1, 0, 1, 1, 1, "polished_andesite|mossy_stone_bricks");
        k.b(0, 2, 0, "candle[candles=4,lit=true]");
        k.b(-1, 2, 1, "flowering_azalea");
        k.box(0, 1, r + 3, 0, 4, r + 3, MEGALITH);
        k.chest(1, 1, -1);
        k.person(0, 1, 3, false);
        k.person(-3, 1, 2, false);
    }

    /** Tumulo con fachada de cuarzo, corredor y camara. Frente en z=0. */
    private static void mound(Kit k, int r) {
        k.place("tumulo", 0, 1, 2);
        k.wing(Blueprint.Wing.SACRED, -r, 0, -r * 2 - 2, r, 14, 1);
        Kit c = k.at(0, 0, -r - 1, 0);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x, z) / r;
                if (d <= 1.02) {
                    int h = Math.max(1, (int) Math.round(11 * Math.sqrt(Math.max(0, 1 - d * d * 0.92))) - 1);
                    c.box(x, 0, z, x, h, z, "dirt*4|coarse_dirt|cobblestone");
                    c.b(x, h, z, "grass_block[snowy=false]*6|moss_block*2");
                    if (d > 0.93) {
                        boolean front = z > 0;
                        c.box(x, 1, z, x, front ? 5 : 2, z, front ? "calcite*4|smooth_quartz*2|cobblestone" : MEGALITH);
                        if (front) {
                            c.b(x, 6, z, "grass_block[snowy=false]");
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            int x = (int) Math.round(Math.sin(a) * (r + 1));
            int z = (int) Math.round(Math.cos(a) * (r + 1));
            c.box(x, 1, z, x, i % 3 == 0 ? 2 : 1, z, MEGALITH);
        }
        c.box(-2, 1, 0, 2, 4, r + 1, MEGALITH);
        c.box(-1, 1, 0, 1, 3, r + 2, "air");
        c.box(-1, 0, 0, 1, 0, r + 2, "cobblestone|gravel");
        c.box(-2, 4, r, 2, 5, r + 1, "polished_andesite");
        c.box(-1, 5, r + 1, 1, 5, r + 1, "air");
        for (int z = 2; z < r; z += 6) {
            c.b(-1, 3, z, "wall_torch[facing=east]");
        }
        c.box(-6, 0, -7, 6, 0, 1, "cobblestone|polished_andesite");
        c.box(-6, 1, -7, 6, 6, 1, MEGALITH);
        c.box(-4, 1, -5, 4, 5, 0, "air");
        c.box(-1, 1, 0, 1, 3, 1, "air");
        c.box(-1, 1, -4, 1, 1, -3, "mossy_stone_bricks");
        c.b(0, 2, -4, "gold_block");
        c.b(-1, 2, -3, "candle[candles=3,lit=true]");
        c.b(1, 2, -3, "candle[candles=3,lit=true]");
        for (int s : new int[] {-1, 1}) {
            c.b(s * 4, 1, -5, "skeleton_skull[rotation=0]");
            c.chest(s * 3, 1, -5);
            c.b(s * 4, 3, -2, "wall_torch[facing=" + (s < 0 ? "east" : "west") + "]");
        }
        c.person(2, 1, -1, false);
        c.person(0, 1, r + 3, true);
    }

    /** Lago con casas redondas sobre pilotes unidas por pasarelas. */
    private static void crannog(Kit k, int rx, int rz) {
        k.place("casas_lago", 0, 1, rz + 4);
        for (int x = -rx - 3; x <= rx + 3; x++) {
            for (int z = -rz - 3; z <= rz + 3; z++) {
                double a = Math.atan2((double) z / rz, (double) x / rx);
                double d = Math.hypot((double) x / rx, (double) z / rz) / (1 + 0.08 * Math.sin(a * 4 + 1));
                if (d <= 1) {
                    if (d > 0.92) {
                        k.b(x, 0, z, "mud*2|moss_block|gravel");
                        if (k.rnd.nextInt(5) == 0) {
                            k.b(x, 1, z, "fern|moss_carpet");
                        }
                    } else {
                        int deep = d < 0.7 ? 5 : 2;
                        k.b(x, -deep - 1, z, "mud*2|clay|gravel");
                        k.box(x, -deep, z, x, 0, z, "water[level=0]");
                        if (k.rnd.nextInt(24) == 0) {
                            k.b(x, 1, z, "lily_pad");
                        }
                    }
                }
            }
        }
        int[][] huts = rx > 24 ? new int[][] {{-8, -6, 5}, {9, 4, 4}, {-6, 10, 4}} : new int[][] {{-5, -4, 4}, {7, 4, 4}};
        for (int i = 0; i < huts.length; i++) {
            int[] h = huts[i];
            int[] to = i == 0 ? new int[] {-rx - 1, -6} : new int[] {huts[0][0], huts[0][1]};
            walkway(k, h[0], h[1], to[0], to[1], i == 0);
        }
        for (int[] h : huts) {
            Kit c = k.at(h[0], 2, h[1], 0);
            c.cyl(0, 0, h[2] + 2, 0, 0, "oak_planks*3|spruce_planks");
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                c.box((int) Math.round(Math.sin(a) * (h[2] + 1)), -8, (int) Math.round(Math.cos(a) * (h[2] + 1)), (int) Math.round(Math.sin(a) * (h[2] + 1)), -1,
                        (int) Math.round(Math.cos(a) * (h[2] + 1)), "oak_log[axis=y]");
            }
            c.ring(0, 0, h[2], 1, 1, 3, WATTLE);
            c.cyl(0, 0, h[2] - 1, 1, 3, "air");
            c.cone(0, 0, h[2] + 1.6, 4, h[2] + 4, THATCH);
            for (int d = 0; d < 4; d++) {
                c.at(0, 0, 0, d).box(0, 1, h[2], 0, 2, h[2], d % 2 == 0 || h == huts[0] ? "air" : WATTLE);
            }
            c.b(1, 1, -1, "barrel[facing=up]");
            c.b(-1, 1, -1, "crafting_table");
            c.b(0, 3, 0, "lantern[hanging=true]");
            c.b(0, 4, 0, "oak_planks");
            c.b(h[2] + 1, 1, 0, "oak_fence");
            c.b(h[2] + 1, 2, 0, "lantern[hanging=false]");
            c.person(0, 1, 1, false);
        }
        k.chest(huts[0][0] + 2, 3, huts[0][1] - 2);
    }

    private static void walkway(Kit k, int x0, int z0, int x1, int z1, boolean toShore) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) {
            int x = x0 + Math.round((float) (x1 - x0) * i / n);
            int z = z0 + Math.round((float) (z1 - z0) * i / n);
            boolean shore = toShore && i > n - 3;
            k.box(x, shore ? 1 : 2, z, x, shore ? 1 : 2, z + 1, shore ? "oak_slab[type=bottom]" : "oak_planks|spruce_planks");
            if (i % 5 == 0 && !shore) {
                k.box(x, -4, z, x, 1, z, "oak_log[axis=y]");
            }
        }
    }

    /** Casa larga de madera con techo de paja a dos aguas y cuernos en la cumbrera. */
    private static void longhouse(Kit k) {
        k.box(-5, 0, -19, 5, 0, 0, "cobblestone");
        k.box(-4, 0, -18, 4, 0, -1, "spruce_planks|packed_mud");
        k.walls(-5, 1, -19, 5, 1, 0, DRYSTONE);
        k.walls(-5, 2, -19, 5, 4, 0, WATTLE);
        for (int z = 0; z >= -19; z -= 4) {
            k.box(-5, 1, z, -5, 4, z, POST);
            k.box(5, 1, z, 5, 4, z, POST);
        }
        k.gable(-5, -19, 5, 0, 5, 1, 1, null, THATCH, "stripped_spruce_log[axis=y]|spruce_planks*2");
        for (int z : new int[] {-20, 1}) {
            for (int s : new int[] {-1, 1}) {
                k.b(s, 12, z, "oak_fence");
                k.b(s * 2, 13, z, "oak_fence");
            }
        }
        k.door(0, 1, 0, "oak");
        for (int z = -4; z >= -16; z -= 6) {
            k.b(-5, 3, z + 2, "oak_fence");
            k.b(5, 3, z + 2, "oak_fence");
            k.b(0, 1, z, "campfire[lit=true]");
            k.box(-4, 5, z, 4, 5, z, "stripped_oak_log[axis=x]");
            k.b(2, 4, z, "lantern[hanging=true]");
        }
        k.bed(-3, 1, -8, "green");
        k.bed(3, 1, -13, "brown");
        k.chest(0, 1, -18);
        k.person(1, 1, -6, false);
        k.person(-1, 1, -12, false);
    }

    /** Granero elevado sobre cuatro postes. */
    private static void granary(Kit k) {
        k.posts(-2, -5, 2, -1, 1, 3, "oak_log[axis=y]");
        k.box(-3, 4, -6, 3, 4, 0, "spruce_planks");
        k.walls(-2, 5, -5, 2, 6, -1, WATTLE);
        k.box(-1, 5, -4, 1, 5, -2, "hay_block");
        k.box(0, 5, -1, 0, 6, -1, "air");
        k.gable(-2, -5, 2, -1, 7, 1, 1, null, THATCH, WATTLE);
        for (int y = 1; y <= 4; y++) {
            k.b(0, y, 0, "ladder[facing=south]");
            k.b(0, y, -1, "spruce_planks");
        }
        k.b(-1, 1, -3, "barrel[facing=up]");
        k.b(1, 1, -3, "hay_block");
    }

    /** Corrales y huertas cercadas. */
    private static void pens(Kit k, double maxRadius, int count) {
        k.scatter(maxRadius, 6, count, c -> {
            boolean crop = c.rnd.nextBoolean();
            c.walls(-5, 1, -5, 5, 1, 5, "oak_fence");
            c.b(0, 1, 5, "oak_fence_gate[facing=south]");
            if (crop) {
                c.box(-4, 0, -4, 4, 0, 4, "farmland[moisture=7]");
                c.box(-4, 1, -4, 4, 1, 4, "carrots[age=7]*2|wheat[age=7]*3|beetroots[age=3]");
                c.box(0, 0, -4, 0, 0, 4, "water[level=0]");
                c.box(0, 1, -4, 0, 1, 4, "air");
            } else {
                c.b(-3, 1, -3, "hay_block");
                c.b(-2, 1, -3, "hay_block");
                c.b(-3, 2, -3, "hay_block");
                c.b(3, 1, -3, "cauldron");
            }
        });
    }
}
