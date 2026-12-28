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

/** La Luna: crateres encima de crateres, mares de basalto y lo poco que dejaron los que se fueron. */
public final class MoonShape extends Realm {
    public static final MoonShape REALM = new MoonShape();

    private static final short DUST = own("moon_dust"), ROCK = own("moon_rock"), BASALT = own("moon_basalt"), ORE = own("black_steel_ore"), GLASS = own("impact_glass"), BEDROCK = id("bedrock");
    private static final short BRIGHT = own("bright_moon_dust"), WHITE = id("white_concrete"), PALE = id("light_gray_concrete"), GRAY = id("gray_concrete"), BLACK = id("black_concrete"), IRON = id("iron_block");
    private static final short GOLD = id("gold_block"), PANEL = id("blue_glazed_terracotta"), BARS = id("iron_bars"), PANE = id("light_gray_stained_glass"), ORANGE = id("orange_concrete"), RED = id("red_wool");
    private static final short CHEST = id("chest[facing=north]"), COAL = id("coal_block"), LAMP = id("sea_lantern");

    /** Los cuatro tamaños de crater: lado de la celda, radio menor y mayor, y cuantos de cada cien lugares tienen uno. */
    private static final double[][] CRATERS = {{620, 90, 168, 62}, {250, 30, 66, 60}, {92, 9, 24, 66}, {34, 3, 7, 60}};

    private MoonShape() {
        super(0, 223, 430, 351, "moon_highlands", "moon_mare", "moon_abandoned");
    }

    private static double mare(double x, double z) {
        return ease(0.08, 0.26, field(x, z, 620, 301));
    }

    /** Lo que suman los crateres en ese lugar. */
    private static double craters(double x, double z) {
        double h = 0;
        for (int k = 0; k < CRATERS.length; k++) {
            double[] kind = CRATERS[k];
            double cell = kind[0], far = kind[2] * 2.1;
            for (int i = (int) Math.floor((x - far) / cell); i <= Math.floor((x + far) / cell); i++) {
                for (int j = (int) Math.floor((z - far) / cell); j <= Math.floor((z + far) / cell); j++) {
                    int s = hash(i, seed + 310 + k, j);
                    if (rand(s, 3) * 100 > kind[3]) {
                        continue;
                    }
                    double cx = (i + rand(s, 1)) * cell, cz = (j + rand(s, 2)) * cell, d = Math.hypot(x - cx, z - cz);
                    double r = kind[1] + (kind[2] - kind[1]) * Math.pow(rand(s, 4), 1.6);
                    if (d < r * 2.1) {
                        h += crater(x - cx, z - cz, d, r, s);
                    }
                }
            }
        }
        return h;
    }

    private static double crater(double dx, double dz, double d, double r, int s) {
        double worn = 0.55 + 0.45 * rand(s, 5), a = Math.atan2(dz, dx);
        r *= 1 + 0.05 * noise(a * 2.2 + 9, r, s & 1023) * Math.min(1, r / 20);
        double t = d / r, depth = Math.min(38, 1.2 + 0.36 * r) * worn, rim = depth * 0.30;
        if (t > 1) {
            return rim * Math.pow(Math.max(0, 1 - (t - 1) / 1.1), 3) * (1 + 0.35 * noise(a * 7, t * 3, s & 1023));
        }
        if (r < 28) {
            return (depth + rim) * t * t - depth;
        }
        // los grandes tienen el fondo plano, terrazas en la pared y un pico en el medio
        double wall = clamp((t - 0.52) / 0.48, 0, 1), step = Math.floor(wall * 4) / 4, in = wall * 4 - Math.floor(wall * 4);
        double shape = lerp(wall, step + Math.pow(in, 3) / 4, 0.7);
        double peak = r > 52 ? Math.max(0, 1 - d / (r * 0.17) + 0.35 * noise(dx / 7, dz / 7, 311)) * depth * 0.62 : 0;
        return -depth + (depth + rim) * Math.pow(shape, 1.25) + peak;
    }

