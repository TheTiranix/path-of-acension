// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.hell.HellShape;

/**
 * Lo que levanto el culto que estuvo en la Luna antes que nadie: seis obras de piedra violeta, gris y negra, la mayor de ciento veinte bloques de lado. Cada una se dibuja en su propio marco (u a lo
 * ancho, v hacia el frente) y se planta mirando para uno de los cuatro lados. Sin clases de Minecraft, como todo lo que dibuja un reino.
 */
final class MoonTemples {
    /** Una por celda, y lo mas lejos que llega una de su centro. */
    static final int CELL = 560, SALT = 370, REACH = 78;
    private static final short BRICKS = Realm.own("occult_bricks"), GLYPH = Realm.own("occult_glyph"), TILES = Realm.own("occult_tiles"), COLUMN = Realm.own("occult_pillar[axis=y]");
    private static final short BLACK = Realm.id("polished_blackstone_bricks"), CRACKED = Realm.id("cracked_polished_blackstone_bricks"), GRAY = Realm.id("stone_bricks"), SMOOTH = Realm.id("polished_andesite");
    private static final short VOID = Realm.id("black_concrete"), TEARS = Realm.id("crying_obsidian"), OBSIDIAN = Realm.id("obsidian"), GEM = Realm.id("amethyst_block"), GLASS = Realm.id("purple_stained_glass");
    private static final short CHAIN = Realm.id("chain[axis=y]"), LANTERN = Realm.id("soul_lantern[hanging=true]"), CANDLES = Realm.id("purple_candle[candles=3,lit=true]"), AIR = HeavenCanvas.AIR;
    private static final String[] SIDES = {"south", "west", "north", "east"};
    /** Escalones y cofres que miran hacia cada lado, en el orden de SIDES. */
    private static final short[] STAIRS = sided("polished_blackstone_brick_stairs[facing=%s]"), CHESTS = sided("chest[facing=%s]");

    private interface Shape {
        double at(double u, double y, double v);
    }

    private interface Skin {
        short at(int u, int y, int v, double depth);
    }

    private final Brush b;
    /** La altura del suelo de cada columna de este chunk. */
    private final int[] tops;
    private final int x, y, z, s, turn, cos, sin;

    private MoonTemples(Brush b, int[] tops, int x, int y, int z, int s) {
        this.b = b;
        this.tops = tops;
        this.x = x;
        this.y = y;
        this.z = z;
        this.s = s;
        turn = s >>> 5 & 3;
        cos = turn == 0 ? 1 : turn == 2 ? -1 : 0;
        sin = turn == 1 ? 1 : turn == 3 ? -1 : 0;
    }

    private static short[] sided(String state) {
        short[] out = new short[4];
        for (int i = 0; i < 4; i++) {
            out[i] = Realm.id(String.format(state, SIDES[i]));
        }
        return out;
    }

    // ---------------------------------------------------------------- donde van

