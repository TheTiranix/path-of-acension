// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import static com.tcorigenes.tcorigenes.hell.HellShape.clamp;
import static com.tcorigenes.tcorigenes.hell.HellShape.hash;
import static com.tcorigenes.tcorigenes.hell.HellShape.noise;
import static com.tcorigenes.tcorigenes.hell.HellShape.rand;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;

/**
 * Synthetic Wasteland: una maquina del tamaño de un mundo que siguio andando sola. Chatarra en dunas, placas de circuito que se pierden en el horizonte con
 * chips como edificios, fabricas, torres que largan rayos, y grietas donde se ve lo que hay abajo.
 */
public final class SyntheticShape extends Realm {
    public static final SyntheticShape REALM = new SyntheticShape();

    private static final short SCRAP = own("scrap_ground"), RUST = own("rusted_plating"), ALLOY = own("alloy_plating"), HAZARD = own("hazard_plating"), GRATE = own("vent_grate"), BOARD = own("circuit_board");
    private static final short CYAN = own("neon_cyan"), MAGENTA = own("neon_magenta"), AMBER = own("neon_amber"), RACK = own("server_rack"), CORE = own("tesla_core");
    private static final short COIL = own("tesla_coil[axis=y]"), COIL_X = own("tesla_coil[axis=x]"), WIRE = own("wire_sprout[waterlogged=false]"), REBAR = own("rebar[waterlogged=false]");
    private static final short BEDROCK = id("bedrock"), BLACK = id("black_concrete"), GRAY = id("gray_concrete"), IRON = id("iron_block"), COPPER = id("cut_copper"), OXIDE = id("weathered_cut_copper"), CHAIN = id("chain[axis=y]");
    private static final short BARS = id("iron_bars"), GLASS = id("tinted_glass"), LAVA = id("lava"), MAGMA = id("magma_block"), CHEST = id("chest[facing=north]"), GOLD = id("gold_block"), DEEP = id("deepslate"), BURNT = id("blackstone");

    /** Lado de cada placa del suelo. */
    private static final int TILE = 24;

    private SyntheticShape() {
        super(0, 255, "synthetic_wasteland", "synthetic_grid", "synthetic_foundry", "synthetic_storm");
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
        return ease(0.052, 0.024, n);
    }

    @Override
    public double top(double x, double z) {
        double flat = Math.max(grid(x, z), foundry(x, z)), storm = storm(x, z), base = 78 + 7 * noise(x / 380, z / 380, seed + 606);
        double heap = 11 * Math.pow(Math.abs(noise(x / 74, z / 74, seed + 607)), 1.3) + 5 * noise(x / 33, z / 33, 608) + 1.4 * noise(x / 10, z / 10, 609);
        // el suelo armado: placas grandes, cada una a su altura
        int s = hash((int) Math.floor(x / TILE), seed + 610, (int) Math.floor(z / TILE));
        double plate = Math.round(78 + 7 * noise(Math.floor(x / TILE) * TILE / 380, Math.floor(z / TILE) * TILE / 380, seed + 606)) + (rand(s, 1) < 0.16 ? 1 : 0);
        double h = lerp(base + heap * (1 - 0.6 * storm), plate, flat > 0.5 ? 1 : 0);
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

    @Override
    public java.util.List<String> sights() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (int i = -5; i < 5; i++) {
            for (int j = -5; j < 5; j++) {
                int s = hash(i, seed + 631, j), x = (int) ((i + 0.15 + 0.7 * rand(s, 1)) * 230), z = (int) ((j + 0.15 + 0.7 * rand(s, 2)) * 230);
                String what = landmark(x, z, s);
                if (what != null) {
                    out.add(what + " " + x + " " + z);
                }
            }
        }
        return out;
    }

    private static double split(double x, double z) {
        return noise(x / 26, z / 26, 616) + 0.4 * noise(x / 9, z / 9, 617);
    }

