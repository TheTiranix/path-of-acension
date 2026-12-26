// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.heaven.Sight;
import java.util.List;
import static com.tcorigenes.tcorigenes.hell.HellShape.clamp;
import static com.tcorigenes.tcorigenes.hell.HellShape.hash;
import static com.tcorigenes.tcorigenes.hell.HellShape.noise;
import static com.tcorigenes.tcorigenes.hell.HellShape.rand;

/**
 * Tidal Ossuary: un mar negro sobre los huesos de lo que vivia antes. Fosas sin fondo, arrecifes que alumbran, una ciudad con los angulos mal hechos, y muy de
 * vez en cuando una isla muerta. La unica luz es la de lo que esta vivo.
 */
public final class TidalShape extends Realm {
    public static final TidalShape REALM = new TidalShape();
    /** El mundo termina en 591: el agua llega casi arriba de todo y el fondo comun queda a quinientos bloques. */
    private static final int SEA = 570;

    private static final short STONE = own("abyssal_stone"), SILT = own("abyssal_silt"), BRICKS = own("cyclopean_bricks"), GLYPH = own("cyclopean_glyph"), LUMEN = own("lumen_coral"), GLOOM = own("gloom_coral");
    private static final short BONE = own("leviathan_bone[axis=y]"), BONE_X = own("leviathan_bone[axis=x]"), BONE_Z = own("leviathan_bone[axis=z]");
    private static final short FAN = own("lumen_fan[waterlogged=true]"), LURE = own("lure_stalk[waterlogged=true]"), WORMS = own("tube_worms[waterlogged=true]"), THORN = own("salt_thorn[waterlogged=false]");
    private static final short KELP = own("abyss_kelp[tip=false,waterlogged=true]"), KELP_TIP = own("abyss_kelp[tip=true,waterlogged=true]");
    private static final short WATER = id("water"), BLACKSTONE = id("blackstone"), SCULK = id("sculk"), FLESH = own("abyssal_flesh"), MAGMA = id("magma_block");
    private static final short BEDROCK = id("bedrock"), BLACK = id("black_concrete"), OBSIDIAN = id("obsidian"), TRUNK = id("polished_basalt[axis=y]"), LANTERN = id("soul_lantern[hanging=false]");
    private static final short CHEST = id("chest[facing=north]"), SPAR = id("stripped_warped_hyphae[axis=y]"), PLANK = id("warped_planks");

    private TidalShape() {
        super(0, 591, 240, 430, "tidal_ossuary", "tidal_reef", "tidal_trench", "tidal_city");
    }

    @Override
    public int sea() {
        return SEA;
    }

    // ---------------------------------------------------------------- el fondo

    private static double trench(double x, double z) {
        double n = Math.abs(noise(x / 460, z / 460, seed + 401) + 0.28 * noise(x / 130, z / 130, seed + 402));
        return ease(0.115, 0.045, n);
    }

    private static double reef(double x, double z) {
        return ease(0.20, 0.38, field(x, z, 340, 403)) * (1 - trench(x, z));
    }

    /** Donde esta la ciudad de esa celda, o null si no hay. */
    private static int[] city(int i, int j) {
        int s = hash(i, seed + 404, j);
        return rand(s, 3) > 0.45 ? null : new int[] {(int) ((i + 0.25 + 0.5 * rand(s, 1)) * 1150), (int) ((j + 0.25 + 0.5 * rand(s, 2)) * 1150), s};
    }

    private static final double CITY = 128;

    /** 1 adentro de la ciudad mas cercana, 0 lejos. */
    private static double town(double x, double z) {
        int[] c = city((int) Math.floor(x / 1150), (int) Math.floor(z / 1150));
        return c == null ? 0 : ease(CITY + 40, CITY - 10, Math.hypot(x - c[0], z - c[1]));
    }

    /** Una isla muerta cada tanto: {x, z, radio, semilla}. */
    private static double[] isle(int i, int j) {
        int s = hash(i, seed + 405, j);
        return rand(s, 3) > 0.34 ? null : new double[] {(i + 0.3 + 0.4 * rand(s, 1)) * 560, (j + 0.3 + 0.4 * rand(s, 2)) * 560, 20 + 34 * rand(s, 4) * rand(s, 5), s};
    }

