// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.heaven.Sight;
import java.util.ArrayList;
import java.util.List;
import static com.tcorigenes.tcorigenes.hell.HellShape.clamp;
import static com.tcorigenes.tcorigenes.hell.HellShape.hash;
import static com.tcorigenes.tcorigenes.hell.HellShape.noise;
import static com.tcorigenes.tcorigenes.hell.HellShape.rand;

/**
 * Synthetic Wasteland: lo que quedo de una fabrica del tamaño de un mundo. Chatarra en dunas, patios de chapa con talleres, hornos y chimeneas, unas fabricas enormes unidas por puentes de
 * cientos de bloques, y grietas donde se ve la maquinaria de abajo. Hierro, bronce, oxido y ladrillo con hollin; luces, casi ninguna.
 */
public final class SyntheticShape extends Realm {
    public static final SyntheticShape REALM = new SyntheticShape();

    private static final short SCRAP = own("scrap_ground"), RUST = own("rusted_plating"), ALLOY = own("alloy_plating"), HAZARD = own("hazard_plating"), GRATE = own("vent_grate"), TREAD = own("circuit_board");
    private static final short BRASS = own("brass_plating"), GEAR = own("gear_casing"), BRICK = own("sooty_bricks"), AMBER = own("neon_amber"), CYAN = own("neon_cyan"), PINK = own("neon_magenta"), CORE = own("tesla_core");
    private static final short COIL = own("tesla_coil[axis=y]"), WIRE = own("wire_sprout[waterlogged=false]"), REBAR = own("rebar[waterlogged=false]");
    private static final short BEDROCK = id("bedrock"), BLACK = id("black_concrete"), IRON = id("polished_blackstone"), COPPER = id("cut_copper"), OXIDE = id("weathered_cut_copper"), CHAIN = id("chain[axis=y]"), PLANK = id("dark_oak_planks");
    private static final short BARS = id("iron_bars"), GLASS = id("tinted_glass"), MAGMA = id("magma_block"), CHEST = id("chest[facing=north]"), DEEP = id("deepslate"), BURNT = id("blackstone"), BELL = id("bell[attachment=ceiling,facing=north]");
    private static final short LADDER_E = id("ladder[facing=east]"), LADDER_S = id("ladder[facing=south]");

    /** Lado de cada placa del suelo. */
    private static final int TILE = 24;

    private SyntheticShape() {
        super(0, 255, 230, 631, "synthetic_wasteland", "synthetic_grid", "synthetic_foundry", "synthetic_storm");
    }

    // ---------------------------------------------------------------- que hay en cada lugar

    private static double grid(double x, double z) {
        return ease(0.12, 0.24, field(x, z, 640, 601));
    }

    private static double foundry(double x, double z) {
        return ease(0.20, 0.34, field(x, z, 560, 602)) * (1 - grid(x, z));
    }

    private static double storm(double x, double z) {
        return ease(0.24, 0.38, field(x, z, 600, 603)) * (1 - grid(x, z)) * (1 - foundry(x, z));
    }

    /** Las grietas: 1 en el medio. */
    private static double fault(double x, double z) {
        double n = Math.abs(noise(x / 520, z / 520, seed + 604) + 0.16 * noise(x / 90, z / 90, seed + 605));
        return ease(0.052, 0.024, n) * (1 - yard(x, z));
    }

    @Override
    public double top(double x, double z) {
        double flat = Math.max(grid(x, z), foundry(x, z)), storm = storm(x, z), base = 78 + 7 * noise(x / 380, z / 380, seed + 606);
        double heap = 11 * Math.pow(Math.abs(noise(x / 74, z / 74, seed + 607)), 1.3) + 5 * noise(x / 33, z / 33, 608) + 1.4 * noise(x / 10, z / 10, 609);
        // el suelo armado: placas grandes, cada una a su altura
        int s = hash((int) Math.floor(x / TILE), seed + 610, (int) Math.floor(z / TILE));
        double plate = Math.round(78 + 7 * noise(Math.floor(x / TILE) * TILE / 380, Math.floor(z / TILE) * TILE / 380, seed + 606)) + (rand(s, 1) < 0.16 ? 1 : 0);
        double h = lerp(base + heap * (1 - 0.6 * storm), plate, flat > 0.5 ? 1 : 0), yard = yard(x, z);
        if (yard > 0) {
            h = lerp(h, works(x, z)[2], yard);
        }
        double fault = fault(x, z);
        if (fault > 0) {
            double floor = 27 + 3 * noise(x / 30, z / 30, 611), step = Math.floor(fault * 4) / 4, in = fault * 4 - Math.floor(fault * 4);
            h = lerp(h, floor, Math.min(1, step + Math.pow(in, 6) / 4));
        }
        return h;
    }

    @Override
    public int biome(int x, int y, int z) {
        return grid(x, z) > 0.5 ? 1 : foundry(x, z) > 0.5 ? 2 : storm(x, z) > 0.5 ? 3 : 0;
    }

    private static double split(double x, double z) {
        return noise(x / 26, z / 26, 616) + 0.4 * noise(x / 9, z / 9, 617);
    }

    /** Una veta, siempre del mismo ancho: lejos del cero se mide con la pendiente. */
    private static boolean crack(double x, double z) {
        double n = split(x, z), slope = Math.hypot(split(x + 1, z) - n, split(x, z + 1) - n);
        return Math.abs(n) < 0.75 * slope && slope > 0.018 && noise(x / 40, z / 40, 618) > -0.25;
    }

    // ---------------------------------------------------------------- los caños a la vista

    private static final int LANE = 12;

    /** Cada cruce de la trama manda un caño, al ras del piso, hacia un vecino; doblan a 45 grados. Devuelve el material o -1. */
    private static short trace(int x, int z) {
        int i = Math.floorDiv(x, LANE), j = Math.floorDiv(z, LANE);
        for (int a = i - 2; a <= i + 2; a++) {
            for (int b = j - 2; b <= j + 2; b++) {
                int s = hash(a, seed + 620, b);
                if (rand(s, 1) > 0.36) {
                    continue;
                }
                int nx = a * LANE + 6, nz = b * LANE + 6, kind = (int) (4 * rand(s, 2)), dx = x - nx, dz = z - nz;
                short color = noise(a / 7.0, b / 7.0, 621) > 0.3 ? COPPER : noise(a / 7.0, b / 7.0, 621) < -0.4 ? BRASS : OXIDE;
                double hole = Math.hypot(dx, dz);
                if (hole > 1.2 && hole < 2.5) {
                    return ALLOY; // la llave
                }
                if (hole <= 1.2) {
                    return GEAR;
                }
                int u = kind % 2 == 0 ? dx : dz, v = kind % 2 == 0 ? dz : dx, side = kind < 2 ? 1 : -1, bend = 5 + (int) (5 * rand(s, 4));
                v *= side; // sale derecho por u, dobla en diagonal y sigue derecho
                if (u > 2 && u <= bend && v == 0 || u > bend && u <= bend + LANE && v == u - bend || u > bend + LANE && u <= 2 * LANE - 3 + 1 && v == LANE) {
                    return color;
                }
            }
        }
        return -1;
    }