    @Override
    public double top(double x, double z) {
        double mare = mare(x, z);
        double land = 112 + 17 * noise(x / 310, z / 310, seed + 320) + 7 * noise(x / 95, z / 95, seed + 321) + 2.2 * noise(x / 27, z / 27, seed + 322) + 0.7 * noise(x / 9, z / 9, 323);
        double ridge = 1 - Math.min(1, Math.abs(field(x, z, 380, 324)) * 3.2);
        land += Math.pow(ridge, 3) * 46 * (1 - mare) * ease(-0.2, 0.5, field(x, z, 700, 325));
        double sea = 92 + 2.4 * noise(x / 120, z / 120, 326) + 2.6 * Math.pow(1 - Math.min(1, Math.abs(noise(x / 85, z / 85, 327)) * 5), 2); // arrugas del mar
        return lerp(land, sea, mare) + craters(x, z) * lerp(1, 0.6, mare);
    }

    @Override
    public int biome(int x, int y, int z) {
        return mare(x, z) > 0.5 ? 1 : 0;
    }

    /** Los tuneles de lava: caños largos que serpentean bajo los mares. */
    private static double tube(double x, double y, double z) {
        double path = field(x, z, 300, 330), axis = 58 + 13 * noise(x / 160, z / 160, 331);
        double side = path * 205, r = 7 + 2.5 * noise(x / 40, z / 40, 332);
        return Math.hypot(side, (y - axis) * 1.25) - r;
    }

