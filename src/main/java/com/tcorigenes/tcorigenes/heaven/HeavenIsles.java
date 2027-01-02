// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import net.minecraft.util.Mth;
import java.util.List;
import java.util.Random;
import static com.tcorigenes.tcorigenes.heaven.HeavenCanvas.id;
import static com.tcorigenes.tcorigenes.heaven.HeavenShape.clamp;
import static com.tcorigenes.tcorigenes.heaven.HeavenShape.hash;
import static com.tcorigenes.tcorigenes.heaven.HeavenShape.noise;

/**
 * El Cielo mas alla de las ruinas: un archipielago que no termina, distinto en cada mundo, para recorrer volando. Sin clases de Minecraft, como HeavenShape.
 */
public final class HeavenIsles {
    /** Semilla del mundo (ver MapUpdate). */
    public static volatile int seed;
    /** Distancia al trono desde donde empieza. */
    static final double FROM = HeavenShape.END_R - 120;
    private static final int CELL = 158, SMALL = 58;
    private static final int MEADOW = 0, GROVE = 1, RUINS = 2, CRYSTAL = 3, GRAVES = 4, TEMPLE = 5, SPIRE = 6, RING = 7;

    private static final short CALCITE = id("calcite"), DIORITE = id("diorite"), BRICKS = id("quartz_bricks"), QUARTZ = id("smooth_quartz"), PILLAR = id("quartz_pillar[axis=y]"), GOLD = id("gold_block");
    private static final short GRASS = id("grass_block[snowy=false]"), DIRT = id("dirt"), MOSS = id("moss_block"), TUFT = id("grass"), LIGHT = id("sea_lantern"), CHEST = id("chest[facing=west]");
    private static final short BASALT = id("smooth_basalt"), BLACKSTONE = id("blackstone"), GRAVEL = id("gravel"), AMETHYST = id("amethyst_block"), CLUSTER = id("amethyst_cluster[facing=up]");
    private static final short GLASS = id("purple_stained_glass"), WATER = id("water"), FALLING = id("water[level=8]"), CLOUD = id("aether:cold_aercloud"), DEAD_BUSH = id("dead_bush");
    private static final short LEAVES = id("aether:golden_oak_leaves[persistent=true]"), TRUNK = id("aether:golden_oak_log[axis=y]"), HEDGE = id("flowering_azalea_leaves[persistent=true]");
    private static final short[] FLOWERS = {id("white_tulip"), id("oxeye_daisy"), id("lily_of_the_valley"), id("azure_bluet"), id("cornflower"), id("allium")};

    /** Una isla. Todo lo que tiene sale de su semilla. */
    private record Isle(int x, int z, double radius, int y, int kind, int seed) {
        boolean near(double px, double pz) {
            return Math.hypot(px - x, pz - z) < radius * 1.5 + 14;
        }

        /** Que tan adentro queda una columna: 0 en la orilla, 1 en el centro, negativo afuera. */
        double edge(double px, double pz) {
            return 1 - Math.hypot(px - x, pz - z) / radius + 0.32 * noise(px / 19.0, pz / 19.0, seed) + 0.13 * noise(px / 6.5, pz / 6.5, seed + 1);
        }

        int top(double px, double pz, double edge) {
            double hills = Math.min(1, radius / 45) * (5 * noise(px / 26.0, pz / 26.0, seed + 2) + 2 * noise(px / 9.0, pz / 9.0, seed + 3));
            double flat = kind == MEADOW || kind == GROVE ? 0 : clamp((edge - 0.25) / 0.25, 0, 1);
            double peak = kind == SPIRE ? 74 * Math.pow(clamp(edge, 0, 1), 2.4) + 9 * Math.abs(noise(px / 7.0, pz / 7.0, seed + 4)) * clamp(edge * 2, 0, 1) : 0;
            return y + (int) Math.round(hills * (1 - flat) + peak - 5 * clamp(0.14 - edge, 0, 0.14) / 0.14);
        }

        int top(int px, int pz) {
            return top(px, pz, edge(px, pz));
        }
    }

    private final HeavenShape h;
    private final HeavenCanvas c;

    HeavenIsles(HeavenShape shape) {
        this.h = shape;
        this.c = shape.c;
    }

