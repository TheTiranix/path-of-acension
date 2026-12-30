// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static com.tcorigenes.tcorigenes.heaven.HeavenCanvas.id;

/**
 * La forma del Cielo de Pater, igual en todos los mundos. En el centro (0,0) esta el trono; alrededor, jardines con simetria perfecta en ocho
 * partes, cerrados por una muralla circular; afuera, lo que la guerra de la Caida rompio: cuanto mas lejos del trono, mas roto.
 * Todo sale de la posicion (sin azar del mundo), asi que un chunk da siempre lo mismo sin importar el orden en que se genere.
 */
public final class HeavenShape {
    public enum Zone { THRONE, GARDENS, RUINS, THRESHOLD, TORN }

    static final int GROUND = 208;
    /** Piso del templo: dos anfiteatros por encima de la plaza. Mide 1140 bloques de lado a lado y la cupula termina a 204 del suelo. */
    static final int PALACE = GROUND + 32;
    /** La tarima del medio, donde esta el trono. */
    private static final int DAIS = PALACE + 12;
    /** Donde se para Pater: sobre el almohadon del trono. */
    static final int SEAT_Y = DAIS + 13;
    private static final int THRONE_R = 800;
    static final int WALL_R = 1500;
    /** Cuanto se corrio la muralla desde el primer trazado: su perfil esta escrito con aquellas medidas (488 a 505). */
    private static final int OUT = WALL_R - 505;
    private static final int RUINS_R = WALL_R + 385;
    static final int END_R = WALL_R + 745;
    /** Los tres caminos circulares, y la mitad del ancho de la avenida. */
    private static final int[] RINGS = {930, 1130, 1350};
    private static final int AVENUE = 7;
    /** Las cuatro vueltas de columnas del templo: a que distancia del trono estan y cuantas tiene cada cuña. */
    private static final int[] COLONNADES = {210, 320, 430, 540};
    private static final int[] COLUMNS = {4, 6, 9, 12};

    /** Donde aparece quien sube, y el pozo por el que se vuelve al mundo. */
    public static final int ARRIVAL_Z = WALL_R + 455;
    public static final int ARRIVAL_Y = GROUND;
    static final int WELL_Z = ARRIVAL_Z + 18;
    static final double WELL_R = 4.5;
    /** El lugar de cada arcangel en su puerta: a esta distancia del trono, y a esta de cada lado de la calzada. */
    public static final int GATE_POST_U = WALL_R + 9, GATE_POST_SIDE = 9;
    /** Las cuatro campanas cuelgan en los ejes, a esta distancia del trono. */
    public static final int BELL_R = 1130;
    public static final int BELL_Y = 212;

    private static final double SIN = Math.sin(Math.PI / 8);
    private static final double COS = Math.cos(Math.PI / 8);

    private static final short QUARTZ = id("smooth_quartz");
    private static final short BRICKS = id("quartz_bricks");
    private static final short CHISELED = id("chiseled_quartz_block");
    private static final short PILLAR = id("quartz_pillar[axis=y]");
    private static final short PILLAR_X = id("quartz_pillar[axis=x]");
    private static final short PILLAR_Z = id("quartz_pillar[axis=z]");
    private static final short SLAB = id("smooth_quartz_slab[type=bottom]");
    private static final short SLAB_TOP = id("smooth_quartz_slab[type=top]");
    private static final short CALCITE = id("calcite");
    static final short RAIL = id("diorite_wall");
    static final short FENCE = id("birch_fence");
    private static final short BARS = id("iron_bars");
    static final short CHAIN = id("chain[axis=y]");
    static final short LANTERN = id("lantern[hanging=true]");
    /** Escaleras de cuarzo por lado al que da la parte alta (norte, este, sur, oeste); las cuatro de atras, dadas vuelta. */
    private static final short[] STEPS = steps("smooth_quartz_stairs");
    private static final short[] ROUGH_STEPS = steps("diorite_stairs");
    private static final int NORTH = 0, EAST = 1, SOUTH = 2, WEST = 3;
    private static final short DIORITE = id("diorite");
    private static final short POLISHED = id("polished_diorite");
    private static final short GOLD = id("gold_block");
    private static final short GLASS = id("white_stained_glass");
    private static final short LIGHT = id("sea_lantern");
    private static final short GRASS = id("grass_block[snowy=false]");
    private static final short DIRT = id("dirt");
    private static final short COARSE = id("coarse_dirt");
    private static final short GRAVEL = id("gravel");
    private static final short WATER = id("water");
    private static final short LEAVES = id("aether:golden_oak_leaves[persistent=true]");
    private static final short HEDGE = id("azalea_leaves[persistent=true]");
    private static final short HEDGE_FLOWER = id("flowering_azalea_leaves[persistent=true]");
    private static final short TRUNK = id("aether:golden_oak_log[axis=y]");
    private static final short DEAD = id("stripped_birch_log[axis=y]");
    private static final short CARPET = id("red_carpet");
    private static final short CARPET_EDGE = id("yellow_carpet");
    private static final short CUSHION = id("red_wool");
    private static final short STAIRS = id("smooth_quartz_stairs[facing=north]");
    private static final short BEACON = id("beacon");
    private static final short BELL = id("bell[attachment=floor,facing=north]");
    private static final short CHEST = id("chest[facing=west]");
    private static final short CLOUD = id("aether:cold_aercloud");
    private static final short BASALT = id("smooth_basalt");
    private static final short BLACKSTONE = id("blackstone");
    private static final short MAGMA = id("magma_block");
    private static final short CRYING = id("crying_obsidian");
    private static final short AMETHYST = id("amethyst_block");
    private static final short CLUSTER = id("amethyst_cluster[facing=up]");
    private static final short IRON = id("iron_block");
    private static final short RAW_GOLD = id("raw_gold_block");
    private static final short FARMLAND = id("farmland[moisture=7]");
    private static final short WHEAT = id("wheat[age=7]");
    private static final short HAY = id("hay_block[axis=y]");
    private static final short LILY = id("lily_pad");
    private static final short BUSH = id("dead_bush");
    private static final short TUFT = id("grass");
    private static final short[] FLOWERS = {id("white_tulip"), id("oxeye_daisy"), id("lily_of_the_valley"), id("azure_bluet")};

    final HeavenCanvas c;

    private static short[] steps(String block) {
        short[] out = new short[8];
        String[] sides = {"north", "east", "south", "west"};
        for (int i = 0; i < 8; i++) {
            out[i] = id(block + "[facing=" + sides[i & 3] + ",half=" + (i < 4 ? "bottom" : "top") + "]");
        }
        return out;
    }

    private HeavenShape(HeavenCanvas canvas) {
        this.c = canvas;
    }

    public static Zone zone(int x, int z) {
        double r = Math.hypot(x, z);
        return r < THRONE_R + 15 ? Zone.THRONE : r < WALL_R ? Zone.GARDENS : r < RUINS_R ? Zone.RUINS : HeavenIsles.torn(x, z) > 0.5 ? Zone.TORN : Zone.THRESHOLD;
    }

    /** Adentro de la muralla: la obra simetrica de Pater. */
    public static boolean isPerfect(int x, int z) {
        return Math.hypot(x, z) < WALL_R;
    }

    /** Dibuja el chunk entero. */
    public static HeavenCanvas draw(int chunkX, int chunkZ) {
        HeavenCanvas canvas = new HeavenCanvas(chunkX, chunkZ);
        new HeavenShape(canvas).draw();
        return canvas;
    }