    @Override
    public double top(double x, double z) {
        double trench = trench(x, z);
        double h = 70 + 15 * noise(x / 210, z / 210, seed + 406) + 7 * noise(x / 66, z / 66, seed + 407) + 2.2 * noise(x / 19, z / 19, seed + 408) + 0.8 * noise(x / 7, z / 7, 409);
        double crag = ease(0.42, 0.95, field(x, z, 260, 410));
        h += crag * (22 + 26 * Math.abs(noise(x / 27, z / 27, 411)));
        double town = town(x, z);
        h = lerp(h, 58 + 1.5 * noise(x / 40, z / 40, 412), town);
        // la fosa baja en escalones
        double floor = 11 + 5 * noise(x / 44, z / 44, 413) + 2 * noise(x / 13, z / 13, 414), step = Math.floor(trench * 5) / 5, in = trench * 5 - Math.floor(trench * 5);
        h = lerp(h, floor, clamp(lerp(trench, step + Math.pow(in, 4) / 5, 0.75), 0, 1));
        double[] isle = isle((int) Math.floor(x / 560), (int) Math.floor(z / 560));
        if (isle != null) {
            double a = Math.atan2(z - isle[1], x - isle[0]), r = isle[2] * (1 + 0.28 * noise(Math.cos(a) * 1.7 + 5, Math.sin(a) * 1.7 + 5, (int) isle[3] & 4095));
            double t = Math.hypot(x - isle[0], z - isle[1]) / r;
            if (t < 4) {
                double land = SEA + 1.5 + 2.2 * Math.max(0, 1 - t) + 1.2 * noise(x / 15, z / 15, 415) * ease(1.1, 0.7, t); // apenas asoman
                double slope = t < 1 ? land : SEA + 1.5 - (SEA - 40) * (1 - Math.exp(-(t - 1) * 1.55)) + 5 * noise(x / 12, z / 12, 416) * Math.min(1, t - 1);
                h = Math.max(h, slope);
            }
        }
        return h;
    }