    /** Una grieta de luz, siempre del mismo ancho: lejos del cero se mide con la pendiente. */
    private static boolean crack(double x, double z) {
        double n = split(x, z), slope = Math.hypot(split(x + 1, z) - n, split(x, z + 1) - n);
        return Math.abs(n) < 0.75 * slope && slope > 0.018 && noise(x / 40, z / 40, 618) > -0.25;
    }

    // ---------------------------------------------------------------- las pistas del circuito

    private static final int LANE = 12;

    /** Cada cruce de la trama manda una pista hacia un vecino; doblan a 45 grados, como en una placa. Devuelve el color o -1. */
    private static short trace(int x, int z) {
        int i = Math.floorDiv(x, LANE), j = Math.floorDiv(z, LANE);
        for (int a = i - 2; a <= i + 2; a++) {
            for (int b = j - 2; b <= j + 2; b++) {
                int s = hash(a, seed + 620, b);
                if (rand(s, 1) > 0.58) {
                    continue;
                }
                int nx = a * LANE + 6, nz = b * LANE + 6, kind = (int) (4 * rand(s, 2)), dx = x - nx, dz = z - nz;
                short color = noise(a / 7.0, b / 7.0, 621) > 0.35 ? MAGENTA : noise(a / 7.0, b / 7.0, 621) < -0.5 ? AMBER : CYAN;
                double hole = Math.hypot(dx, dz);
                if (hole > 1.2 && hole < 2.5) {
                    return rand(s, 3) < 0.5 ? COPPER : color; // el contacto
                }
                if (hole <= 1.2) {
                    return BLACK;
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
                    skin = fault > 0.97 ? crack(x, z) ? CYAN : BURNT : GRATE;
                } else if (grid) {
                    short trace = trace(x, z);
                    skin = trace >= 0 ? trace : seam ? ALLOY : BOARD;
                } else if (works) {
                    skin = seam ? HAZARD : rust > 0.55 ? RUST : Math.floorMod(x, TILE) % 6 == 3 && rust < -0.7 ? GRATE : ALLOY;
                } else if (storm) {
                    skin = crack(x, z) ? CYAN : rust > 0.3 ? BURNT : rust < -0.55 ? DEEP : SCRAP;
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
                        block = floor == 0 ? ALLOY : fault > 0.02 && floor == 4 && (story & 1) == 0 ? (story & 2) == 0 ? CYAN : MAGENTA : (q & 7) < 3 ? RACK : (q & 7) < 5 ? RUST : (q & 7) == 5 ? GRATE : BLACK;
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
        chips(b);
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

    // ---------------------------------------------------------------- lo que hay sobre las placas

    private static final int CHIP = 48;

    /** Los componentes de la placa, del tamaño de edificios: uno por cada dos por dos placas. */
    private void chips(Brush b) {
        for (int i = Math.floorDiv(b.c.x0 - 24, CHIP); i <= Math.floorDiv(b.c.x0 + 40, CHIP); i++) {
            for (int j = Math.floorDiv(b.c.z0 - 24, CHIP); j <= Math.floorDiv(b.c.z0 + 40, CHIP); j++) {
                int s = hash(i, seed + 634, j), x = i * CHIP + CHIP / 2, z = j * CHIP + CHIP / 2;
                double pick = rand(s, 3);
                if (pick > 0.60 || grid(x, z) < 0.8 || fault(x + 20, z) + fault(x - 20, z) + fault(x, z + 20) + fault(x, z - 20) + fault(x, z) > 0) {
                    continue;
                }
                boolean taken = false; // ahi hay un nucleo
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
                    chip(b, x, y, z, s);
                } else if (pick < 0.44) {
                    for (int k = 0; k < 3; k++) { // condensadores
                        double a = k * 2.094 + rand(s, 4), px = x + 11 * Math.cos(a), pz = z + 11 * Math.sin(a), r = 4 + 3 * rand(s, 10 + k), h = 12 + 26 * rand(s, 20 + k);
                        short band = rand(s, 30 + k) < 0.5 ? CYAN : MAGENTA;
                        b.pipe(px, pz, r + 1, y + 1, y + 2, 0, Brush.plain(BLACK));
                        b.pipe(px, pz, r, y + 3, y + h, 0, (qx, qy, qz, depth) -> {
                            double t = Math.atan2(qz - pz, qx - px);
                            return qy == (int) (y + h) ? Math.abs(qx - px) < 0.8 || Math.abs(qz - pz) < 0.8 ? BLACK : IRON : Math.cos(t - 0.6) > 0.86 ? IRON : qy > y + h - 3 ? band : GRAY;
                        });
                    }
                } else if (pick < 0.54) { // una resistencia, con sus anillos de colores
                    boolean along = rand(s, 5) < 0.5;
                    double ux = along ? 1 : 0, uz = along ? 0 : 1;
                    b.limb(x - 11 * ux, y + 8, z - 11 * uz, 5.6, x + 11 * ux, y + 8, z + 11 * uz, 5.6, (px, py, pz, depth) -> {
                        int u = Math.floorMod((int) (along ? px - x : pz - z) + 14, 28);
                        return u >= 5 && u < 8 ? AMBER : u >= 11 && u < 14 ? MAGENTA : u >= 17 && u < 19 ? BLACK : u >= 23 && u < 25 ? GOLD : COPPER;
                    });
                    for (int side = -1; side <= 1; side += 2) {
                        b.limb(x + 15 * side * ux, y + 8, z + 15 * side * uz, 1.1, x + 20 * side * ux, y + 8, z + 20 * side * uz, 1.1, Brush.plain(IRON));
                        b.limb(x + 20 * side * ux, y + 8, z + 20 * side * uz, 1.1, x + 20 * side * ux, y, z + 20 * side * uz, 1.1, Brush.plain(IRON));
                    }
                } else { // una bobina acostada
                    b.limb(x - 9, y + 7, z, 5.2, x + 9, y + 7, z, 5.2, (px, py, pz, depth) -> depth > 1.6 ? BLACK : COIL_X);
                    b.box(x - 15, y + 1, z - 4, x - 13, y + 13, z + 4, ALLOY);
                    b.box(x + 13, y + 1, z - 4, x + 15, y + 13, z + 4, ALLOY);
                }
            }
        }
    }

    /** Un chip: caja negra con patas de metal, ventanas de servidores y el numero en neon. */
    private void chip(Brush b, int x, int y, int z, int s) {
        int w = 13 + (int) (5 * rand(s, 4)), d = 13 + (int) (5 * rand(s, 5)), h = 12 + (int) (38 * Math.pow(rand(s, 6), 1.6));
        short light = rand(s, 7) < 0.5 ? CYAN : rand(s, 7) < 0.8 ? MAGENTA : AMBER;
        b.box(x - w, y + 3, z - d, x + w, y + h, z + d, (px, py, pz, depth) -> {
            if (depth >= 1) {
                return py % 8 == y % 8 ? ALLOY : HeavenCanvas.AIR;
            }
            int u = Math.abs(px - x) == w ? pz - z : px - x, edge = Math.abs(px - x) == w ? d : w, v = py - y - 3;
            boolean corner = Math.abs(px - x) == w && Math.abs(pz - z) == d;
            if (py == y + h) {
                return Math.hypot(px - x + w - 4, pz - z + d - 4) < 1.6 ? light : Math.abs(px - x) == w - 2 && Math.abs(pz - z) < d - 1 || Math.abs(pz - z) == d - 2 && Math.abs(px - x) < w - 1 ? GRAY : BLACK;
            }
            return corner ? light : v % 8 >= 2 && v % 8 <= 5 && Math.floorMod(u, 6) < 4 && Math.abs(u) < edge - 1 && (hash(Math.floorDiv(u, 6), v / 8, s) & 3) != 0 ? RACK : v % 8 == 7 && (v / 8) % 2 == 0 ? light : BLACK;
        });
        for (int u = -w + 2; u <= w - 2; u += 4) { // las patas
            for (int side = -1; side <= 1; side += 2) {
                b.box(x + u, y + 4, z + side * (d + 1), x + u + 1, y + 4, z + side * (d + 1), IRON);
                b.box(x + u, y + 1, z + side * (d + 2), x + u + 1, y + 4, z + side * (d + 2), IRON);
                b.box(x + u, y + 1, z + side * (d + 3), x + u + 1, y + 1, z + side * (d + 3), IRON);
            }
        }
        b.box(x - 1, y + 3, z - d - 1, x + 1, y + 6, z - d + 1, HeavenCanvas.AIR);
        b.box(x - 1, y, z - d - 3, x + 1, y + 2, z - d - 1, (px, py, pz, depth) -> py - y <= pz - z + d + 3 ? GRATE : (short) -1);
        if (rand(s, 8) < 0.5) {
            b.box(x, y + h + 1, z, x, y + h + 13, z, BARS);
            b.set(x, y + h + 14, z, light);
        }
        b.box(x + w - 3, y + 4, z + d - 3, x + w - 3, y + 4, z + d - 3, rand(s, 9) < 0.4 ? CHEST : RACK);
    }

    private void junk(Brush b, int x, int z, int s) {
        double pick = rand(s, 3), y = top(x, z), turn = rand(s, 4) * 6.28;
        if (fault(x, z) > 0 || grid(x, z) > 0.3) {
            return;
        }
        if (foundry(x, z) > 0.3) {
            if (pick < 0.30) { // tanques
                double r = 5 + 3 * rand(s, 5), h = 9 + 8 * rand(s, 6);
                b.pipe(x, z, r, y - 1, y + h, 0, (px, py, pz, depth) -> py > y + h - 1.2 ? GRATE : Math.floorMod(py, 5) == 0 ? ALLOY : noise(px / 4.0 + py / 5.0, pz / 4.0, 640) > 0.35 ? RUST : OXIDE);
                b.pipe(x, z, r + 0.6, y + h * 0.5, y + h * 0.5 + 1, 1.2, Brush.plain(AMBER));
            } else if (pick < 0.62) { // caños que salen, corren y vuelven a entrar
                double cx = Math.cos(Math.round(turn / 1.57) * 1.57), cz = Math.sin(Math.round(turn / 1.57) * 1.57), h = 4 + 7 * rand(s, 5), n = 13 + 8 * rand(s, 6);
                for (int k = 0; k < 3; k++) {
                    double ox = x - cz * k * 3.4, oz = z + cx * k * 3.4, up = y + h - k * 1.2;
                    Brush.Paint metal = Brush.plain(k == 0 ? RUST : k == 1 ? COPPER : ALLOY);
                    b.limb(ox - n * cx, y - 2, oz - n * cz, 1.4, ox - n * cx, up, oz - n * cz, 1.4, metal);
                    b.limb(ox - n * cx, up, oz - n * cz, 1.4, ox + n * cx, up, oz + n * cz, 1.4, metal);
                    b.limb(ox + n * cx, up, oz + n * cz, 1.4, ox + n * cx, y - 2, oz + n * cz, 1.4, metal);
                    b.ball(ox, up, oz, 2.1, 2.1, 2.1, Brush.plain(k == 1 ? AMBER : HAZARD));
                }
            }
            return;
        }
        if (pick < 0.24) { // un engranaje que quedo clavado
            double r = 6 + 6 * rand(s, 5), lean = 0.25 + 0.9 * rand(s, 6), cx = Math.cos(turn), cz = Math.sin(turn), nx = cx * Math.cos(lean), ny = Math.sin(lean), nz = cz * Math.cos(lean), cy = y + r * 0.35;
            b.solid(x - r - 3, cy - r - 3, z - r - 3, x + r + 3, cy + r + 3, z + r + 3, (px, py, pz) -> {
                double dx = px - x, dy = py - cy, dz = pz - z, off = dx * nx + dy * ny + dz * nz, ux = -dz * cx + dx * cz, uy = dy * Math.cos(lean) - (dx * cx + dz * cz) * Math.sin(lean), d = Math.hypot(ux, uy), a = Math.atan2(uy, ux);
                double rim = r + (Math.sin(a * Math.round(r * 1.1)) > 0 ? 1.7 : 0), shape = d > r * 0.72 ? d - rim : d < r * 0.26 ? r * 0.1 - d : Math.abs(Math.sin(a * 2)) * d - 1.3;
                return Math.max(Math.abs(off) - 1.25, shape);
            }, (px, py, pz, depth) -> noise(px / 5.0, pz / 5.0 + py / 5.0, 641) > 0.2 ? ALLOY : RUST);
        } else if (pick < 0.46) { // un monton de fierros
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + turn, r = 4 * rand(s, 20 + k), h = 2 + 6 * rand(s, 30 + k);
                b.slab(x + r * Math.cos(a), y - 2, z + r * Math.sin(a), 1 + 2 * rand(s, 40 + k), h, 1 + 2 * rand(s, 50 + k), a, 0.8 * (rand(s, 60 + k) - 0.5), Brush.plain(k % 3 == 0 ? ALLOY : k % 3 == 1 ? RUST : GRATE));
            }
            if (rand(s, 7) < 0.4) {
                b.set(x, y + 2, z, rand(s, 8) < 0.5 ? CYAN : MAGENTA);
            }
        } else if (pick < 0.60) { // un cartel que todavia anda
            double h = 9 + 6 * rand(s, 5), cx = Math.cos(turn), cz = Math.sin(turn);
            b.limb(x - 4 * cx, y - 1, z - 4 * cz, 0.6, x - 4 * cx, y + h, z - 4 * cz, 0.6, Brush.plain(ALLOY));
            b.limb(x + 4 * cx, y - 1, z + 4 * cz, 0.6, x + 4 * cx, y + h, z + 4 * cz, 0.6, Brush.plain(ALLOY));
            short light = rand(s, 6) < 0.5 ? MAGENTA : CYAN;
            b.slab(x, y + h - 3, z, 6, 5.5, 0.8, turn, 0.05, (px, py, pz, depth) -> {
                double u = (px - x) * cx + (pz - z) * cz, v = py - y - h;
                return Math.abs(u) > 5 || v < -2 || v > 1.6 ? ALLOY : (hash((int) Math.round(u), (int) Math.round(v), s) & 3) < 2 ? light : BLACK;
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
                        b.cable(x, y + up - 3, z + side, nx, ny + up - 3, nz + side, 7, BLACK);
                    }
                }
                if (here) {
                    pylon(b, x, y, z);
                }
            }
        }
    }

    private static boolean tower(double x, double z) {
        return grid(x, z) < 0.05 && foundry(x, z) < 0.05 && fault(x, z) == 0 && fault(x + 8, z) + fault(x - 8, z) + fault(x, z + 8) + fault(x, z - 8) == 0;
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
        b.set(x, y + 46, z, AMBER);
    }

    // ---------------------------------------------------------------- lo grande

    private String landmark(int x, int z, int s) {
        double pick = rand(s, 3), near = 0;
        for (int k = 0; k < 8; k++) {
            near += fault(x + 34 * Math.cos(k * 0.785), z + 34 * Math.sin(k * 0.785));
        }
        if (near + fault(x, z) > 0 || grid(x, z) > 0.05 && grid(x, z) < 0.95) {
            return null;
        }
        if (grid(x, z) > 0.5) {
            return pick < 0.3 ? "nucleo" : null;
        }
        if (foundry(x, z) > 0.4) {
            return pick < 0.55 ? "fabrica" : pick < 0.85 ? "torres" : null;
        }
        if (storm(x, z) > 0.3) {
            return pick < 0.72 ? "tesla" : pick < 0.9 ? "cabeza" : null;
        }
        return pick < 0.20 ? "cabeza" : pick < 0.36 ? "tesla" : pick < 0.50 ? "mano" : pick < 0.60 ? "torres" : null;
    }

    private void build(Brush b, String what, int x, int z, int s) {
        double y = top(x, z), turn = rand(s, 4) * 6.28;
        switch (what) {
            case "nucleo" -> nucleus(b, x, (int) Math.round(y), z, s);
            case "fabrica" -> factory(b, x, (int) Math.round(y), z, s);
            case "torres" -> cooling(b, x, y, z, s);
            case "tesla" -> tesla(b, x, y, z, s);
            case "cabeza" -> head(b, x, y, z, s, turn);
            default -> claw(b, x, y, z, s, turn);
        }
    }

    /** Una bobina enorme: base, columna de cobre, el anillo de arriba y la luz. */
    private void tesla(Brush b, int x, double y, int z, int s) {
        double h = 34 + 20 * rand(s, 5), r = 9 + 3 * rand(s, 6);
        b.pipe(x, z, 9, y - 8, y + 2, 0, (px, py, pz, depth) -> depth < 1.2 ? HAZARD : ALLOY);
        b.pipe(x, z, 6, y + 3, y + 6, 0, (px, py, pz, depth) -> depth < 1 ? GRATE : ALLOY);
        b.solid(x - 5, y + 6, z - 5, x + 5, y + h, z + 5, (px, py, pz) -> Math.hypot(px - x, pz - z) - 4.6 + 2.2 * (py - y) / h, (px, py, pz, depth) -> depth < 1.1 ? Math.floorMod(py, 9) == 0 ? CYAN : COIL : BLACK);
        double ty = y + h + 2;
        b.solid(x - r - 3, ty - 4, z - r - 3, x + r + 3, ty + 4, z + r + 3, (px, py, pz) -> Math.hypot(Math.hypot(px - x, pz - z) - r, (py - ty) * 1.1) - 2.7, (px, py, pz, depth) ->
                Math.abs(py - ty) < 0.7 && Math.hypot(px - x, pz - z) > r + 1.6 ? CYAN : (Math.floorMod((int) Math.round(Math.atan2(pz - z, px - x) * 6), 5) == 0) ? COPPER : IRON);
        for (int k = 0; k < 4; k++) {
            double a = k * 1.57 + 0.78;
            b.limb(x + 1.5 * Math.cos(a), ty, z + 1.5 * Math.sin(a), 0.8, x + r * Math.cos(a), ty, z + r * Math.sin(a), 0.8, Brush.plain(ALLOY));
        }
        b.limb(x, ty, z, 1.6, x, ty + 7, z, 1.0, Brush.plain(ALLOY));
        b.ball(x, ty + 9, z, 3.1, 3.1, 3.1, Brush.plain(CORE));
        for (int k = 0; k < 7; k++) { // los postes de alrededor, a donde saltan los rayos
            double a = k * 0.898 + rand(s, 7), d = 23 + 9 * rand(s, 20 + k), px = x + d * Math.cos(a), pz = z + d * Math.sin(a), py = top(px, pz), ph = 6 + 9 * rand(s, 30 + k);
            b.pipe(px, pz, 1.7, py - 3, py + 1, 0, Brush.plain(BLACK));
            b.limb(px, py, pz, 0.6, px, py + ph, pz, 0.6, Brush.plain(COIL));
            b.set(px, py + ph + 1, pz, CORE);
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
                return AMBER;
            }
            if (Math.hypot(v - 0.12 * r, w - 0.40 * r) < 0.34 * r && u > 0.45 * r) {
                return BLACK;
            }
            return depth > 2.5 ? BLACK : line ? BLACK : noise(px / 6.0 + py / 7.0, pz / 6.0, 643) > 0.42 ? RUST : (v < -0.55 * r) ? GRAY : ALLOY;
        });
        for (int side = -1; side <= 1; side += 2) {
            boolean lit = side > 0 || rand(s, 7) < 0.25;
            double u = 0.70 * r, v = 0.12 * r, w = 0.40 * r * side, v1 = v * Math.cos(lean) + w * Math.sin(lean), w1 = w * Math.cos(lean) - v * Math.sin(lean);
            b.ball(x + u * cx - w1 * cz, hy + v1, z + u * cz + w1 * cx, 0.17 * r, 0.17 * r, 0.17 * r, Brush.plain(lit ? MAGENTA : GLASS));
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
            b.set(px, py + 1, pz, k % 2 == 0 ? CYAN : AMBER);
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
        b.ball(x + 4.6 * k * cx, py, z + 4.6 * k * cz, 1.7 * k, 1.7 * k, 1.7 * k, Brush.plain(CYAN));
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
                return broken || Math.abs(Math.sin(a * 6)) > 0.6 && qy > py && qy < py + 6 ? HeavenCanvas.AIR : t > 0.97 ? HAZARD : Math.floorMod(qy, 9) == 0 ? ALLOY : noise(a * 4, qy / 9.0, 645) > 0.45 ? RUST : GRAY;
            });
            b.pipe(px, pz, 13, py - 3, py, 0, (qx, qy, qz, depth) -> depth < 1.5 ? HAZARD : qy < py - 1 ? MAGMA : LAVA);
        }
    }

    /** Una nave con techo de sierra, chimeneas y las cintas todavia prendidas. */
    private void factory(Brush b, int x, int y, int z, int s) {
        int w = 24 + (int) (8 * rand(s, 5)), d = 17, h = 15;
        b.box(x - w - 1, y - 6, z - d - 1, x + w + 1, y, z + d + 1, (px, py, pz, depth) -> depth < 1 ? HAZARD : ALLOY);
        b.box(x - w, y + 1, z - d, x + w, y + h, z + d, (px, py, pz, depth) -> {
            if (depth >= 1) {
                return HeavenCanvas.AIR;
            }
            boolean side = Math.abs(pz - z) == d;
            int u = side ? px - x : pz - z, v = py - y;
            boolean gate = !side && Math.abs(u) < 5 && v < 9, hole = noise(px / 6.0 + py / 7.0, pz / 6.0, s & 4095) > 0.66;
            return gate || hole ? HeavenCanvas.AIR : v == 10 ? AMBER : Math.floorMod(u, 8) == 0 ? ALLOY : v >= 5 && v <= 8 && Math.floorMod(u, 8) > 1 ? GLASS : noise(px / 9.0, pz / 9.0 + py / 6.0, 646) > 0.1 ? RUST : OXIDE;
        });
        for (int px = Math.max(b.c.x0, x - w - 1); px <= Math.min(b.c.x0 + 15, x + w + 1); px++) { // el techo de sierra
            int t = Math.floorMod(px - x + w, 12), up = y + h + 1 + t / 2;
            b.box(px, t == 0 ? y + h + 1 : up, z - d - 1, px, t == 0 ? y + h + 6 : up, z + d + 1, t == 0 ? GLASS : RUST);
            b.box(px, y + h + 1, z - d, px, up, z - d, t == 0 ? ALLOY : OXIDE);
            b.box(px, y + h + 1, z + d, px, up, z + d, t == 0 ? ALLOY : OXIDE);
        }
        for (int k = 0; k < 3; k++) { // chimeneas
            double px = x - w + 7 + k * 9, pz = z + d + 6, top = y + 32 + 16 * rand(s, 20 + k);
            b.pipe(px, pz, 3.4, y - 5, top, 1.3, (qx, qy, qz, depth) -> qy > top - 4 || Math.floorMod(qy, 14) < 2 ? HAZARD : noise(qx / 4.0, qy / 7.0 + qz / 4.0, 647) > 0.2 ? RUST : GRAY);
            b.pipe(px, pz, 2, y - 4, y + 14, 0, (qx, qy, qz, depth) -> qy > y + 12 ? MAGMA : RUST);
            b.limb(px, y + 9, pz, 1.6, px, y + 9, z + d - 2, 1.6, Brush.plain(COPPER));
        }
        for (int row = -1; row <= 1; row += 2) { // las cintas y los hornos
            int side = row;
            b.box(x - w + 3, y + 1, z + 7 * side - 1, x + w - 3, y + 2, z + 7 * side + 1, (px, py, pz, depth) -> py == y + 2 ? Math.floorMod(px, 4) == 0 ? AMBER : BLACK : ALLOY);
            for (int px = x - w + 9; px < x + w - 6; px += 11) {
                b.box(px - 2, y + 1, z + 7 * side - 3, px + 2, y + 8, z + 7 * side + 3, (qx, qy, qz, depth) -> qy > y + 2 && qy < y + 6 && Math.abs(qz - z - 7 * side) < 2 ? HeavenCanvas.AIR : depth < 1 && qy == y + 7 ? HAZARD : RACK);
                b.limb(px, y + 8, z + 7 * side, 0.9, px, y + h, z + 7 * side, 0.9, Brush.plain(COPPER));
            }
        }
        b.box(x, y + 1, z, x, y + 1, z, CHEST);
    }

    /** El procesador central: una torre de anillos sobre las placas, con una columna de luz adentro. */
    private void nucleus(Brush b, int x, int y, int z, int s) {
        int h = 78 + (int) (30 * rand(s, 5));
        b.box(x - 27, y - 2, z - 27, x + 27, y + 3, z + 27, (px, py, pz, depth) -> {
            int m = Math.max(Math.abs(px - x), Math.abs(pz - z));
            return py < y + 3 ? m == 27 && Math.floorMod(px + pz, 4) < 2 ? IRON : BLACK : m == 24 || m == 18 ? CYAN : m % 3 == 0 ? BOARD : BLACK;
        });
        b.pipe(x, z, 3.2, y + 3, y + h, 0, (px, py, pz, depth) -> depth < 1.2 ? GLASS : CORE);
        for (int k = 0; k * 11 + 8 < h; k++) {
            int at = y + 8 + k * 11;
            double r = 17 - 1.1 * k + (k % 2 == 0 ? 2.5 : 0), wall = r;
            short light = k % 3 == 0 ? MAGENTA : CYAN;
            b.pipe(x, z, wall, at, at + 6, 5, (px, py, pz, depth) -> {
                double d = Math.hypot(px - x, pz - z), a = Math.atan2(pz - z, px - x);
                return py == at + 3 && d > wall - 1 ? light : py == at || py == at + 6 ? ALLOY : d > wall - 1 || d < wall - 4 ? (int) Math.floor((a + 4) * wall / 3) % 2 == 0 ? RACK : BLACK : HeavenCanvas.AIR;
            });
            for (int q = 0; q < 4; q++) {
                double a = q * 1.57 + 0.4 * k;
                b.limb(x + 3 * Math.cos(a), at + 3, z + 3 * Math.sin(a), 0.9, x + (wall - 4) * Math.cos(a), at + 3, z + (wall - 4) * Math.sin(a), 0.9, Brush.plain(ALLOY));
            }
        }
        for (int q = 0; q < 4; q++) { // las cuatro columnas que lo atan
            double a = q * 1.57 + 0.785;
            b.limb(x + 24 * Math.cos(a), y, z + 24 * Math.sin(a), 2.2, x + 9 * Math.cos(a), y + h + 4, z + 9 * Math.sin(a), 1.1, (px, py, pz, depth) -> Math.floorMod(py, 10) == 0 ? CYAN : ALLOY);
        }
        b.ball(x, y + h + 7, z, 5, 5, 5, (px, py, pz, depth) -> depth < 1 && Math.floorMod(py, 3) == 0 ? ALLOY : CORE);
        b.box(x + 6, y + 4, z, x + 6, y + 4, z, CHEST);
    }
}