    private void draw() {
        double center = Math.hypot(c.x0 + 8, c.z0 + 8);
        if (center > HeavenIsles.FROM - 90) {
            new HeavenIsles(this).draw();
        }
        if (center > END_R + 40) {
            return;
        }
        List<Ruin> ruins = center > WALL_R - 60 ? ruinsNear() : List.of();
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                if (Math.hypot(x, z) < WALL_R) {
                    perfectColumn(x, z);
                } else {
                    brokenColumn(x, z, ruins);
                }
            }
        }
        if (center < WALL_R + 30) {
            c.mirror = true;
            if (center < THRONE_R + 12) {
                palace();
                plaza();
            } else {
                if (near(BELL_R, 0, 64)) {
                    sanctuary();
                }
                for (Plot plot : PLOTS) {
                    if (near(plot.x, plot.z, plot.radius)) {
                        furnish(plot);
                    }
                }
                roadLamps(center);
                if (center > WALL_R - 35) {
                    wallTowers();
                }
            }
            c.mirror = false;
            if (center < 110) {
                throne();
                sun();
            }
        }
        if (center > WALL_R - 60) {
            debris();
            for (Ruin ruin : ruins) {
                ruin(ruin);
            }
            if (Math.hypot(c.x0 + 8, c.z0 + 8 - ARRIVAL_Z) < 60) {
                arrival();
            }
        }
    }

    /** El chunk, llevado a la cuña, esta a menos de radius de ese punto. */
    private boolean near(double x, double z, double radius) {
        int u = Math.max(Math.abs(c.x0 + 8), Math.abs(c.z0 + 8));
        int v = Math.min(Math.abs(c.x0 + 8), Math.abs(c.z0 + 8));
        return Math.hypot(u - x, v - z) < radius + 12;
    }

    // ================================================================== lo perfecto

    private void perfectColumn(int x, int z) {
        int u = Math.max(Math.abs(x), Math.abs(z));
        int v = Math.min(Math.abs(x), Math.abs(z));
        double r = Math.hypot(u, v);
        if (r <= THRONE_R + 0.5) {
            throneColumn(x, z, u, v, r);
            return;
        }
        if (r >= WALL_R - 17) {
            wallColumn(x, z, u, v, r - OUT);
            return;
        }
        double along = pathAlong(u, v, r);
        double axis = Math.hypot(u - BELL_R, v);
        if (axis <= 62.4) {
            disc(x, z, axis, 62.4, 34);
            axisGarden(x, z, u, v, axis);
            return;
        }
        for (Plot plot : PLOTS) {
            double d = Math.hypot(u - plot.x, v - plot.z);
            if (d <= plot.radius) {
                disc(x, z, d, plot.radius, plot.radius * 0.55);
                plotColumn(plot, x, z, u, v, d, along >= 0);
                return;
            }
        }
        if (v <= AVENUE) {
            road(x, z, v, AVENUE, u);
        } else if (along >= 0) {
            road(x, z, pathOff(u, v, r), 3, along);
        } else {
            clouds(x, z, u, v);
        }
    }

    // ------------------------------------------------------------------ los campos

    private static final int MAZE = 0, LAKE = 1, ORCHARD = 2, FIELD = 3, REST = 4;

    /** Un pedazo de los campos: donde queda en la cuña, cuanto mide y que tiene. */
    private record Plot(double x, double z, double radius, int kind) {
        static Plot at(int r, double degrees, double radius, int kind) {
            return new Plot(r * Math.cos(Math.toRadians(degrees)), r * Math.sin(Math.toRadians(degrees)), radius, kind);
        }
    }

    private static final Plot[] PLOTS = {
            Plot.at(RINGS[0], 11.25, 74, LAKE), Plot.at(RINGS[0], 22.5, 26, REST), Plot.at(RINGS[0], 33.75, 74, ORCHARD), Plot.at(RINGS[0], 45, 26, REST),
            Plot.at(RINGS[1], 11.25, 88, ORCHARD), Plot.at(RINGS[1], 22.5, 92, MAZE), Plot.at(RINGS[1], 33.75, 88, LAKE), Plot.at(RINGS[1], 45, 92, MAZE),
            Plot.at(RINGS[2], 11.25, 104, FIELD), Plot.at(RINGS[2], 22.5, 90, FIELD), Plot.at(RINGS[2], 33.75, 104, FIELD), Plot.at(RINGS[2], 45, 90, ORCHARD)};

    /** A cuanto esta del medio del camino mas cercano: los circulares, el que parte la cuña al medio y la diagonal. */
    private static double pathOff(int u, int v, double r) {
        double off = Math.min(Math.abs(u * SIN - v * COS), (u - v) * Math.sqrt(0.5));
        for (int ring : RINGS) {
            off = Math.min(off, Math.abs(r - ring));
        }
        return off;
    }

    /** Por donde va del camino que pasa por ahi; -1 si no pasa ninguno. */
    private static double pathAlong(int u, int v, double r) {
        for (int ring : RINGS) {
            if (Math.abs(r - ring) <= 3.2) {
                return Math.atan2(v, u) * ring;
            }
        }
        return pathOff(u, v, r) <= 3.2 ? r : -1;
    }

    private void plotColumn(Plot plot, int x, int z, int u, int v, double d, boolean path) {
        double in = plot.radius - d;
        if (path && (d > 14 || plot.kind == REST && d > 9)) {
            top(x, z, pathOff(u, v, Math.hypot(u, v)) > 2.2 ? BRICKS : QUARTZ);
        } else if (in < 2) { // el borde
            top(x, z, BRICKS);
            c.set(x, GROUND + 1, z, BRICKS);
            c.set(x, GROUND + 2, z, SLAB);
        } else if (plot.kind == MAZE) {
            maze(x, z, u, v, d, Math.toDegrees(Math.atan2(v - plot.z, u - plot.x) - Math.atan2(plot.z, plot.x)));
        } else if (plot.kind == LAKE && d > 17 && in > 11) {
            boolean rim = d < 18.5 || in < 12.5;
            top(x, z, rim ? QUARTZ : WATER);
            if (!rim) {
                c.set(x, GROUND - 1, z, WATER);
                c.set(x, GROUND - 2, z, d < 22 || in < 16 ? DIRT : WATER);
                c.set(x, GROUND - 3, z, (u + v) % 11 == 0 ? LIGHT : CALCITE);
                if (u % 5 == 0 && v % 7 == 0 && in < 24) {
                    c.set(x, GROUND + 1, z, LILY);
                }
            }
        } else if (plot.kind == FIELD && d > 14) { // vueltas de trigo y de flores, con un sendero entre una y otra
            int band = (int) (d / 9);
            if (d % 9 < 1.7) {
                top(x, z, POLISHED);
            } else if (band % 3 == 2) {
                lawn(x, z, u, v, band);
            } else {
                top(x, z, FARMLAND);
                c.set(x, GROUND + 1, z, WHEAT);
            }
        } else {
            lawn(x, z, u, v, (int) (d / 8));
        }
    }

    /** Lo que se levanta sobre cada pedazo. */
    private void furnish(Plot plot) {
        int x = (int) Math.round(plot.x), z = (int) Math.round(plot.z);
        if (plot.kind == MAZE) {
            greatTree(x, z);
            return;
        }
        if (plot.kind != ORCHARD) {
            if (near(x, z, 20)) {
                gazebo(x, z);
            }
            if (plot.kind == FIELD) { // parvas en el sendero del borde
                for (int k = 0; k < 12; k++) {
                    double a = Math.PI * (k + 0.5) / 6;
                    int hx = (int) Math.round(x + (plot.radius - 7) * Math.cos(a)), hz = (int) Math.round(z + (plot.radius - 7) * Math.sin(a));
                    disk(hx, hz, 2.3, GROUND + 1, GROUND + 2, HAY);
                    disk(hx, hz, 1.3, GROUND + 3, GROUND + 3, HAY);
                }
            }
            return;
        }
        for (int i = -6; i <= 6; i++) { // arboles dorados en cuadricula
            for (int j = -6; j <= 6; j++) {
                int tx = x + i * 14, tz = z + j * 14;
                if (Math.hypot(tx - plot.x, tz - plot.z) < plot.radius - 7 && near(tx, tz, 6) && pathOff(tx, tz, Math.hypot(tx, tz)) > 6) {
                    box(tx, GROUND + 1, tz, tx, GROUND + 7, tz, TRUNK);
                    ball(tx, GROUND + 9, tz, 3.8, 3.2, 3.8, LEAVES);
                }
            }
        }
    }

    /** Isla redonda: arriba plana, abajo un cono invertido en escalones iguales. */
    private void disc(int x, int z, double d, double radius, double depth) {
        int down = 5 * (int) Math.ceil((1 + depth * Math.pow(1 - d * d / (radius * radius), 1.3)) / 5);
        for (int i = 0; i <= down; i++) {
            c.set(x, GROUND - i, z, i == down || i % 5 == 0 ? BRICKS : CALCITE);
        }
        if (d < radius - 2) { // la tierra no se ve de costado
            c.set(x, GROUND - 1, z, DIRT);
            c.set(x, GROUND - 2, z, DIRT);
        }
    }

    private void top(int x, int z, short block) {
        c.set(x, GROUND, z, block);
    }

    private void road(int x, int z, double off, int half, double along) {
        int arch = 2 + (int) (7 * Math.pow(Math.abs(Math.cos(Math.PI * along / 24)), 8));
        for (int i = 1; i <= arch; i++) {
            c.set(x, GROUND - i, z, i == arch ? QUARTZ : BRICKS);
        }
        top(x, z, off > half - 1 ? BRICKS : off < 1 ? Math.floorMod((int) Math.round(along), 12) == 0 ? GOLD : POLISHED : QUARTZ);
    }

    private void clouds(int x, int z, int u, int v) {
        double n = noise(u / 34.0, v / 34.0, 3) + 0.4 * noise(u / 13.0, v / 13.0, 4);
        for (int i = 0; i < (int) ((n - 0.62) * 14); i++) {
            c.set(x, 194 + i / 2 * (i % 2 == 0 ? 1 : -1), z, CLOUD);
        }
    }

    /** Medios bloques que sube el piso sobre la plaza: las dos escalinatas que rodean el templo y la de la tarima. Se sube caminando. */
    private static int rise(double r) {
        return (int) (clamp(712 - r, 0, 32) + clamp(612 - r, 0, 32) + clamp(112 - r, 0, 24));
    }

    private void throneColumn(int x, int z, int u, int v, double r) {
        int half = rise(r);
        int y = GROUND + half / 2;
        int down = 5 * (int) Math.ceil((4 + 90 * Math.pow(1 - r * r / 642000.0, 1.3)) / 5);
        for (int i = GROUND - down; i < y; i++) {
            c.set(x, i, z, i == GROUND - down || (GROUND - i) % 5 == 0 ? BRICKS : CALCITE);
        }
        double angle = Math.toDegrees(Math.atan2(v, u));
        double aisle = Math.abs((r - 100) % 110 - 55); // al medio de cada nave, entre dos vueltas de columnas
        boolean open = angle > 6 && angle < 39 && Math.abs(angle - 22.5) > 3;
        boolean pool = open && (r > 735 && r < 780 || r > 210 && r < 430 && aisle < 12);
        short floor;
        if (v <= 11 && r > 112) { // las cuatro avenidas llegan hasta la tarima
            floor = v == 11 ? GOLD : v == 10 || v == 4 ? BRICKS : v < 4 && u % 24 < 2 ? CHISELED : QUARTZ;
        } else if (r < 88) {
            floor = Math.abs(r - 44) < 0.7 || Math.abs(r - 84) < 0.7 ? GOLD : (int) (angle / 7.5) % 2 == 0 ? QUARTZ : POLISHED;
        } else if (r < 580) {
            floor = open && r > 210 && r < 430 && aisle < 13.5 || aisle < 1 ? GOLD : ((int) (r / 5) + (int) (angle / 1.875)) % 2 == 0 ? QUARTZ : POLISHED;
        } else if (r > THRONE_R - 1.5) {
            floor = BRICKS;
        } else if (Math.abs(r - 784) < 0.7 || Math.abs(r - 731) < 0.7 || Math.abs(r - 676) < 0.7 || Math.abs(r - 616) < 0.7) {
            floor = GOLD;
        } else {
            floor = (int) (r / 4) % 3 == 0 ? POLISHED : (int) (r / 4) % 3 == 1 ? QUARTZ : BRICKS;
        }
        c.set(x, y, z, pool ? WATER : floor);
        if (half % 2 == 1) {
            c.set(x, y + 1, z, SLAB);
        } else if (z > 112 && z < 579 && Math.abs(x) <= 3) { // la alfombra, desde la entrada
            c.set(x, y + 1, z, Math.abs(x) == 3 ? CARPET_EDGE : CARPET);
        }
        if (r > THRONE_R - 1 && v > 11) {
            c.set(x, y + 1, z, BRICKS);
            c.set(x, y + 2, z, SLAB);
        }
        if (r < 570) {
            roof(x, z, r, angle);
        }
    }

    /** El arquitrabe sobre la ultima vuelta de columnas y la cupula: nervios de oro cada 3.75 grados y vidrio entre uno y otro. */
    private void roof(int x, int z, double r, double angle) {
        if (r >= 512 && r <= 566) {
            boolean face = r > 564.5 || r < 513.5;
            for (int i = 73; i <= 82; i++) {
                c.set(x, PALACE + i, z, i == 77 && face ? GOLD : i == 73 ? QUARTZ : BRICKS);
            }
        } else if (r > 566) {
            box(x, PALACE + 81, z, x, PALACE + 82, z, QUARTZ);
        }
        if (r < 23 || r > 552) {
            return;
        }
        int hi = domeY(r);
        int lo = Math.min(hi - 1, domeY(r + 1.6));
        double rib = Math.abs(angle % 3.75 - 1.875) * r / 57.3;
        double beam = 99;
        for (int ring : COLONNADES) {
            beam = Math.min(beam, Math.abs(r - ring));
        }
        boolean pane = rib > 2.4 && beam > 7 && r % 27 > 3 && r > 60 && r < 530;
        box(x, lo, z, x, hi, z, rib < 1.4 || r < 28 ? GOLD : pane ? GLASS : QUARTZ);
        if (beam < 5) { // el anillo que descansa en las columnas
            box(x, hi - 5, z, x, lo - 1, z, beam > 4 ? GOLD : BRICKS);
        }
        if (r < 28) {
            box(x, hi + 1, z, x, hi + 4, z, r > 25 ? GOLD : QUARTZ);
        }
    }

    private void axisGarden(int x, int z, int u, int v, double d) {
        boolean temple = Math.abs(u - BELL_R) <= 30 && v <= 19;
        boolean ring = Math.abs(Math.hypot(u, v) - BELL_R) <= 3;
        if (temple || v <= AVENUE) {
            top(x, z, v == AVENUE && !temple ? BRICKS : v == 0 ? POLISHED : QUARTZ);
        } else if (ring) {
            top(x, z, QUARTZ);
        } else if (d > 60.5) {
            top(x, z, BRICKS);
            c.set(x, GROUND + 1, z, BRICKS);
            c.set(x, GROUND + 2, z, SLAB);
        } else if (d > 43 && d < 48) {
            top(x, z, d > 44 && d < 47 ? WATER : QUARTZ);
        } else {
            lawn(x, z, u, v, (int) (d / 8));
        }
    }

    /** Laberinto de setos en anillos: las aberturas alternan entre los costados y las puntas. */
    private void maze(int x, int z, int u, int v, double d, double turn) {
        double psi = Math.abs(turn) > 180 ? 360 - Math.abs(turn) : Math.abs(turn);
        int ring = d < 17 || d > 84 ? -1 : (int) ((d - 17) / 8);
        double in = (d - 17) % 8;
        boolean gap = (ring % 2 == 0 ? Math.min(psi, 180 - psi) : Math.abs(psi - 90)) * d < 230;
        if (ring >= 0 && in < 1.8 && !gap) {
            top(x, z, DIRT);
            for (int i = 1; i <= 4; i++) {
                c.set(x, GROUND + i, z, (u + v + i) % 7 == 0 ? HEDGE_FLOWER : HEDGE);
            }
        } else if (ring >= 0) {
            top(x, z, in > 4 && in < 6 ? POLISHED : QUARTZ);
        } else {
            lawn(x, z, u, v, (int) (d / 6));
        }
    }

    /** Cesped con flores en cuadricula, sin una fuera de lugar. */
    private void lawn(int x, int z, int u, int v, int band) {
        top(x, z, GRASS);
        if (u % 3 == 0 && v % 3 == 0) {
            c.set(x, GROUND + 1, z, FLOWERS[band % FLOWERS.length]);
        }
    }

    private void wallColumn(int x, int z, int u, int v, double r) {
        int down = 6 + 4 * (int) ((8.5 - Math.abs(r - 496.3)) / 2);
        for (int i = 1; i <= down; i++) {
            c.set(x, GROUND - i, z, i % 4 == 0 || i == down ? BRICKS : CALCITE);
        }
        top(x, z, v <= 4 ? v == 0 ? POLISHED : QUARTZ : BRICKS);
        double arc = Math.atan2(v, u) * (WALL_R - 9);
        if (v > 6 && (r >= 492 && r < 493 || r > 500 && r <= 501)) { // zocalo, cornisa y contrafuertes de los dos lados
            int out = Math.abs(x) >= Math.abs(z) ? x > 0 ? EAST : WEST : z > 0 ? SOUTH : NORTH;
            int side = r < 493 ? out : out + 2 & 3;
            boolean rib = (int) (arc / 3) % 4 == 0;
            c.set(x, GROUND + 1, z, rib ? QUARTZ : STEPS[side]);
            if (rib) {
                box(x, GROUND + 2, z, x, GROUND + 4, z, PILLAR);
                c.set(x, GROUND + 5, z, STEPS[side]);
            }
            c.set(x, GROUND + 14, z, rib ? CHISELED : (int) arc % 2 == 0 ? STEPS[4 + side] : SLAB_TOP);
            c.set(x, GROUND + 18, z, STEPS[4 + side]);
        }
        if (v <= 6 || r < 493 || r > 500) {
            return;
        }
        boolean face = r < 494 || r > 499;
        boolean rib = (int) (arc / 3) % 4 == 0;
        for (int y = GROUND + 1; y <= GROUND + 18; y++) {
            boolean window = face && !rib && y > GROUND + 5 && y < GROUND + 12 && (int) (arc / 3) % 4 == 2;
            c.set(x, y, z, window ? GLASS : y == GROUND + 15 && face ? GOLD : rib && face ? PILLAR : y % 6 == 0 ? QUARTZ : BRICKS);
        }
        if (!face && r > 496 && r < 497.1 && (int) (arc / 3) % 8 == 0 && (int) arc % 3 == 1) { // faroles en el camino de ronda
            box(x, GROUND + 19, z, x, GROUND + 20, z, FENCE);
            c.set(x, GROUND + 21, z, LIGHT);
        }
        if (face && (int) (arc / 2) % 2 == 0) {
            c.set(x, GROUND + 19, z, BRICKS);
            c.set(x, GROUND + 20, z, SLAB);
        }
    }

    // ------------------------------------------------------------------ edificios simetricos (coordenadas de la cuña x >= z >= 0)

    private void palace() {
        for (int i = 0; i < COLONNADES.length; i++) {
            int ring = COLONNADES[i];
            int top = i == 3 ? PALACE + 72 : domeY(ring) - 6;
            for (int k = 0; k < COLUMNS[i]; k++) {
                double a = Math.toRadians(45.0 * (k + 0.5) / COLUMNS[i]);
                double x = ring * Math.cos(a), z = ring * Math.sin(a);
                if (near(x, z, 9)) {
                    column(x, z, top);
                }
            }
        }
        for (int k = 0; k < 6; k++) { // arañas de oro en las naves
            double a = Math.toRadians(3.75 + 7.5 * k);
            for (int r = 155; r < 500; r += 110) {
                int x = (int) Math.round(r * Math.cos(a)), z = (int) Math.round(r * Math.sin(a));
                if (near(x, z, 7)) {
                    chandelier(x, z, domeY(r) - 2);
                }
            }
        }
        for (int k = 0; k < 3; k++) { // angeles colosales en la nave de afuera
            double a = Math.toRadians(7.5 + 15 * k);
            double x = 485 * Math.cos(a), z = 485 * Math.sin(a);
            if (near(x, z, 20)) {
                statue((int) Math.round(x), PALACE + 1, (int) Math.round(z), 3);
            }
        }
    }

    private void column(double x, double z, int top) {
        disk(x, z, 8.4, PALACE + 1, PALACE + 3, BRICKS);
        disk(x, z, 7.2, PALACE + 4, PALACE + 5, CHISELED);
        disk(x, z, 6.3, PALACE + 6, PALACE + 6, GOLD);
        disk(x, z, 5.4, PALACE + 7, top - 9, PILLAR);
        disk(x, z, 6.3, top - 8, top - 8, GOLD);
        disk(x, z, 7.4, top - 7, top - 4, QUARTZ);
        disk(x, z, 8.6, top - 3, top, CHISELED);
    }

    private void chandelier(int x, int z, int top) {
        int y = PALACE + 40;
        box(x, y + 1, z, x, top, z, CHAIN);
        ball(x, y, z, 1.4, 1.4, 1.4, LIGHT);
        ring(x, z, 3.6, 4.7, y - 1, GOLD);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * k / 4;
            int lx = (int) Math.round(x + 4.2 * Math.cos(a)), lz = (int) Math.round(z + 4.2 * Math.sin(a));
            c.set(lx, y, lz, LIGHT);
            limb(x, y + 5, z, lx, y + 1, lz, 0.5, GOLD);
        }
    }

    /** El sol de oro que se levanta detras del trono: se ve desde cualquier puerta. */
    private void sun() {
        int cy = DAIS + 78;
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int y = DAIS + 1; y <= cy + 72; y++) {
                double d = Math.hypot(x, y - cy);
                double turn = Math.toDegrees(Math.atan2(y - cy, x)) + 360;
                double ray = Math.abs((turn + 7.5) % 15 - 7.5) * d / 57.3;
                boolean big = Math.floorMod((int) Math.round(turn / 15), 2) == 0;
                double end = big ? 72 : 62;
                if (Math.abs(d - 46) < 3.2 || d > 49 && d < end && ray < (end - d) / (big ? 4.5 : 4) + 0.6) {
                    box(x, y, -44, x, y, -42, Math.abs(d - 46) < 1.2 ? CHISELED : big || d < 50 ? GOLD : QUARTZ);
                } else if (Math.abs(d - 38) < 1.2) {
                    box(x, y, -43, x, y, -43, ray < 1.6 ? LIGHT : GOLD);
                } else if (Math.abs(Math.abs(x) - 30) <= 3 && y < cy - 30) { // las dos columnas que lo sostienen
                    box(x, y, -46, x, y, -40, y < DAIS + 4 || y > cy - 34 ? CHISELED : PILLAR);
                }
            }
        }
    }

    /** Un solo trono, a la medida de Pater (28 de ancho y 18 de alto), mirando a la entrada. Es lo unico del Cielo sin reflejo del otro lado. */
    private void throne() {
        int f = DAIS + 1;
        for (int x = -17; x <= 17; x++) { // dos tarimas
            for (int z = -15; z <= 11; z++) {
                boolean top = Math.abs(x) <= 15 && z >= -13 && z <= 8;
                boolean rim = Math.abs(x) == 17 || z == -15 || z == 11;
                boolean rimTop = Math.abs(x) == 15 || z == -13 || z == 8;
                box(x, f, z, x, f + 1, z, rim ? BRICKS : QUARTZ);
                c.set(x, f + 2, z, rim ? GOLD : QUARTZ);
                if (top) {
                    box(x, f + 3, z, x, f + 4, z, rimTop ? (Math.abs(x) + 1) % 4 == 0 ? CHISELED : BRICKS : QUARTZ);
                    c.set(x, f + 5, z, rimTop ? GOLD : QUARTZ);
                }
            }
        }
        for (int step = 0; step < 6; step++) { // escalinata: medio bloque por paso
            int y = f + 5 - step;
            for (int x = -6; x <= 6; x++) {
                boolean side = Math.abs(x) == 6;
                box(x, f, 9 + step * 2, x, y, 10 + step * 2, side ? BRICKS : QUARTZ);
                box(x, y + 1, 9 + step * 2, x, y + 3, 10 + step * 2, HeavenCanvas.AIR);
                if (side) {
                    c.set(x, y + 1, 9 + step * 2, GOLD);
                    c.set(x, y + 1, 10 + step * 2, SLAB);
                } else {
                    c.set(x, y, 10 + step * 2, STAIRS);
                    if (Math.abs(x) <= 3) {
                        c.set(x, y + 1, 9 + step * 2, Math.abs(x) == 3 ? CARPET_EDGE : CARPET);
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) { // alfombra hasta la escalinata; abajo sigue en throneColumn
            box(x, f, 21, x, f, 87, Math.abs(x) == 3 ? CARPET_EDGE : CARPET);
            box(x, f + 6, 7, x, f + 6, 8, Math.abs(x) == 3 ? CARPET_EDGE : CARPET);
        }
        int s = f + 6; // asiento
        box(-9, s, -8, 9, s + 4, 6, QUARTZ);
        for (int x = -9; x <= 9; x++) {
            box(x, s, 6, x, s + 3, 6, Math.abs(x) % 3 == 0 ? PILLAR : CHISELED);
            c.set(x, s + 4, 6, GOLD);
            box(x, s + 5, -8, x, s + 5, 6, CUSHION);
        }
        box(-9, s + 5, 6, 9, s + 5, 6, GOLD);
        for (int side = -1; side <= 1; side += 2) { // apoyabrazos
            int a = Math.min(side * 10, side * 13);
            box(a, s, -8, a + 3, s + 9, 7, BRICKS);
            box(a, s, 7, a + 3, s + 9, 7, PILLAR);
            box(a, s + 10, -8, a + 3, s + 10, 7, GOLD);
            box(side * 14, s + 3, -6, side * 14, s + 7, 5, CHISELED);
            ball(side * 11.5, s + 13, 5, 2.6, 2.6, 2.6, GOLD);
            box(a + 1, s + 11, -8, a + 2, s + 11, 2, CUSHION);
        }
        int head = s + 27; // centro del sol: detras de la cabeza de Pater
        for (int x = -23; x <= 23; x++) {
            for (int y = s; y <= head + 24; y++) {
                double d = Math.hypot(x, y - head);
                double wide = y <= head ? Math.abs(x) : d;
                if (wide <= 12.4) { // respaldo terminado en arco
                    boolean edge = wide > 11.4;
                    box(x, y, -12, x, y, -9, edge ? GOLD : BRICKS);
                    c.set(x, y, -12, edge ? GOLD : wide > 5.5 && wide < 6.6 ? GOLD : (x & 3) == 0 ? PILLAR : QUARTZ);
                    if (y > s + 5) {
                        c.set(x, y, -9, edge || wide > 7.5 && wide < 8.6 ? GOLD : wide < 8 ? CUSHION : PILLAR);
                    }
                }
                if (d > 13.4 && d < 15.6) { // el sol
                    box(x, y, -11, x, y, -10, GOLD);
                }
                double turn = Math.toDegrees(Math.atan2(y - head, Math.abs(x)));
                double ray = (turn + 360 + 7.5) % 15 - 7.5;
                boolean big = Math.floorMod((int) Math.round(turn / 15), 2) == 0;
                double end = big ? 22.5 : 19;
                if (turn > -22 && d >= 15.6 && d < end && Math.abs(ray) * d / 57.3 < (end - d) / (big ? 4.5 : 3) + 0.5) {
                    c.set(x, y, -10, big ? GOLD : QUARTZ);
                    c.set(x, y, -11, big ? GOLD : QUARTZ);
                } else if (turn > -22 && Math.abs(d - 14.5) < 0.5 && Math.abs(ray) < 2 && !big) {
                    c.set(x, y, -9, LIGHT);
                }
            }
        }
        // el faro corona el sol: su rayo sale por el ojo de la cupula y se ve desde lejos
        box(-1, head + 22, -11, 1, head + 22, -9, GOLD);
        c.set(0, head + 23, -10, BEACON);
    }

    private static int domeY(double r) {
        double t = Math.min(1, r / 553);
        return PALACE + 82 + (int) Math.round(90 * Math.sqrt(1 - t * t));
    }

    private void plaza() {
        for (double deg : new double[] {3.4, 22.5, 41.5}) { // entre los estanques
            double a = Math.toRadians(deg);
            if (near(757 * Math.cos(a), 757 * Math.sin(a), 20)) {
                statue((int) Math.round(757 * Math.cos(a)), GROUND + 1, (int) Math.round(757 * Math.sin(a)), 3);
            }
        }
        for (int k = 0; k < 18; k++) {
            double a = Math.toRadians(1.25 + 2.5 * k);
            int x = (int) Math.round(646 * Math.cos(a)), z = (int) Math.round(646 * Math.sin(a));
            if (near(x, z, 3)) {
                roadLamp(x, GROUND + 17, z);
            }
        }
    }

    /** Angel de piedra con las alas abiertas de costado, s veces mas grande que una persona y media. */
    private void statue(int x, int y, int z, int s) {
        box(x - 2 * s, y, z - 2 * s, x + 2 * s, y + s - 1, z + 2 * s, BRICKS);
        box(x - s - 1, y + s, z - s - 1, x + s + 1, y + 4 * s - 1, z + s + 1, CHISELED);
        for (int i = 0; i < 8 * s; i++) { // la tunica, mas ancha abajo
            disk(x, z, s * (1.7 - 0.8 * i / (8.0 * s)), y + 4 * s + i, y + 4 * s + i, i < 4 * s ? PILLAR : QUARTZ);
        }
        ball(x, y + 13 * s, z, 0.9 * s, 1.1 * s, 0.9 * s, QUARTZ);
        ring(x, z, 1.1 * s, 1.6 * s, y + 15 * s, GOLD);
        for (int i = s; i <= 6 * s; i++) {
            double q = i / (double) s;
            int lo = y + (int) Math.round((13 - Math.abs(q - 5) * 2) * s), hi = y + (int) Math.round((11 + q) * s);
            for (int side = -1; side <= 1; side += 2) {
                box(x - s, lo, z + side * i, x - s + s / 2, hi, z + side * i, q > 5.5 ? GOLD : QUARTZ);
            }
        }
    }

    private void lamp(int x, int y, int z) {
        c.set(x, y, z, CHISELED);
        c.set(x, y + 1, z, PILLAR);
        c.set(x, y + 2, z, PILLAR);
        c.set(x, y + 3, z, LIGHT);
        c.set(x, y + 4, z, SLAB);
    }

    /** Templo de la campana, atravesado por la calzada. */
    private void sanctuary() {
        int f = GROUND + 1;
        for (int p = -29; p <= 29; p++) {
            for (int q = 0; q <= 18; q++) {
                int x = BELL_R + p;
                int out = Math.max(Math.abs(p) - 27, q - 16);
                c.set(x, f, q, out > 0 ? SLAB : q == 0 || Math.abs(p) == 27 || q == 16 ? POLISHED : QUARTZ);
                if (out == 2) {
                    c.set(x, f, q, HeavenCanvas.AIR);
                }
                if (Math.abs(p) <= 28 && q <= 17) { // techo a dos aguas, de a medio bloque
                    int half = 17 - q;
                    int y = f + 17 + half / 2;
                    c.set(x, y, q, q == 0 ? GOLD : QUARTZ);
                    c.set(x, y - 1, q, BRICKS);
                    if (half % 2 == 1) {
                        c.set(x, y + 1, q, q == 0 ? GOLD : SLAB);
                    }
                    if (Math.abs(p) == 26) {
                        for (int i = f + 17; i < y - 1; i++) {
                            c.set(x, i, q, Math.hypot(q, i - f - 19) < 2.6 ? GOLD : CHISELED);
                        }
                    }
                }
                if (Math.abs(p) <= 27 && q <= 16 && (Math.abs(p) > 21 || q > 10)) {
                    c.set(x, f + 15, q, BRICKS);
                    c.set(x, f + 16, q, Math.abs(p) == 27 || q == 16 ? GOLD : QUARTZ);
                }
            }
        }
        for (int p = -24; p <= 24; p += 8) {
            templeColumn(BELL_R + p, f, 13);
        }
        templeColumn(BELL_R - 24, f, 7);
        templeColumn(BELL_R + 24, f, 7);
        sanctuaryTrim(f);
        box(BELL_R - 1, f + 1, 0, BELL_R + 1, f + 1, 1, CHISELED);
        c.set(BELL_R, f + 2, 0, GOLD);
        c.set(BELL_R, BELL_Y, 0, BELL);
        c.set(BELL_R + 19, f + 1, 9, CHEST);
        for (int k = 0; k < 24; k++) {
            double a = Math.toRadians(7.5 + 15 * k);
            int x = (int) Math.round(BELL_R + 53 * Math.cos(a));
            int z = (int) Math.round(53 * Math.sin(a));
            if (z > 8 && Math.abs(Math.hypot(x, z) - BELL_R) > 6) {
                cypress(x, GROUND + 1, z, 11);
            }
        }
        for (int p = -24; p <= 24; p += 12) {
            if (p != 0) {
                cypress(BELL_R + p, GROUND + 1, 25, 8);
            }
        }
    }

    private void templeColumn(int x, int f, int z) {
        disk(x, z, 2.3, f + 1, f + 1, BRICKS);
        disk(x, z, 1.5, f + 2, f + 13, PILLAR);
        disk(x, z, 2.3, f + 14, f + 14, CHISELED);
        collar(x, f + 2, z, 2, false, STEPS);
        collar(x, f + 13, z, 2, true, STEPS);
    }

    /** Molduras, barandas, bancos y faroles del templo de la campana. */
    private void sanctuaryTrim(int f) {
        for (int p = -28; p <= 28; p++) { // cornisa colgada del alero, un modillon si y uno no
            c.set(BELL_R + p, f + 16, 17, p % 2 == 0 ? STEPS[4 + NORTH] : SLAB_TOP);
        }
        for (int q = 0; q <= 16; q++) {
            c.set(BELL_R - 28, f + 16, q, q % 2 == 0 ? STEPS[4 + EAST] : SLAB_TOP);
            c.set(BELL_R + 28, f + 16, q, q % 2 == 0 ? STEPS[4 + WEST] : SLAB_TOP);
        }
        for (int p = -20; p <= 20; p++) { // entre columnas: una viga con mensulas arriba y una balaustrada abajo
            int off = Math.floorMod(p + 4, 8) - 4;
            if (Math.abs(off) == 3) {
                c.set(BELL_R + p, f + 14, 13, STEPS[4 + (off < 0 ? EAST : WEST)]);
            } else if (Math.abs(off) == 4) {
                c.set(BELL_R + p, f + 14, 13, SLAB_TOP);
            }
            if (Math.abs(off) >= 3 && Math.abs(p) > 4) {
                c.set(BELL_R + p, f + 1, 14, RAIL);
                c.set(BELL_R + p, f + 2, 14, SLAB);
            }
        }
        for (int s = -1; s <= 1; s += 2) { // bancos mirando a la calzada, con sus apoyabrazos
            for (int p = 9; p <= 15; p++) {
                c.set(BELL_R + s * p, f + 1, 10, p == 9 || p == 15 ? SLAB : STEPS[SOUTH]);
            }
            for (int p = 8; p <= 16; p += 8) {
                box(BELL_R + s * p, f + 13, 6, BELL_R + s * p, f + 20, 6, CHAIN);
                c.set(BELL_R + s * p, f + 12, 6, LANTERN);
            }
            // cerca baja alrededor de los cipreses del costado
            for (int p = s * 24 - 2; p <= s * 24 + 2; p++) {
                c.set(BELL_R + p, GROUND + 1, 23, FENCE);
                c.set(BELL_R + p, GROUND + 1, 27, FENCE);
            }
            for (int q = 24; q <= 26; q++) {
                c.set(BELL_R + s * 24 - 2, GROUND + 1, q, FENCE);
                c.set(BELL_R + s * 24 + 2, GROUND + 1, q, FENCE);
            }
        }
        collar(BELL_R, f + 1, 0, 2, false, STEPS); // el pie del altar
    }

    /** Escaleras alrededor de una columna cuadrada, con la parte alta contra ella; las esquinas quedan libres. at: a cuanto del centro. */
    private void collar(int x, int y, int z, int at, boolean top, short[] steps) {
        int up = top ? 4 : 0;
        for (int i = 1 - at; i <= at - 1; i++) {
            c.set(x - at, y, z + i, steps[up + EAST]);
            c.set(x + at, y, z + i, steps[up + WEST]);
            c.set(x + i, y, z - at, steps[up + SOUTH]);
            c.set(x + i, y, z + at, steps[up + NORTH]);
        }
    }

    /** Un anillo de escaleras con la parte alta hacia el centro, o hacia afuera. */
    void stepRing(double cx, double cz, double r0, double r1, int y, boolean top, boolean outward) {
        for (int x = (int) Math.floor(cx - r1); x <= Math.ceil(cx + r1); x++) {
            for (int z = (int) Math.floor(cz - r1); z <= Math.ceil(cz + r1); z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > r0 && d <= r1) {
                    int side = Math.abs(x - cx) >= Math.abs(z - cz) ? x < cx ? EAST : WEST : z < cz ? SOUTH : NORTH;
                    c.set(x, y, z, STEPS[(top ? 4 : 0) + (outward ? side + 2 & 3 : side)]);
                }
            }
        }
    }

    /** Lo mismo con un bloque cualquiera. */
    void ring(double cx, double cz, double r0, double r1, int y, short block) {
        for (int x = (int) Math.floor(cx - r1); x <= Math.ceil(cx + r1); x++) {
            for (int z = (int) Math.floor(cz - r1); z <= Math.ceil(cz + r1); z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > r0 && d <= r1) {
                    c.set(x, y, z, block);
                }
            }
        }
    }

    private void cypress(int x, int y, int z, int h) {
        for (int i = 1; i <= h; i++) {
            double t = i / (double) h;
            disk(x, z, i == h ? 0.4 : 2.3 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.25 + t * 0.75)), 0.7), y + i, y + i, LEAVES);
        }
        box(x, y, z, x, y + h - 2, z, TRUNK);
    }

    /** El arbol dorado del centro de cada laberinto. */
    private void greatTree(int cx, int cz) {
        int y = GROUND + 1;
        for (int i = 0; i < 20; i++) {
            disk(cx, cz, 3.6 - i * 0.12 + (i < 3 ? 1.6 - i * 0.6 : 0), y + i, y + i, TRUNK);
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * k / 4;
            double x = cx + 9 * Math.cos(a);
            double z = cz + 9 * Math.sin(a);
            limb(cx, y + 13, cz, x, y + 20 + k % 2 * 3, z, 1.0, TRUNK);
            ball(x, y + 22 + k % 2 * 3, z, 6, 4.2, 6, LEAVES);
        }
        ball(cx, y + 28, cz, 8, 6, 8, LEAVES);
        stepRing(cx, cz, 5.3, 6.3, y, false, false); // banco alrededor del tronco
        ring(cx, cz, 8.4, 9.4, y, FENCE);
        for (int k = 0; k < 4; k++) { // se entra por los cuatro lados
            int dx = k == 0 ? 9 : k == 1 ? -9 : 0;
            int dz = k == 2 ? 9 : k == 3 ? -9 : 0;
            for (int i = -1; i <= 1; i++) {
                c.set(cx + dx + (dx == 0 ? i : 0), y, cz + dz + (dz == 0 ? i : 0), HeavenCanvas.AIR);
            }
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * (k + 0.5) / 4;
            int lx = (int) Math.round(cx + 7 * Math.cos(a));
            int lz = (int) Math.round(cz + 7 * Math.sin(a));
            box(lx, y + 13, lz, lx, y + 19, lz, CHAIN);
            c.set(lx, y + 12, lz, LANTERN);
        }
        c.set(cx + 6, y, cz, CHEST);
        lamp(cx + 12, GROUND, cz);
    }

    private void gazebo(int x, int z) {
        int f = GROUND + 1;
        disk(x, z, 9.4, f, f, SLAB);
        disk(x, z, 8.2, f, f, QUARTZ);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * (k + 0.5) / 4;
            int px = (int) Math.round(x + 6.6 * Math.cos(a));
            int pz = (int) Math.round(z + 6.6 * Math.sin(a));
            box(px, f + 1, pz, px, f + 9, pz, PILLAR);
            collar(px, f + 1, pz, 1, false, STEPS);
            collar(px, f + 9, pz, 1, true, STEPS);
        }
        for (int k = 0; k < 8; k += 1) { // baranda entre columnas, menos en las cuatro entradas, y un banco adentro
            if (k % 2 == 1) {
                for (double t = -0.28; t <= 0.281; t += 0.07) {
                    double a = Math.PI * k / 4 + t;
                    c.set((int) Math.round(x + 6.9 * Math.cos(a)), f + 1, (int) Math.round(z + 6.9 * Math.sin(a)), FENCE);
                    int bx = (int) Math.round(x + 5.2 * Math.cos(a));
                    int bz = (int) Math.round(z + 5.2 * Math.sin(a));
                    c.set(bx, f + 1, bz, STEPS[Math.abs(bx - x) >= Math.abs(bz - z) ? bx > x ? EAST : WEST : bz > z ? SOUTH : NORTH]);
                }
            }
        }
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 8.4) {
                    int hi = f + 10 + (int) Math.round(7 * Math.sqrt(1 - d * d / 72));
                    int lo = f + 10 + (int) Math.round(7 * Math.sqrt(Math.max(0, 1 - (d + 1.3) * (d + 1.3) / 72)));
                    box(x + dx, lo, z + dz, x + dx, hi, z + dz, d > 7.2 ? GOLD : QUARTZ);
                }
            }
        }
        stepRing(x, z, 8.4, 9.4, f + 10, true, false);
        box(x, f + 18, z, x, f + 20, z, GOLD);
        box(x, f + 12, z, x, f + 16, z, CHAIN);
        c.set(x, f + 11, z, LANTERN);
        lampStatue(x, f + 1, z);
        collar(x, f + 1, z, 2, false, STEPS);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * k / 4;
            cypress((int) Math.round(x + 16 * Math.cos(a)), GROUND + 1, (int) Math.round(z + 16 * Math.sin(a)), 7);
        }
    }

    private void lampStatue(int x, int y, int z) {
        disk(x, z, 1.5, y, y, CHISELED);
        box(x, y + 1, z, x, y + 3, z, PILLAR);
        c.set(x, y + 4, z, LIGHT);
    }

    private void roadLamps(double center) {
        for (int u = THRONE_R + 6; u < WALL_R - 20; u += 14) {
            if (Math.abs(u - BELL_R) > 62) {
                roadLamp(u, GROUND + 1, AVENUE);
            }
        }
        for (int ring : RINGS) {
            int count = Math.abs(center - ring) > 20 ? 0 : (int) (ring * Math.PI / 4 / 24);
            for (int k = 0; k < count; k++) {
                double a = Math.PI / 4 * (k + 0.5) / count;
                pairOfLamps(ring * Math.cos(a), ring * Math.sin(a), Math.cos(a), Math.sin(a));
            }
        }
        for (int r = THRONE_R + 12; r < WALL_R - 20; r += 24) {
            pairOfLamps(r * COS, r * SIN, -SIN, COS);
            pairOfLamps(r * Math.sqrt(0.5), r * Math.sqrt(0.5), Math.sqrt(0.5), -Math.sqrt(0.5));
        }
    }

    /** Un farol a cada lado del camino, si ahi el camino va por el aire y no por adentro de un jardin. */
    private void pairOfLamps(double x, double z, double acrossX, double acrossZ) {
        if (!near(x, z, 6) || Math.hypot(x - BELL_R, z) < 66) {
            return;
        }
        for (Plot plot : PLOTS) {
            if (Math.hypot(x - plot.x, z - plot.z) < plot.radius + 3) {
                return;
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            int lx = (int) Math.round(x + side * 2.6 * acrossX), lz = (int) Math.round(z + side * 2.6 * acrossZ);
            if (lz > AVENUE + 1) {
                roadLamp(lx, GROUND + 1, lz);
            }
        }
    }

    /** Farol de poste fino, con pie y capitel de escaleras. */
    private void roadLamp(int x, int y, int z) {
        c.set(x, y, z, CHISELED);
        c.set(x, y + 1, z, RAIL);
        c.set(x, y + 2, z, RAIL);
        c.set(x, y + 3, z, LIGHT);
        c.set(x, y + 4, z, SLAB);
        for (int i = 0; i < 4; i++) {
            c.set(x + (i == 0 ? -1 : i == 1 ? 1 : 0), y + 3, z + (i == 2 ? -1 : i == 3 ? 1 : 0), STEPS[4 + (i == 0 ? EAST : i == 1 ? WEST : i == 2 ? SOUTH : NORTH)]);
        }
    }

    private void wallTowers() {
        int middle = WALL_R - 9;
        tower(middle, 12, 30);
        for (int k = 1; k <= 6; k++) {
            double a = Math.toRadians(7.5 * k);
            if (near(middle * Math.cos(a), middle * Math.sin(a), 10)) {
                tower((int) Math.round(middle * Math.cos(a)), (int) Math.round(middle * Math.sin(a)), 26);
            }
        }
        int in = middle - 4, out = middle + 4;
        for (int x = in; x <= out; x++) { // la puerta: un arco entre las dos torres
            for (int z = 0; z <= 7; z++) {
                int spring = GROUND + 11 + (int) Math.round(5 * Math.sqrt(Math.max(0, 1 - z * z / 49.0)));
                box(x, spring, z, x, GROUND + 22, z, BRICKS);
                c.set(x, GROUND + 19, z, x == in || x == out ? GOLD : BRICKS);
                if (x == in || x == out) {
                    c.set(x, GROUND + 23, z, z % 2 == 0 ? BRICKS : HeavenCanvas.AIR);
                    int to = x == in ? -1 : 1;
                    c.set(x + to, GROUND + 18, z, STEPS[4 + (to < 0 ? EAST : WEST)]); // cornisa por abajo y por arriba de la faja de oro
                    c.set(x + to, GROUND + 20, z, STEPS[to < 0 ? EAST : WEST]);
                }
                if (x == middle && z < 7) { // el rastrillo, levantado
                    box(x, spring - 2, z, x, spring - 1, z, z % 2 == 0 ? BARS : HeavenCanvas.AIR);
                    c.set(x, spring - 1, z, BARS);
                }
            }
        }
    }

    private void tower(int x, int z, int h) {
        for (int i = 0; i < 20; i++) {
            disk(x, z, 6.6 * Math.sqrt(1 - i / 20.0), GROUND - i, GROUND - i, i % 5 == 0 ? BRICKS : CALCITE);
        }
        disk(x, z, 6.6, GROUND + 1, GROUND + h, BRICKS);
        stepRing(x, z, 6.6, 7.6, GROUND + 1, false, false);
        disk(x, z, 7.2, GROUND + h - 8, GROUND + h - 8, GOLD);
        stepRing(x, z, 6.6, 7.6, GROUND + h - 9, true, false);
        stepRing(x, z, 6.6, 7.6, GROUND + h - 7, false, false);
        for (int k = 0; k < 8; k++) { // saeteras enrejadas
            double a = Math.PI * k / 4;
            int wx = (int) Math.round(x + 6.4 * Math.cos(a));
            int wz = (int) Math.round(z + 6.4 * Math.sin(a));
            for (int y = GROUND + 9; y < GROUND + h - 9; y += 7) {
                box(wx, y, wz, wx, y + 2, wz, BARS);
            }
        }
        stepRing(x, z, 6.6, 8.6, GROUND + h, true, false);
        disk(x, z, 8.6, GROUND + h + 1, GROUND + h + 1, QUARTZ);
        ring(x, z, 7.6, 8.6, GROUND + h + 2, RAIL);
        for (int i = 0; i < 14; i++) {
            disk(x, z, 7 * (1 - i / 14.0), GROUND + h + 2 + i, GROUND + h + 2 + i, i % 4 == 3 ? QUARTZ : GOLD);
        }
        box(x, GROUND + h + 16, z, x, GROUND + h + 19, z, id("end_rod[facing=up]"));
    }

    // ================================================================== lo roto

    /** Una isla de las ruinas y lo que quedo en pie encima. kind -1: nada. */
    record Ruin(double x, double z, double radius, int y, int kind, long seed) {
        boolean near(double px, double pz, double margin) {
            return Math.hypot(px - x, pz - z) < radius * 1.45 + margin;
        }
    }

    static final int CELL = 92;
    static final int KINDS = 8;
    private static final Ruin ARRIVAL = new Ruin(0, ARRIVAL_Z, 37, GROUND - 1, -1, 7);

    private List<Ruin> ruinsNear() {
        List<Ruin> out = new ArrayList<>();
        int ci = Math.floorDiv(c.x0 + 8, CELL);
        int cj = Math.floorDiv(c.z0 + 8, CELL);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                Ruin ruin = ruinAt(i, j);
                if (ruin != null && ruin.near(c.x0 + 8, c.z0 + 8, 14)) {
                    out.add(ruin);
                }
            }
        }
        if (ARRIVAL.near(c.x0 + 8, c.z0 + 8, 14)) {
            out.add(ARRIVAL);
        }
        return out;
    }

    private static final String[] RUINS = {"heaven_broken_temple", "heaven_broken_arch", "heaven_fallen_head", "heaven_hand", "heaven_bell_tower", "heaven_crater", "heaven_sword", "heaven_stone_circle"};

    /** Lo que hay a unos reach bloques: el trono, lo que quedo en pie en las ruinas y las islas de mas alla. */
    public static List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = new ArrayList<>();
        out.add(new Sight("heaven_throne", 0, 0));
        out.add(new Sight("heaven_bridge", 0, ARRIVAL_Z)); // de ahi sale la calzada que lleva hasta Pater
        int end = END_R / CELL + 1;
        for (int i = Math.max(-end, Math.floorDiv(x - reach, CELL)); i <= Math.min(end, Math.floorDiv(x + reach, CELL)); i++) {
            for (int j = Math.max(-end, Math.floorDiv(z - reach, CELL)); j <= Math.min(end, Math.floorDiv(z + reach, CELL)); j++) {
                Ruin ruin = ruinAt(i, j);
                if (ruin != null && ruin.kind >= 0) {
                    out.add(new Sight(RUINS[ruin.kind], (int) ruin.x, (int) ruin.z));
                }
            }
        }
        HeavenIsles.sights(x, z, reach, out);
        return out;
    }

    static Ruin ruinAt(int i, int j) {
        Random rnd = new Random(hash(i, 11, j) * 31L + 5);
        double x = (i + 0.5) * CELL + (rnd.nextDouble() - 0.5) * 44;
        double z = (j + 0.5) * CELL + (rnd.nextDouble() - 0.5) * 44;
        double r = Math.hypot(x, z);
        double far = (r - WALL_R) / (END_R - WALL_R); // 0 al pie de la muralla, 1 donde ya no queda nada
        double radius = 38 - 20 * far + rnd.nextDouble() * 9;
        if (r - radius * 1.3 < WALL_R + 6 || rnd.nextDouble() > 1.05 - far * 1.1 || Math.hypot(x, z - ARRIVAL_Z) < radius * 1.3 + 58) {
            return null;
        }
        double offAxis = Math.min(Math.abs(x), Math.abs(z));
        int y = offAxis < radius * 1.3 + 10 ? GROUND - 3 - rnd.nextInt(3) : GROUND - 20 + rnd.nextInt(42);
        int kind = radius < 22 || offAxis < 16 ? -1 : Math.floorMod(i * 3 + j * 5 + rnd.nextInt(2), KINDS);
        return new Ruin(x, z, radius, y, kind, rnd.nextLong());
    }

    private void brokenColumn(int x, int z, List<Ruin> ruins) {
        Ruin best = null;
        double edge = 0;
        for (Ruin ruin : ruins) {
            double e = 1 - Math.hypot(x - ruin.x, z - ruin.z) / ruin.radius + 0.34 * noise(x / 17.0, z / 17.0, 20) + 0.14 * noise(x / 6.0, z / 6.0, 21);
            if (e > edge) {
                edge = e;
                best = ruin;
            }
        }
        boolean alongX = Math.abs(x) >= Math.abs(z);
        int u = alongX ? Math.abs(x) : Math.abs(z);
        int side = alongX ? z : x;
        int axis = (alongX ? 0 : 2) + ((alongX ? x : z) < 0 ? 1 : 0);
        boolean road = Math.abs(side) <= 6 && u < ARRIVAL_Z - 30;
        int roadY = road ? roadY(u, axis) : 0;
        if (u < WALL_R + 20 && Math.abs(side) <= 14) {
            forecourt(x, z, u, Math.abs(side));
            return;
        }
        if (best != null) {
            island(x, z, best, edge, road ? roadY - 1 : HeavenCanvas.MAX_Y);
        }
        if (road) {
            brokenRoad(x, z, u, side, axis, roadY);
        }
    }

    /** El atrio de cada puerta, donde montan guardia los arcangeles (ver GateGuards). */
    private void forecourt(int x, int z, int u, int side) {
        int deep = 4 + (int) (6 * (1 - side / 15.0));
        for (int i = 1; i <= deep; i++) {
            c.set(x, GROUND - i, z, i == deep || i % 4 == 0 ? BRICKS : CALCITE);
        }
        double post = Math.hypot(u - GATE_POST_U, side - GATE_POST_SIDE);
        top(x, z, post < 2.6 ? post > 1.6 ? GOLD : CHISELED : side == 0 ? POLISHED : side == 14 || u == WALL_R + 19 ? BRICKS : QUARTZ);
        if (side == 14) {
            c.set(x, GROUND + 1, z, BRICKS);
            c.set(x, GROUND + 2, z, u % 6 == 0 ? LIGHT : SLAB);
        }
    }

    private void island(int x, int z, Ruin ruin, double edge, int maxTop) {
        double crack = Math.abs(noise(x / 30.0, z / 30.0, 22));
        double well = ruin == ARRIVAL ? Math.hypot(x, z - WELL_Z) : 99;
        if (well < WELL_R || crack < 0.05 && edge < 0.62 && ruin != ARRIVAL) {
            return; // el pozo de la Caida, o una grieta que parte la isla
        }
        double hills = 5 * noise(x / 24.0, z / 24.0, 23) + 2 * noise(x / 9.0, z / 9.0, 24);
        double flat = clamp((edge - 0.25) / 0.25, 0, 1);
        int top = Math.min(maxTop, ruin.y + (int) Math.round(hills * (1 - flat) * (ruin == ARRIVAL ? 0.3 : 1) - 4 * clamp(0.12 - edge, 0, 0.12) / 0.12));
        double spikes = Math.max(0, noise(x / 4.0, z / 4.0, 25)) * 9 * Math.min(1, edge * 3);
        int down = (int) (3 + Math.pow(Math.min(edge, 1), 0.75) * ruin.radius * (0.85 + 0.35 * noise(x / 12.0, z / 12.0, 26)) + spikes);
        // cicatrices del fuego de Deiros
        double burn = noise(x / 21.0, z / 21.0, 27) + 0.25 * noise(x / 5.0, z / 5.0, 28);
        boolean burnt = burn > 0.42 && ruin != ARRIVAL;
        for (int y = Math.max(HeavenCanvas.MIN_Y, top - down); y <= top; y++) {
            int n = hash(x, y, z) & 15;
            c.set(x, y, z, burnt && top - y < 5 ? n < 9 ? BASALT : BLACKSTONE : n < 9 ? CALCITE : n < 14 ? DIORITE : BRICKS);
        }
        int n = hash(x, 1, z) & 63;
        if (burnt) {
            c.set(x, top, z, burn > 0.72 ? n < 40 ? MAGMA : CRYING : n < 40 ? BASALT : BLACKSTONE);
        } else if (crack > 0.09 && edge > 0.06) {
            double patch = noise(x / 11.0, z / 11.0, 29);
            c.set(x, top - 1, z, DIRT);
            c.set(x, top, z, patch > 0.35 ? n < 30 ? GRAVEL : COARSE : n < 6 ? COARSE : GRASS);
            if (patch < 0.35 && n > 40) {
                c.set(x, top + 1, z, n > 61 ? BUSH : n > 52 ? TUFT : HeavenCanvas.AIR);
            }
        }
        if (n == 63 && !burnt && edge > 0.15 && edge < 0.45 && (hash(x, 2, z) & 7) == 0 && maxTop == HeavenCanvas.MAX_Y) {
            deadTree(x, top, z);
        }
    }

    private void deadTree(int x, int y, int z) {
        // corto y sin ramas: una columna no puede escribir afuera de su chunk sin que se corte
        for (int i = 1; i <= 3 + (hash(x, 3, z) & 3); i++) {
            c.set(x, y + i, z, DEAD);
        }
    }

    private static int roadY(int u, int axis) {
        double fade = Math.min(clamp((u - WALL_R - 20) / 40.0, 0, 1), clamp((ARRIVAL_Z - 34 - u) / 40.0, 0, 1));
        return GROUND + (int) Math.round(6 * fade * noise(u / 48.0, axis * 31.7, 30));
    }

    /** La calzada partida. Donde falta, una lengua de nubes deja seguir a pie. */
    private void brokenRoad(int x, int z, int u, int side, int axis, int y) {
        double far = clamp((u - WALL_R) / 420.0, 0, 1);
        double whole = 0.75 - 0.75 * far - noise(u / 17.0, axis * 53.1, 31);
        double half = 4.4 + 1.6 * noise(x / 5.0, z / 5.0, 32) * Math.min(1, far * 6) + Math.min(0, whole * 7);
        if (whole > 0 && Math.abs(side) <= half) {
            int down = 2 + (int) (5 * Math.max(0, noise(x / 5.0, z / 5.0, 33)));
            for (int i = 1; i <= down; i++) {
                c.set(x, y - i, z, (hash(x, i, z) & 3) == 0 ? CALCITE : BRICKS);
            }
            int n = hash(x, 4, z) & 31;
            c.set(x, y, z, n < 3 + far * 9 ? DIORITE : Math.abs(side) == 4 ? BRICKS : side == 0 ? u % 12 == 0 ? GOLD : POLISHED : QUARTZ);
            for (int i = 1; i <= 2; i++) {
                c.set(x, y + i, z, HeavenCanvas.AIR);
            }
        } else if (Math.abs(side) <= 2 && c.get(x, y - 1, z) == HeavenCanvas.AIR) {
            c.set(x, y - 1, z, CLOUD);
        }
    }

    /** Cascotes sueltos que todavia flotan. */
    private void debris() {
        int size = 26;
        for (int i = Math.floorDiv(c.x0 - 6, size); i <= Math.floorDiv(c.x0 + 21, size); i++) {
            for (int j = Math.floorDiv(c.z0 - 6, size); j <= Math.floorDiv(c.z0 + 21, size); j++) {
                Random rnd = new Random(hash(i, 40, j) * 17L + 3);
                double x = (i + rnd.nextDouble()) * size;
                double z = (j + rnd.nextDouble()) * size;
                double y = 176 + rnd.nextInt(78);
                double s = 1.2 + rnd.nextDouble() * rnd.nextDouble() * 4;
                double r = Math.hypot(x, z);
                if (rnd.nextInt(100) > 34 || r < WALL_R + 14 || r > END_R || Math.min(Math.abs(x), Math.abs(z)) < 14
                        || Math.hypot(x, z - ARRIVAL_Z) < 62) {
                    continue;
                }
                short block = rnd.nextInt(5) == 0 ? BASALT : rnd.nextBoolean() ? CALCITE : BRICKS;
                ball(x, y, z, s, s * 0.8, s, block);
            }
        }
    }

    void ruin(Ruin ruin) {
        Random rnd = new Random(ruin.seed);
        int x = (int) Math.round(ruin.x);
        int z = (int) Math.round(ruin.z);
        switch (ruin.kind) {
            case 0 -> brokenTemple(x, ruin.y + 1, z, rnd);
            case 1 -> brokenArch(x, ruin.y + 1, z, rnd);
            case 2 -> fallenHead(x, ruin.y, z, rnd);
            case 3 -> hand(x, ruin.y, z, rnd);
            case 4 -> bellTower(x, ruin.y + 1, z, rnd);
            case 5 -> crater(x, ruin.y, z);
            case 6 -> sword(x, ruin.y, z, rnd);
            case 7 -> stoneCircle(x, ruin.y + 1, z, rnd);
            default -> {
            }
        }
    }

    private short worn(int x, int y, int z) {
        int n = hash(x, y, z) & 15;
        return n < 8 ? BRICKS : n < 12 ? CALCITE : n < 14 ? QUARTZ : DIORITE;
    }

    private void wornBox(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    c.set(x, y, z, worn(x, y, z));
                }
            }
        }
    }

    /** Una escalera gastada: algunas ya no estan, y otras son de otra piedra. */
    private void wornStep(int x, int y, int z, int side, boolean top) {
        int n = hash(x, y + 90, z) & 7;
        if (n > 0) {
            c.set(x, y, z, (n < 6 ? STEPS : ROUGH_STEPS)[(top ? 4 : 0) + side]);
        }
    }

    /** Escalones gastados alrededor de un rectangulo, con la parte alta hacia adentro. */
    private void wornSteps(int x0, int z0, int x1, int z1, int y, boolean top) {
        for (int x = x0; x <= x1; x++) {
            wornStep(x, y, z0, SOUTH, top);
            wornStep(x, y, z1, NORTH, top);
        }
        for (int z = z0 + 1; z < z1; z++) {
            wornStep(x0, y, z, EAST, top);
            wornStep(x1, y, z, WEST, top);
        }
    }

    /** Cascotes: losas y escaleras sueltas por el piso. */
    private void rubble(int cx, int y, int cz, int radius, int count, Random rnd) {
        for (int i = 0; i < count; i++) {
            int x = cx + rnd.nextInt(radius * 2 + 1) - radius;
            int z = cz + rnd.nextInt(radius * 2 + 1) - radius;
            short piece = i % 3 == 0 ? (rnd.nextBoolean() ? STEPS : ROUGH_STEPS)[rnd.nextInt(4)] : i % 3 == 1 ? SLAB : RAIL;
            if (isInside(x, z) && c.get(x, y, z) == HeavenCanvas.AIR && c.get(x, y - 1, z) != HeavenCanvas.AIR) {
                c.set(x, y, z, piece);
            }
        }
    }

    private boolean isInside(int x, int z) {
        return x >= c.x0 && x < c.x0 + 16 && z >= c.z0 && z < c.z0 + 16;
    }

    private void brokenTemple(int cx, int y, int cz, Random rnd) {
        wornBox(cx - 14, y - 3, cz - 9, cx + 14, y, cz + 9);
        wornSteps(cx - 15, cz - 10, cx + 15, cz + 10, y, false);
        wornSteps(cx - 14, cz - 9, cx + 14, cz + 9, y + 1, false);
        wornBox(cx - 13, y + 1, cz - 8, cx + 13, y + 1, cz + 8);
        for (int p = -12; p <= 12; p += 6) {
            for (int q = -7; q <= 7; q += 14) {
                int h = rnd.nextInt(4) == 0 ? 11 : 2 + rnd.nextInt(9);
                disk(cx + p, cz + q, 1.5, y + 2, y + 1 + h, PILLAR);
                collar(cx + p, y + 2, cz + q, 2, false, p % 12 == 0 ? STEPS : ROUGH_STEPS);
                if (h == 11) {
                    disk(cx + p, cz + q, 2.3, y + 13, y + 13, CHISELED);
                    collar(cx + p, y + 12, cz + q, 2, true, STEPS);
                } else if (rnd.nextBoolean()) { // el pedazo que se cayo
                    int from = cx + p + 2;
                    for (int i = 0; i < 4; i++) {
                        box(from + i, y + 2, cz + q - 1, from + i, y + 3, cz + q, PILLAR_X);
                    }
                }
            }
        }
        for (int p = 4; p <= 14; p++) { // la esquina del techo que aguanta
            for (int q = -9; q <= -9 + (p - 2) / 2; q++) {
                if ((hash(p, 5, q) & 7) != 0) {
                    c.set(cx + p, y + 14, cz + q, worn(p, 14, q));
                    c.set(cx + p, y + 15, cz + q, q == -9 ? GOLD : SLAB);
                }
            }
        }
        for (int p = 12; p >= 6; p -= 6) {
            disk(cx + p, cz - 7, 1.5, y + 2, y + 13, PILLAR);
            collar(cx + p, y + 13, cz - 7, 2, true, STEPS);
        }
        for (int p = 4; p <= 14; p++) { // la cornisa de ese pedazo, y lo que cuelga
            wornStep(cx + p, y + 14, cz - 10, SOUTH, true);
        }
        box(cx + 9, y + 11, cz - 7, cx + 9, y + 13, cz - 7, CHAIN);
        c.set(cx + 9, y + 10, cz - 7, LANTERN);
        for (int p = -10; p <= 2; p++) { // un tramo de baranda
            if (Math.floorMod(p, 6) > 1 && Math.floorMod(p, 6) < 5 && (hash(p, 12, 3) & 3) != 0) {
                c.set(cx + p, y + 2, cz - 7, RAIL);
                c.set(cx + p, y + 3, cz - 7, SLAB);
            }
        }
        rubble(cx, y + 2, cz, 11, 26, new Random(cx * 31L + cz));
        box(cx + 8, y + 2, cz - 1, cx + 9, y + 2, cz + 1, CHISELED);
        c.set(cx + 8, y + 3, cz, CHEST);
        c.set(cx + 9, y + 3, cz + 1, id("candle[candles=3,lit=true]"));
    }

    private void brokenArch(int cx, int y, int cz, Random rnd) {
        boolean alongX = rnd.nextBoolean();
        double gapAt = 60 + rnd.nextInt(60);
        for (int deg = 0; deg <= 180; deg++) {
            if (Math.abs(deg - gapAt) < 14) {
                continue;
            }
            double a = Math.toRadians(deg);
            double p = 17 * Math.cos(a);
            double h = 8 + 17 * Math.sin(a);
            wornBall(cx + (alongX ? p : 0), y + h, cz + (alongX ? 0 : p), 2.4);
        }
        for (int s = -17; s <= 17; s += 34) {
            int x = cx + (alongX ? s : 0);
            int z = cz + (alongX ? 0 : s);
            wornBox(x - 3, y - 4, z - 3, x + 3, y + 2, z + 3);
            wornBox(x - 2, y + 3, z - 2, x + 2, y + 8, z + 2);
            box(x - 2, y + 5, z - 2, x + 2, y + 5, z + 2, GOLD);
            wornSteps(x - 4, z - 4, x + 4, z + 4, y, false);
            wornSteps(x - 3, z - 3, x + 3, z + 3, y + 3, false);
            wornSteps(x - 3, z - 3, x + 3, z + 3, y + 7, true);
            for (int i = -3; i <= 3; i++) {
                for (int j = -3; j <= 3; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) == 3) {
                        c.set(x + i, y + 8, z + j, SLAB);
                    }
                }
            }
        }
        int bx = cx + (alongX ? (int) (17 * Math.cos(Math.toRadians(gapAt))) : 5);
        int bz = cz + (alongX ? 5 : (int) (17 * Math.cos(Math.toRadians(gapAt))));
        wornBall(bx, y + 1, bz, 2.8);
        wornBall(bx + 4, y, bz + 2, 2);
        rubble(cx, y + 1, cz, 9, 22, new Random(cx * 31L + cz));
    }

    private void wornBall(double cx, double cy, double cz, double r) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
            for (int y = (int) Math.floor(cy - r); y <= cy + r; y++) {
                for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) {
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz) <= r * r) {
                        c.set(x, y, z, worn(x, y, z));
                    }
                }
            }
        }
    }

    /** La cabeza de una estatua gigante, ladeada y hundida hasta el menton. Mira a uno de los cuatro lados. */
    private void fallenHead(int cx, int y, int cz, Random rnd) {
        int rot = rnd.nextInt(4);
        for (int h = -4; h <= 25; h++) {
            for (int p = -13; p <= 13; p++) {
                for (int q = -13; q <= 15; q++) {
                    int side = Math.abs(p);
                    double skull = sq(p / 9.5) + sq(q / 10.5) + sq((h - 9) / 13.0);
                    boolean front = q > 4;
                    // la cara es plana y los rasgos salen de ahi
                    int face = 9 - side / 4 - (h < 4 ? (4 - h) / 2 : 0);
                    boolean brow = h >= 14 && h <= 15 && side >= 1 && side <= 7 && q <= face + 2;
                    boolean nose = h >= 6 && h <= 14 && side <= (h < 9 ? 2 : 1) && q <= face + 1 + (14 - h) / 3;
                    boolean lips = (h == 2 || h == 4) && side <= 3 && q <= face + 1;
                    boolean chin = h >= -3 && h <= 0 && side <= 3 && q <= face + 1;
                    boolean socket = h >= 10 && h <= 13 && side >= 2 && side <= 6 && q > face - 2;
                    boolean solid = front ? skull <= 1.1 && q <= face || brow || nose || lips || chin : skull <= 1;
                    double ring = Math.hypot(p, q * 0.95);
                    boolean crown = h >= 17 && h <= 19 && ring > 8 && ring < 10.4
                            || h > 19 && h <= 23 && ring > 9 && ring < 10.4 && Math.floorMod((int) (Math.toDegrees(Math.atan2(q, p)) / 15), 3) == 0;
                    boolean hair = !crown && (skull > 0.62 && !front || side >= 8) && h > -2 && skull < 1.18 && (p + h / 3 & 1) == 0;
                    boolean split = h > 13 && Math.abs(p - 4 + noise(h / 3.0, q / 4.0, 50) * 2) < 0.9 && !crown;
                    if (split || !(solid || crown || hair)) {
                        continue;
                    }
                    short block = crown ? GOLD : hair ? BRICKS : (hash(p, h, q) & 15) == 0 ? CALCITE : QUARTZ;
                    if (socket && q > face - 2 && !nose && !brow) {
                        if (q > face - 1) {
                            continue;
                        }
                        block = p > 0 ? BASALT : LIGHT; // un ojo todavia brilla
                    } else if (h == 3 && side <= 3 && q >= face) {
                        block = BASALT;
                    }
                    turned(cx, y + h, cz, p + (int) Math.round(h * 0.28), q, rot, block);
                }
            }
        }
    }

    private void hand(int cx, int y, int cz, Random rnd) {
        int rot = rnd.nextInt(4);
        for (int h = -4; h <= 12; h++) {
            double w = h < 5 ? 3.6 : 3.6 + (h - 4) * 0.45;
            for (int p = -8; p <= 8; p++) {
                for (int q = -4; q <= 4; q++) {
                    if (sq(p / w) + sq(q / 2.9) <= 1) {
                        turned(cx, y + h, cz, p, q, rot, h == 3 || h == 4 ? GOLD : worn(p, h, q));
                    }
                }
            }
        }
        double[][] fingers = {{-5.5, 9, 1}, {-2, 12, 2}, {1.6, 11, 1.5}, {5, 8, 0.5}};
        for (double[] f : fingers) {
            fingerPart(cx, y, cz, rot, f[0], 11, 0, f[0] * 1.15, 11 + f[1] * 0.6, f[2]);
            fingerPart(cx, y, cz, rot, f[0] * 1.15, 11 + f[1] * 0.6, f[2], f[0] * 1.1, 11 + f[1], f[2] + 4);
        }
        fingerPart(cx, y, cz, rot, 5, 5, 0, 10, 10, 2);
        fingerPart(cx, y, cz, rot, 10, 10, 2, 10, 14, 4);
    }

    private void fingerPart(int cx, int y, int cz, int rot, double p0, double h0, double q0, double p1, double h1, double q1) {
        for (double t = 0; t <= 1; t += 0.06) {
            double p = p0 + (p1 - p0) * t;
            double h = h0 + (h1 - h0) * t;
            double q = q0 + (q1 - q0) * t;
            wornBall(cx + (rot == 0 ? p : rot == 1 ? -q : rot == 2 ? -p : q), y + h, cz + (rot == 0 ? q : rot == 1 ? p : rot == 2 ? -q : -p), 1.6);
        }
    }

    private void bellTower(int cx, int y, int cz, Random rnd) {
        int h = 24;
        double lean = rnd.nextDouble() * 6;
        for (int i = -4; i <= h; i++) {
            for (int p = -5; p <= 5; p++) {
                for (int q = -5; q <= 5; q++) {
                    int m = Math.max(Math.abs(p), Math.abs(q));
                    int cut = h - 3 + (int) (p * 0.7 + q * 0.5 + lean * noise(p / 2.0, q / 2.0, 51));
                    if (i > cut || m == 5 && Math.min(Math.abs(p), Math.abs(q)) == 5 && i > 2) {
                        continue;
                    }
                    boolean wall = m >= 4 || i <= 0;
                    boolean window = m >= 4 && Math.min(Math.abs(p), Math.abs(q)) <= 1 && (i % 8 >= 3 && i % 8 <= 6) && i > 6;
                    boolean door = q >= 4 && Math.abs(p) <= 1 && i >= 1 && i <= 4;
                    c.set(cx + p, y + i, cz + q, wall && !window && !door ? i % 8 == 0 && m == 5 ? GOLD : worn(p, i, q) : HeavenCanvas.AIR);
                }
            }
        }
        wornSteps(cx - 6, cz - 6, cx + 6, cz + 6, y, false); // zocalo (a la altura del pasto, si no no se puede entrar), fajas y alfeizares
        for (int p = -1; p <= 1; p++) {
            c.set(cx + p, y, cz + 6, SLAB);
            c.set(cx + p, y + 5, cz + 6, SLAB_TOP);
        }
        for (int i = 8; i <= 16; i += 8) {
            wornSteps(cx - 6, cz - 6, cx + 6, cz + 6, y + i - 1, true);
            for (int p = -1; p <= 1; p++) {
                for (int s = -6; s <= 6; s += 12) {
                    c.set(cx + p, y + i + 2, cz + s, SLAB_TOP);
                    c.set(cx + s, y + i + 2, cz + p, SLAB_TOP);
                }
            }
            for (int s = -5; s <= 5; s += 10) {
                box(cx, y + i + 3, cz + s, cx, y + i + 4, cz + s, FENCE);
                box(cx + s, y + i + 3, cz, cx + s, y + i + 4, cz, FENCE);
            }
        }
        // escalera caracol de medio bloque pegada a la pared
        int[][] turn = {{-3, -3}, {-2, -3}, {-1, -3}, {0, -3}, {1, -3}, {2, -3}, {3, -3}, {3, -2}, {3, -1}, {3, 0}, {3, 1}, {3, 2}, {3, 3}, {2, 3}, {1, 3},
                {0, 3}, {-1, 3}, {-2, 3}, {-3, 3}, {-3, 2}, {-3, 1}, {-3, 0}, {-3, -1}, {-3, -2}};
        for (int i = 0; i < 28; i++) {
            int[] s = turn[i % turn.length];
            c.set(cx + s[0], y + 1 + i / 2, cz + s[1], i % 2 == 0 ? SLAB : QUARTZ);
        }
        for (int p = -3; p <= 3; p++) {
            for (int q = -2; q <= 2; q++) {
                if (p <= 2 || q >= 0) {
                    c.set(cx + p, y + 14, cz + q, p == -3 && q < 2 ? HeavenCanvas.AIR : QUARTZ);
                }
            }
        }
        c.set(cx, y + 15, cz, CHEST);
        c.set(cx + 1, y + 15, cz + 1, LIGHT);
    }

    /** Donde cayo algo encendido: todavia arde, y dejo recuerdos cristalizados. */
    private void crater(int cx, int y, int cz) {
        for (int p = -13; p <= 13; p++) {
            for (int q = -13; q <= 13; q++) {
                double d = Math.hypot(p, q) + noise(p / 4.0, q / 4.0, 52);
                if (d > 12) {
                    continue;
                }
                int floor = y - (int) Math.round(7 * (1 - sq(d / 12)));
                int rim = y + (int) Math.round(clamp(3 - Math.abs(d - 10.5) * 1.6, 0, 3));
                int n = hash(p, 6, q) & 15;
                for (int h = floor - 3; h <= Math.max(floor, rim); h++) {
                    c.set(cx + p, h, cz + q, d > 9 || h < floor ? BASALT : n < 5 ? MAGMA : n < 8 ? CRYING : BLACKSTONE);
                }
                for (int h = Math.max(floor, rim) + 1; h <= y + 2; h++) {
                    c.set(cx + p, h, cz + q, HeavenCanvas.AIR);
                }
                if (d > 3 && d < 9 && n > 12) {
                    c.set(cx + p, floor, cz + q, AMETHYST);
                    c.set(cx + p, floor + 1, cz + q, CLUSTER);
                }
            }
        }
        ball(cx, y - 5, cz, 2.8, 2.8, 2.8, RAW_GOLD);
        ball(cx, y - 5, cz, 1.6, 3.4, 1.6, CRYING);
        c.set(cx, y - 1, cz, CHISELED);
        c.set(cx, y, cz, CHEST);
    }

    /** Una espada de la guerra clavada en la isla: blanca (de los angeles) o negra (de Deiros). */
    void sword(int cx, int y, int cz, Random rnd) {
        boolean dark = rnd.nextBoolean();
        boolean alongX = rnd.nextBoolean();
        double leanP = (rnd.nextDouble() - 0.5) * 0.3;
        double leanQ = (rnd.nextDouble() - 0.5) * 0.3;
        for (int h = -8; h <= 42; h++) {
            int half = h < 28 ? 3 : h < 31 ? 9 : h < 39 ? 1 : 2;
            for (int p = -half; p <= half; p++) {
                for (int q = -1; q <= 1; q++) {
                    if (h < 28 && (q != 0 && Math.abs(p) > 1 || h < 0 && Math.abs(p) > 3 + h / 3)) {
                        continue; // filo fino, nervio en el medio
                    }
                    short block = h < 28 ? p == 0 && q != 0 ? dark ? MAGMA : GOLD : dark ? BLACKSTONE : Math.abs(p) == 3 ? QUARTZ : IRON
                            : h < 31 ? Math.abs(p) == 9 ? LIGHT : dark ? CRYING : GOLD : h < 39 ? BASALT : dark ? MAGMA : GOLD;
                    int x = cx + (int) Math.round((alongX ? p : q) + h * leanP);
                    int z = cz + (int) Math.round((alongX ? q : p) + h * leanQ);
                    c.set(x, y + h, z, block);
                }
            }
        }
        for (int i = 0; i < 26; i++) { // el golpe quemo el suelo alrededor
            double a = rnd.nextDouble() * Math.PI * 2;
            double d = 3 + rnd.nextDouble() * 6;
            c.set(cx + (int) (d * Math.cos(a)), y, cz + (int) (d * Math.sin(a)), dark ? MAGMA : BASALT);
        }
    }

    private void stoneCircle(int cx, int y, int cz, Random rnd) {
        disk(cx, cz, 13.4, y - 1, y - 1, POLISHED);
        disk(cx, cz, 11.4, y - 1, y - 1, BRICKS);
        disk(cx, cz, 4.4, y - 1, y - 1, GOLD);
        disk(cx, cz, 3.4, y - 1, y - 1, QUARTZ);
        for (int k = 0; k < 9; k++) {
            double a = Math.PI * 2 * k / 9;
            int x = (int) Math.round(cx + 12 * Math.cos(a));
            int z = (int) Math.round(cz + 12 * Math.sin(a));
            int h = rnd.nextInt(3) == 0 ? 2 : 6 + rnd.nextInt(6);
            wornBox(x - 1, y - 2, z - 1, x + 1, y + h, z + 1);
            wornSteps(x - 2, z - 2, x + 2, z + 2, y, false);
            if (h > 5) {
                c.set(x, y + h + 1, z, LIGHT);
                c.set(x, y + h + 2, z, SLAB);
                collar(x, y + h + 1, z, 1, false, ROUGH_STEPS);
                collar(x, y + h, z, 2, true, STEPS);
            }
        }
        stepRing(cx, cz, 5.3, 6.3, y, false, true); // gradas alrededor del altar
        for (int k = 0; k < 4; k++) {
            int dx = k == 0 ? 6 : k == 1 ? -6 : 0;
            int dz = k == 2 ? 6 : k == 3 ? -6 : 0;
            for (int i = -1; i <= 1; i++) {
                c.set(cx + dx + (dx == 0 ? i : 0), y, cz + dz + (dz == 0 ? i : 0), HeavenCanvas.AIR);
            }
        }
        collar(cx, y, cz, 2, false, STEPS);
        box(cx - 1, y, cz - 1, cx + 1, y, cz + 1, CHISELED);
        c.set(cx, y + 1, cz, CHEST);
    }

    /** La isla donde aparece quien sube: la puerta que da a la calzada y, atras, el pozo de la Caida. */
    private void arrival() {
        int f = GROUND - 1;
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 13.5) {
                    boolean arrow = dz < 0 && Math.abs(dx) <= 0 || dz < -7 && Math.abs(dx) == dz + 12;
                    c.set(dx, f, ARRIVAL_Z + dz, arrow || Math.abs(d - 13) < 0.6 ? GOLD : Math.abs(d - 6) < 0.6 ? POLISHED
                            : (hash(dx, 7, dz) & 7) == 0 ? CALCITE : QUARTZ);
                    for (int i = 1; i <= 5; i++) {
                        c.set(dx, f + i, ARRIVAL_Z + dz, HeavenCanvas.AIR);
                    }
                }
            }
        }
        for (int z = ARRIVAL_Z - 32; z < ARRIVAL_Z - 12; z++) { // del claro a la calzada
            for (int dx = -4; dx <= 4; dx++) {
                box(dx, f - 2, z, dx, f, z, Math.abs(dx) == 4 ? BRICKS : dx == 0 ? POLISHED : QUARTZ);
                box(dx, f + 1, z, dx, f + 5, z, HeavenCanvas.AIR);
            }
            for (int s = -4; s <= 4; s += 8) { // balaustrada, rota de a tramos
                if (z % 5 == 0) {
                    c.set(s, f + 1, z, CHISELED);
                    c.set(s, f + 2, z, FENCE);
                    c.set(s, f + 3, z, LIGHT);
                } else if ((hash(s, 9, z) & 7) > 1) {
                    c.set(s, f + 1, z, RAIL);
                    c.set(s, f + 2, z, SLAB);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) { // la puerta
            int h = s < 0 ? 26 : 17;
            wornBox(s * 9 - 3, f - 2, ARRIVAL_Z - 23, s * 9 + 3, f + 3, ARRIVAL_Z - 17);
            wornSteps(s * 9 - 4, ARRIVAL_Z - 24, s * 9 + 4, ARRIVAL_Z - 16, f + 1, false);
            stepRing(s * 9, ARRIVAL_Z - 20, 2.4, 3.4, f + 4, false, false);
            disk(s * 9, ARRIVAL_Z - 20, 2.4, f + 4, f + h, PILLAR);
            if (s < 0) {
                disk(-9, ARRIVAL_Z - 20, 3.3, f + h, f + h + 1, GOLD);
                stepRing(-9, ARRIVAL_Z - 20, 2.4, 3.4, f + h - 1, true, false);
                for (int i = 0; i < 9; i++) { // el dintel se quebro a mitad de camino
                    wornBox(-9 + i, f + h + 2, ARRIVAL_Z - 22, -9 + i, f + h + 4 - i / 4, ARRIVAL_Z - 18);
                }
            }
        }
        for (int k = 0; k < 10; k++) {
            double a = Math.PI * 2 * (k + 0.5) / 10;
            int x = (int) Math.round(17 * Math.cos(a));
            int z = ARRIVAL_Z + (int) Math.round(17 * Math.sin(a));
            if (Math.abs(x) < 7) {
                continue; // libre el paso a la calzada y al pozo
            }
            int h = 2 + (hash(k, 8, 1) & 7);
            disk(x, z, 1.5, f - 2, f + h, PILLAR);
            collar(x, f + 1, z, 2, false, k % 3 == 0 ? ROUGH_STEPS : STEPS);
        }
        for (int dx = -7; dx <= 7; dx++) { // el brocal: obsidiana que llora y luz
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < WELL_R) {
                    for (int y = HeavenCanvas.MIN_Y; y <= f + 4; y++) {
                        c.set(dx, y, WELL_Z + dz, HeavenCanvas.AIR);
                    }
                } else if (d < WELL_R + 1) {
                    box(dx, f - 3, WELL_Z + dz, dx, f, WELL_Z + dz, CRYING);
                } else if (d < WELL_R + 2.1) {
                    box(dx, f - 1, WELL_Z + dz, dx, f, WELL_Z + dz, (dx + dz & 3) == 0 ? LIGHT : GOLD);
                }
            }
        }
    }

    // ================================================================== herramientas

    private void turned(int cx, int y, int cz, int p, int q, int rot, short block) {
        c.set(cx + (rot == 0 ? p : rot == 1 ? -q : rot == 2 ? -p : q), y, cz + (rot == 0 ? q : rot == 1 ? p : rot == 2 ? -q : -p), block);
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, short block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    c.set(x, y, z, block);
                }
            }
        }
    }

    void disk(double cx, double cz, double r, int y0, int y1, short block) {
        for (int x = (int) Math.floor(cx - r); x <= Math.ceil(cx + r); x++) {
            for (int z = (int) Math.floor(cz - r); z <= Math.ceil(cz + r); z++) {
                if (sq(x - cx) + sq(z - cz) <= r * r) {
                    box(x, y0, z, x, y1, z, block);
                }
            }
        }
    }

    void ball(double cx, double cy, double cz, double rx, double ry, double rz, short block) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
            for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) {
                for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) {
                    if (sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rz) <= 1) {
                        c.set(x, y, z, block);
                    }
                }
            }
        }
    }

    void limb(double x0, double y0, double z0, double x1, double y1, double z1, double r, short block) {
        for (double t = 0; t <= 1; t += 0.05) {
            ball(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, r, r, r, block);
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static int hash(int x, int y, int z) {
        int h = x * 0x1F1F1F1F ^ y * 0x27D4EB2D ^ z * 0x165667B1;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return h ^ h >>> 15;
    }

    /** Ruido suave de -1 a 1. */
    static double noise(double x, double z, int seed) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double fx = x - xi;
        double fz = z - zi;
        double sx = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
        double sz = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        double a = gradient(xi, zi, seed, fx, fz) * (1 - sx) + gradient(xi + 1, zi, seed, fx - 1, fz) * sx;
        double b = gradient(xi, zi + 1, seed, fx, fz - 1) * (1 - sx) + gradient(xi + 1, zi + 1, seed, fx - 1, fz - 1) * sx;
        return clamp((a * (1 - sz) + b * sz) * 1.5, -1, 1);
    }

    private static double gradient(int x, int z, int seed, double dx, double dz) {
        double a = (hash(x, seed, z) & 0xFFFF) * (Math.PI * 2 / 65536);
        return Math.cos(a) * dx + Math.sin(a) * dz;
    }
}