    /** Hacia que altura andan las islas de esa region: las vecinas quedan parejas y se puede planear de una a la otra. */
    private static double altitude(double x, double z) {
        return 200 + 36 * noise(x / 640.0, z / 640.0, seed + 11);
    }

    private static Isle isle(int i, int j) {
        Random rnd = new Random(hash(i, seed + 21, j) * 31L + 9);
        double x = (i + 0.5 + (rnd.nextDouble() - 0.5) * 0.5) * CELL, z = (j + 0.5 + (rnd.nextDouble() - 0.5) * 0.5) * CELL;
        double size = rnd.nextDouble(), radius = 24 + 40 * size * size + 8 * rnd.nextDouble();
        if (rnd.nextDouble() > 0.84 || Math.hypot(x, z) - radius * 1.5 < FROM || torn(x, z) > 0) {
            return null;
        }
        int kind = rnd.nextInt(8);
        if (kind == RUINS && radius < 30) {
            kind = CRYSTAL;
        }
        if (kind == SPIRE) {
            radius = Math.max(radius, 34);
        }
        int y = (int) clamp(altitude(x, z) + 36 * (rnd.nextDouble() - 0.5), 140, 246);
        return new Isle((int) x, (int) z, radius, kind == SPIRE ? Math.min(y, 215) : y, kind, rnd.nextInt() >>> 4);
    }

    private static Isle islet(int i, int j) {
        Random rnd = new Random(hash(i, seed + 22, j) * 31L + 9);
        double x = (i + rnd.nextDouble()) * SMALL, z = (j + rnd.nextDouble()) * SMALL, radius = 4 + 8 * rnd.nextDouble();
        if (rnd.nextDouble() > 0.42 || Math.hypot(x, z) < FROM) {
            return null;
        }
        return new Isle((int) x, (int) z, radius, (int) clamp(altitude(x, z) + 70 * (rnd.nextDouble() - 0.5), 132, 270), rnd.nextInt(4) == 0 ? CRYSTAL : rnd.nextInt(3) == 0 ? GRAVES : MEADOW, rnd.nextInt() >>> 4);
    }

    // ---------------------------------------------------------------- la tierra rota

    private static final short STONE = id("stone"), ORE = id("tcorigenes:cosmisium_ore");
    private static final int LOW = 114, HIGH = 350;

    /** El bioma donde el suelo se rompio: 1 bien adentro. Solo mas alla de las ruinas. */
    static double torn(double x, double z) {
        double n = noise(x / 2600, z / 2600, seed + 40) + 0.4 * noise(x / 1050, z / 1050, seed + 41);
        return n < 0.30 ? 0 : clamp((n - 0.30) / 0.16, 0, 1) * clamp((Math.hypot(x, z) - FROM - 60) / 120, 0, 1);
    }

    /** Paredones, cornisas y arcos de roca, con pedazos sueltos y huecos que dan al vacio. */
    private static double rock(int x, int y, int z) {
        return noise(x / 41.0, z / 41.0 + y / 47.0, seed + 42) + 0.25 * noise(x / 8.0, z / 8.0 - y / 11.0, seed + 44);
    }