    /** Que obra le toca a ese lugar, o null. */
    static String what(int x, int z, int s) {
        double pick = HellShape.rand(s, 3);
        if (pick > 0.86) {
            return null;
        }
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                double top = MoonShape.REALM.top(x + i * 44, z + j * 44);
                low = Math.min(low, top);
                high = Math.max(high, top);
            }
        }
        double here = MoonShape.REALM.top(x, z);
        if (pick < 0.34 && high - low < 17 && here < 126) {
            return "moon_temple";
        }
        double slope = Math.abs(MoonShape.REALM.top(x + 20, z) - MoonShape.REALM.top(x - 20, z)) + Math.abs(MoonShape.REALM.top(x, z + 20) - MoonShape.REALM.top(x, z - 20));
        if (slope > 22) {
            return null;
        }
        double other = HellShape.rand(s, 9);
        return other < 0.22 && here < 145 ? "moon_idol" : other < 0.44 ? "moon_gate" : other < 0.66 ? "moon_circle" : other < 0.80 ? "moon_obelisk" : "moon_crypt";
    }

    static void build(Brush b, int[] tops, int x, int z, int s) {
        String what = what(x, z, s);
        if (what == null) {
            return;
        }
        MoonTemples t = new MoonTemples(b, tops, x, (int) Math.round(MoonShape.REALM.top(x, z)), z, s);
        switch (what) {
            case "moon_temple" -> t.temple();
            case "moon_idol" -> t.idol();
            case "moon_gate" -> t.gate();
            case "moon_circle" -> t.circle();
            case "moon_obelisk" -> t.obelisks();
            default -> t.crypt();
        }
    }

    // ---------------------------------------------------------------- el marco

    private void solid(double u0, double y0, double v0, double u1, double y1, double v1, Shape shape, Skin skin) {
        double ax = x + u0 * cos - v0 * sin, bx = x + u1 * cos - v1 * sin, az = z + u0 * sin + v0 * cos, bz = z + u1 * sin + v1 * cos;
        b.solid(Math.min(ax, bx), y0, Math.min(az, bz), Math.max(ax, bx), y1, Math.max(az, bz), (px, py, pz) -> shape.at(u(px, pz), py, v(px, pz)),
                (px, py, pz, depth) -> skin.at((int) Math.round(u(px, pz)), py, (int) Math.round(v(px, pz)), depth));
    }

    private double u(double px, double pz) {
        return (px - x) * cos + (pz - z) * sin;
    }

    private double v(double px, double pz) {
        return (pz - z) * cos - (px - x) * sin;
    }

    private void box(double u0, double y0, double v0, double u1, double y1, double v1, Skin skin) {
        solid(u0, y0, v0, u1, y1, v1, (u, py, v) -> 0, skin);
    }

    private void box(double u0, double y0, double v0, double u1, double y1, double v1, short block) {
        box(u0, y0, v0, u1, y1, v1, (u, py, v, depth) -> block);
    }

    private void set(int u, int py, int v, short block) {
        b.set(x + u * cos - v * sin, py, z + u * sin + v * cos, block);
    }

    /** side: 0 mira al frente (+v), 1 a -u, 2 atras, 3 a +u. */
    private short sided(short[] states, int side) {
        return states[side + turn & 3];
    }

    private int ground(int u, int v) {
        int px = x + u * cos - v * sin, pz = z + u * sin + v * cos;
        return tops[(pz & 15) << 4 | px & 15];
    }

    private double chance(int u, int py, int v, int k) {
        return HellShape.rand(HellShape.hash(u * 31 + py, s, v), k);
    }

    /** Piedra violeta con hiladas negras cada ocho, gastada. */
    private short wall(int u, int py, int v) {
        int row = Math.floorMod(py - y, 8);
        double worn = chance(u, py, v, 1);
        return row == 0 ? worn < 0.2 ? CRACKED : BLACK : worn < 0.10 ? GRAY : worn < 0.14 ? CRACKED : BRICKS;
    }

    /** Saca el terreno que quedo por encima del piso. */
    private void clear(int r, int floor) {
        box(-r, floor + 1, -r, r, floor + 40, r, (u, py, v, depth) -> Math.hypot(u, v) < r && py <= ground(u, v) + 4 ? AIR : (short) -1);
    }

    /** Una plataforma octogonal que baja hasta el suelo. */
    private void terrace(double half, int top, Skin floor) {
        solid(-half, top - 34, -half, half, top, half, (u, py, v) -> Math.max(Math.max(Math.abs(u), Math.abs(v)), (Math.abs(u) + Math.abs(v)) * 0.58) - half,
                (u, py, v, depth) -> py < Math.min(ground(u, v), top) - 2 ? -1 : py == top ? depth < 1.5 ? BLACK : floor.at(u, py, v, depth) : py == top - 1 && depth < 1 && Math.floorMod(u + v, 6) < 2 ? GLYPH : wall(u, py, v));
    }

    /** Escalinata al frente: arranca arriba en v0 a la altura top y baja hasta el suelo. */
    private void stairs(int half, int top, int v0) {
        short step = sided(STAIRS, 2); // sube hacia atras
        box(-half - 2, top - 26, v0 + 1, half + 2, top + 3, v0 + 27, (u, py, v, depth) -> {
            int level = top - (v - v0), base = ground(u, v);
            if (level < base - 1 || py < Math.min(base, level) - 2) {
                return -1;
            }
            if (Math.abs(u) > half) {
                return py > level + 2 ? -1 : py == level + 2 ? BLACK : wall(u, py, v);
            }
            return py > level ? AIR : py == level ? step : wall(u, py, v);
        });
    }

    /** Una aguja que se afina, con runas en las caras y una punta de amatista. */
    private void needle(int u0, int v0, int base, int height, double wide) {
        solid(u0 - wide - 1, base - 12, v0 - wide - 1, u0 + wide + 1, base + height, v0 + wide + 1, (u, py, v) -> {
            double t = Math.max(0, (py - base) / height), half = py < base + 2 ? wide + 1 : wide * (1 - 0.6 * t) * Math.min(1, (1 - t) * 9);
            return Math.max(Math.abs(u - u0), Math.abs(v - v0)) - half;
        }, (u, py, v, depth) -> py < ground(u, v) - 2 ? -1 : py > base + height * 0.9 ? GEM : py > base + 3 && (u == u0 || v == v0) && Math.floorMod(py, 5) < 3 ? GLYPH : py < base + 2 ? SMOOTH : (py - base) % 9 == 0 ? BLACK : GRAY);
    }

    /** Un encapuchado de piedra, de pie. */
    private void acolyte(int u0, int base, int v0, int side) {
        double du = side == 1 ? -1 : side == 3 ? 1 : 0, dv = side == 0 ? 1 : side == 2 ? -1 : 0;
        box(u0 - 1, base, v0 - 1, u0 + 1, base, v0 + 1, BLACK);
        solid(u0 - 2, base + 1, v0 - 2, u0 + 2, base + 8, v0 + 2, (u, py, v) -> Math.hypot(u - u0, v - v0) - (py < base + 6 ? 1.75 - 0.14 * (py - base) : py < base + 8 ? 1.3 : 0.6),
                (u, py, v, depth) -> py == base + 6 && (u - u0) * du + (v - v0) * dv > 0.5 ? VOID : py == base + 4 && (u - u0) * du + (v - v0) * dv > 0.5 && (u == u0 || v == v0) ? GLYPH : py > base + 5 ? BRICKS : GRAY);
    }

    private void chest(int u, int py, int v, int side) {
        set(u, py - 1, v, SMOOTH);
        set(u, py, v, sided(CHESTS, side));
    }

    private void lamp(int u, int from, int to, int v) {
        for (int py = to + 1; py <= from; py++) {
            set(u, py, v, CHAIN);
        }
        set(u, to, v, LANTERN);
    }

    /** El dibujo del piso: aros y una estrella de siete puntas de radio r. */
    private short ritual(int u, int v, double r) {
        double d = Math.hypot(u, v);
        if (Math.abs(d - r) < 0.7 || Math.abs(d - r * 0.42) < 0.6) {
            return GLYPH;
        }
        if (Math.abs(d - r - 2) < 0.6) {
            return GEM;
        }
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7, c = (i + 3) * Math.PI * 2 / 7, au = r * Math.sin(a), av = r * Math.cos(a), bu = r * Math.sin(c) - au, bv = r * Math.cos(c) - av;
            double t = HellShape.clamp(((u - au) * bu + (v - av) * bv) / (bu * bu + bv * bv), 0, 1);
            if (Math.hypot(u - au - bu * t, v - av - bv * t) < 0.62) {
                return GLYPH;
            }
        }
        return d < r + 3 ? OBSIDIAN : TILES;
    }

    // ---------------------------------------------------------------- el gran templo

    private void temple() {
        int f = y + 9; // el piso
        clear(70, y);
        for (int k = 0; k < 3; k++) {
            terrace(60 - 6 * k, y + 3 + 3 * k, (u, py, v, depth) -> TILES);
        }
        stairs(8, f, 48);
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                needle(56 * i, 32 * j, y + 4, 27, 2.4);
                needle(32 * i, 56 * j, y + 4, 27, 2.4);
                needle(14 * i, 51 * j, y + 7, 15, 1.4);
            }
        }
        // la columnata
        for (int i = -4; i <= 4; i++) {
            for (int side = -1; side <= 1; side += 2) {
                pillar(i * 10, side * 40, f, 24, 2.2, i == 0 && side > 0);
                pillar(side * 40, i * 10, f, 24, 2.2, false);
            }
        }
        solid(-43, f + 25, -43, 43, f + 28, 43, (u, py, v) -> Math.abs(Math.max(Math.abs(u), Math.abs(v)) - 40) - 3, (u, py, v, depth) -> py == f + 26 && depth < 1 && Math.floorMod(u + v, 5) < 2 ? GLYPH : py == f + 28 ? BLACK : wall(u, py, v));
        // el techo: una piramide escalonada, hueca
        solid(-45, f + 29, -45, 45, f + 57, 45, (u, py, v) -> Math.max(Math.abs(u), Math.abs(v)) - (45 - 4 * Math.floorDiv((int) py - f - 29, 3)), (u, py, v, depth) -> {
            double inner = Math.min(27, 45 - 4 * Math.floorDiv(py - f - 29, 3) - 5);
            int r = Math.max(Math.abs(u), Math.abs(v)), row = Math.floorMod(py - f - 29, 3);
            return r < inner ? AIR : r <= 30 && py < f + 31 && r > 27 ? wall(u, py, v) : row == 2 && depth < 1 ? BLACK : row == 1 && depth < 1 && Math.floorMod(u + v, 7) == 0 ? GLYPH : row == 0 ? GRAY : wall(u, py, v);
        });
        // la nave
        solid(-31, f + 1, -31, 31, f + 28, 31, (u, py, v) -> Math.max(Math.abs(u), Math.abs(v)) - 30, (u, py, v, depth) -> {
            int r = Math.max(Math.abs(u), Math.abs(v)), up = py - f;
            if (r <= 27) {
                return AIR;
            }
            double arch = up <= 10 ? 5.5 : 5.5 * Math.sqrt(Math.max(0, 1 - (up - 10) / 9.0));
            if (v > 0 && Math.abs(u) < arch && Math.abs(v) >= Math.abs(u)) {
                return AIR;
            }
            if (v > 0 && v == r && Math.abs(u) < arch + 1.6 && up < 21) {
                return Math.floorMod(up, 3) == 0 ? GLYPH : BLACK;
            }
            boolean back = v < 0 && v == -r && Math.abs(u) <= 3 && up > 9 && up < 27 - Math.abs(u) * 2, side = Math.abs(u) == r && (Math.abs(v) <= 1 || Math.abs(Math.abs(v) - 14) <= 1) && up > 7 && up < 22 - Math.abs(v) % 14 % 12;
            return back || side ? r == 29 ? GLASS : AIR : r == 30 && (Math.abs(Math.min(Math.abs(u), Math.abs(v))) + 5) % 10 == 0 ? COLUMN : wall(u, py, v);
        });
        box(-30, f, -30, 30, f, 30, (u, py, v, depth) -> ritual(u, v, 21));
        for (int k = 0; k < 3; k++) { // el altar
            int top = f + 1 + k;
            double r = 8 - 2 * k;
            solid(-r, top, -r, r, top, r, (u, py, v) -> Math.hypot(u, v) - r - 0.3, (u, py, v, depth) -> depth < 1.1 ? BLACK : TILES);
        }
        box(-2, f + 4, -1, 2, f + 4, 1, (u, py, v, depth) -> Math.abs(u) == 2 ? OBSIDIAN : TEARS);
        solid(-5, f + 8, -5, 5, f + 20, 5, (u, py, v) -> (Math.abs(u) + Math.abs(v)) + Math.abs(py - f - 14) * 0.72 - 4.3, (u, py, v, depth) -> depth > 2.4 ? GLYPH : (u + py + v) % 3 == 0 ? GLASS : GEM);
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            set((int) Math.round(11 * Math.sin(a)), f + 1, (int) Math.round(11 * Math.cos(a)), CANDLES);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                pillar(side * 17, -21 + 14 * i, f, 33, 1.5, false);
            }
            for (int i = -1; i <= 1; i++) {
                acolyte(side * 25, f + 1, i * 7 + (i == 0 ? 0 : i * 1), side < 0 ? 3 : 1);
            }
            lamp(side * 9, f + 38, f + 13, 9);
            lamp(side * 9, f + 38, f + 13, -9);
            chest(side * 24, f + 2, -24, 0);
            chest(side * 24, f + 2, 24, 2);
            chest(side * 4, f + 2, -25, 0);
        }
        eclipse(f + 57);
    }

    private void pillar(int u0, int v0, int f, int height, double r, boolean skip) {
        if (skip) {
            return;
        }
        solid(u0 - 4, f + 1, v0 - 4, u0 + 4, f + height, v0 + 4, (u, py, v) -> py < f + 3 || py > f + height - 2 ? Math.max(Math.abs(u - u0), Math.abs(v - v0)) - r - 0.9 : Math.hypot(u - u0, v - v0) - r,
                (u, py, v, depth) -> py < f + 3 || py > f + height - 2 ? BLACK : py == f + 7 || py == f + height - 6 ? GLYPH : COLUMN);
    }

    /** Arriba de todo: un sol negro adentro de un aro, sostenido por dos cuernos. */
    private void eclipse(int base) {
        double c = base + 13;
        solid(-15, base - 1, -3, 15, base + 28, 3, (u, py, v) -> Math.hypot(Math.hypot(u, py - c) - 11.5, v) - 1.7, (u, py, v, depth) -> depth < 0.8 && Math.floorMod((int) (Math.atan2(u, py - c) * 8), 4) == 0 ? GLYPH : OBSIDIAN);
        solid(-6, c - 6, -6, 6, c + 6, 6, (u, py, v) -> Math.sqrt(u * u + (py - c) * (py - c) + v * v) - 5.4, (u, py, v, depth) -> chance(u, py, v, 2) < 0.12 ? TEARS : VOID);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 26; i++) { // los cuernos, de a pedacitos
                double t = i / 25.0, a = -0.25 + 2.3 * t, r = 14.5 + 3.0 * t;
                double hu = side * r * Math.sin(a), hy = c - r * Math.cos(a), wide = 2.3 * (1 - 0.75 * t);
                solid(hu - 3, hy - 3, -3, hu + 3, hy + 3, 3, (u, py, v) -> Math.sqrt((u - hu) * (u - hu) + (py - hy) * (py - hy) + v * v) - wide, (u, py, v, depth) -> t > 0.8 ? GEM : GRAY);
            }
        }
    }

    // ---------------------------------------------------------------- el idolo

    private void idol() {
        int f = y + 4;
        clear(24, y);
        terrace(21, y + 2, (u, py, v, depth) -> TILES);
        terrace(17, f, (u, py, v, depth) -> depth < 3 ? TILES : OBSIDIAN);
        stairs(3, f, 17);
        // la tunica
        solid(-16, f + 1, -16, 16, f + 47, 16, (u, py, v) -> {
            double t = (py - f) / 46.0, a = Math.atan2(u, v), fold = Math.cos(a * 11 + 0.6 * Math.sin(py * 0.13));
            return Math.hypot(u, v * 1.12) - HellShape.clamp(14 - 8.2 * Math.pow(t, 0.75) + (t > 0.72 ? (t - 0.72) * 14 : 0), 2, 15) * (1 + 0.055 * fold * (1 - t));
        }, (u, py, v, depth) -> {
            int up = py - f;
            double a = Math.atan2(u, v), fold = Math.cos(a * 11 + 0.6 * Math.sin(py * 0.13));
            boolean room = Math.hypot(u, v) < 8 && up <= 9 - Math.hypot(u, v) * 0.35, door = v > 0 && Math.abs(u) <= 2 && up <= 6 - Math.abs(u);
            if (room || door) {
                return AIR;
            }
            return up == 3 || up == 5 ? BLACK : up == 4 && Math.floorMod((int) (a * 12), 3) == 0 ? GLYPH : Math.abs(u) <= 1 && v > 0 && up > 14 && up < 40 && depth < 1.5 ? up % 6 < 3 ? GEM : BLACK : fold < -0.35 ? BLACK : fold > 0.6 ? BRICKS : GRAY;
        });
        // la capucha, y adentro nada
        solid(-10, f + 42, -11, 10, f + 68, 10, (u, py, v) -> {
            double h = py - f - 54, peak = Math.max(0, h) * 0.32;
            return (Math.sqrt(u * u / 72.0 + h * h / 150.0 + (v + peak) * (v + peak) / 78.0) - 1) * 8;
        }, (u, py, v, depth) -> {
            double h = py - f - 52, hollow = Math.sqrt(u * u / 26.0 + h * h / 62.0);
            if (v > 0 && hollow < 1) {
                boolean eye = v <= 2 && (u == 0 && h > 3 && h < 6 || Math.abs(u) == 2 && h > -1 && h < 2);
                return v > 2 ? AIR : eye ? GLYPH : VOID;
            }
            return v > 0 && hollow < 1.25 ? BLACK : Math.cos(Math.atan2(u, v) * 9) > 0.5 ? BRICKS : GRAY;
        });
        // los brazos adelante, sosteniendo algo
        for (int side = -1; side <= 1; side += 2) {
            limb(side * 8, f + 42, 0, 4.2, side * 13, f + 29, 6, 4.4, side);
            limb(side * 13, f + 29, 6, 4.4, side * 5, f + 30, 15, 3.0, side);
            limb(side * 5, f + 30, 15, 1.7, side * 3, f + 30, 18, 1.2, 0);
            acolyte(side * 12, f + 1, 15, 0);
            chest(side * 5, f + 2, -4, 0);
        }
        solid(-5, f + 27, 13, 5, f + 38, 24, (u, py, v) -> Math.sqrt(u * u + (py - f - 33) * (py - f - 33) + (v - 18) * (v - 18)) - 4.4, (u, py, v, depth) -> depth > 2.2 ? GLYPH : chance(u, py, v, 4) < 0.3 ? GEM : GLASS);
        box(-1, f + 1, -6, 1, f + 1, -5, TEARS);
        lamp(0, f + 9, f + 7, 0);
    }

    private void limb(double au, double ay, double av, double ra, double bu, double by, double bv, double rb, int sleeve) {
        double r = Math.max(ra, rb), du = bu - au, dy = by - ay, dv = bv - av, l = du * du + dy * dy + dv * dv;
        solid(Math.min(au, bu) - r, Math.min(ay, by) - r, Math.min(av, bv) - r, Math.max(au, bu) + r, Math.max(ay, by) + r, Math.max(av, bv) + r, (u, py, v) -> {
            double t = HellShape.clamp(((u - au) * du + (py - ay) * dy + (v - av) * dv) / l, 0, 1);
            return Math.sqrt(Brush.sq(u - au - du * t) + Brush.sq(py - ay - dy * t) + Brush.sq(v - av - dv * t)) - ra - (rb - ra) * t;
        }, (u, py, v, depth) -> sleeve == 0 ? SMOOTH : Math.floorMod(u + py + v, 5) == 0 ? BLACK : Math.floorMod(u - py, 7) < 3 ? BRICKS : GRAY);
    }

    // ---------------------------------------------------------------- las otras cuatro

    /** Un portal enorme, roto y medio enterrado, con lo que quedo del velo. */
    private void gate() {
        clear(26, y);
        solid(-20, y - 8, -9, 20, y + 1, 9, (u, py, v) -> Math.max(Math.abs(u) - 20, Math.abs(v) - 9), (u, py, v, depth) -> py < Math.min(ground(u, v), y) - 2 ? -1 : py == y + 1 ? depth < 1 ? BLACK : TILES : wall(u, py, v));
        double c = y + 16, from = 0.5 + 1.2 * HellShape.rand(s, 7), side = HellShape.rand(s, 8) < 0.5 ? -1 : 1;
        solid(-29, y - 12, -4, 29, y + 45, 4, (u, py, v) -> Math.max(Math.abs(Math.hypot(u, py - c) - 24) - 3.4, Math.abs(v) - 2.9), (u, py, v, depth) -> {
            double a = Math.atan2(u * side, py - c), gap = Math.abs(a - from) - 0.3 - 0.12 * HellShape.noise(u / 3.0 + v, py / 3.0, 371);
            int part = Math.floorMod((int) Math.floor(Math.atan2(u, py - c) * 9), 4);
            return gap < 0 ? -1 : depth < 0.95 && Math.abs(v) >= 2 && part == 0 ? GLYPH : part == 2 ? BLACK : wall(u, py, v);
        });
        solid(-21, y + 2, 0, 21, y + 37, 0, (u, py, v) -> Math.hypot(u, py - c) - 20.4, (u, py, v, depth) -> {
            double veil = HellShape.noise(u / 6.0, py / 6.0, s & 4095) + 0.5 * HellShape.noise(u / 2.4, py / 2.4, s & 1023) - (20.4 - depth) * 0.012;
            return veil > 0.18 ? veil > 0.62 ? GEM : GLASS : (short) -1;
        });
        for (int i = -1; i <= 1; i += 2) {
            needle(i * 26, 12, y + 1, 19, 2);
            needle(i * 17, 15, y + 1, 10, 1.3);
            acolyte(i * 7, y + 2, 7, 0);
            double fell = side * 24 + i * 5;
            solid(fell - 4, y - 3, 8, fell + 4, y + 5, 20, (u, py, v) -> Math.sqrt(Brush.sq(u - fell) + Brush.sq(py - y - 1) + Brush.sq((v - 14) * 0.7)) - 2.9, (u, py, v, depth) -> wall(u, py, v)); // los pedazos que cayeron
        }
        chest(0, y + 3, -6, 0);
    }

    /** Nueve piedras paradas alrededor de un dibujo. */
    private void circle() {
        clear(27, y);
        solid(-25, y - 6, -25, 25, y, 25, (u, py, v) -> Math.hypot(u, v) - 24.5, (u, py, v, depth) -> py < Math.min(ground(u, v), y) - 2 ? -1 : py == y ? depth < 1.2 ? BLACK : ritual(u, v, 17) : wall(u, py, v));
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9, high = 9 + 8 * HellShape.rand(s, 40 + i), lean = 0.22 * (HellShape.rand(s, 50 + i) - 0.4);
            if (HellShape.rand(s, 60 + i) < 0.14) {
                continue; // esa ya se cayo
            }
            double cu = 21 * Math.sin(a), cv = 21 * Math.cos(a);
            solid(cu - 6, y + 1, cv - 6, cu + 6, y + high, cv + 6, (u, py, v) -> {
                double out = (u - cu) * Math.sin(a) + (v - cv) * Math.cos(a) + (py - y) * lean, wide = (u - cu) * Math.cos(a) - (v - cv) * Math.sin(a), t = (py - y) / high;
                return Math.max(Math.abs(out) - 1.2, Math.abs(wide) - 2.7 * (1 - 0.35 * t * t));
            }, (u, py, v, depth) -> Math.floorMod(py - y, 6) == 3 && (u + v & 1) == 0 ? GLYPH : (int) (py * 0.5 + u + v) % 5 == 0 ? BLACK : BRICKS);
        }
        for (int k = 0; k < 2; k++) {
            double r = 5 - 2 * k;
            int top = y + 1 + k;
            solid(-r, top, -r, r, top, r, (u, py, v) -> Math.hypot(u, v) - r - 0.3, (u, py, v, depth) -> depth < 1.1 ? BLACK : TILES);
        }
        box(-1, y + 3, 0, 1, y + 3, 0, TEARS);
        chest(0, y + 3, -2, 2);
        for (int i = 0; i < 7; i++) {
            set((int) Math.round(8 * Math.sin(i * Math.PI * 2 / 7)), y + 1, (int) Math.round(8 * Math.cos(i * Math.PI * 2 / 7)), CANDLES);
        }
    }

    /** Un obelisco de cincuenta bloques, encadenado a cuatro mas chicos. */
    private void obelisks() {
        clear(26, y);
        terrace(13, y + 3, (u, py, v, depth) -> TILES);
        stairs(3, y + 3, 13);
        needle(0, 0, y + 4, 52, 4.6);
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                needle(i * 19, j * 19, y + 1, 21, 2);
                double ax = x + (i * 19) * cos - (j * 19) * sin, az = z + (i * 19) * sin + (j * 19) * cos;
                b.cable(x, y + 34, z, ax, y + 20, az, 4, CHAIN);
            }
        }
        box(-1, y + 4, 6, 1, y + 6, 6, (u, py, v, depth) -> u == 0 && py < y + 6 ? AIR : (short) -1);
        chest(-7, y + 5, 7, 0);
    }

    /** Un mausoleo, y lo que hay abajo. */
    private void crypt() {
        clear(16, y);
        terrace(11, y + 1, (u, py, v, depth) -> TILES);
        solid(-7, y + 2, -8, 7, y + 15, 8, (u, py, v) -> py <= y + 9 ? Math.max(Math.abs(u) - 6, Math.abs(v) - 8) : Math.max(Math.abs(u) + (py - y - 9) * 1.15 - 7.3, Math.abs(v) - 8.6), (u, py, v, depth) -> {
            boolean inside = Math.abs(u) < 5 && Math.abs(v) < 7 && py < y + 10 - Math.max(0, Math.abs(u) - 2), door = v > 0 && Math.abs(u) <= 1 && py < y + 6;
            return inside || door ? AIR : py > y + 9 ? depth < 1 ? BLACK : GRAY : (Math.abs(u) == 6 || Math.abs(v) == 8) && Math.floorMod(u + v, 4) == 0 ? COLUMN : v > 0 && Math.abs(u) == 2 && py < y + 7 ? GLYPH : wall(u, py, v);
        });
        needle(-10, 9, y + 2, 11, 1.4);
        needle(10, 9, y + 2, 11, 1.4);
        // la escalera baja hacia atras; el pasillo y la sala, con paredes propias
        int deep = y - 13;
        box(-3, deep - 1, -20, 3, y + 1, 5, (u, py, v, depth) -> {
            int level = y + 1 - (4 - v); // un escalon por bloque desde v = 4
            boolean way = Math.abs(u) <= 1 && v <= 4 && v >= -10;
            return way && py > level && py <= level + 5 ? AIR : way && py == level ? sided(STAIRS, 0) : v < 3 && v >= -10 && py < y + 1 && py <= level + 7 && py >= level - 1 ? wall(u, py, v) : (short) -1;
        });
        box(-10, deep - 1, -46, 10, deep + 9, -10, (u, py, v, depth) -> {
            boolean hall = Math.abs(u) <= 3 && py >= deep + 1 && py <= deep + 6 && v <= -10 && v >= -45, niche = Math.abs(u) <= 8 && Math.floorMod(-v, 8) < 5 && Math.floorMod(-v, 8) > 0 && v < -14 && v > -38 && py >= deep + 1 && py <= deep + 4;
            boolean room = Math.abs(u) <= 8 && v <= -37 && v >= -45 && py >= deep + 1 && py <= deep + 7;
            return hall || niche || room ? AIR : py == deep ? Math.abs(u) <= 1 ? OBSIDIAN : TILES : py == deep + 3 && Math.floorMod(-v, 8) == 6 && Math.abs(u) == 4 ? GLYPH : wall(u, py, v);
        });
        for (int i = 0; i < 3; i++) {
            for (int side = -1; side <= 1; side += 2) {
                int v0 = -18 - 8 * i;
                box(side * 6 - 1, deep + 1, v0 - 1, side * 6 + 1, deep + 1, v0, SMOOTH);
                box(side * 6 - 1, deep + 2, v0 - 1, side * 6 + 1, deep + 2, v0, HellShape.rand(s, 70 + i * 2 + side) < 0.3 ? AIR : BLACK);
            }
            lamp(0, deep + 6, deep + 5, -14 - 8 * i);
        }
        box(-1, deep + 1, -44, 1, deep + 1, -43, TEARS);
        chest(-6, deep + 2, -44, 0);
        chest(6, deep + 2, -44, 0);
        acolyte(-3, deep + 1, -43, 0);
        acolyte(3, deep + 1, -43, 0);
    }
}