    @Override
    public HeavenCanvas draw(int chunkX, int chunkZ) {
        Brush b = new Brush(chunkX, chunkZ, minY, maxY);
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                int top = (int) Math.round(top(x, z));
                double fault = fault(x, z), grain = rand(hash(x, 612, z), 1), rust = noise(x / 27.0, z / 27.0, 613) + 0.4 * noise(x / 8.0, z / 8.0, 614);
                boolean grid = grid(x, z) > 0.5, works = !grid && foundry(x, z) > 0.5, storm = !grid && !works && storm(x, z) > 0.5, seam = Math.floorMod(x, TILE) == 0 || Math.floorMod(z, TILE) == 0;
                short skin;
                if (fault > 0.02) {
                    skin = fault > 0.97 ? crack(x, z) ? MAGMA : BURNT : GRATE;
                } else if (grid) {
                    short trace = trace(x, z);
                    skin = trace >= 0 ? trace : seam ? ALLOY : rust > 0.5 ? RUST : TREAD;
                } else if (works) {
                    skin = seam ? HAZARD : rust > 0.55 ? RUST : Math.floorMod(x, TILE) % 6 == 3 && rust < -0.7 ? GRATE : ALLOY;
                } else if (storm) {
                    skin = crack(x, z) ? RUST : rust > 0.3 ? BURNT : rust < -0.55 ? DEEP : SCRAP;
                } else {
                    skin = rust > 0.62 + 0.2 * grain ? RUST : rust < -0.75 ? ALLOY : SCRAP;
                }
                for (int y = 0; y <= Math.min(maxY, top); y++) {
                    short block;
                    if (y < 1 + (hash(x, y, z) & 1)) {
                        block = BEDROCK;
                    } else if (y == top) {
                        block = skin;
                    } else if (top - y < 4 && !grid && !works && fault < 0.02) {
                        block = SCRAP;
                    } else { // abajo es todo maquina, por pisos
                        int story = y / 7, floor = y % 7, q = hash(Math.floorDiv(x, 9), story, Math.floorDiv(z, 9));
                        block = floor == 0 ? ALLOY : fault > 0.02 && floor == 4 && (story & 1) == 0 ? (q & 120) == 0 ? AMBER : BRASS : (q & 7) < 2 ? GEAR : (q & 7) < 4 ? RUST : (q & 7) == 4 ? BRICK : (q & 7) == 5 ? GRATE : BLACK;
                    }
                    b.c.set(x, y, z, block);
                }
            }
        }
        spots(b.c, 230, 80, 631, (x, z, s) -> {
            String what = landmark(x, z, s);
            if (what != null) {
                build(b, what, x, z, s);
            }
        });
        shops(b);
        megaworks(b);
        bridges(b);
        spots(b.c, 44, 22, 632, (x, z, s) -> junk(b, x, z, s));
        spots(b.c, 6, 1, 633, (x, z, s) -> weed(b, x, z, s));
        pylons(b);
        return b.c;
    }

    private void weed(Brush b, int x, int z, int s) {
        double pick = rand(s, 3);
        if (x < b.c.x0 || x >= b.c.x0 + 16 || z < b.c.z0 || z >= b.c.z0 + 16 || fault(x, z) > 0 || pick > (grid(x, z) + foundry(x, z) > 0.5 ? 0.012 : 0.11)) {
            return;
        }
        int y = (int) Math.round(top(x, z));
        if (b.c.get(x, y + 1, z) == HeavenCanvas.AIR && b.c.get(x, y, z) != HeavenCanvas.AIR) {
            b.c.set(x, y + 1, z, rand(s, 4) < 0.45 ? WIRE : REBAR);
        }
    }

    // ---------------------------------------------------------------- lo que hay en los patios

    private static final int SHOP = 48;

    /** Un taller, unos tanques, un tren de engranajes o una caldera por cada dos por dos placas. */
    private void shops(Brush b) {
        for (int i = Math.floorDiv(b.c.x0 - 24, SHOP); i <= Math.floorDiv(b.c.x0 + 40, SHOP); i++) {
            for (int j = Math.floorDiv(b.c.z0 - 24, SHOP); j <= Math.floorDiv(b.c.z0 + 40, SHOP); j++) {
                int s = hash(i, seed + 634, j), x = i * SHOP + SHOP / 2, z = j * SHOP + SHOP / 2;
                double pick = rand(s, 3);
                if (pick > 0.60 || grid(x, z) < 0.8 || away(x, z) < 110 || line(x, z) < 26 || fault(x + 20, z) + fault(x - 20, z) + fault(x, z + 20) + fault(x, z - 20) + fault(x, z) > 0) {
                    continue;
                }
                boolean taken = false; // ahi hay una maquina grande
                for (int k = Math.floorDiv(x, 230) - 1; k <= Math.floorDiv(x, 230) + 1; k++) {
                    for (int q = Math.floorDiv(z, 230) - 1; q <= Math.floorDiv(z, 230) + 1; q++) {
                        int t = hash(k, seed + 631, q), nx = (int) ((k + 0.15 + 0.7 * rand(t, 1)) * 230), nz = (int) ((q + 0.15 + 0.7 * rand(t, 2)) * 230);
                        taken |= Math.max(Math.abs(nx - x), Math.abs(nz - z)) < 50 && landmark(nx, nz, t) != null;
                    }
                }
                if (taken) {
                    continue;
                }
                int y = (int) Math.round(top(x, z));
                if (pick < 0.27) {
                    shop(b, x, y, z, s);
                } else if (pick < 0.42) {
                    for (int k = 0; k < 3; k++) { // tanques, con sus flejes
                        double a = k * 2.094 + rand(s, 4), px = x + 11 * Math.cos(a), pz = z + 11 * Math.sin(a), r = 4 + 3 * rand(s, 10 + k), h = 12 + 20 * rand(s, 20 + k);
                        short skin = rand(s, 30 + k) < 0.5 ? RUST : rand(s, 30 + k) < 0.75 ? OXIDE : ALLOY;
                        b.pipe(px, pz, r + 1, y + 1, y + 2, 0, Brush.plain(BRICK));
                        b.pipe(px, pz, r, y + 3, y + h, 0, (qx, qy, qz, depth) -> qy == (int) (y + h) ? GRATE : Math.floorMod(qy - y, 6) == 0 ? BRASS : skin);
                        b.limb(px, y + h, pz, 1.1, px, y + h + 4, pz, 0.8, Brush.plain(COPPER));
                    }
                    b.limb(x - 9, y + 5, z, 1.0, x + 9, y + 5, z, 1.0, Brush.plain(COPPER));
                } else if (pick < 0.52) { // un eje largo con sus engranajes
                    boolean along = rand(s, 5) < 0.5;
                    double ux = along ? 1 : 0, uz = along ? 0 : 1;
                    b.limb(x - 17 * ux, y + 9, z - 17 * uz, 1.1, x + 17 * ux, y + 9, z + 17 * uz, 1.1, Brush.plain(IRON));
                    for (int side = -1; side <= 1; side++) {
                        gear(b, x + 11 * side * ux, y + 9, z + 11 * side * uz, ux, 0, uz, 5.5 + 2 * rand(s, 40 + side), 1.2, side == 0 ? BRASS : RUST);
                    }
                    for (int side = -1; side <= 1; side += 2) {
                        b.box(x + 17 * side * ux - 1.5, y + 1, z + 17 * side * uz - 1.5, x + 17 * side * ux + 1.5, y + 11, z + 17 * side * uz + 1.5, (px, py, pz, depth) -> py > y + 7 ? GEAR : ALLOY);
                    }
                } else { // una caldera acostada, con la boca del horno y su chimenea
                    b.limb(x - 9, y + 7, z, 5.2, x + 9, y + 7, z, 5.2, (px, py, pz, depth) -> Math.floorMod(px - x, 6) == 0 ? BRASS : RUST);
                    b.box(x - 15, y + 1, z - 4, x - 13, y + 13, z + 4, (px, py, pz, depth) -> py > y + 2 && py < y + 7 && Math.abs(pz - z) < 2 ? MAGMA : BRICK);
                    b.box(x + 9, y + 1, z - 4, x + 11, y + 4, z + 4, BRICK);
                    b.pipe(x + 6, z, 1.8, y + 11, y + 27, 0, (px, py, pz, depth) -> py > y + 25 ? HAZARD : RUST);
                }
            }
        }
    }

    /** Un taller chico: ladrillo, ventanas entre pilares, techo de sierra y chimenea. */
    private void shop(Brush b, int x, int y, int z, int s) {
        int w = 13 + (int) (5 * rand(s, 4)), d = 9 + (int) (4 * rand(s, 5)), h = 8 + (int) (5 * rand(s, 6));
        b.box(x - w, y + 1, z - d, x + w, y + h, z + d, (px, py, pz, depth) -> depth >= 1 ? HeavenCanvas.AIR : wall(px, py, pz, x, y, z, w, d, h, s));
        saw(b, x, y + h, z, w, d, 8, s);
        double cx = x + w - 4, cz = z + d + 2.5, top = y + h + 9 + 9 * rand(s, 8);
        b.pipe(cx, cz, 2.6, y - 2, top, 1.2, (px, py, pz, depth) -> py > top - 2 ? HAZARD : Math.floorMod(py - y, 7) == 0 ? ALLOY : BRICK);
        b.box(x - w + 3, y + 1, z - 1, x + w - 5, y + 2, z + 1, (px, py, pz, depth) -> py == y + 2 ? BLACK : ALLOY); // el banco
        b.box(x - 1, y + 3, z - 1, x + 1, y + 4, z + 1, GEAR);
        b.box(x + w - 3, y + 1, z + d - 2, x + w - 1, y + 4, z + d - 1, (px, py, pz, depth) -> py == y + 2 && px == x + w - 2 ? MAGMA : BRICK);
        b.set(x - w + 2, y + 1, z + d - 2, rand(s, 9) < 0.45 ? CHEST : GEAR);
    }

    /** La pared de una nave: pilares de ladrillo cada ocho, ventanas en arco, un friso de chapa y las puertas en las puntas. */
    private static short wall(int px, int py, int pz, int x, int y, int z, int w, int d, int h, int s) {
        boolean side = Math.abs(pz - z) == d;
        int u = side ? px - x : pz - z, v = py - y, bay = Math.floorMod(u + 4, 8), wide = Math.max(2, d / 4), tall = Math.min(h - 3, 5 + d / 3);
        if (!side && Math.abs(u) <= wide && v <= tall) {
            return HeavenCanvas.AIR;
        }
        short neon = (s >>> 5 & 1) == 0 ? PINK : AMBER; // el celeste no: con ese se hace el lingote de neon
        if (!side && Math.abs(u) <= wide && v == tall + 1 && px > x == ((s >>> 9 & 1) == 0)) {
            return neon; // el dintel de una de las dos puertas
        }
        if (!side && Math.abs(u) <= wide + 1 && v <= tall + 1) {
            return HAZARD;
        }
        double arch = h - 4 + Math.sqrt(Math.max(0, 9 - (bay - 4) * (bay - 4))) - 3;
        if (noise(px / 7.0 + py / 8.0, pz / 7.0, s & 4095) > 0.72) {
            return HeavenCanvas.AIR; // se vino abajo
        }
        if (side && v == h - 1 && bay > 1 && bay < 7 && (hash(Math.floorDiv(u + 4, 8), s, pz > z ? 1 : 2) & 7) == 0) {
            return neon; // algun tubo suelto en el friso
        }
        if (v >= 3 && v <= arch && bay > 1 && bay < 7 && (side || Math.abs(u) > wide + 2)) {
            return bay == 4 || Math.floorMod(v, 5) == 0 ? ALLOY : (hash(px, py, pz) & 7) < 3 ? HeavenCanvas.AIR : GLASS;
        }
        return v > h - 2 ? RUST : v <= 1 ? ALLOY : bay == 0 && v == h - 2 ? GEAR : BRICK;
    }

    /** Techo de sierra: cada diente tiene un lado de vidrio y otro de chapa. */
    private void saw(Brush b, int x, int y, int z, int w, int d, int tooth, int s) {
        for (int px = Math.max(b.c.x0, x - w - 1); px <= Math.min(b.c.x0 + 15, x + w + 1); px++) {
            int t = Math.floorMod(px - x + w, tooth), up = y + 1 + t * 5 / tooth;
            for (int pz = Math.max(b.c.z0, z - d - 1); pz <= Math.min(b.c.z0 + 15, z + d + 1); pz++) {
                if (noise(px / 8.0, pz / 8.0, (s & 4095) + 7) > 0.66) {
                    continue;
                }
                b.box(px, t == 0 ? y + 1 : up, pz, px, t == 0 ? y + 5 : up, pz, t == 0 ? (hash(px, 5, pz) & 7) < 3 ? HeavenCanvas.AIR : GLASS : RUST);
                if (Math.abs(pz - z) == d) {
                    b.box(px, y + 1, pz, px, up, pz, t == 0 ? ALLOY : BRICK);
                }
            }
        }
    }

    /** Un engranaje con los dientes y cuatro rayos, de frente a (nx, ny, nz). */
    private static void gear(Brush b, double x, double y, double z, double nx, double ny, double nz, double r, double thick, short metal) {
        double ax = Math.abs(ny) > 0.9 ? 1 : -nz, az = Math.abs(ny) > 0.9 ? 0 : nx, l = Math.hypot(ax, az), e = r + 3;
        double ux = ax / l, uz = az / l, vx = -uz * ny, vy = uz * nx - ux * nz, vz = ux * ny; // u acostado en el plano, v = n x u
        b.solid(x - e, y - e, z - e, x + e, y + e, z + e, (px, py, pz) -> {
            double dx = px - x, dy = py - y, dz = pz - z, off = dx * nx + dy * ny + dz * nz, u = dx * ux + dz * uz, v = dx * vx + dy * vy + dz * vz, d = Math.hypot(u, v), a = Math.atan2(v, u);
            double rim = r + (Math.sin(a * Math.round(r * 1.1)) > 0 ? 1.7 : 0), shape = d > r * 0.72 ? d - rim : d < r * 0.26 ? r * 0.1 - d : Math.abs(Math.sin(a * 2)) * d - 1.3;
            return Math.max(Math.abs(off) - thick, shape);
        }, (px, py, pz, depth) -> noise(px / 5.0 + py / 6.0, pz / 5.0, 641) > 0.35 ? ALLOY : metal);
    }

    // ---------------------------------------------------------------- las fabricas enormes y los puentes que las unen

    /** Una por celda, casi siempre. */
    private static final int WORKS = 640, HALL = 54, DECK = 50;

    /** x, z, altura del piso y semilla de la fabrica de esa celda, o null. */
    private static int[] cell(int i, int j) {
        int s = hash(i, seed + 636, j);
        if (rand(s, 3) > 0.85) {
            return null;
        }
        int x = (int) ((i + 0.28 + 0.44 * rand(s, 1)) * WORKS), z = (int) ((j + 0.28 + 0.44 * rand(s, 2)) * WORKS);
        return new int[] {x, z, (int) Math.round(80 + 6 * noise(x / 380.0, z / 380.0, seed + 606)), s};
    }

    private static int[] works(double x, double z) {
        return cell((int) Math.floor(x / WORKS), (int) Math.floor(z / WORKS));
    }

    /** Cuanto falta para la fabrica enorme de esa celda. */
    private static double away(double x, double z) {
        int[] f = works(x, z);
        return f == null ? 1e9 : Math.hypot(x - f[0], z - f[1]);
    }

    /** El terreno aplanado alrededor de una fabrica enorme: 1 al lado. */
    private static double yard(double x, double z) {
        int[] f = works(x, z);
        return f == null ? 0 : ease(26, 0, Math.max(Math.abs(x - f[0]) - 66, Math.abs(z - f[1]) - 52));
    }

    /** Los dos puentes que salen de esa celda: hacia el este y hacia el sur. side 0 o 1; null si no hay. */
    private static int[][] bridge(int i, int j, int side) {
        int[] a = cell(i, j), b = cell(side == 0 ? i + 1 : i, side == 0 ? j : j + 1);
        return a == null || b == null ? null : new int[][] {a, b};
    }

    /** Distancia al puente mas cercano. */
    private static double line(double x, double z) {
        int i = (int) Math.floor(x / WORKS), j = (int) Math.floor(z / WORKS);
        double best = 1e9;
        for (int p = i - 1; p <= i + 1; p++) {
            for (int q = j - 1; q <= j + 1; q++) {
                for (int side = 0; side < 2; side++) {
                    int[][] e = bridge(p, q, side);
                    if (e != null) {
                        double dx = e[1][0] - e[0][0], dz = e[1][1] - e[0][1], t = clamp(((x - e[0][0]) * dx + (z - e[0][1]) * dz) / (dx * dx + dz * dz), 0, 1);
                        best = Math.min(best, Math.hypot(x - e[0][0] - dx * t, z - e[0][1] - dz * t));
                    }
                }
            }
        }
        return best;
    }

    @Override
    public List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = new ArrayList<>(super.sights(x, z, reach));
        for (int i = Math.floorDiv(x - reach, WORKS); i <= Math.floorDiv(x + reach, WORKS); i++) {
            for (int j = Math.floorDiv(z - reach, WORKS); j <= Math.floorDiv(z + reach, WORKS); j++) {
                int[] f = cell(i, j);
                if (f != null) {
                    out.add(new Sight("synthetic_megafactory", f[0], f[1]));
                }
                for (int side = 0; side < 2; side++) {
                    int[][] e = bridge(i, j, side);
                    if (e != null) {
                        out.add(new Sight("synthetic_bridge", (e[0][0] + e[1][0]) / 2, (e[0][1] + e[1][1]) / 2));
                    }
                }
            }
        }
        return out;
    }

    private void bridges(Brush b) {
        int i = Math.floorDiv(b.c.x0 + 8, WORKS), j = Math.floorDiv(b.c.z0 + 8, WORKS);
        for (int p = i - 1; p <= i + 1; p++) {
            for (int q = j - 1; q <= j + 1; q++) {
                for (int side = 0; side < 2; side++) {
                    int[][] e = bridge(p, q, side);
                    if (e != null) {
                        bridge(b, e[0], e[1]);
                    }
                }
            }
        }
    }

    /** Un puente de hierro de una fabrica a la otra, a cincuenta bloques del suelo: arcos, pilares, barandas en celosia y algun tramo caido. */
    private void bridge(Brush b, int[] from, int[] to) {
        double dx = to[0] - from[0], dz = to[1] - from[1], len = Math.hypot(dx, dz), ux = dx / len, uz = dz / len;
        double mx = b.c.x0 + 8 - from[0], mz = b.c.z0 + 8 - from[1];
        if (Math.abs(mz * ux - mx * uz) > 24 || mx * ux + mz * uz < -14 || mx * ux + mz * uz > len + 14) {
            return;
        }
        int spans = (int) Math.round(len / 62);
        double span = len / spans;
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                double u = (x - from[0]) * ux + (z - from[1]) * uz, w = Math.abs((z - from[1]) * ux - (x - from[0]) * uz);
                if (w > 6.4 || u < 5 || u > len - 5) {
                    continue;
                }
                int k = (int) (u / span), y = (int) Math.round(lerp(from[2], to[2], u / len)) + DECK, s = hash(from[3], k, 7);
                double m = u - k * span, pier = Math.min(m, span - m), n = noise(x / 6.0, z / 6.0, 648);
                boolean home = pier < 3 && (k == 0 && m < span / 2 || k == spans - 1 && m > span / 2), first = u < 62 || u > len - 62;
                boolean gap = !first && rand(s, 1) < 0.24 && Math.abs(m - span * (0.35 + 0.3 * rand(s, 2))) < 4 + 5 * rand(s, 3) + 2.5 * n;
                if (u < 15 || u > len - 15) { // entra en la torre
                    for (int v = 1; v <= 5 && w < 3.4; v++) {
                        b.c.set(x, y + v, z, HeavenCanvas.AIR);
                    }
                }
                if (w <= 4.2 && !gap) {
                    b.c.set(x, y, z, w < 0.8 ? GRATE : Math.abs(w - 2.2) < 0.55 ? ALLOY : Math.floorMod((int) Math.floor(u), 4) == 0 ? PLANK : n > 0.3 ? RUST : TREAD);
                    b.c.set(x, y - 1, z, w > 3 ? ALLOY : Math.floorMod((int) Math.floor(u), 8) == 0 ? ALLOY : HeavenCanvas.AIR);
                } else if (gap && w > 3.2 && w <= 4.2) {
                    b.c.set(x, y, z, RUST); // queda la viga del borde
                }
                if (w > 4.2 && w <= 5.3 && u > 16 && u < len - 16) { // la celosia
                    double t = Math.abs(((u / 8) % 2 + 2) % 2 - 1) * 7;
                    boolean open = pier < 2.4, post = Math.floorMod((int) Math.floor(u), 8) == 0;
                    for (int v = -1; v <= 8; v++) {
                        boolean chord = v <= 0 || v == 8;
                        if (chord || !open && v == 1 || !open && (post || Math.abs(v - 0.5 - t) < 0.9) && !(gap && v < 6 && n > 0)) {
                            b.c.set(x, y + v, z, chord ? n > 0.2 ? RUST : ALLOY : post ? ALLOY : RUST);
                        }
                    }
                }
                if (w <= 5.3 && Math.floorMod((int) Math.floor(u), 16) == 8 && u > 16 && u < len - 16) {
                    b.c.set(x, y + 8, z, ALLOY);
                }
                if (!home && w > 2.8 && w <= 4.4 && !first) { // el arco de abajo y los tirantes
                    double arch = 18 * Math.pow(2 * m / span - 1, 2);
                    for (int v = 0; v < 3; v++) {
                        b.c.set(x, (int) (y - 2 - arch) - v, z, v == 1 ? BRASS : RUST);
                    }
                    if (Math.floorMod((int) Math.floor(u), 8) == 0 && w <= 3.8) {
                        for (int v = y - 2; v > y - 2 - arch; v--) {
                            b.c.set(x, v, z, BARS);
                        }
                    }
                }
            }
        }
        for (int k = 0; k <= spans; k++) {
            double u = k * span, px = from[0] + ux * u, pz = from[1] + uz * u;
            if (u < 40 || u > len - 40 || Math.abs(px - b.c.x0 - 8) > 26 || Math.abs(pz - b.c.z0 - 8) > 26) {
                continue;
            }
            pier(b, px, pz, ux, uz, (int) Math.round(lerp(from[2], to[2], u / len)) + DECK, k, hash(from[3], k, 8));
        }
    }

    /** Un pilar: base de ladrillo, cuatro patas de hierro cruzadas y, cada tres, una torre con escalera para subir. */
    private void pier(Brush b, double x, double z, double ux, double uz, int y, int k, int s) {
        double ground = top(x, z), foot = Math.min(ground + 10, y - 20);
        b.slab(x, ground - 6, z, 4.5, foot - ground + 6, 7.5, Math.atan2(uz, ux), 0, (px, py, pz, depth) -> py > foot - 2 ? ALLOY : BRICK);
        for (int q = 0; q < 4; q++) {
            double a = (q % 2 * 2 - 1) * 2.4, w = (q / 2 * 2 - 1), wide = 6.4, thin = 4.4;
            b.limb(x + ux * a - uz * w * wide, foot, z + uz * a + ux * w * wide, 1.1, x + ux * a - uz * w * thin, y - 1, z + uz * a + ux * w * thin, 0.9, (px, py, pz, depth) -> Math.floorMod(py, 9) == 0 ? BRASS : RUST);
        }
        for (double h = foot; h < y - 10; h += 10) {
            for (int side = -1; side <= 1; side += 2) {
                b.cable(x + ux * 2.4 * side - uz * 6, h, z + uz * 2.4 * side + ux * 6, x + ux * 2.4 * side + uz * 5.5, h + 10, z + uz * 2.4 * side - ux * 5.5, 0, ALLOY);
                b.cable(x + ux * 2.4 * side + uz * 6, h, z + uz * 2.4 * side - ux * 6, x + ux * 2.4 * side - uz * 5.5, h + 10, z + uz * 2.4 * side + ux * 5.5, 0, ALLOY);
            }
        }
        if (k % 2 == 0) { // un farol cada dos pilares
            b.set(x - uz * 5, y + 9, z + ux * 5, AMBER);
        }
        if (k % 3 != 1) {
            return;
        }
        int tx = (int) Math.floor(x - uz * 9.5), tz = (int) Math.floor(z + ux * 9.5), low = (int) Math.round(top(tx, tz)); // la torre de la escalera
        b.box(tx - 3, low - 4, tz - 3, tx + 3, y, tz + 3, (px, py, pz, depth) -> {
            boolean corner = Math.abs(px - tx) == 3 && Math.abs(pz - tz) == 3, edge = Math.abs(px - tx) == 3 || Math.abs(pz - tz) == 3;
            if (py <= low) {
                return BRICK;
            }
            if (pz == tz - 3 && px == tx) {
                return ALLOY; // de donde se agarra la escalera
            }
            if (py == y) {
                return pz == tz - 2 && px == tx ? HeavenCanvas.AIR : GRATE;
            }
            return corner ? RUST : edge && Math.floorMod(py - low, 8) == 0 ? ALLOY : edge && py > low + 4 && Math.floorMod(px + py + pz, 8) == 0 ? BARS : HeavenCanvas.AIR;
        });
        b.box(tx, low + 1, tz - 2, tx, y, tz - 2, LADDER_S);
        for (double t = 3.6; t <= 8; t += 0.5) { // la pasarela hasta el puente
            for (double q = -1.2; q <= 1.2; q += 0.4) {
                b.set(x - uz * t + ux * q, y, z + ux * t + uz * q, GRATE);
                b.box(Math.floor(x - uz * t + ux * q), y + 1, Math.floor(z + ux * t + uz * q), Math.floor(x - uz * t + ux * q), y + 3, Math.floor(z + ux * t + uz * q), HeavenCanvas.AIR);
            }
        }
    }

    private void megaworks(Brush b) {
        int[] f = works(b.c.x0 + 8, b.c.z0 + 8); // nunca llega al borde de su celda
        if (f != null && Math.abs(b.c.x0 + 8 - f[0]) < 90 && Math.abs(b.c.z0 + 8 - f[1]) < 76) {
            megafactory(b, f[0], f[2], f[1], f[3]);
        }
    }

    /** La fabrica enorme: una nave de cien bloques, otra al costado, cinco chimeneas, engranajes del tamaño de casas y la torre de donde salen los puentes. */
    private void megafactory(Brush b, int x, int y, int z, int s) {
        int d = 20, h = 34;
        b.box(x - 64, y - 16, z - 48, x + 64, y, z + 50, (px, py, pz, depth) -> py < y ? BRICK : Math.abs(px - x) == 64 || pz == z - 48 || pz == z + 50 ? HAZARD
                : Math.floorMod(px - x, 12) == 0 || Math.floorMod(pz - z, 12) == 0 ? ALLOY : noise(px / 11.0, pz / 11.0, 649) > 0.45 ? RUST : TREAD);
        // la nave del costado, con tanques en el techo
        b.box(x - 46, y + 1, z - 44, x + 14, y + 16, z - d - 1, (px, py, pz, depth) -> depth >= 1 ? HeavenCanvas.AIR : py == y + 16 ? noise(px / 8.0, pz / 8.0, 650) > 0.6 ? HeavenCanvas.AIR : RUST : wall(px, py, pz, x - 16, y, z - 32, 30, 12, 16, s));
        for (int k = 0; k < 3; k++) {
            double px = x - 34 + k * 18, r = 6.5 - k * 0.6, up = y + 27 + 3 * k;
            short skin = k == 1 ? OXIDE : RUST;
            b.pipe(px, z - 32, r, y + 17, up, 0, (qx, qy, qz, depth) -> qy >= up ? GRATE : Math.floorMod(qy - y, 5) == 0 ? BRASS : skin);
            b.limb(px, y + 22, z - 32, 1.2, px, y + 22, z - d, 1.2, Brush.plain(COPPER));
            b.box(px, y + 13, z - 32, px, y + 15, z - 32, CHAIN);
            b.set(px, y + 12, z - 32, CYAN); // los unicos que quedan: con esto se hace el lingote de neon
            for (int q = -1; q <= 1; q += 2) { // abajo, las maquinas de cada tanque
                b.box(px - 4, y + 1, z - 32 + 5 * q - 2, px + 4, y + 5, z - 32 + 5 * q + 2, (qx, qy, qz, depth) -> depth >= 1 ? BLACK : qy == y + 5 ? GRATE : Math.floorMod(qx, 3) == 0 ? GEAR : ALLOY);
            }
        }
        // la nave principal
        b.box(x - HALL, y + 1, z - d, x + HALL, y + h, z + d, (px, py, pz, depth) -> depth >= 1 ? HeavenCanvas.AIR : wall(px, py, pz, x, y, z, HALL, d, h, s));
        b.box(x - 20, y + 1, z - d - 1, x - 12, y + 9, z - d, HeavenCanvas.AIR); // la pasada entre las dos
        saw(b, x, y + h, z, HALL, d, 12, s);
        for (int px = x - 48; px <= x + 48; px += 12) {
            for (int side = -1; side <= 1; side += 2) {
                b.pipe(px, z + 10 * side, 1.2, y + 1, y + h, 0, (qx, qy, qz, depth) -> Math.floorMod(qy - y, 11) == 0 ? BRASS : ALLOY);
                b.box(px - 0.4, y + 1, z + side * (d + 1), px + 1, y + h - 3, z + side * (d + 2), BRICK); // los contrafuertes
            }
            b.box(px, y + h, z - d + 1, px, y + h, z + d - 1, ALLOY);
        }
        b.box(x - HALL + 1, y + 17, z - d + 1, x + HALL - 1, y + 18, z + d - 1, (px, py, pz, depth) -> { // las pasarelas de arriba
            int side = Math.abs(pz - z);
            boolean cross = Math.abs(Math.abs(px - x) - 30) < 2, walk = side >= 16 || cross;
            return !walk ? (short) -1 : py == y + 17 ? GRATE : side == 16 && !cross || cross && side < 16 && Math.abs(Math.abs(px - x) - 30) == 1 ? BARS : (short) -1;
        });
        for (int side = -1; side <= 1; side += 2) {
            b.box(x + 45 * side, y + 1, z + 14, x + 45 * side, y + 18, z + 14, ALLOY); // y como se sube
            b.box(x + 45 * side, y + 1, z + 15, x + 45 * side, y + 17, z + 15, LADDER_S);
            b.box(x + 45 * side - 1, y + 17, z + 15, x + 45 * side - 1, y + 17, z + 16, GRATE);
            belt(b, x, y, z + 5 * side, s);
        }
        for (int k = 0; k < 4; k++) { // calderas contra la pared
            double px = x - 42 + k * 28, pz = z + (k % 2 == 0 ? 15 : -15);
            if (k % 2 == 1 && px < x - 8) {
                continue; // ahi pasa la gente
            }
            b.limb(px - 5, y + 5, pz, 3.6, px + 5, y + 5, pz, 3.6, (qx, qy, qz, depth) -> Math.floorMod(qx - x, 5) == 0 ? BRASS : RUST);
            b.box(px - 11, y + 1, pz - 3, px - 9, y + 8, pz + 3, (qx, qy, qz, depth) -> qy > y + 1 && qy < y + 5 && Math.abs(qz - pz) < 2 ? MAGMA : BRICK);
            b.pipe(px + 3, pz, 1.4, y + 8, y + 16, 0, Brush.plain(COPPER));
        }
        for (int k = 0; k < 2; k++) { // el guinche, con la carga colgando
            int px = x - 18 + k * 50;
            b.box(px - 1, y + 27, z - d + 1, px + 1, y + 28, z + d - 1, (qx, qy, qz, depth) -> qy == y + 28 ? RUST : ALLOY);
            b.box(px - 2, y + 25, z - 2, px + 2, y + 26, z + 2, BRASS);
            b.box(px, y + 12, z, px, y + 24, z, CHAIN);
            b.box(px - 2, y + 8, z - 2, px + 2, y + 11, z + 2, k == 0 ? GEAR : ALLOY);
        }
        // las chimeneas y, entre una y otra, los engranajes
        for (int k = 0; k < 5; k++) {
            double px = x - 46 + k * 23, pz = z + 36, top = y + 58 + 36 * rand(s, 20 + k);
            if (line(px, pz) > 13) {
                boolean broken = rand(s, 30 + k) < 0.4;
                b.box(px - 7, y + 1, pz - 7, px + 7, y + 6, pz + 7, (qx, qy, qz, depth) -> qy == y + 6 ? ALLOY : BRICK);
                b.solid(px - 7, y + 1, pz - 7, px + 7, top, pz + 7, (qx, qy, qz) -> {
                    double r = 5.6 - 2.0 * (qy - y) / (top - y), q = Math.hypot(qx - px, qz - pz);
                    return Math.max(q - r, r - 1.6 - q);
                }, (qx, qy, qz, depth) -> broken && qy > top - 12 + 9 * noise(qx / 3.0, qz / 3.0, 651) ? HeavenCanvas.AIR : !broken && qy > top - 5 ? HAZARD : Math.floorMod(qy - y, 13) == 0 ? ALLOY : BRICK);
                b.pipe(px, pz, 3.4, y + 1, y + 7, 0, Brush.plain(MAGMA));
                b.limb(px, y + 11, pz - 3, 1.8, px, y + 11, z + d, 1.8, (qx, qy, qz, depth) -> Math.floorMod(qz, 6) == 0 ? BRASS : COPPER);
            }
            if (k < 4) {
                double gx = px + 11.5, r = 8 + 4.5 * rand(s, 40 + k);
                gear(b, gx, y + 17, z + d + 3, 0, 0, 1, r, 1.3, k % 2 == 0 ? BRASS : RUST);
                b.limb(gx, y + 17, z + d - 2, 1.3, gx, y + 17, z + d + 6, 1.3, Brush.plain(IRON));
            }
        }
        // la torre: por adentro se sube del piso de la nave a los puentes
        int up = y + DECK, roof = y + 72;
        b.box(x - 9, y + h - 1, z - 9, x + 9, roof, z + 9, (px, py, pz, depth) -> {
            int u = Math.abs(px - x) == 9 ? pz - z : px - x, v = py - y;
            boolean corner = Math.abs(px - x) >= 8 && Math.abs(pz - z) >= 8;
            if (depth >= 1) {
                return py == up || py == y + h + 6 ? GRATE : HeavenCanvas.AIR;
            }
            return corner ? BRICK : v == h + 6 || v == DECK || v >= 71 ? ALLOY : v > DECK + 2 && v < DECK + 8 && Math.abs(u) < 6 && Math.abs(u) % 4 != 0 ? GLASS : v > h + 8 && v < DECK - 2 && Math.abs(u) % 6 == 3 ? GLASS : v > 65 ? RUST : BRICK;
        });
        for (int side = 0; side < 4; side++) { // el reloj que ya no anda
            double nx = side == 0 ? 1 : side == 1 ? -1 : 0, nz = side == 2 ? 1 : side == 3 ? -1 : 0;
            gear(b, x + 10 * nx, y + 64, z + 10 * nz, nx, 0, nz, 5.2, 0.8, BRASS);
        }
        b.solid(x - 11, roof + 1, z - 11, x + 11, roof + 13, z + 11, (px, py, pz) -> Math.max(Math.abs(px - x), Math.abs(pz - z)) - 11 + (py - roof - 1) * 0.92, (px, py, pz, depth) -> depth > 1.6 ? HeavenCanvas.AIR : RUST);
        b.box(x, roof + 12, z, x, roof + 22, z, BARS);
        b.box(x - 7, y + 1, z, x - 7, up + 1, z, BRICK);
        b.box(x - 6, y + 1, z, x - 6, up, z, LADDER_E);
        b.box(x - 5, up, z - 1, x - 5, up, z + 1, GRATE);
        for (int k = 0; k < 3; k++) {
            b.set(x - 40 + k * 38, y + 1, z + (k == 1 ? -12 : 12), CHEST);
        }
        b.set(x + 6, up + 1, z + 6, CHEST);
        b.set(x + 6, up + 7, z - 6, AMBER);
    }

    /** Una cinta de punta a punta de la nave, con las prensas encima. */
    private void belt(Brush b, int x, int y, int z, int s) {
        b.box(x - 40, y + 1, z - 1, x + 40, y + 2, z + 1, (px, py, pz, depth) -> py == y + 2 ? Math.abs(pz - z) == 1 ? BRASS : BLACK : Math.floorMod(px, 4) == 0 ? GEAR : ALLOY);
        for (int k = 0; k < 5; k++) {
            int px = x - 34 + k * 17, down = 4 + (int) (4 * rand(s, 60 + k + z));
            if (Math.abs(px - x) < 9 && Math.abs(z) >= 0 && k == 2) {
                continue; // el lugar de la escalera
            }
            b.box(px - 2, y + 1, z - 3, px + 2, y + 11, z + 3, (qx, qy, qz, depth) -> Math.abs(qz - z) == 3 ? Math.abs(qx - px) == 2 ? ALLOY : (short) -1 : qy >= y + 10 ? qy == y + 11 ? HAZARD : BRASS : (short) -1);
            b.box(px, y + down + 1, z, px, y + 9, z, IRON);
            b.box(px - 1, y + down, z - 1, px + 1, y + down, z + 1, ALLOY);
            b.limb(px, y + 11, z, 0.9, px, y + 32, z, 0.9, Brush.plain(COPPER));
        }
    }

    private void junk(Brush b, int x, int z, int s) {
        double pick = rand(s, 3), y = top(x, z), turn = rand(s, 4) * 6.28;
        if (fault(x, z) > 0 || grid(x, z) > 0.3 || away(x, z) < 96) {
            return;
        }
        if (foundry(x, z) > 0.3) {
            if (pick < 0.30) { // tanques
                double r = 5 + 3 * rand(s, 5), h = 9 + 8 * rand(s, 6);
                b.pipe(x, z, r, y - 1, y + h, 0, (px, py, pz, depth) -> py > y + h - 1.2 ? GRATE : Math.floorMod(py, 5) == 0 ? ALLOY : noise(px / 4.0 + py / 5.0, pz / 4.0, 640) > 0.35 ? RUST : OXIDE);
                b.pipe(x, z, r + 0.6, y + h * 0.5, y + h * 0.5 + 1, 1.2, Brush.plain(BRASS));
            } else if (pick < 0.62) { // caños que salen, corren y vuelven a entrar
                double cx = Math.cos(Math.round(turn / 1.57) * 1.57), cz = Math.sin(Math.round(turn / 1.57) * 1.57), h = 4 + 7 * rand(s, 5), n = 13 + 8 * rand(s, 6);
                for (int k = 0; k < 3; k++) {
                    double ox = x - cz * k * 3.4, oz = z + cx * k * 3.4, up = y + h - k * 1.2;
                    Brush.Paint metal = Brush.plain(k == 0 ? RUST : k == 1 ? COPPER : ALLOY);
                    b.limb(ox - n * cx, y - 2, oz - n * cz, 1.4, ox - n * cx, up, oz - n * cz, 1.4, metal);
                    b.limb(ox - n * cx, up, oz - n * cz, 1.4, ox + n * cx, up, oz + n * cz, 1.4, metal);
                    b.limb(ox + n * cx, up, oz + n * cz, 1.4, ox + n * cx, y - 2, oz + n * cz, 1.4, metal);
                    b.ball(ox, up, oz, 2.1, 2.1, 2.1, Brush.plain(k == 1 ? BRASS : HAZARD));
                }
            }
            return;
        }
        if (pick < 0.24) { // un engranaje que quedo clavado
            double r = 6 + 6 * rand(s, 5), lean = 0.25 + 0.9 * rand(s, 6);
            gear(b, x, y + r * 0.35, z, Math.cos(turn) * Math.cos(lean), Math.sin(lean), Math.sin(turn) * Math.cos(lean), r, 1.25, rand(s, 7) < 0.3 ? BRASS : RUST);
        } else if (pick < 0.46) { // un monton de fierros
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + turn, r = 4 * rand(s, 20 + k), h = 2 + 6 * rand(s, 30 + k);
                b.slab(x + r * Math.cos(a), y - 2, z + r * Math.sin(a), 1 + 2 * rand(s, 40 + k), h, 1 + 2 * rand(s, 50 + k), a, 0.8 * (rand(s, 60 + k) - 0.5), Brush.plain(k % 3 == 0 ? ALLOY : k % 3 == 1 ? RUST : GRATE));
            }
            if (rand(s, 7) < 0.4) {
                b.set(x, y + 2, z, GEAR);
            }
        } else if (pick < 0.60) { // un cartel de chapa, comido por el oxido
            double h = 9 + 6 * rand(s, 5), cx = Math.cos(turn), cz = Math.sin(turn);
            b.limb(x - 4 * cx, y - 1, z - 4 * cz, 0.6, x - 4 * cx, y + h, z - 4 * cz, 0.6, Brush.plain(ALLOY));
            b.limb(x + 4 * cx, y - 1, z + 4 * cz, 0.6, x + 4 * cx, y + h, z + 4 * cz, 0.6, Brush.plain(ALLOY));
            b.slab(x, y + h - 3, z, 6, 5.5, 0.8, turn, 0.05, (px, py, pz, depth) -> {
                double u = (px - x) * cx + (pz - z) * cz, v = py - y - h;
                return Math.abs(u) > 5 || v < -2 || v > 1.6 ? ALLOY : (hash((int) Math.round(u), (int) Math.round(v), s) & 3) < 2 ? HAZARD : RUST;
            });
        }
    }

    /** La linea de alta tension: torres cada cien bloques, con los cables colgando de una a la otra. */
    private void pylons(Brush b) {
        int gap = 104, lane = 416;
        for (int j = Math.floorDiv(b.c.z0 - 30, lane); j <= Math.floorDiv(b.c.z0 + 45, lane); j++) {
            for (int i = Math.floorDiv(b.c.x0 - 20, gap) - 1; i <= Math.floorDiv(b.c.x0 + 35, gap); i++) {
                double x = i * gap, z = j * lane + 208 + 14 * noise(i / 2.3, j, seed + 642), nx = x + gap, nz = j * lane + 208 + 14 * noise((i + 1) / 2.3, j, seed + 642);
                boolean here = tower(x, z), next = tower(nx, nz);
                double y = top(x, z), ny = top(nx, nz);
                if (here && next) {
                    for (int k = 0; k < 6; k++) {
                        double side = (k % 2 * 2 - 1) * (9 - k / 2 * 1.5), up = 26 + 7 * (k / 2);
                        b.cable(x, y + up - 3, z + side, nx, ny + up - 3, nz + side, 7, IRON);
                    }
                }
                if (here) {
                    pylon(b, x, y, z);
                }
            }
        }
    }

    private static boolean tower(double x, double z) {
        return grid(x, z) < 0.05 && foundry(x, z) < 0.05 && away(x, z) > 110 && line(x, z) > 22 && fault(x, z) == 0 && fault(x + 8, z) + fault(x - 8, z) + fault(x, z + 8) + fault(x, z - 8) == 0;
    }

    private void pylon(Brush b, double x, double y, double z) {
        for (int k = 0; k < 4; k++) {
            double sx = k % 2 * 2 - 1, sz = k / 2 * 2 - 1;
            b.limb(x + 5.5 * sx, y - 3, z + 5.5 * sz, 0.7, x + sx, y + 45, z + sz, 0.5, Brush.plain(ALLOY));
            for (int f = 0; f < 5; f++) { // las cruces de los costados
                double lo = 5.5 - 4.5 * f * 8 / 45.0, hi = 5.5 - 4.5 * (f + 1) * 8 / 45.0, y0 = y + f * 8, y1 = y0 + 8;
                b.cable(x + lo * sx, y0, z + lo * sz, x - hi * sx, y1, z + hi * sz, 0, BARS);
                b.cable(x + lo * sx, y0, z + lo * sz, x + hi * sx, y1, z - hi * sz, 0, BARS);
            }
        }
        for (int k = 0; k < 3; k++) {
            double out = 9 - k * 1.5, up = y + 26 + 7 * k;
            b.limb(x, up + 1, z - out, 0.7, x, up + 1, z + out, 0.7, Brush.plain(ALLOY));
            b.box(x, up - 2, z - out, x, up, z - out, CHAIN);
            b.box(x, up - 2, z + out, x, up, z + out, CHAIN);
        }
    }

    // ---------------------------------------------------------------- lo grande

    @Override
    String landmark(int x, int z, int s) {
        double pick = rand(s, 3), near = 0;
        for (int k = 0; k < 8; k++) {
            near += fault(x + 34 * Math.cos(k * 0.785), z + 34 * Math.sin(k * 0.785));
        }
        if (near + fault(x, z) > 0 || grid(x, z) > 0.05 && grid(x, z) < 0.95 || away(x, z) < 150 || line(x, z) < 38) {
            return null;
        }
        if (grid(x, z) > 0.5) {
            return pick < 0.32 ? "synthetic_core" : pick < 0.42 ? "synthetic_bell_tower" : null;
        }
        if (foundry(x, z) > 0.4) {
            return pick < 0.55 ? "synthetic_factory" : pick < 0.85 ? "synthetic_cooling_towers" : null;
        }
        if (storm(x, z) > 0.3) {
            return pick < 0.46 ? "synthetic_tesla_coil" : pick < 0.60 ? "synthetic_head" : pick < 0.74 ? "synthetic_shrine" : pick < 0.86 ? "synthetic_arch" : null;
        }
        return pick < 0.15 ? "synthetic_head" : pick < 0.24 ? "synthetic_tesla_coil" : pick < 0.35 ? "synthetic_claw" : pick < 0.45 ? "synthetic_cooling_towers" : pick < 0.59 ? "synthetic_shrine" : pick < 0.70 ? "synthetic_arch"
                : pick < 0.80 ? "synthetic_bell_tower" : null;
    }

    private void build(Brush b, String what, int x, int z, int s) {
        double y = top(x, z), turn = rand(s, 4) * 6.28;
        switch (what) {
            case "synthetic_shrine" -> shrine(b, x, (int) Math.round(y), z, s);
            case "synthetic_arch" -> arch(b, x, y, z, s, turn);
            case "synthetic_bell_tower" -> belfry(b, x, (int) Math.round(y), z, s);
            case "synthetic_core" -> engine(b, x, (int) Math.round(y), z, s);
            case "synthetic_factory" -> factory(b, x, (int) Math.round(y), z, s);
            case "synthetic_cooling_towers" -> cooling(b, x, y, z, s);
            case "synthetic_tesla_coil" -> tesla(b, x, y, z, s);
            case "synthetic_head" -> head(b, x, y, z, s, turn);
            default -> claw(b, x, y, z, s, turn);
        }
    }

    /** Una bobina enorme: base, columna de cobre, el anillo de arriba y la luz. */
    private void tesla(Brush b, int x, double y, int z, int s) {
        double h = 34 + 20 * rand(s, 5), r = 9 + 3 * rand(s, 6);
        b.pipe(x, z, 9, y - 8, y + 2, 0, (px, py, pz, depth) -> depth < 1.2 ? HAZARD : ALLOY);
        b.pipe(x, z, 6, y + 3, y + 6, 0, (px, py, pz, depth) -> depth < 1 ? GRATE : ALLOY);
        b.solid(x - 5, y + 6, z - 5, x + 5, y + h, z + 5, (px, py, pz) -> Math.hypot(px - x, pz - z) - 4.6 + 2.2 * (py - y) / h, (px, py, pz, depth) -> depth < 1.1 ? Math.floorMod(py, 9) == 0 ? BRASS : COIL : BLACK);
        double ty = y + h + 2;
        b.solid(x - r - 3, ty - 4, z - r - 3, x + r + 3, ty + 4, z + r + 3, (px, py, pz) -> Math.hypot(Math.hypot(px - x, pz - z) - r, (py - ty) * 1.1) - 2.7, (px, py, pz, depth) ->
                Math.abs(py - ty) < 0.7 && Math.hypot(px - x, pz - z) > r + 1.6 ? BRASS : (Math.floorMod((int) Math.round(Math.atan2(pz - z, px - x) * 6), 5) == 0) ? COPPER : IRON);
        for (int k = 0; k < 4; k++) {
            double a = k * 1.57 + 0.78;
            b.limb(x + 1.5 * Math.cos(a), ty, z + 1.5 * Math.sin(a), 0.8, x + r * Math.cos(a), ty, z + r * Math.sin(a), 0.8, Brush.plain(ALLOY));
        }
        b.limb(x, ty, z, 1.6, x, ty + 7, z, 1.0, Brush.plain(ALLOY));
        b.ball(x, ty + 9, z, 3.1, 3.1, 3.1, Brush.plain(CORE));
        for (int k = 0; k < 7; k++) { // los postes de alrededor, a donde saltan los rayos
            double a = k * 0.898 + rand(s, 7), d = 23 + 9 * rand(s, 20 + k), px = x + d * Math.cos(a), pz = z + d * Math.sin(a), py = top(px, pz), ph = 6 + 9 * rand(s, 30 + k);
            b.pipe(px, pz, 1.7, py - 3, py + 1, 0, Brush.plain(BRICK));
            b.limb(px, py, pz, 0.6, px, py + ph, pz, 0.6, Brush.plain(COIL));
            b.set(px, py + ph + 1, pz, k % 3 == 0 ? CORE : BRASS);
        }
    }

    /** La cabeza de una de las maquinas que hacian todo esto; un ojo todavia mira. */
    private void head(Brush b, int x, double y, int z, int s, double turn) {
        double r = 13 + 6 * rand(s, 5), cx = Math.cos(turn), cz = Math.sin(turn), lean = 0.5 * (rand(s, 6) - 0.5) + 0.25, hy = y + 0.35 * r;
        double[] at = new double[3];
        b.solid(x - 1.7 * r, hy - 1.6 * r, z - 1.7 * r, x + 1.7 * r, hy + 1.8 * r, z + 1.7 * r, (px, py, pz) -> {
            local(at, px - x, py - hy, pz - z, cx, cz, lean);
            double u = at[0], v = at[1], w = Math.abs(at[2]);
            double skull = (Math.pow(Math.pow(Math.abs(u) / 1.02, 3) + Math.pow(Math.abs(v), 3) + Math.pow(w / 0.86, 3), 1 / 3.0)) - r;
            double jaw = Math.max(Math.max(Math.abs(u - 0.35 * r) - 0.62 * r, w - 0.60 * r), Math.abs(v + 0.92 * r) - 0.36 * r);
            double socket = Math.max(Math.hypot(v - 0.12 * r, w - 0.40 * r) - 0.27 * r, 0.62 * r - u);
            double ear = Math.max(Math.hypot(u + 0.05 * r, v - 0.05 * r) - 0.36 * r, Math.abs(w - 0.92 * r) - 0.17 * r);
            double vent = Math.max(Math.max(0.70 * r - u, w - 0.42 * r), Math.max(Math.abs(v + 0.85 * r) - 0.26 * r, Math.abs(Math.sin(w * 1.35)) * 2 - 1.1));
            return Math.max(Math.min(Math.min(skull, jaw), ear), Math.max(-socket, -vent));
        }, (px, py, pz, depth) -> {
            local(at, px - x, py - hy, pz - z, cx, cz, lean);
            double u = at[0], v = at[1], w = Math.abs(at[2]);
            boolean line = Math.abs(w) < 0.6 && v > 0 || Math.abs(v - 0.52 * r) < 0.6 || Math.abs(u + 0.1 * r) < 0.6 && v > -0.3 * r;
            if (Math.hypot(u + 0.05 * r, v - 0.05 * r) < 0.17 * r && w > 0.9 * r) {
                return GEAR;
            }
            if (Math.hypot(v - 0.12 * r, w - 0.40 * r) < 0.34 * r && u > 0.45 * r) {
                return BLACK;
            }
            return depth > 2.5 ? BLACK : line ? BLACK : noise(px / 6.0 + py / 7.0, pz / 6.0, 643) > 0.42 ? RUST : (v < -0.55 * r) ? BRASS : ALLOY;
        });
        for (int side = -1; side <= 1; side += 2) {
            boolean lit = side > 0 || rand(s, 7) < 0.25;
            double u = 0.70 * r, v = 0.12 * r, w = 0.40 * r * side, v1 = v * Math.cos(lean) + w * Math.sin(lean), w1 = w * Math.cos(lean) - v * Math.sin(lean);
            b.ball(x + u * cx - w1 * cz, hy + v1, z + u * cz + w1 * cx, 0.17 * r, 0.17 * r, 0.17 * r, Brush.plain(lit ? AMBER : GLASS));
        }
        for (int k = 0; k < 6; k++) { // los cables del cuello, sueltos en la chatarra
            double a = turn + Math.PI + (k - 2.5) * 0.35, d = r * 0.8, px = x + d * Math.cos(a), pz = z + d * Math.sin(a), py = y + 2;
            for (int q = 0; q < 6; q++) {
                a += 0.5 * noise(q, k * 3.1, s & 4095);
                double nx = px + 4 * Math.cos(a), nz = pz + 4 * Math.sin(a), ny = top(nx, nz) + (q % 2 == 0 ? 2.5 : 0.5);
                b.limb(px, py, pz, 0.8, nx, ny, nz, 0.8, Brush.plain(k % 3 == 0 ? COPPER : BLACK));
                px = nx;
                py = ny;
                pz = nz;
            }
        }
    }

    /** Lleva un punto a la cabeza: u hacia adelante, v hacia arriba, w al costado, tumbada lean. */
    private static void local(double[] out, double dx, double dy, double dz, double cx, double cz, double lean) {
        double w = dz * cx - dx * cz;
        out[0] = dx * cx + dz * cz;
        out[1] = dy * Math.cos(lean) - w * Math.sin(lean);
        out[2] = w * Math.cos(lean) + dy * Math.sin(lean);
    }

    /** Una mano que sale del suelo queriendo agarrar algo. */
    private void claw(Brush b, int x, double y, int z, int s, double turn) {
        double cx = Math.cos(turn), cz = Math.sin(turn), k = 1.1 + 0.5 * rand(s, 5), py = y + 15 * k;
        Brush.Paint metal = (px, qy, pz, depth) -> depth < 1 && noise(px / 4.0 + qy / 5.0, pz / 4.0, 644) > 0.4 ? RUST : ALLOY;
        b.limb(x, y - 6, z, 3.6 * k, x + 2 * k * cx, py - 5 * k, z + 2 * k * cz, 2.9 * k, (px, qy, pz, depth) -> Math.floorMod(qy, 5) == 0 ? BLACK : metal.at(px, qy, pz, depth));
        b.slab(x + 2 * k * cx, py - 6 * k, z + 2 * k * cz, 2.3 * k, 10 * k, 5.6 * k, turn, 0.12, metal);
        b.ball(x + 4.6 * k * cx, py, z + 4.6 * k * cz, 1.7 * k, 1.7 * k, 1.7 * k, Brush.plain(BRASS));
        for (int f = 0; f < 5; f++) {
            boolean thumb = f == 4;
            double w = thumb ? -7 * k : (f - 1.5) * 3.2 * k, ax = x + 2 * k * cx - cz * w, az = z + 2 * k * cz + cx * w, ay = thumb ? py - 2 * k : py + 4 * k, up = thumb ? 0.5 : 1.35, a = 0, len = (thumb ? 5 : 6.4 - Math.abs(f - 1.5)) * k;
            for (int q = 0; q < 3; q++) { // tres falanges que se van cerrando
                double nx = ax + len * Math.sin(a) * cx + (thumb && q == 0 ? cz * 3 * k : 0), nz = az + len * Math.sin(a) * cz - (thumb && q == 0 ? cx * 3 * k : 0), ny = ay + len * Math.cos(a) * up / 1.35;
                b.limb(ax, ay, az, (1.6 - 0.25 * q) * k, nx, ny, nz, (1.35 - 0.3 * q) * k, metal);
                b.ball(ax, ay, az, (1.8 - 0.25 * q) * k, (1.8 - 0.25 * q) * k, (1.8 - 0.25 * q) * k, Brush.plain(BLACK));
                ax = nx;
                ay = ny;
                az = nz;
                a += 0.55 + 0.35 * rand(s, 20 + f * 3 + q);
                len *= 0.8;
            }
        }
    }

    /** Torres de enfriamiento: angostas en la cintura, con el calor adentro. */
    private void cooling(Brush b, int x, double y, int z, int s) {
        for (int k = 0; k < 2; k++) {
            double px = x + (k * 2 - 1) * 21, pz = z + (k * 2 - 1) * 8 * (rand(s, 6) - 0.5), h = 40 + 14 * rand(s, 7 + k), py = top(px, pz), gap = rand(s, 10 + k) * 6.28;
            b.solid(px - 17, py - 5, pz - 17, px + 17, py + h, pz + 17, (qx, qy, qz) -> {
                double t = clamp((qy - py) / h, 0, 1), r = 16 - 12.5 * t + 9.5 * t * t, d = Math.hypot(qx - px, qz - pz);
                return Math.max(d - r, r - 1.5 - d);
            }, (qx, qy, qz, depth) -> {
                double a = Math.atan2(qz - pz, qx - px), t = (qy - py) / h;
                boolean broken = Math.cos(a - gap) > 0.7 && t > 0.62 + 0.2 * noise(a * 3, 1.5, s & 4095);
                return broken || Math.abs(Math.sin(a * 6)) > 0.6 && qy > py && qy < py + 6 ? HeavenCanvas.AIR : t > 0.97 ? HAZARD : Math.floorMod(qy, 9) == 0 ? ALLOY : noise(a * 4, qy / 9.0, 645) > 0.2 ? RUST : BRICK;
            });
            b.pipe(px, pz, 13, py - 3, py, 0, (qx, qy, qz, depth) -> depth < 1.5 ? HAZARD : BURNT);
        }
    }

    /** Una fabrica de las comunes: la nave, tres chimeneas y dos cintas. */
    private void factory(Brush b, int x, int y, int z, int s) {
        int w = 24 + (int) (8 * rand(s, 5)), d = 15, h = 15;
        b.box(x - w - 1, y - 6, z - d - 1, x + w + 1, y, z + d + 1, (px, py, pz, depth) -> depth < 1 ? HAZARD : ALLOY);
        b.box(x - w, y + 1, z - d, x + w, y + h, z + d, (px, py, pz, depth) -> depth >= 1 ? HeavenCanvas.AIR : wall(px, py, pz, x, y, z, w, d, h, s));
        saw(b, x, y + h, z, w, d, 12, s);
        for (int k = 0; k < 3; k++) {
            double px = x - w + 7 + k * 9, pz = z + d + 6, top = y + 32 + 16 * rand(s, 20 + k);
            b.pipe(px, pz, 3.4, y - 5, top, 1.3, (qx, qy, qz, depth) -> qy > top - 4 ? HAZARD : Math.floorMod(qy, 14) < 1 ? ALLOY : BRICK);
            b.pipe(px, pz, 2, y - 4, y + 4, 0, Brush.plain(MAGMA));
            b.limb(px, y + 9, pz, 1.6, px, y + 9, z + d - 2, 1.6, Brush.plain(COPPER));
        }
        gear(b, x + w - 9, y + 9, z + d + 3, 0, 0, 1, 6.5, 1.2, BRASS);
        b.limb(x + w - 9, y + 9, z + d - 1, 1.1, x + w - 9, y + 9, z + d + 5, 1.1, Brush.plain(IRON));
        for (int side = -1; side <= 1; side += 2) { // las cintas y los hornos
            int row = z + 7 * side;
            b.box(x - w + 3, y + 1, row - 1, x + w - 3, y + 2, row + 1, (px, py, pz, depth) -> py == y + 2 ? Math.abs(pz - row) == 1 ? BRASS : BLACK : ALLOY);
            for (int px = x - w + 9; px < x + w - 6; px += 11) {
                b.box(px - 2, y + 1, row - 3, px + 2, y + 8, row + 3, (qx, qy, qz, depth) -> qy > y + 2 && qy < y + 6 && Math.abs(qz - row) < 2 ? HeavenCanvas.AIR : depth < 1 && qy == y + 7 ? HAZARD : Math.floorMod(qy - y, 3) == 1 ? GEAR : ALLOY);
                b.limb(px, y + 8, row, 0.9, px, y + h, row, 0.9, Brush.plain(COPPER));
            }
        }
        b.box(x, y + 1, z, x, y + 1, z, CHEST);
    }

    /** Un santuario a las maquinas: escalones, columnas de caño, un fronton medio caido y, adentro, un engranaje como si fuera un dios. */
    private void shrine(Brush b, int x, int y, int z, int s) {
        for (int k = 0; k < 3; k++) {
            b.box(x - 17 + 2 * k, y - 5, z - 12 + 2 * k, x + 17 - 2 * k, y + 1 + k, z + 12 - 2 * k, (px, py, pz, depth) -> depth < 1 ? noise(px / 5.0, pz / 5.0, 652) > 0.4 ? RUST : ALLOY : BRICK);
        }
        int floor = y + 3, h = 13;
        for (int px = -10; px <= 10; px += 5) {
            for (int side = -1; side <= 1; side += 2) {
                boolean fallen = rand(hash(px, side, s), 1) < 0.24;
                double up = fallen ? 3 + 6 * rand(hash(px, side, s), 2) : h;
                b.pipe(x + px, z + 6 * side, 1.3, floor + 1, floor + up, 0, (qx, qy, qz, depth) -> !fallen && qy > floor + h - 2 || qy < floor + 3 ? BRASS : Math.floorMod(qy, 5) == 0 ? ALLOY : RUST);
            }
        }
        b.box(x - 12, floor + h + 1, z - 8, x + 12, floor + h + 2, z + 8, (px, py, pz, depth) -> noise(px / 6.0, pz / 6.0, (s & 4095) + 3) > 0.35 ? HeavenCanvas.AIR : Math.abs(pz - z) < 5 && Math.abs(px - x) < 9 ? (short) -1 : Math.floorMod(px, 4) == 0 ? GEAR : ALLOY);
        b.solid(x - 13, floor + h + 3, z - 9, x + 13, floor + h + 9, z + 9, (px, py, pz) -> Math.abs(pz - z) - 9 + (py - floor - h - 3) * 1.5, (px, py, pz, depth) ->
                noise(px / 6.0, pz / 6.0, (s & 4095) + 3) > 0.30 || depth > 1.8 && Math.abs(px - x) < 12 ? HeavenCanvas.AIR : Math.abs(px - x) >= 12 ? BRICK : RUST);
        b.box(x - 2, floor + 1, z - 2, x + 2, floor + 2, z + 2, (px, py, pz, depth) -> py == floor + 2 ? BRASS : BRICK);
        gear(b, x, floor + 8, z, 1, 0, 0, 4.2, 0.8, BRASS);
        b.set(x + 4, floor + 1, z, CHEST);
        b.set(x - 4, floor + 1, z, AMBER);
    }

    /** Un arco roto, con cadenas y un engranaje colgando. */
    private void arch(Brush b, int x, double y, int z, int s, double turn) {
        double cx = Math.cos(turn), cz = Math.sin(turn), r = 11 + 4 * rand(s, 5), high = 10 + 5 * rand(s, 6), from = 0.9 + 0.7 * rand(s, 7), wide = 0.35 + 0.3 * rand(s, 8);
        for (int side = -1; side <= 1; side += 2) {
            double px = x + r * cx * side, pz = z + r * cz * side, ground = top(px, pz);
            b.slab(px, ground - 5, pz, 3, y + high - ground + 6, 3, turn, 0, (qx, qy, qz, depth) -> Math.floorMod(qy, 8) == 0 ? BRASS : depth < 1 && noise(qx / 4.0 + qy / 6.0, qz / 4.0, 653) > 0.4 ? RUST : BRICK);
        }
        b.solid(x - r - 5, y + high, z - r - 5, x + r + 5, y + high + r + 5, z + r + 5, (px, py, pz) -> {
            double u = (px - x) * cx + (pz - z) * cz, w = (pz - z) * cx - (px - x) * cz, d = Math.hypot(u, py - y - high);
            return Math.max(Math.abs(d - r) - 2.4, Math.abs(w) - 2.4);
        }, (px, py, pz, depth) -> {
            double a = Math.atan2(py - y - high, (px - x) * cx + (pz - z) * cz);
            return Math.abs(a - from) < wide + 0.12 * noise(px / 2.0, py / 2.0, 654) ? HeavenCanvas.AIR : Math.abs(Math.sin(a * 9)) < 0.18 ? BRASS : depth < 1 ? ALLOY : BRICK;
        });
        double u = from > 1.57 ? r * 0.4 : -r * 0.4, gy = y + high + 2;
        b.box(Math.floor(x + u * cx), gy + 4, Math.floor(z + u * cz), Math.floor(x + u * cx), y + high + Math.sqrt(r * r - u * u) - 2, Math.floor(z + u * cz), CHAIN);
        gear(b, x + u * cx, gy, z + u * cz, -cz, 0, cx, 3.6, 0.7, RUST);
    }

    /** Un campanario de ladrillo. */
    private void belfry(Brush b, int x, int y, int z, int s) {
        int h = 26 + (int) (12 * rand(s, 5));
        b.box(x - 6, y - 6, z - 6, x + 6, y + 1, z + 6, (px, py, pz, depth) -> depth < 1 ? ALLOY : BRICK);
        b.box(x - 4, y + 2, z - 4, x + 4, y + h, z + 4, (px, py, pz, depth) -> {
            int u = Math.abs(px - x) == 4 ? pz - z : px - x, v = py - y;
            if (depth >= 1) {
                return v == h - 9 && !(px == x && pz == z - 3) || v == h ? ALLOY : HeavenCanvas.AIR;
            }
            boolean corner = Math.abs(px - x) == 4 && Math.abs(pz - z) == 4, open = v > h - 8 && v < h - 2 && Math.abs(u) < 3 || v < 6 && pz == z + 4 && Math.abs(px - x) < 2;
            return open || !corner && v > 8 && v < h - 10 && noise(px / 3.0 + py / 5.0, pz / 3.0, s & 4095) > 0.62 ? HeavenCanvas.AIR : corner ? RUST : v == h - 1 || Math.floorMod(v, 9) == 0 ? BRASS : BRICK;
        });
        b.box(x, y + 2, z - 4, x, y + h - 9, z - 4, BRICK);
        b.box(x, y + 2, z - 3, x, y + h - 9, z - 3, LADDER_S);
        b.set(x, y + h - 1, z, BELL);
        b.solid(x - 5, y + h + 1, z - 5, x + 5, y + h + 11, z + 5, (px, py, pz) -> Math.hypot(px - x, pz - z) - 5.4 + (py - y - h - 1) * 0.52, Brush.plain(RUST));
        b.set(x + 2, y + h - 8, z + 2, CHEST);
        for (int side = -1; side <= 1; side += 2) {
            gear(b, x + 5 * side, y + h - 13, z, 1, 0, 0, 2.6, 0.5, BRASS);
        }
    }

    /** La gran maquina: una caldera altisima con volantes dentados girados uno sobre otro, atada por cuatro columnas. */
    private void engine(Brush b, int x, int y, int z, int s) {
        int h = 66 + (int) (26 * rand(s, 5));
        b.box(x - 27, y - 2, z - 27, x + 27, y + 3, z + 27, (px, py, pz, depth) -> {
            int m = Math.max(Math.abs(px - x), Math.abs(pz - z));
            return py < y + 3 ? m == 27 && Math.floorMod(px + pz, 6) < 1 ? GEAR : BRICK : m >= 26 ? HAZARD : m % 6 == 0 ? ALLOY : TREAD;
        });
        b.pipe(x, z, 5.2, y + 3, y + h, 0, (px, py, pz, depth) -> depth < 1.3 ? py < y + 12 && (Math.abs(px - x) < 2 || Math.abs(pz - z) < 2) && py > y + 5 ? MAGMA : Math.floorMod(py - y, 9) == 0 ? BRASS : RUST : BLACK);
        for (int k = 0; k * 13 + 16 < h; k++) {
            int at = y + 16 + k * 13;
            double r = 17 - 1.6 * k + (k % 2 == 0 ? 2.5 : 0);
            gear(b, x, at, z, 0, 1, 0, r, 1.6, k % 2 == 0 ? BRASS : RUST);
            double a = 0.8 + 1.57 * k, side = 18; // y un piñon que lo mueve, en su columna
            gear(b, x + side * Math.cos(a), at, z + side * Math.sin(a), 0, 1, 0, 4.4, 1.4, ALLOY);
        }
        for (int q = 0; q < 4; q++) {
            double a = q * 1.57 + 0.8, px = x + 18 * Math.cos(a), pz = z + 18 * Math.sin(a);
            b.pipe(px, pz, 1.5, y + 3, y + h - 6, 0, (qx, qy, qz, depth) -> Math.floorMod(qy - y, 10) == 0 ? BRASS : ALLOY);
            b.limb(px, y + h - 6, pz, 1.3, x + 4 * Math.cos(a), y + h - 1, z + 4 * Math.sin(a), 1.3, Brush.plain(ALLOY));
            double c = q * 1.57, tx = x + 13 * Math.cos(c), tz = z + 13 * Math.sin(c); // los caños de vapor
            b.limb(tx, y + 3, tz, 1.4, tx, y + 11, tz, 1.4, Brush.plain(COPPER));
            b.limb(tx, y + 11, tz, 1.4, x + 4 * Math.cos(c), y + 11, z + 4 * Math.sin(c), 1.4, Brush.plain(COPPER));
        }
        b.pipe(x, z, 3.4, y + h, y + h + 14, 1.2, (px, py, pz, depth) -> py > y + h + 11 ? HAZARD : BRICK);
        b.box(x + 10, y + 4, z + 10, x + 10, y + 4, z + 10, CHEST);
    }
}