    private void broken() {
        if (torn(c.x0 + 8, c.z0 + 8) <= 0 && torn(c.x0, c.z0) <= 0 && torn(c.x0 + 15, c.z0 + 15) <= 0) {
            return;
        }
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double torn = torn(x, z), hole = 2.2 * clamp((noise(x / 64.0, z / 64.0, seed + 45) - 0.34) / 0.2, 0, 1);
                int cover = 0;
                double above = 0, below = torn > 0 ? rock(x, HIGH + 2, z) : 0, shelf = 0;
                for (int y = HIGH; torn > 0 && y >= LOW; y--) {
                    if (y == HIGH || Math.floorMod(y, 4) == 3) { // el ruido, cada cuatro bloques; en el medio se promedia
                        above = below;
                        below = rock(x, y - 3, z);
                    }
                    if (y == HIGH || Math.floorMod(y, 7) == 6) { // las cornisas
                        shelf = 0.55 * noise(x / 19.0 + Math.floorDiv(y, 7) * 7 / 23.0, z / 19.0, seed + 43);
                    }
                    double bias = y < 158 ? -(158 - y) / 40.0 : y < 218 ? 0.30 : 0.30 - (y - 218) / 124.0;
                    if (Mth.lerp((3 - Math.floorMod(y, 4)) / 4.0, above, below) + shelf + bias - hole - 1.3 * (1 - torn) <= 0.10) {
                        cover = 0;
                        continue;
                    }
                    c.set(x, y, z, cover == 0 ? GRASS : cover < 4 ? DIRT : STONE);
                    int n = hash(x, y, z) & 63;
                    if (cover == 0 && n > 44 && y < HIGH) {
                        c.set(x, y + 1, z, n > 60 ? FLOWERS[n % FLOWERS.length] : TUFT);
                    }
                    cover++;
                }
            }
        }
        int s = hash(c.x0, seed + 46, c.z0);
        if ((s & 1023) < 430 && torn(c.x0 + 8, c.z0 + 8) > 0.5) { // cosmisium: un 60% menos que el diamante
            int x = c.x0 + 2 + (s >>> 10 & 7), y = LOW + 20 + (s >>> 13 & 127), z = c.z0 + 2 + (s >>> 18 & 7);
            for (int k = 0; k < HIGH - LOW && c.get(x, y, z) != STONE; k++) { // hasta dar con roca: el terreno esta lleno de huecos
                y = y > LOW ? y - 1 : HIGH - 60;
            }
            for (int k = 0; k < 4; k++) {
                if (c.get(x, y, z) == STONE) {
                    c.set(x, y, z, ORE);
                }
                int way = s >>> 21 + 2 * k & 3;
                x += way == 0 ? 1 : 0;
                y += way == 1 ? 1 : 0;
                z += way == 2 ? 1 : way == 3 ? -1 : 0;
            }
        }
    }

    private static int[] landing;
    private static int landingSeed;

    /** Donde aparece el que sube: una isla con prado, a entre 3000 y 5000 bloques de Pater, siempre la misma en cada mundo. {x, z}. */
    static int[] landing() {
        if (landing == null || landingSeed != seed) {
            landingSeed = seed;
            landing = findLanding();
        }
        return landing;
    }

    private static int[] findLanding() {
        for (int k = 0; k < 400; k++) {
            int s = hash(k, seed + 47, 5);
            double a = (s & 4095) / 4096.0 * Math.PI * 2, far = 3150 + 1700 * ((s >>> 12 & 4095) / 4096.0);
            Isle isle = isle((int) Math.floor(far * Math.cos(a) / CELL), (int) Math.floor(far * Math.sin(a) / CELL));
            if (isle != null && isle.kind == MEADOW && isle.radius > 32 && torn(isle.x, isle.z) <= 0) {
                double fall = (isle.seed & 1023) / 163.0; // del otro lado del arroyo
                return new int[] {(int) (isle.x - 18 * Math.cos(fall)), (int) (isle.z - 18 * Math.sin(fall))};
            }
        }
        return new int[] {0, HeavenShape.ARRIVAL_Z - 10};
    }

    /** Las islas con algo encima que hay a unos reach bloques. */
    static void sights(int x, int z, int reach, List<Sight> out) {
        for (int i = Math.floorDiv(x - reach, CELL); i <= Math.floorDiv(x + reach, CELL); i++) {
            for (int j = Math.floorDiv(z - reach, CELL); j <= Math.floorDiv(z + reach, CELL); j++) {
                Isle isle = isle(i, j);
                String what = isle == null ? null : switch (isle.kind) {
                    case RUINS -> "heaven_ruins";
                    case CRYSTAL -> "heaven_crystals";
                    case GRAVES -> "heaven_graves";
                    case TEMPLE -> "heaven_temple";
                    case SPIRE -> "heaven_spire";
                    case RING -> "heaven_ring";
                    default -> null;
                };
                if (what != null) {
                    out.add(new Sight(what, isle.x, isle.z));
                }
            }
        }
    }

    void draw() {
        int mx = c.x0 + 8, mz = c.z0 + 8;
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                clouds(x, z);
            }
        }
        broken();
        for (int i = Math.floorDiv(mx - 24, SMALL); i <= Math.floorDiv(mx + 24, SMALL); i++) {
            for (int j = Math.floorDiv(mz - 24, SMALL); j <= Math.floorDiv(mz + 24, SMALL); j++) {
                Isle islet = islet(i, j);
                if (islet != null && islet.near(mx, mz)) {
                    ground(islet);
                    if (islet.kind == MEADOW && islet.radius > 7) {
                        tree(islet.x, islet.top(islet.x, islet.z), islet.z, islet.seed);
                    }
                }
            }
        }
        for (int i = Math.floorDiv(mx - 122, CELL); i <= Math.floorDiv(mx + 122, CELL); i++) {
            for (int j = Math.floorDiv(mz - 122, CELL); j <= Math.floorDiv(mz + 122, CELL); j++) {
                Isle isle = isle(i, j);
                if (isle != null && isle.near(mx, mz)) {
                    ground(isle);
                    dress(isle);
                }
            }
        }
    }

    private void clouds(int x, int z) {
        double n = noise(x / 52.0, z / 52.0, seed + 12) + 0.4 * noise(x / 15.0, z / 15.0, seed + 13);
        int thick = (int) ((n - 0.72) * 13);
        if (thick > 0) {
            int y = (int) (altitude(x, z) - 26 + 16 * noise(x / 210.0, z / 210.0, seed + 14));
            for (int i = -thick / 2; i <= thick; i++) {
                c.set(x, y + i, z, CLOUD);
            }
        }
    }

    private void ground(Isle isle) {
        double deep = Math.min(isle.radius * 1.05, isle.y - 118);
        double fall = (isle.seed & 1023) / 163.0; // hacia donde corre el arroyo
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double edge = isle.edge(x, z), dx = x - isle.x, dz = z - isle.z;
                double along = dx * Math.cos(fall) + dz * Math.sin(fall), across = -dx * Math.sin(fall) + dz * Math.cos(fall) + 3.5 * noise(along / 13.0, 3.3, isle.seed + 5) * clamp(along / 12, 0, 1);
                boolean wet = isle.kind == MEADOW && isle.radius > 28;
                boolean stream = wet && along > 0 && Math.abs(across) < 2.2;
                if (edge <= 0) {
                    if (stream && Math.abs(across) < 1.6 && edge > -0.09 && isle.edge(x - 3 * Math.cos(fall), z - 3 * Math.sin(fall)) > 0) { // cae al vacio
                        h.box(x, Math.max(HeavenCanvas.MIN_Y, isle.y - 70 - (hash(x, 6, z) & 15)), z, x, isle.y - 7, z, FALLING);
                    }
                    continue;
                }
                double spikes = Math.max(0, noise(x / 4.0, z / 4.0, isle.seed + 6)) * 8 * Math.min(1, edge * 3);
                int top = isle.top(x, z, edge), down = (int) (3 + Math.pow(Math.min(edge, 1), 0.75) * deep * (0.8 + 0.3 * noise(x / 12.0, z / 12.0, isle.seed + 7)) + spikes);
                double pond = wet ? Math.hypot(dx, dz) + 3 * noise(x / 6.0, z / 6.0, isle.seed + 8) : 99;
                boolean water = pond < 11 || stream;
                if (water) {
                    top = Math.min(top, pond < 11 ? isle.y - 1 : isle.y - (edge < 0.1 ? 6 : edge < 0.2 ? 3 : 1));
                }
                boolean burnt = isle.kind == GRAVES, bare = isle.kind == CRYSTAL || isle.kind == SPIRE;
                for (int y = Math.max(HeavenCanvas.MIN_Y, isle.y - down); y <= top; y++) {
                    int n = hash(x, y, z) & 15, below = top - y;
                    c.set(x, y, z, burnt && below < 5 ? n < 9 ? BASALT : BLACKSTONE : below > 0 && below < 3 && !bare && !burnt ? DIRT : n < 10 ? CALCITE : n < 14 ? DIORITE : BRICKS);
                }
                if (water) {
                    h.box(x, top + 1, z, x, Math.max(top + 1, isle.top(x, z, edge)) + 3, z, HeavenCanvas.AIR);
                    c.set(x, top, z, WATER);
                    h.box(x, top - (pond < 8 ? 3 : 1), z, x, top, z, WATER);
                    continue;
                }
                skin(isle, x, top, z, edge);
            }
        }
    }

    private void skin(Isle isle, int x, int y, int z, double edge) {
        int n = hash(x, 1, z) & 63;
        double patch = noise(x / 11.0, z / 11.0, isle.seed + 9);
        if (isle.kind == GRAVES) {
            if (n < 5) {
                c.set(x, y, z, GRAVEL);
            } else if (n > 61) {
                c.set(x, y + 1, z, HeavenCanvas.AIR);
            }
        } else if (isle.kind == CRYSTAL) {
            if (patch > 0.25) {
                c.set(x, y, z, AMETHYST);
                if (n > 55) {
                    c.set(x, y + 1, z, CLUSTER);
                }
            }
        } else if (isle.kind != SPIRE || y < isle.y + 16) {
            c.set(x, y, z, patch > 0.45 ? MOSS : GRASS);
            if (n > 34 && edge > 0.05) {
                boolean bed = noise(x / 8.0, z / 8.0, isle.seed + 10) > 0.3;
                c.set(x, y + 1, z, bed && n > 46 ? FLOWERS[Math.floorMod((int) (noise(x / 14.0, z / 14.0, isle.seed) * 9) + isle.seed, FLOWERS.length)] : n > 48 ? TUFT : HeavenCanvas.AIR);
            }
        }
    }

    private void dress(Isle isle) {
        Random rnd = new Random(isle.seed);
        switch (isle.kind) {
            case MEADOW -> trees(isle, rnd, (int) (isle.radius / 6), 0.42);
            case GROVE -> {
                trees(isle, rnd, (int) (isle.radius / 2.1), 0.05);
                for (int i = 0; i < 12; i++) {
                    int[] at = spot(isle, rnd, 0.1);
                    h.ball(at[0], at[1] + 1, at[2], 1.7, 1.4, 1.7, HEDGE);
                }
            }
            case RUINS -> h.ruin(new HeavenShape.Ruin(isle.x, isle.z, isle.radius, isle.y, rnd.nextInt(HeavenShape.KINDS), isle.seed));
            case CRYSTAL -> {
                for (int i = 0; i < 5 + isle.radius / 7; i++) {
                    int[] at = spot(isle, rnd, 0.1);
                    double a = rnd.nextDouble() * 6.28, high = 7 + rnd.nextDouble() * isle.radius * 0.6, lean = high * 0.35;
                    h.limb(at[0], at[1] - 2, at[2], at[0] + lean * Math.cos(a), at[1] + high, at[2] + lean * Math.sin(a), 1.3 + high / 16, i % 3 == 0 ? GLASS : AMETHYST);
                    h.limb(at[0], at[1], at[2], at[0] + lean * 0.7 * Math.cos(a), at[1] + high * 0.7, at[2] + lean * 0.7 * Math.sin(a), 0.6, LIGHT);
                }
            }
            case GRAVES -> {
                for (int i = 0; i < isle.radius / 1.6; i++) {
                    int[] at = spot(isle, rnd, 0.08);
                    grave(at[0], at[1], at[2], rnd);
                }
                h.sword(isle.x, isle.top(isle.x, isle.z), isle.z, rnd);
                h.box(isle.x + 3, isle.top(isle.x + 3, isle.z + 3) + 1, isle.z + 3, isle.x + 3, isle.top(isle.x + 3, isle.z + 3) + 1, isle.z + 3, CHEST);
            }
            case TEMPLE -> {
                temple(isle);
                trees(isle, rnd, (int) (isle.radius / 7), 0.58);
            }
            case SPIRE -> {
                int y = isle.top(isle.x, isle.z);
                h.disk(isle.x, isle.z, 4.5, y - 5, y, BRICKS);
                h.disk(isle.x, isle.z, 3.5, y + 1, y + 4, HeavenCanvas.AIR);
                for (int i = 0; i < 4; i++) {
                    int px = isle.x + (i % 2 == 0 ? 3 : -3), pz = isle.z + (i < 2 ? 3 : -3);
                    h.box(px, y + 1, pz, px, y + 5, pz, PILLAR);
                    c.set(px, y + 6, pz, LIGHT);
                }
                c.set(isle.x, y + 1, isle.z, CHEST);
                trees(isle, rnd, (int) (isle.radius / 6), 0.62);
            }
            default -> {
                ring(isle, rnd);
                trees(isle, rnd, (int) (isle.radius / 8), 0.4);
            }
        }
    }

    /** Un lugar de la isla con piso. clear: cuanto dejar libre alrededor del centro, de 0 a 1. */
    private static int[] spot(Isle isle, Random rnd, double clear) {
        double a = rnd.nextDouble() * Math.PI * 2, d = isle.radius * (clear + (0.78 - clear) * Math.sqrt(rnd.nextDouble()));
        int x = (int) (isle.x + d * Math.cos(a)), z = (int) (isle.z + d * Math.sin(a));
        return new int[] {x, isle.top(x, z), z, isle.edge(x, z) > 0.06 ? 1 : 0};
    }

    private void trees(Isle isle, Random rnd, int count, double clear) {
        double fall = (isle.seed & 1023) / 163.0;
        for (int i = 0; i < count; i++) {
            int[] at = spot(isle, rnd, clear);
            int s = rnd.nextInt();
            boolean stream = isle.kind == MEADOW && Math.abs(Math.sin(Math.atan2(at[2] - isle.z, at[0] - isle.x) - fall)) < 0.3;
            if (at[3] == 1 && !stream) {
                tree(at[0], at[1], at[2], s);
            }
        }
    }

    private void tree(int x, int y, int z, int s) {
        int high = 5 + (s >>> 3 & 7);
        double r = 2.6 + (s >>> 7 & 7) * 0.28, a = (s >>> 11 & 63) / 10.0;
        h.ball(x, y + high + 1, z, r, r * 0.75, r, LEAVES);
        h.ball(x + r * 0.8 * Math.cos(a), y + high - 1, z + r * 0.8 * Math.sin(a), r * 0.7, r * 0.55, r * 0.7, LEAVES);
        h.ball(x - r * 0.8 * Math.cos(a), y + high - 0.4, z - r * 0.8 * Math.sin(a), r * 0.75, r * 0.55, r * 0.75, LEAVES);
        h.box(x, y + 1, z, x, y + high, z, TRUNK);
        if (high > 9) { // los altos, con el tronco mas gordo
            h.box(x - 1, y - 1, z, x + 1, y + 3, z, TRUNK);
            h.box(x, y - 1, z - 1, x, y + 3, z + 1, TRUNK);
        }
    }

    private void grave(int x, int y, int z, Random rnd) {
        boolean sword = rnd.nextInt(3) == 0, wide = rnd.nextBoolean();
        if (sword) { // una espada chica en vez de lapida
            h.box(x, y + 1, z, x, y + 4, z, id("iron_bars"));
            h.box(x - (wide ? 1 : 0), y + 4, z - (wide ? 0 : 1), x + (wide ? 1 : 0), y + 4, z + (wide ? 0 : 1), GOLD);
            c.set(x, y + 5, z, GOLD);
            return;
        }
        int high = 2 + rnd.nextInt(2);
        h.box(x - (wide ? 1 : 0), y - 1, z - (wide ? 0 : 1), x + (wide ? 1 : 0), y + high, z + (wide ? 0 : 1), rnd.nextInt(3) == 0 ? CALCITE : BRICKS);
        c.set(x, y + high + 1, z, rnd.nextInt(4) == 0 ? LIGHT : QUARTZ);
        c.set(x + (wide ? 0 : 2), y + 1, z + (wide ? 2 : 0), DEAD_BUSH);
    }

    /** Un templo redondo que nadie llego a romper. */
    private void temple(Isle isle) {
        int x = isle.x, y = isle.y, z = isle.z;
        double r = Math.min(13, isle.radius * 0.42);
        h.disk(x, z, r + 2.4, y - 6, y, BRICKS);
        h.disk(x, z, r + 0.6, y + 1, y + 1, QUARTZ);
        h.disk(x, z, r + 0.6, y + 2, y + 15, HeavenCanvas.AIR);
        h.disk(x, z, 3.4, y + 1, y + 1, GOLD);
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10, px = x + (r - 0.8) * Math.cos(a), pz = z + (r - 0.8) * Math.sin(a);
            h.disk(px, pz, 1.2, y + 2, y + 11, PILLAR);
            h.disk(px, pz, 1.8, y + 12, y + 12, GOLD);
            h.stepRing(Math.round(px), Math.round(pz), 1.2, 2.2, y + 2, false, false);
            h.stepRing(Math.round(px), Math.round(pz), 1.2, 2.2, y + 11, true, false);
            double b = a + Math.PI / 10;
            int lx = (int) Math.round(x + (r - 3) * Math.cos(b)), lz = (int) Math.round(z + (r - 3) * Math.sin(b));
            h.box(lx, y + 9, lz, lx, y + 12, lz, HeavenShape.CHAIN);
            c.set(lx, y + 8, lz, HeavenShape.LANTERN);
            for (double t = -0.16; i % 5 != 0 && t <= 0.161; t += 0.04) { // baranda entre columna y columna, menos en dos entradas
                int bx = (int) Math.round(x + (r - 0.8) * Math.cos(b + t)), bz = (int) Math.round(z + (r - 0.8) * Math.sin(b + t));
                c.set(bx, y + 2, bz, HeavenShape.RAIL);
                c.set(bx, y + 3, bz, id("smooth_quartz_slab[type=bottom]"));
            }
        }
        h.stepRing(x, z, r + 0.6, r + 1.6, y + 1, false, false);
        h.stepRing(x, z, r + 0.6, r + 1.6, y + 12, true, false);
        h.disk(x, z, r + 1.4, y + 13, y + 13, QUARTZ);
        for (int i = 0; i <= 8; i++) {
            double out = (r + 0.6) * Math.sqrt(1 - i * i / 72.0);
            h.disk(x, z, out, y + 14 + i, y + 14 + i, i % 4 == 3 ? QUARTZ : GOLD);
            h.disk(x, z, out - 1.6, y + 13 + i, y + 13 + i, HeavenCanvas.AIR);
        }
        h.box(x, y + 23, z, x, y + 27, z, id("end_rod[facing=up]"));
        c.set(x, y + 2, z, CHEST);
        for (int i = 0; i < 4; i++) {
            c.set(x + (i % 2 == 0 ? 4 : -4), y + 2, z + (i < 2 ? 4 : -4), LIGHT);
        }
    }

    /** Un aro enorme que flota arriba de la isla: se pasa volando por el medio. */
    private void ring(Isle isle, Random rnd) {
        double r = Math.min(26, 13 + isle.radius * 0.3), a = rnd.nextDouble() * Math.PI, cx = Math.cos(a), cz = Math.sin(a), y = isle.y + r + 13;
        for (int i = 0; i < 72; i++) {
            double t = i * Math.PI / 36, next = (i + 1) * Math.PI / 36;
            h.limb(isle.x + r * Math.cos(t) * cx, y + r * Math.sin(t), isle.z + r * Math.cos(t) * cz, isle.x + r * Math.cos(next) * cx, y + r * Math.sin(next), isle.z + r * Math.cos(next) * cz, 1.7,
                    i % 9 == 0 ? LIGHT : i % 9 < 3 ? QUARTZ : GOLD);
            if (i % 9 == 0) { // rayos
                h.limb(isle.x + (r + 1) * Math.cos(t) * cx, y + (r + 1) * Math.sin(t), isle.z + (r + 1) * Math.cos(t) * cz, isle.x + (r + 6) * Math.cos(t) * cx, y + (r + 6) * Math.sin(t), isle.z + (r + 6) * Math.cos(t) * cz, 0.7, GOLD);
            }
        }
        h.disk(isle.x, isle.z, 5.4, isle.y - 4, isle.y, BRICKS);
        h.disk(isle.x, isle.z, 3.4, isle.y + 1, isle.y + 1, GOLD);
        h.stepRing(isle.x, isle.z, 3.4, 4.4, isle.y + 1, false, false);
        h.ring(isle.x, isle.z, 5.4, 6.4, isle.y + 1, HeavenShape.FENCE);
        h.box(isle.x - 1, isle.y + 1, isle.z - 6, isle.x + 1, isle.y + 1, isle.z - 5, HeavenCanvas.AIR);
        h.box(isle.x - 1, isle.y + 1, isle.z + 5, isle.x + 1, isle.y + 1, isle.z + 6, HeavenCanvas.AIR);
        c.set(isle.x, isle.y + 2, isle.z, CHEST);
    }
}