    @Override
    public HeavenCanvas draw(int chunkX, int chunkZ) {
        Brush b = new Brush(chunkX, chunkZ, minY, maxY);
        int[] tops = new int[256];
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                int top = (int) Math.round(top(x, z));
                tops[(z & 15) << 4 | x & 15] = top;
                double grain = 0.3 * (rand(hash(x, 340, z), 1) - 0.5), slope = Math.abs(top(x + 1, z) - top(x - 1, z)) + Math.abs(top(x, z + 1) - top(x, z - 1));
                boolean mare = mare(x, z) + grain > 0.5, bare = slope > 2.9 + grain * 3;
                double streak = noise(x / 23.0, z / 23.0, 341) + 0.5 * noise(x / 7.0, z / 7.0, 342);
                short skin = bare ? mare ? BASALT : ROCK : mare ? streak + 1.6 * grain > 0.8 ? DUST : BASALT : streak > 0.85 ? ROCK : DUST;
                int hold = bare ? 1 : 3 + (int) (2 * rand(hash(x, 343, z), 1));
                for (int y = 0; y <= Math.min(maxY, top); y++) {
                    short block = y < 1 + (hash(x, y, z) & 1) ? BEDROCK : top - y < hold ? skin : mare && top - y < 22 || y < 40 + 6 * noise(x / 30.0, z / 30.0, 344) ? BASALT : ROCK;
                    if (y > 4 && y < 86 && tube(x, y, z) < 0) {
                        block = HeavenCanvas.AIR;
                    }
                    if (block != HeavenCanvas.AIR) {
                        b.c.set(x, y, z, block);
                    }
                }
            }
        }
        ores(b);
        rays(b, tops);
        spots(b.c, 26, 6, 350, (x, z, s) -> scatter(b, x, z, s));
        spots(b.c, 430, 60, 351, (x, z, s) -> build(b, x, z, s));
        spots(b.c, MoonTemples.CELL, MoonTemples.REACH, MoonTemples.SALT, (x, z, s) -> MoonTemples.build(b, tops, x, z, s));
        return b.c;
    }

    /** Vetas de acero negro: ocho de cada diez de las de diamante que tiene el overworld de este pack (14,6 bloques por chunk contra 11,7 de aca). */
    private void ores(Brush b) {
        int s = hash(b.c.x0 >> 4, seed + 345, b.c.z0 >> 4);
        for (int k = 0; k < 4; k++) {
            if (rand(s, 10 + k) > VEINS[k]) {
                continue;
            }
            double x = b.c.x0 + 2 + 12 * rand(s, 20 + k), z = b.c.z0 + 2 + 12 * rand(s, 30 + k), y = LOW + 1 + (HIGH - LOW - 2) * rand(s, 40 + k);
            double a = rand(s, 60 + k) * 6.28, n = 0.7 + 1.1 * rand(s, 70 + k);
            b.limb(x, y, z, 0.95, x + n * Math.cos(a), y + rand(s, 80 + k) - 0.5, z + n * Math.sin(a), 0.85, (px, py, pz, depth) -> py < LOW || py > HIGH || b.c.get(px, py, pz) == HeavenCanvas.AIR ? (short) -1 : ORE);
        }
    }

    /** El acero negro solo sale entre estas dos capas. */
    private static final int LOW = 5, HIGH = 40;

    /** Cuantas veces aparece cada una de las cuatro vetas que puede tener un chunk. */
    private static final double[] VEINS = {0.9, 0.54, 0.3, 0.12};

    /** El polvo claro que salpicaron los impactos nuevos. */
    private void rays(Brush b, int[] tops) {
        double[] kind = CRATERS[1];
        for (int i = (int) Math.floor((b.c.x0 - 330) / kind[0]); i <= Math.floor((b.c.x0 + 346) / kind[0]); i++) {
            for (int j = (int) Math.floor((b.c.z0 - 330) / kind[0]); j <= Math.floor((b.c.z0 + 346) / kind[0]); j++) {
                int s = hash(i, seed + 311, j);
                if (rand(s, 3) * 100 > kind[3] || rand(s, 6) > 0.4) {
                    continue;
                }
                double cx = (i + rand(s, 1)) * kind[0], cz = (j + rand(s, 2)) * kind[0], r = kind[1] + (kind[2] - kind[1]) * Math.pow(rand(s, 4), 1.6);
                for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
                    for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                        double d = Math.hypot(x - cx, z - cz) / r, a = Math.atan2(z - cz, x - cx);
                        if (d < 0.75 || d > 5) {
                            continue;
                        }
                        double beam = Math.pow(Math.abs(noise(a * 5.1 + 40, 0.5, s & 4095)), 0.7) * 1.25 - d * 0.19 + (d < 1.25 ? 0.4 : 0);
                        int y = tops[(z & 15) << 4 | x & 15];
                        if (rand(hash(x, s, z), 1) < beam * 0.95 && b.c.get(x, y, z) != HeavenCanvas.AIR) {
                            b.c.set(x, y, z, BRIGHT);
                        }
                    }
                }
            }
        }
    }

    private void scatter(Brush b, int x, int z, int s) {
        double pick = rand(s, 3);
        int y = (int) Math.round(top(x, z));
        if (pick < 0.34) { // una piedra que cayo hace mil años
            double r = 0.8 + 2.6 * Math.pow(rand(s, 4), 3);
            short stone = mare(x, z) > 0.5 ? BASALT : ROCK;
            b.ball(x, y + r * 0.35, z, r * (0.8 + 0.5 * rand(s, 5)), r, r * (0.8 + 0.5 * rand(s, 6)), Brush.plain(stone));
        } else if (pick < 0.37) {
            double a = rand(s, 7) * 6.28;
            b.limb(x, y - 1, z, 1.1, x + 2.6 * Math.cos(a), y + 4 + 3 * rand(s, 8), z + 2.6 * Math.sin(a), 0.4, Brush.plain(GLASS));
            b.limb(x + 1, y - 1, z, 0.9, x - 1.8 * Math.cos(a), y + 2.6, z + 2 * Math.sin(a), 0.4, Brush.plain(GLASS));
        }
    }

    // ---------------------------------------------------------------- lo que dejaron

    @Override
    String landmark(int x, int z, int s) {
        if (!temples(x, z, 60 + MoonTemples.REACH).isEmpty()) {
            return null; // ahi hay un templo
        }
        double pick = rand(s, 3), slope = Math.abs(top(x + 9, z) - top(x - 9, z)) + Math.abs(top(x, z + 9) - top(x, z - 9));
        return pick < 0.16 ? "moon_monolith" : slope > 7 || pick > 0.86 ? null : pick < 0.36 ? "moon_lander" : pick < 0.66 ? "moon_base" : "moon_antenna";
    }

    /** Los templos que hay a menos de reach. */
    private static List<Sight> temples(int x, int z, int reach) {
        List<Sight> out = new ArrayList<>();
        spots(x, z, reach, MoonTemples.CELL, MoonTemples.SALT, (px, pz, s) -> {
            String what = MoonTemples.what(px, pz, s);
            if (what != null) {
                out.add(new Sight(what, px, pz));
            }
        });
        return out;
    }

    @Override
    public List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = super.sights(x, z, reach);
        out.addAll(temples(x, z, reach));
        return out;
    }

    /** Si a esa region del mapa (512 x 512 bloques) la toca un templo (ver hell.MapUpdate). */
    public static boolean isTempleRegion(int regionX, int regionZ) {
        return !temples(regionX * 512 + 256, regionZ * 512 + 256, 256 + MoonTemples.REACH).isEmpty();
    }

    private void build(Brush b, int x, int z, int s) {
        String what = landmark(x, z, s);
        int y = (int) Math.round(top(x, z));
        switch (what == null ? "" : what) {
            case "moon_monolith" -> monolith(b, x, y, z, s);
            case "moon_lander" -> lander(b, x, y, z, s);
            case "moon_base" -> base(b, x, y, z, s);
            case "moon_antenna" -> dish(b, x, y, z, s);
            default -> {
            }
        }
    }

    /** Alguien puso esto aca antes que nadie. */
    private void monolith(Brush b, int x, int y, int z, int s) {
        b.solid(x - 9, y - 6, z - 9, x + 9, y + 1, z + 9, (px, py, pz) -> Math.hypot(px - x, pz - z) - 8.5 + 2 * noise(px / 4, pz / 4, 360), (px, py, pz, depth) ->
                py > Math.round(top(px, pz)) || py < Math.round(top(px, pz)) - 1 ? -1 : (hash(px, py, pz) & 3) == 0 ? BASALT : GLASS);
        b.slab(x, y - 3, z, 3.5, 21, 1.1, rand(s, 5) * 3.14, 0.05, Brush.plain(BLACK));
    }

    private void lander(Brush b, int x, int y, int z, int s) {
        for (int i = 0; i < 4; i++) {
            int sx = i % 2 * 2 - 1, sz = i / 2 * 2 - 1;
            double foot = Math.round(top(x + 5 * sx, z + 5 * sz));
            b.limb(x + 2 * sx, y + 5, z + 2 * sz, 0.6, x + 5 * sx, foot + 1, z + 5 * sz, 0.6, Brush.plain(IRON));
            b.box(x + 5 * sx - 1, foot + 1, z + 5 * sz - 1, x + 5 * sx + 1, foot + 1, z + 5 * sz + 1, PALE);
        }
        b.solid(x - 4, y + 4, z - 4, x + 4, y + 6, z + 4, (px, py, pz) -> Math.abs(px - x) + Math.abs(pz - z) - 5.5, Brush.plain(GOLD));
        b.solid(x - 3, y + 7, z - 3, x + 3, y + 10, z + 3, (px, py, pz) -> Math.abs(px - x) + Math.abs(pz - z) - 4.5 + (py - y - 7) * 0.4, (px, py, pz, depth) -> py == y + 9 && pz > z + 1 ? BLACK : PALE);
        b.pipe(x, z, 1.2, y + 2, y + 3, 0, Brush.plain(GRAY));
        b.box(x, y + 11, z, x, y + 13, z, BARS);
        b.solid(x - 5, y - 1, z - 5, x + 5, y + 1, z + 5, (px, py, pz) -> Math.hypot(px - x, pz - z) - 4.5 + 1.5 * noise(px / 2, pz / 2, 361), (px, py, pz, depth) -> py == Math.round(top(px, pz)) ? ROCK : (short) -1);
        double a = rand(s, 6) * 6.28; // la bandera, tiesa: no hay viento
        int fx = (int) (x + 11 * Math.cos(a)), fz = (int) (z + 11 * Math.sin(a)), fy = (int) Math.round(top(fx, fz));
        b.box(fx, fy + 1, fz, fx, fy + 5, fz, BARS);
        b.box(fx + 1, fy + 4, fz, fx + 3, fy + 5, fz, RED);
        tracks(b, x, z, a + 2.2, 70, s);
    }

    /** Dos huellas de rueda que se van y no vuelven. */
    private void tracks(Brush b, double x, double z, double a, int length, int s) {
        double px = x + 7 * Math.cos(a), pz = z + 7 * Math.sin(a);
        for (int i = 0; i < length * 2; i++) {
            for (int side = -1; side <= 1; side += 2) {
                double tx = px - 1.6 * side * Math.sin(a), tz = pz + 1.6 * side * Math.cos(a);
                if (tx >= b.c.x0 && tx < b.c.x0 + 16 && tz >= b.c.z0 && tz < b.c.z0 + 16 && i % 5 != 0) {
                    b.set(tx, Math.round(top(Math.floor(tx), Math.floor(tz))), tz, ROCK);
                }
            }
            a += 0.045 * noise(i / 26.0, 3.5, s & 4095);
            px += 0.5 * Math.cos(a);
            pz += 0.5 * Math.sin(a);
        }
    }

    /** La base: una cupula rota, dos modulos, paneles al sol y nadie. */
    private void base(Brush b, int x, int y, int z, int s) {
        int r = 11;
        b.pipe(x, z, r + 1.4, y - 8, y, 0, (px, py, pz, depth) -> depth < 1.6 ? GRAY : PALE);
        double gap = rand(s, 5) * 6.28;
        b.solid(x - r, y + 1, z - r, x + r, y + r, z + r, (px, py, pz) -> {
            double d = Math.sqrt(Brush.sq(px - x) + Brush.sq((py - y) * 1.12) + Brush.sq(pz - z));
            return Math.abs(d - r + 0.4) - 0.62;
        }, (px, py, pz, depth) -> {
            double a = Math.atan2(pz - z, px - x);
            boolean rib = Math.abs(Math.sin(a * 4)) * Math.hypot(px - x, pz - z) < 1.6 || py == y + 1 || py == y + 6;
            boolean broken = Math.cos(a - gap) > 0.45 + 0.35 * noise(px / 3.0, py / 3.0, 362) && py > y + 1 || rand(hash(px, py, pz), 3) < 0.14;
            return rib ? broken && rand(hash(px, py, pz), 4) < 0.45 ? HeavenCanvas.AIR : WHITE : broken ? HeavenCanvas.AIR : PANE;
        });
        b.box(x - 3, y + 1, z - 5, x + 3, y + 1, z - 5, PALE);
        b.box(x - 3, y + 2, z - 5, x - 1, y + 2, z - 5, GRAY);
        b.box(x + 5, y + 1, z + 2, x + 5, y + 1, z + 2, CHEST);
        b.box(x - 6, y + 1, z + 3, x - 4, y + 1, z + 4, WHITE);
        double turn = gap + Math.PI;
        for (int k = 0; k < 2; k++) { // los modulos, unidos por un pasillo
            double a = turn + (k * 2 - 1) * 0.75, mx = x + 25 * Math.cos(a), mz = z + 25 * Math.sin(a);
            double floor = Math.max(y, Math.round(top(mx, mz)));
            b.limb(x + 10 * Math.cos(a), y + 2, z + 10 * Math.sin(a), 2.4, mx, floor + 2, mz, 2.4, (px, py, pz, depth) -> depth > 1 ? py < y + 1 ? PALE : HeavenCanvas.AIR : (px + pz) % 5 == 0 ? GRAY : WHITE);
            double ex = mx + 12 * Math.cos(a), ez = mz + 12 * Math.sin(a);
            boolean torn = k == 1;
            b.limb(mx, floor + 3, mz, 4.6, ex, floor + 3, ez, 4.6, (px, py, pz, depth) -> depth > 1.1 ? py <= floor ? PALE : HeavenCanvas.AIR
                    : torn && noise(px / 4.0 + py / 5.0, pz / 4.0, 363) > 0.32 ? HeavenCanvas.AIR : Math.floorMod((int) Math.round((px - mx) * Math.cos(a) + (pz - mz) * Math.sin(a)), 6) == 0 ? ORANGE : WHITE);
            b.set(ex, floor + 6, ez, LAMP);
        }
        for (int k = 0; k < 6; k++) { // paneles solares; alguno se cayo
            double px = x + 24 * Math.cos(gap) + (k % 3 - 1) * 9, pz = z + 24 * Math.sin(gap) + (k / 3 * 2 - 1) * 5;
            double py = Math.round(top(px, pz));
            boolean down = rand(s, 30 + k) < 0.35;
            if (!down) {
                b.box(Math.floor(px), py + 1, Math.floor(pz), Math.floor(px), py + 2, Math.floor(pz), IRON);
            }
            b.slab(px, py + (down ? 0.6 : 3), pz, 3.4, 0.9, 2.2, 0, down ? 0.25 : 0.45, Brush.plain(PANEL));
        }
        tracks(b, x, z, gap + 0.6, 120, s);
    }

    /** Una antena enorme que quedo mirando a casa. */
    private void dish(Brush b, int x, int y, int z, int s) {
        double a = rand(s, 5) * 6.28, r = 13, cy = y + 19, ux = Math.cos(a) * 0.72, uy = 0.69, uz = Math.sin(a) * 0.72;
        b.pipe(x, z, 5, y - 6, y + 3, 0, Brush.plain(PALE));
        b.pipe(x, z, 2.2, y + 4, y + 13, 0, (px, py, pz, depth) -> py % 4 == 0 ? GRAY : WHITE);
        b.solid(x - 18, y + 4, z - 18, x + 18, y + 36, z + 18, (px, py, pz) -> {
            double dx = px - x, dy = py - cy, dz = pz - z, along = dx * ux + dy * uy + dz * uz, off = Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - along * along));
            return Math.max(off - r, Math.abs(along + 4 - off * off / 24) - 0.75);
        }, (px, py, pz, depth) -> noise(px / 5.0 + py / 6.0, pz / 5.0, s & 4095) > 0.62 ? HeavenCanvas.AIR : (px * 3 + py * 5 + pz) % 11 == 0 ? PALE : WHITE);
        for (int k = 0; k < 3; k++) {
            double t = k * 2.094, vx = -Math.sin(a), vz = Math.cos(a), wx = -uy * Math.cos(a), wy = 0.72, wz = -uy * Math.sin(a);
            double ox = 10 * (vx * Math.cos(t) + wx * Math.sin(t)), oy = 10 * wy * Math.sin(t), oz = 10 * (vz * Math.cos(t) + wz * Math.sin(t));
            b.limb(x + ox, cy + oy, z + oz, 0.55, x + ux * 9, cy + uy * 9, z + uz * 9, 0.55, Brush.plain(IRON));
        }
        b.ball(x + ux * 9, cy + uy * 9, z + uz * 9, 1.6, 1.6, 1.6, Brush.plain(GRAY));
        b.box(x + 6, y + 1, z - 2, x + 9, y + 3, z + 2, (px, py, pz, depth) -> depth > 0.5 ? COAL : WHITE);
    }
}