    @Override
    public List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = super.sights(x, z, reach);
        for (int i = Math.floorDiv(x - reach, 1150); i <= Math.floorDiv(x + reach, 1150); i++) {
            for (int j = Math.floorDiv(z - reach, 1150); j <= Math.floorDiv(z + reach, 1150); j++) {
                int[] city = city(i, j);
                if (city != null) {
                    out.add(new Sight("tidal_city", city[0], city[1]));
                }
            }
        }
        for (int i = Math.floorDiv(x - reach, 560); i <= Math.floorDiv(x + reach, 560); i++) {
            for (int j = Math.floorDiv(z - reach, 560); j <= Math.floorDiv(z + reach, 560); j++) {
                double[] isle = isle(i, j);
                if (isle != null) {
                    out.add(new Sight("tidal_isle", (int) isle[0], (int) isle[1]));
                }
            }
        }
        return out;
    }

    @Override
    public int biome(int x, int y, int z) {
        return town(x, z) > 0.5 ? 3 : trench(x, z) > 0.4 ? 2 : reef(x, z) > 0.5 ? 1 : 0;
    }

    @Override
    public HeavenCanvas draw(int chunkX, int chunkZ) {
        Brush b = new Brush(chunkX, chunkZ, minY, maxY);
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                int top = (int) Math.round(top(x, z));
                double slope = Math.abs(top(x + 1, z) - top(x - 1, z)) + Math.abs(top(x, z + 1) - top(x, z - 1)), grain = rand(hash(x, 420, z), 1);
                boolean bare = slope > 3.2 + grain, dry = top > SEA;
                double spill = noise(x / 31.0, z / 31.0, 421) + 0.4 * noise(x / 9.0, z / 9.0, 422);
                for (int y = 0; y <= Math.max(SEA, top); y++) {
                    short block;
                    if (y > top) {
                        block = WATER;
                    } else if (y < 1 + (hash(x, y, z) & 1)) {
                        block = BEDROCK;
                    } else if (!bare && top - y < 2 + 2 * grain) {
                        block = top == y && !dry && spill > 0.72 ? SCULK : dry && spill > 0.4 ? BLACKSTONE : SILT;
                    } else {
                        // vetas torcidas en la piedra
                        double bed = Math.sin(y * 0.42 + 3 * noise(x / 40.0, z / 40.0, 423));
                        block = bed < -0.80 || y < 18 ? SILT : STONE;
                    }
                    b.c.set(x, y, z, block);
                }
            }
        }
        cities(b);
        spots(b.c, 240, 95, 430, (x, z, s) -> build(b, x, z, s));
        spots(b.c, 34, 16, 431, (x, z, s) -> growth(b, x, z, s));
        spots(b.c, 5, 1, 432, (x, z, s) -> weed(b, x, z, s));
        isles(b);
        return b.c;
    }

    // ---------------------------------------------------------------- los huesos

    @Override
    String landmark(int x, int z, int s) {
        if (town(x, z) > 0 || top(x, z) > SEA - 30) {
            return null;
        }
        double pick = rand(s, 3);
        if (trench(x, z) > 0.5) {
            return pick < 0.75 ? "tidal_tentacles" : "tidal_smokers";
        }
        return pick < 0.50 ? "tidal_leviathan" : pick < 0.66 ? "tidal_skull" : pick < 0.80 ? "tidal_smokers" : pick < 0.92 ? "tidal_monolith" : "tidal_wreck";
    }

    private void build(Brush b, int x, int z, int s) {
        String what = landmark(x, z, s);
        double y = top(x, z), turn = rand(s, 4) * 6.28;
        switch (what == null ? "" : what) {
            case "tidal_tentacles" -> tentacles(b, x, y, z, s);
            case "tidal_smokers" -> smokers(b, x, z, s);
            case "tidal_leviathan" -> leviathan(b, x, y, z, s, turn);
            case "tidal_skull" -> skull(b, x, y + 4, z, 13 + 8 * rand(s, 5), turn, s);
            case "tidal_monolith" -> monolith(b, x, z, s);
            case "tidal_wreck" -> wreck(b, x, y, z, s, turn);
            default -> {
            }
        }
    }

    private static short bone(double dx, double dy, double dz) {
        dx = Math.abs(dx);
        dy = Math.abs(dy);
        dz = Math.abs(dz);
        return dy >= dx && dy >= dz ? BONE : dx > dz ? BONE_X : BONE_Z;
    }

    /** Un hueso; lo que ya crecio encima alumbra. */
    private static void bone(Brush b, double ax, double ay, double az, double ra, double bx, double by, double bz, double rb) {
        short along = bone(bx - ax, by - ay, bz - az);
        b.limb(ax, ay, az, ra, bx, by, bz, rb, (x, y, z, depth) -> depth < 0.8 && noise(x / 6.0 + y / 9.0, z / 6.0, 440) > 0.74 ? (hash(x, y, z) & 3) == 0 ? LUMEN : SILT : along);
    }

    /** El esqueleto entero de algo que no deberia haber sido tan grande. */
    private void leviathan(Brush b, int x, double y, int z, int s, double turn) {
        int n = 15 + (int) (8 * rand(s, 6));
        double px = x - 60 * Math.cos(turn), pz = z - 60 * Math.sin(turn), a = turn, bend = 0.05 * (rand(s, 7) - 0.5) * 2, size = 0.8 + 0.5 * rand(s, 8);
        double lx = 0, ly = 0, lz = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (n - 1.0), body = Math.sin(Math.PI * Math.min(1, t * 1.15 + 0.12)), py = Math.max(top(px, pz) + 3, y - 2) + 6 * size * body;
            double r = (1.3 + 1.9 * body) * size;
            b.ball(px, py, pz, r + 0.6, r + 0.4, r + 0.6, Brush.plain(BONE));
            double cx = Math.cos(a), cz = Math.sin(a);
            bone(b, px, py, pz, 0.9 * size, px - cx * 1.5, py + (4 + 5 * body) * size, pz - cz * 1.5, 0.5); // la espina
            if (i > 0) {
                bone(b, lx, ly, lz, 1.1 * size, px, py, pz, 1.1 * size);
            }
            if (body > 0.42 && i % 7 != 5) {
                double w = 15 * body * size;
                for (int side = -1; side <= 1; side += 2) {
                    if (rand(s, 100 + i * 2 + side) < 0.12) {
                        continue; // esa costilla se perdio
                    }
                    double ox = -cz * side, oz = cx * side, by = py, qx = px, qz = pz;
                    for (int k = 1; k <= 5; k++) { // el arco: sale, dobla y se clava
                        double u = k / 5.0, out = w * Math.sin(u * 2.35) , down = w * 1.05 * (1 - Math.cos(u * 2.0)) - 2.6 * size * Math.sin(u * 3.1);
                        double nx = px + ox * out - cx * 2 * u, nz = pz + oz * out - cz * 2 * u, ny = py - down;
                        bone(b, qx, by, qz, (1.35 - 0.16 * (k - 1)) * size, nx, ny, nz, (1.35 - 0.16 * k) * size);
                        qx = nx;
                        by = ny;
                        qz = nz;
                    }
                }
            }
            lx = px;
            ly = py;
            lz = pz;
            a += bend;
            px += 6.4 * size * Math.cos(a);
            pz += 6.4 * size * Math.sin(a);
        }
        skull(b, px + 9 * size * Math.cos(a), top(px, pz) + 6 * size, pz + 9 * size * Math.sin(a), 11 * size, a, s);
    }

    /** Una calavera alargada, con la boca abierta y algo prendido adentro de los ojos. */
    private void skull(Brush b, double x, double y, double z, double r, double a, int s) {
        double cx = Math.cos(a), cz = Math.sin(a);
        Brush.Paint paint = (px, py, pz, depth) -> noise(px / 6.0 + py / 7.0, pz / 6.0, 441) > 0.72 ? SILT : BONE;
        b.solid(x - 2.2 * r, y - r, z - 2.2 * r, x + 2.2 * r, y + 1.2 * r, z + 2.2 * r, (px, py, pz) -> {
            double u = (px - x) * cx + (pz - z) * cz, w = (pz - z) * cx - (px - x) * cz, v = py - y;
            double head = (Math.sqrt(Brush.sq(u / r) + Brush.sq(v / (0.82 * r)) + Brush.sq(w / (0.86 * r))) - 1) * r;
            double t = clamp((u - 0.3 * r) / (1.75 * r), 0, 1), snout = Math.sqrt(Brush.sq(v + 0.12 * r + 0.18 * r * t) + Brush.sq(w * (1 + 0.25 * t))) - r * (0.62 - 0.32 * t);
            snout = u < 0.3 * r || u > 2.05 * r ? 9 : snout;
            double all = Math.min(head, snout), hollow = (Math.sqrt(Brush.sq(u / r) + Brush.sq(v / (0.82 * r)) + Brush.sq(w / (0.86 * r))) - 1) * r + 2.2;
            double eye = Math.sqrt(Brush.sq(u - 0.55 * r) + Brush.sq(v - 0.22 * r) + Brush.sq(Math.abs(w) - 0.66 * r)) - 0.34 * r;
            double nose = Math.sqrt(Brush.sq((u - 1.75 * r) / 1.7) + Brush.sq(v - 0.12 * r) + Brush.sq((Math.abs(w) - 0.14 * r) * 1.5)) - 0.12 * r;
            return Math.max(Math.max(all, -hollow), Math.max(-eye, -nose));
        }, paint);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(x + 0.42 * r * cx - 0.52 * r * side * cz, y + 0.2 * r, z + 0.42 * r * cz + 0.52 * r * side * cx, 0.17 * r, 0.17 * r, 0.17 * r, Brush.plain(side * (s & 1) > 0 ? GLOOM : LUMEN));
            // la mandibula, caida, y los dientes de los dos lados
            double jx = -cz * side, jz = cx * side;
            bone(b, x - 0.1 * r * cx + 0.62 * r * jx, y - 0.45 * r, z - 0.1 * r * cz + 0.62 * r * jz, 0.17 * r, x + 1.9 * r * cx + 0.2 * r * jx, y - 1.02 * r, z + 1.9 * r * cz + 0.2 * r * jz, 0.12 * r);
            for (int k = 0; k < 6; k++) {
                double u = (0.75 + 0.22 * k) * r, w = (0.44 - 0.035 * k) * r, long_ = (0.34 - 0.03 * (k % 3)) * r;
                double tx = x + u * cx + w * jx, tz = z + u * cz + w * jz;
                b.limb(tx, y - 0.42 * r - 0.03 * u, tz, 0.075 * r, tx, y - 0.42 * r - long_ - 0.03 * u, tz, 0.02 * r, Brush.plain(BONE));
                b.limb(tx - 0.1 * r * cx, y - 0.62 * r - 0.17 * u, tz - 0.1 * r * cz, 0.07 * r, tx - 0.1 * r * cx, y - 0.62 * r - 0.17 * u + long_ * 0.9, tz - 0.1 * r * cz, 0.02 * r, Brush.plain(BONE));
            }
        }
    }

    // ---------------------------------------------------------------- lo que vive

    /** Salen de la fosa y algunos llegan hasta arriba del agua. */
    private void tentacles(Brush b, int x, double y, int z, int s) {
        int n = 3 + (int) (4 * rand(s, 6));
        for (int i = 0; i < n; i++) {
            double a = i * 6.28 / n + rand(s, 10 + i), px = x + 9 * Math.cos(a), pz = z + 9 * Math.sin(a), py = y - 4, r = 4.2 + 2.6 * rand(s, 20 + i), goal = (rand(s, 30 + i) < 0.3 ? SEA + 10 : 70 + 260 * rand(s, 40 + i) * rand(s, 40 + i)) - y;
            double lean = 0.35 + 0.5 * rand(s, 50 + i), spin = (rand(s, 60 + i) - 0.5) * 0.5;
            int steps = 16 + (int) (goal / 30);
            double thin = Math.pow(0.90, 16.0 / steps);
            for (int k = 0; k < steps; k++) {
                double t = (k + 1.0) / steps, curl = t > 0.72 ? (t - 0.72) * 9 : 0;
                double nx = px + 7 * lean * Math.cos(a), nz = pz + 7 * lean * Math.sin(a), ny = py + goal / steps * (curl > 0 ? Math.cos(curl * 1.3) * 1.2 : 1.05), nr = Math.max(0.6, r * thin);
                double ux = -Math.cos(a), uz = -Math.sin(a), hx = px, hz = pz, hr = r;
                b.limb(px, py, pz, r, nx, ny, nz, nr, (bx, by, bz, depth) -> {
                    double face = ((bx - hx) * ux + (bz - hz) * uz) / Math.max(1, hr); // las ventosas, del lado de adentro
                    return depth < 0.9 && face > 0.55 && Math.floorMod(by, 5) < 2 && (Math.floorMod(bx + bz, 4) < 2) ? LUMEN : depth < 0.9 && noise(bx / 3.0, bz / 3.0 + by / 4.0, 442) > 0.5 ? BLACK : FLESH;
                });
                px = nx;
                pz = nz;
                py = ny;
                r = nr;
                a += spin + (curl > 0 ? 0.55 : 0.12 * noise(k / 2.0, i, s & 4095));
            }
        }
    }

    /** Chimeneas que largan calor. */
    private void smokers(Brush b, int x, int z, int s) {
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, r = 2.2 * i, px = x + r * Math.cos(a), pz = z + r * Math.sin(a), y = top(px, pz), high = 9 + 20 * rand(s, 10 + i) * (1 - i / 14.0), w = 2.2 + 1.4 * rand(s, 20 + i);
            b.limb(px, y - 3, pz, w + 1.6, px + 1.5 * Math.cos(a), y + high, pz + 1.5 * Math.sin(a), w * 0.62, (bx, by, bz, depth) ->
                    depth < 1.5 ? (hash(bx, by, bz) & 7) < 3 ? SILT : STONE : by > y + high - 3 ? MAGMA : SILT);
            for (int k = 0; k < 7; k++) {
                double t = a + k * 0.9, wx = px + (w + 3 + rand(s, 40 + k)) * Math.cos(t), wz = pz + (w + 3 + rand(s, 50 + k)) * Math.sin(t);
                plant(b, wx, wz, WORMS);
            }
        }
    }

    /** Coral que alumbra: mesas, ramas y bochas; en el fondo comun, apenas alguna rama. */
    private void growth(Brush b, int x, int z, int s) {
        double y = top(x, z), reef = reef(x, z), pick = rand(s, 3);
        if (y > SEA - 14 || town(x, z) > 0.2) {
            return;
        }
        if (reef < 0.3) {
            if (pick < 0.30) {
                branches(b, x, y, z, s, 0.75, pick < 0.12 ? LUMEN : GLOOM);
            } else if (pick < 0.44) {
                b.ball(x, y, z, 3 + 3 * rand(s, 5), 2 + 2.5 * rand(s, 6), 3 + 3 * rand(s, 7), (px, py, pz, depth) -> depth < 1 && noise(px / 3.0, pz / 3.0, 443) > 0.45 ? SCULK : STONE);
            }
            return;
        }
        short main = noise(x / 90.0, z / 90.0, 444) > 0 ? LUMEN : GLOOM, other = main == LUMEN ? GLOOM : LUMEN;
        if (pick < 0.34) {
            double h = 7 + 9 * rand(s, 5), r = 6 + 6 * rand(s, 6);
            b.limb(x, y - 2, z, 2.2, x + 1, y + h, z, 1.3, Brush.plain(STONE));
            for (int k = 0; k < 3; k++) { // mesas, una arriba de la otra
                double w = r * (1 - 0.27 * k), ty = y + h + 3.2 * k - 3, ox = 2.5 * Math.cos(k * 2.2 + s), oz = 2.5 * Math.sin(k * 2.2 + s);
                b.ball(x + ox, ty, z + oz, w, 1.3, w, (px, py, pz, depth) -> py > ty ? main : STONE);
                for (int q = 0; q < 5; q++) {
                    b.set(x + ox + (w - 1.5) * Math.cos(q * 1.26), ty + 2, z + oz + (w - 1.5) * Math.sin(q * 1.26), FAN);
                }
            }
        } else if (pick < 0.68) {
            branches(b, x, y, z, s, 1.25, main);
        } else if (pick < 0.88) {
            double r = 3.5 + 3 * rand(s, 5);
            b.ball(x, y + 0.4 * r, z, r, r * 0.85, r, (px, py, pz, depth) -> depth > 1.4 ? STONE : Math.abs(noise(px / 2.7, pz / 2.7 + py / 3.0, 445)) < 0.2 ? main : FLESH);
        } else {
            for (int k = 0; k < 7; k++) { // caños
                double a = k * 0.9, px = x + 2.6 * Math.cos(a), pz = z + 2.6 * Math.sin(a), h = 5 + 9 * rand(s, 60 + k);
                b.pipe(px, pz, 1.6, y - 2, y + h, 0, (qx, qy, qz, depth) -> qy > y + h - 2 ? other : depth > 1 ? WATER : FLESH);
            }
        }
    }

    private void branches(Brush b, double x, double y, double z, int s, double size, short tip) {
        for (int i = 0; i < 6; i++) {
            double a = i * 1.05 + rand(s, 70 + i), out = (3 + 4 * rand(s, 80 + i)) * size, h = (5 + 9 * rand(s, 90 + i)) * size, mx = x + out * 0.5 * Math.cos(a), mz = z + out * 0.5 * Math.sin(a);
            b.limb(x, y - 1, z, 1.5 * size, mx, y + h * 0.55, mz, 0.9 * size, Brush.plain(STONE));
            for (int k = -1; k <= 1; k += 2) {
                double c = a + k * 0.55;
                b.limb(mx, y + h * 0.55, mz, 0.85 * size, mx + out * 0.7 * Math.cos(c), y + h, mz + out * 0.7 * Math.sin(c), 0.6, (px, py, pz, depth) -> py > y + h * 0.72 ? tip : STONE);
            }
        }
    }

    private void plant(Brush b, double x, double z, short what) {
        if (x < b.c.x0 || x >= b.c.x0 + 16 || z < b.c.z0 || z >= b.c.z0 + 16) {
            return;
        }
        int px = (int) Math.floor(x), pz = (int) Math.floor(z), y = (int) Math.round(top(px, pz));
        if (y < SEA - 1 && b.c.get(px, y + 1, pz) == WATER && b.c.get(px, y, pz) != WATER) {
            b.c.set(px, y + 1, pz, what);
        }
    }

    private void weed(Brush b, int x, int z, int s) {
        if (x < b.c.x0 || x >= b.c.x0 + 16 || z < b.c.z0 || z >= b.c.z0 + 16) {
            return;
        }
        double pick = rand(s, 3), forest = field(x, z, 120, 450), reef = reef(x, z), deep = trench(x, z);
        int y = (int) Math.round(top(x, z));
        if (y > SEA) {
            if (pick < 0.05 && b.c.get(x, y + 1, z) == HeavenCanvas.AIR) {
                b.c.set(x, y + 1, z, THORN);
            }
        } else if (y > SEA - 8 || town(x, z) > 0.6 && pick > 0.1) {
            return;
        } else if (forest > 0.36 && deep < 0.3 && pick < 0.62) {
            int h = (int) Math.min(SEA - 6 - y, 7 + 26 * rand(s, 4) * ease(0.3, 0.8, forest));
            if (b.c.get(x, y + 1, z) != WATER) {
                return;
            }
            for (int k = 1; k <= h; k++) {
                if (b.c.get(x, y + k, z) != WATER) {
                    b.c.set(x, y + k - 1, z, k > 1 ? KELP_TIP : WATER);
                    return;
                }
                b.c.set(x, y + k, z, k == h ? KELP_TIP : KELP);
            }
        } else if (reef > 0.4 ? pick < 0.42 : deep > 0.5 ? pick < 0.10 : pick < 0.045) {
            plant(b, x, z, rand(s, 5) < 0.5 ? FAN : rand(s, 5) < 0.8 ? LURE : WORMS);
        }
    }

    // ---------------------------------------------------------------- lo que construyo alguien

    private static final Brush.Paint STONEWORK = (x, y, z, depth) -> {
        double n = noise(x / 11.0 + y / 13.0, z / 11.0, 460);
        return depth < 1.2 && n > 0.62 ? SCULK : n < -0.72 ? STONE : BRICKS;
    };

    private void monolith(Brush b, double x, double z, int s) {
        int n = 1 + (int) (3.4 * rand(s, 6));
        for (int i = 0; i < n; i++) {
            double a = i * 2.3 + rand(s, 7) * 6, px = x + 13 * i * Math.cos(a), pz = z + 13 * i * Math.sin(a), h = 20 + 26 * rand(s, 10 + i), turn = rand(s, 20 + i) * 3.1;
            stele(b, px, top(px, pz) - 5, pz, 3.6, h, 2.2, turn, 0.32 * (rand(s, 30 + i) - 0.5));
        }
    }

    /** Una losa parada con una columna de glifos prendidos. */
    private void stele(Brush b, double x, double y, double z, double halfX, double h, double halfZ, double turn, double lean) {
        double ct = Math.cos(turn), st = Math.sin(turn);
        b.slab(x, y, z, halfX, h, halfZ, turn, lean, (px, py, pz, depth) -> {
            double u = (px - x) * ct + (pz - z) * st - (py - y) * Math.tan(lean);
            return depth < 0.9 && Math.abs(u) < 0.75 && Math.floorMod(py, 3) != 0 && py > y + 8 && py < y + h - 3 ? GLYPH : STONEWORK.at(px, py, pz, depth);
        });
    }

    private void cities(Brush b) {
        for (int i = Math.floorDiv(b.c.x0 - 200, 1150); i <= Math.floorDiv(b.c.x0 + 215, 1150); i++) {
            for (int j = Math.floorDiv(b.c.z0 - 200, 1150); j <= Math.floorDiv(b.c.z0 + 215, 1150); j++) {
                int[] c = city(i, j);
                if (c != null && Math.hypot(c[0] - b.c.x0 - 8, c[1] - b.c.z0 - 8) < CITY + 50) {
                    drowned(b, c[0], c[1], c[2]);
                }
            }
        }
    }

    /** La ciudad hundida: una torre que se angosta torcida, con la puerta entornada, y alrededor bloques que no estan derechos. */
    private void drowned(Brush b, int x, int z, int s) {
        double base = rand(s, 5) * 6.28;
        for (int ring = 0; ring < 3; ring++) {
            int n = 9 + 5 * ring;
            for (int i = 0; i < n; i++) {
                int q = hash(s, ring, i);
                double a = base + i * 6.28 / n + 0.12 * (rand(q, 1) - 0.5), r = 52 + 30 * ring + 9 * (rand(q, 2) - 0.5), px = x + r * Math.cos(a), pz = z + r * Math.sin(a), y = top(px, pz) - 4;
                double pick = rand(q, 3), turn = a + 0.5 * (rand(q, 4) - 0.5), lean = 0.30 * (rand(q, 5) - 0.5);
                if (pick < 0.42) { // una casa ciega
                    double h = 12 + 20 * rand(q, 6), w = 5 + 4 * rand(q, 7), d = 5 + 4 * rand(q, 8);
                    b.slab(px, y, pz, w, h, d, turn, lean, STONEWORK);
                    b.slab(px, y + h * 0.8, pz, w + 1.6, 3, d + 1.6, turn, lean, STONEWORK);
                    b.slab(px, y + 4, pz, w * 0.7, h * 0.7, d * 0.7, turn, lean, Brush.plain(WATER));
                    double fx = px - (w + 0.5) * Math.cos(turn), fz = pz - (w + 0.5) * Math.sin(turn);
                    b.slab(fx, y + 4, fz, w * 0.9, 6.5, 1.5, turn, lean, Brush.plain(WATER));
                } else if (pick < 0.68) {
                    stele(b, px, y, pz, 3, 18 + 24 * rand(q, 6), 2, turn, lean);
                } else if (pick < 0.86) { // un arco
                    double w = 7 + 3 * rand(q, 6), h = 17 + 9 * rand(q, 7), ox = -Math.sin(turn), oz = Math.cos(turn);
                    b.slab(px + w * ox, y, pz + w * oz, 2.4, h, 2.4, turn, lean, STONEWORK);
                    b.slab(px - w * ox, y, pz - w * oz, 2.4, h, 2.4, turn, lean, STONEWORK);
                    b.slab(px - h * Math.sin(lean) * Math.cos(turn) * -1, y + h, pz + h * Math.sin(lean) * Math.sin(turn), 3, 4, w + 4, turn, lean, STONEWORK);
                } else {
                    for (int k = 0; k < 5; k++) { // una escalera que no va a ningun lado
                        b.slab(px + 3.4 * k * Math.cos(turn), y, pz + 3.4 * k * Math.sin(turn), 1.8, 6 + 4.5 * k, 5, turn, 0, STONEWORK);
                    }
                }
            }
        }
        double y = top(x, z) - 3;
        for (int k = 0; k < 7; k++) { // la torre: cada piso gira un poco mas que el anterior y se va para el costado
            double w = 34 - 4.4 * k, ox = 1.7 * k * Math.cos(base), oz = 1.7 * k * Math.sin(base), floor = y + 10 * k;
            b.slab(x + ox, floor, z + oz, w, 10.6, w, base + 0.13 * k, 0.03, STONEWORK);
            b.slab(x + ox, floor + 8, z + oz, w + 1.6, 2.4, w + 1.6, base + 0.13 * k, 0.03, (px, py, pz, depth) -> depth < 0.95 && (Math.floorMod(px + pz, 6) == 0) ? GLYPH : BRICKS);
        }
        // la puerta, y un ojo arriba
        double fx = x + 34 * Math.cos(base), fz = z + 34 * Math.sin(base), dx = Math.cos(base), dz = Math.sin(base);
        b.slab(fx, y + 3, fz, 9, 21, 8, base, 0.03, Brush.plain(WATER));
        b.slab(fx + 1, y + 3, fz, 2.2, 23, 10.5, base, 0.03, (px, py, pz, depth) -> Math.abs((pz - fz) * dx - (px - fx) * dz) < 7.5 && py < y + 22 ? (short) -1 : (Math.floorMod(py, 4) == 0) ? GLYPH : BRICKS);
        b.slab(fx + 4 * dx - 9 * dz, y + 3, fz + 4 * dz + 9 * dx, 1.1, 19, 7, base + 0.95, 0, (px, py, pz, depth) -> (Math.floorMod(px * 2 + py, 7) == 0) ? GLYPH : OBSIDIAN);
        double ex = x + 27 * dx, ez = z + 27 * dz, ey = y + 38;
        b.ball(ex, ey, ez, 7.5, 6, 7.5, (px, py, pz, depth) -> {
            double side = Math.abs((pz - ez) * dx - (px - ex) * dz), off = Math.hypot(side, py - ey);
            return off < 0.9 + 0.001 * side && Math.abs(py - ey) < 5 ? BLACK : off < 3.2 ? LUMEN : depth < 1 ? BLACK : OBSIDIAN;
        });
        b.box(x, y + 74, z, x, y + 74, z, CHEST);
    }

    private void wreck(Brush b, int x, double y, int z, int s, double turn) {
        double cx = Math.cos(turn), cz = Math.sin(turn), lean = 0.42;
        b.solid(x - 26, y - 6, z - 26, x + 26, y + 26, z + 26, (px, py, pz) -> {
            double u = (px - x) * cx + (pz - z) * cz, w0 = (pz - z) * cx - (px - x) * cz, v0 = py - y - 3, w = w0 * Math.cos(lean) + v0 * Math.sin(lean), v = v0 * Math.cos(lean) - w0 * Math.sin(lean);
            double t = u / 23, half = 6.2 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(t), 2.4))) * clamp(0.45 + v / 11, 0, 1), gash = noise(px / 5.0 + py / 4.0, pz / 5.0, s & 4095);
            boolean hull = v > -1 && v < 9 + 2.5 * t * t && Math.abs(Math.abs(w) - half) < 0.8, deck = Math.abs(v - 6) < 0.6 && Math.abs(w) < half, rib = Math.abs(u % 5) < 0.7 && hull;
            return rib || (hull || deck) && gash < 0.34 ? -1 : 1;
        }, (px, py, pz, depth) -> (hash(px, py, pz) & 7) < 2 ? SPAR : PLANK);
        b.limb(x - 6 * cx, y + 6, z - 6 * cz, 0.9, x - 6 * cx + 9 * cz, y + 21, z - 6 * cz - 9 * cx, 0.6, Brush.plain(SPAR));
        b.box(x + 4 * cx, y + 8, z + 4 * cz, x + 4 * cx, y + 8, z + 4 * cz, CHEST);
    }

    // ---------------------------------------------------------------- las islas

    private void isles(Brush b) {
        for (int i = Math.floorDiv(b.c.x0 - 90, 560); i <= Math.floorDiv(b.c.x0 + 105, 560); i++) {
            for (int j = Math.floorDiv(b.c.z0 - 90, 560); j <= Math.floorDiv(b.c.z0 + 105, 560); j++) {
                double[] isle = isle(i, j);
                if (isle != null && Math.hypot(isle[0] - b.c.x0 - 8, isle[1] - b.c.z0 - 8) < isle[2] + 40) {
                    dead(b, isle[0], isle[1], isle[2], (int) isle[3]);
                }
            }
        }
    }

    private void dead(Brush b, double x, double z, double r, int s) {
        double pick = rand(s, 6), y = top(x, z);
        for (int i = 0; i < r / 3.2; i++) { // arboles que hace mucho que no lo son
            double a = i * 2.4 + rand(s, 7), d = r * (0.25 + 0.6 * rand(s, 100 + i)), px = x + d * Math.cos(a), pz = z + d * Math.sin(a), py = top(px, pz), h = 4 + 6 * rand(s, 200 + i), b1 = rand(s, 300 + i) * 6.28;
            b.limb(px, py - 1, pz, 0.9, px + 1.6 * Math.cos(b1), py + h, pz + 1.6 * Math.sin(b1), 0.55, Brush.plain(TRUNK));
            for (int k = 0; k < 3; k++) {
                double c = b1 + 2.1 * k, sy = py + h * (0.55 + 0.17 * k), mx = px + 1.2 * Math.cos(b1), mz = pz + 1.2 * Math.sin(b1);
                b.limb(mx, sy, mz, 0.55, mx + 3.6 * Math.cos(c), sy + 2.2, mz + 3.6 * Math.sin(c), 0.4, Brush.plain(TRUNK));
            }
        }
        if (pick < 0.36) { // un faro que ya no avisa nada
            b.pipe(x, z, 5.5, y - 8, y + 2, 0, STONEWORK);
            double h = 12 + 3 * rand(s, 8);
            b.solid(x - 5, y + 2, z - 5, x + 5, y + h, z + 5, (px, py, pz) -> {
                double d = Math.hypot(px - x, pz - z), w = 4.4 - 1.5 * (py - y) / h;
                return Math.max(d - w, w - 1.5 - d);
            }, (px, py, pz, depth) -> py > y + h - 5 && noise(px / 3.0, pz / 3.0, 461) > 0 ? HeavenCanvas.AIR : Math.abs(px - x) < 1.5 && pz > z && py < y + 6 ? HeavenCanvas.AIR : (py / 4 & 1) == 0 ? BRICKS : BLACKSTONE);
            b.pipe(x, z, 1.9, y + h - 7, y + h - 7, 0, Brush.plain(BRICKS));
            b.set(x, y + h - 6, z, LANTERN);
        } else if (pick < 0.7) {
            for (int i = 0; i < 6; i++) {
                double a = i * 1.047, d = r * 0.42, px = x + d * Math.cos(a), pz = z + d * Math.sin(a);
                stele(b, px, top(px, pz) - 3, pz, 1.6, 9 + 5 * rand(s, 400 + i), 1.1, a, 0.25 * (rand(s, 500 + i) - 0.5));
            }
            b.ball(x, y, z, 3.4, 1.2, 3.4, Brush.plain(OBSIDIAN));
            b.box(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, GLYPH);
        } else {
            for (int i = 0; i < 6; i++) { // costillas asomando de la arena
                double a = rand(s, 9) * 6.28, o = (i - 2.5) * 5, h = 13 - Math.abs(o) * 0.6;
                for (int side = -1; side <= 1; side += 2) {
                    double px = x + o * Math.cos(a) - 7 * side * Math.sin(a), pz = z + o * Math.sin(a) + 7 * side * Math.cos(a), py = top(px, pz);
                    double qx = px - 1.5 * side * Math.sin(a), qz = pz + 1.5 * side * Math.cos(a);
                    bone(b, px, py - 3, pz, 1.2, qx, py + h * 0.6, qz, 0.95);
                    bone(b, qx, py + h * 0.6, qz, 0.95, px + 4.5 * side * Math.sin(a), py + h, pz - 4.5 * side * Math.cos(a), 0.5);
                }
            }
        }
    }
}
