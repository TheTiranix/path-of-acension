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
    /** El mundo termina en 1071: el agua llega casi arriba de todo y el fondo mas hondo queda a mil bloques. */
    private static final int SEA = 1050;
    /** Los fondos, de arriba para abajo: cuanto mas hondo, mas raro. FLOOR es a que altura esta cada uno y RELIEF cuanto sube y baja. */
    private static final int REEF = 0, FOREST = 1, BONES = 2, COLUMNS = 3, MEAT = 4, SILENCE = 5;
    private static final int[] FLOOR = {880, 730, 560, 400, 225, 44};
    private static final double[] RELIEF = {28, 40, 28, 10, 14, 0};
    /** El bioma de cada fondo, en la lista de abajo. */
    private static final int[] BIOME = {1, 4, 0, 5, 6, 7};

    private static final short STONE = own("abyssal_stone"), SILT = own("abyssal_silt"), BRICKS = own("cyclopean_bricks"), GLYPH = own("cyclopean_glyph"), LUMEN = own("lumen_coral"), GLOOM = own("gloom_coral");
    private static final short BONE = own("leviathan_bone[axis=y]"), BONE_X = own("leviathan_bone[axis=x]"), BONE_Z = own("leviathan_bone[axis=z]");
    private static final short FAN = own("lumen_fan[waterlogged=true]"), LURE = own("lure_stalk[waterlogged=true]"), WORMS = own("tube_worms[waterlogged=true]"), THORN = own("salt_thorn[waterlogged=false]");
    private static final short KELP = own("abyss_kelp[tip=false,waterlogged=true]"), KELP_TIP = own("abyss_kelp[tip=true,waterlogged=true]");
    private static final short WATER = id("water"), BLACKSTONE = id("blackstone"), SCULK = id("sculk"), FLESH = own("abyssal_flesh"), MAGMA = id("magma_block");
    /** Lo que crece igual pero no brilla: casi todo, menos en el bioma de los fondos encendidos. */
    private static final short[] DULL_REEF = {id("dead_tube_coral_block"), id("tube_coral_block"), id("dead_bubble_coral_block"), id("brain_coral_block")};
    private static final short[] DULL_WEED = {id("tube_coral_fan[waterlogged=true]"), id("dead_brain_coral_fan[waterlogged=true]"), id("brain_coral[waterlogged=true]"), id("dead_horn_coral[waterlogged=true]"),
            id("seagrass"), id("seagrass"), id("bubble_coral_fan[waterlogged=true]")};
    /** De cada cien plantas, cuantas brillan afuera de ese bioma. */
    private static final double LIT = 0.10;
    private static final int GLOW = 8;
    private static final short BEDROCK = id("bedrock"), BLACK = id("black_concrete"), OBSIDIAN = id("obsidian"), TRUNK = id("polished_basalt[axis=y]"), LANTERN = id("soul_lantern[hanging=false]");
    private static final short CHEST = id("chest[facing=north]"), SPAR = id("stripped_warped_hyphae[axis=y]"), PLANK = id("warped_planks");
    private static final short BARNACLE = own("barnacle_stone"), SKIN = own("pale_skin"), VEINED = own("veined_flesh"), EYE = own("abyssal_eye"), FACE = own("drowned_face");
    private static final short GRAVEL = id("gravel"), TUFF = id("tuff"), PRISMARINE = id("prismarine"), DEAD = id("dead_brain_coral_block"), MUD = id("mud"), CLAY = id("clay"), CALCITE = id("calcite");
    private static final short SOUL = id("soul_soil"), OSSEOUS = id("bone_block[axis=y]"), BASALT = id("basalt[axis=y]"), SMOOTH = id("smooth_basalt"), DEEPSLATE = id("deepslate[axis=y]");

    private TidalShape() {
        super(0, 1071, 240, 430, "tidal_ossuary", "tidal_reef", "tidal_trench", "tidal_city", "tidal_forest", "tidal_columns", "tidal_flesh", "tidal_silence", "tidal_glow");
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

    /** Que fondo es: la parte entera es cual, y lo que sigue, cuanto falta para el que viene. */
    private static double stage(double x, double z) {
        double n = field(x, z, 1000, 403) + 0.10 + 0.05 * noise(x / 90, z / 90, seed + 417);
        return 5.999 / (1 + Math.exp(-STEEP * n));
    }

    /** 0 en lo llano de cada fondo y 1 al llegar al siguiente: en el medio, un paredon. */
    private static double cliff(double stage) {
        return ease(0.72, 1, stage - Math.floor(stage));
    }

    private static double plain(double stage) {
        int k = (int) stage;
        return lerp(FLOOR[k], FLOOR[Math.min(SILENCE, k + 1)], cliff(stage));
    }

    /** El fondo de ese lugar, contando la mitad de abajo del paredon como del siguiente. */
    private static int zone(double x, double z) {
        double stage = stage(x, z);
        return Math.min(SILENCE, (int) stage + (cliff(stage) > 0.5 ? 1 : 0));
    }

    private static double reef(double x, double z) {
        double stage = stage(x, z);
        return stage >= 1 ? 0 : (1 - cliff(stage)) * (1 - trench(x, z));
    }

    /** Los fondos encendidos: manchas de unos cientos de bloques donde todo lo que crece brilla. */
    private static boolean isGlowing(double x, double z) {
        return field(x, z, 430, 428) > 0.42 && zone(x, z) < COLUMNS;
    }

    private static boolean isLit(double x, double z, int s) {
        return isGlowing(x, z) || rand(s, 900) < LIT;
    }

    /** Ese coral, o uno apagado. */
    private static short coral(boolean lit, short bright, int s) {
        return lit ? bright : DULL_REEF[(int) (rand(s, bright) * DULL_REEF.length)];
    }

    /** Donde esta la ciudad de esa celda, o null si no hay. */
    private static int[] city(int i, int j) {
        int s = hash(i, seed + 404, j);
        return rand(s, 3) > 0.45 ? null : new int[] {(int) ((i + 0.25 + 0.5 * rand(s, 1)) * 1150), (int) ((j + 0.25 + 0.5 * rand(s, 2)) * 1150), s};
    }

    /** Para que a cada fondo le toque mas o menos el mismo lugar. */
    private static final double STEEP = 3.2;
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
        double trench = trench(x, z), stage = stage(x, z), cliff = cliff(stage), h = plain(stage);
        int k = (int) stage, next = Math.min(SILENCE, k + 1);
        h += lerp(RELIEF[k], RELIEF[next], cliff) * (noise(x / 210, z / 210, seed + 406) + 0.45 * noise(x / 66, z / 66, seed + 407) + 0.15 * noise(x / 19, z / 19, seed + 408));
        double rough = k == SILENCE ? 0 : k == MEAT ? 1 - cliff : 1; // el ultimo fondo es liso del todo
        h += rough * 0.8 * noise(x / 7, z / 7, 409);
        double crag = k > BONES ? 0 : ease(0.42, 0.95, field(x, z, 260, 410));
        if (crag > 0) {
            h += crag * (1 - cliff) * (22 + 26 * Math.abs(noise(x / 27, z / 27, 411)));
        }
        if (cliff > 0 && cliff < 1) {
            h += 4 * cliff * (1 - cliff) * 22 * noise(x / 17, z / 17, 418); // los paredones, con salientes
        }
        double columns = k == COLUMNS ? 1 - cliff : k == BONES ? cliff : 0, meat = k == MEAT ? 1 - cliff : k == COLUMNS ? cliff : 0;
        if (columns > 0.3) {
            h += columns * column(x, z);
        }
        if (meat > 0) {
            double warp = 9 * noise(x / 50, z / 50, 419);
            h += meat * 15 * Brush.sq(1 - Math.abs(noise((x + warp) / 34, (z - warp) / 34, seed + 425))); // pliegues
        }
        int[] city = city((int) Math.floor(x / 1150), (int) Math.floor(z / 1150));
        double town = city == null ? 0 : ease(CITY + 40, CITY - 10, Math.hypot(x - city[0], z - city[1]));
        if (town > 0) { // siempre hundida: si el fondo es alto, esta en un pozo
            h = lerp(h, Math.min(FLOOR[BONES], plain(stage(city[0], city[1]))) + 1.5 * noise(x / 40, z / 40, 412), town);
        }
        // la fosa baja en escalones
        double floor = 11 + 5 * noise(x / 44, z / 44, 413) + 2 * noise(x / 13, z / 13, 414), step = Math.floor(trench * 5) / 5, in = trench * 5 - Math.floor(trench * 5);
        h = lerp(h, floor, clamp(lerp(trench, step + Math.pow(in, 4) / 5, 0.75), 0, 1));
        double[] isle = isle((int) Math.floor(x / 560), (int) Math.floor(z / 560));
        if (isle != null) {
            double a = Math.atan2(z - isle[1], x - isle[0]), r = isle[2] * (1 + 0.28 * noise(Math.cos(a) * 1.7 + 5, Math.sin(a) * 1.7 + 5, (int) isle[3] & 4095));
            double t = Math.hypot(x - isle[0], z - isle[1]) / r;
            double near = ease(166, 110, Math.hypot(x - isle[0], z - isle[1])); // antes de llegar a la celda de al lado
            if (near > 0) {
                double land = SEA + 1.5 + 2.2 * Math.max(0, 1 - t) + 1.2 * noise(x / 15, z / 15, 415) * ease(1.1, 0.7, t); // apenas asoman
                double slope = t < 1 ? land : SEA + 1.5 - (SEA - 40) * (1 - Math.exp(-(t - 1) * 1.9)) + 5 * noise(x / 12, z / 12, 416) * Math.min(1, t - 1);
                h = Math.max(h, lerp(h, slope, near));
            }
        }
        return h;
    }

    /** Columnas de basalto pegadas unas a otras: la altura de la que pisa ese punto. */
    private static double column(double x, double z) {
        double tall = ease(-0.35, 0.65, noise(x / 75, z / 75, seed + 426)), best = 1e9, high = 0;
        int ci = (int) Math.floor(x / 7), cj = (int) Math.floor(z / 7);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                int s = hash(i, seed + 427, j);
                double d = Brush.sq((i + 0.15 + 0.7 * rand(s, 1)) * 7 - x) + Brush.sq((j + 0.15 + 0.7 * rand(s, 2)) * 7 - z);
                if (d < best) {
                    best = d;
                    high = rand(s, 3);
                }
            }
        }
        return Math.floor((5 + 62 * tall * tall) * high);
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
        return town(x, z) > 0.5 ? 3 : trench(x, z) > 0.4 ? 2 : isGlowing(x, z) ? GLOW : BIOME[zone(x, z)];
    }

    @Override
    public HeavenCanvas draw(int chunkX, int chunkZ) {
        Brush b = new Brush(chunkX, chunkZ, minY, maxY);
        int[] tops = new int[18 * 18]; // con un borde de uno, para saber cuanto baja cada costado
        for (int i = 0; i < tops.length; i++) {
            tops[i] = (int) Math.round(top(b.c.x0 - 1 + i % 18, b.c.z0 - 1 + i / 18));
        }
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                int at = (z - b.c.z0 + 1) * 18 + x - b.c.x0 + 1, top = tops[at], low = Math.min(Math.min(tops[at - 1], tops[at + 1]), Math.min(tops[at - 18], tops[at + 18]));
                double slope = Math.abs(tops[at + 1] - tops[at - 1]) + Math.abs(tops[at + 18] - tops[at - 18]), grain = rand(hash(x, 420, z), 1);
                int zone = trench(x, z) > 0.4 ? SILENCE + 1 : zone(x, z);
                boolean bare = slope > 3.2 + grain && zone != COLUMNS && zone != MEAT, dry = top > SEA;
                double spill = noise(x / 31.0, z / 31.0, 421) + 0.4 * noise(x / 9.0, z / 9.0, 422), twist = 3 * noise(x / 40.0, z / 40.0, 423);
                int crust = zone == MEAT ? 14 : zone == COLUMNS ? 40 : 2 + (int) (2 * grain);
                for (int y = 0; y <= Math.max(SEA, top); y++) {
                    short block;
                    if (y > top) {
                        block = WATER;
                    } else if (y < 2 && y < 1 + (hash(x, y, z) & 1)) {
                        block = BEDROCK;
                    } else if (!bare && top - y < crust) {
                        block = dry ? spill > 0.4 ? BLACKSTONE : SILT : crust(zone, x, y, z, top, spill, grain);
                    } else {
                        block = y < low - 8 ? STONE : rock(x, y, z, twist); // mas adentro no se ve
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
        spots(b.c, 230, 40, 433, (x, z, s) -> adrift(b, x, z, s));
        return b.c;
    }

    /** Lo que se pisa en cada fondo. */
    private static short crust(int zone, int x, int y, int z, int top, double spill, double grain) {
        double patch = noise(x / 23.0, z / 23.0, 428) + 0.35 * noise(x / 6.0, z / 6.0, 429);
        return switch (zone) {
            case REEF -> patch > 0.55 ? PRISMARINE : patch < -0.55 ? DEAD : spill > 0.45 ? GRAVEL : spill < -0.6 ? BARNACLE : SILT;
            case FOREST -> patch > 0.45 ? MUD : patch < -0.6 ? CLAY : spill > 0.65 ? GRAVEL : spill < -0.65 ? BARNACLE : SILT;
            case BONES -> top == y && spill > 0.72 ? SCULK : patch > 0.62 ? CALCITE : patch < -0.66 ? SOUL : grain > 0.985 ? OSSEOUS : SILT;
            case COLUMNS -> top == y ? patch > 0.4 ? BARNACLE : SMOOTH : patch < -0.4 ? BLACKSTONE : BASALT;
            case MEAT -> top == y && grain > 0.9965 ? EYE : Math.abs(noise(x / 13.0, z / 13.0, 433) + 0.3 * noise(x / 5.0, z / 5.0, 434)) < 0.11 ? VEINED : patch > 0.85 ? SCULK : FLESH;
            case SILENCE -> Math.floorMod(x, 24) == 0 || Math.floorMod(z, 24) == 0 ? BLACK : top == y && grain > 0.988 ? FACE : SKIN; // una cuadricula perfecta, a mil bloques de profundidad
            default -> top == y && spill > 0.72 ? SCULK : patch > 0.6 ? VEINED : patch < -0.6 ? BLACKSTONE : SILT;
        };
    }

    /** La piedra de los paredones, que cambia al bajar: percebes y toba arriba, pizarra en el medio, y abajo empieza a asomar la carne. */
    private static short rock(int x, int y, int z, double twist) {
        double bed = Math.sin(y * 0.42 + twist), blot = noise((x + y * 0.6) / 14.0, (z - y * 0.5) / 14.0, 435);
        if (y > 620) {
            return blot > 0.55 ? BARNACLE : bed < -0.92 ? TUFF : STONE;
        }
        if (y > 300) {
            return blot > 0.6 ? DEEPSLATE : bed < -0.8 ? SILT : STONE;
        }
        return y > 18 && blot > 0.62 ? VEINED : bed < -0.8 || y < 18 ? SILT : blot < -0.6 ? BLACKSTONE : STONE;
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
        double stage = stage(x, z);
        if (cliff(stage) > 0.02 || trench(x, z) > 0 || trench(x + 30, z) + trench(x - 30, z) + trench(x, z + 30) + trench(x, z - 30) > 0.3) {
            return null; // en un paredon no se sostiene nada
        }
        return switch ((int) stage) {
            case REEF -> pick < 0.40 ? "tidal_wreck" : pick < 0.62 ? "tidal_skull" : null;
            case FOREST -> pick < 0.30 ? "tidal_wreck" : pick < 0.60 ? "tidal_monolith" : pick < 0.80 ? "tidal_leviathan" : null;
            case BONES -> pick < 0.58 ? "tidal_leviathan" : pick < 0.82 ? "tidal_skull" : pick < 0.92 ? "tidal_smokers" : "tidal_monolith";
            case COLUMNS -> pick < 0.60 ? "tidal_smokers" : pick < 0.75 ? "tidal_tentacles" : null;
            case MEAT -> pick < 0.55 ? "tidal_maw" : pick < 0.75 ? "tidal_gaze" : pick < 0.92 ? "tidal_tentacles" : null;
            default -> pick < 0.27 ? "tidal_hands" : pick < 0.50 ? "tidal_face" : pick < 0.68 ? "tidal_graves" : pick < 0.80 ? "tidal_stair" : pick < 0.90 ? "tidal_gaze" : null;
        };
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
            case "tidal_maw" -> maw(b, x, y, z, 13 + 12 * rand(s, 5));
            case "tidal_gaze" -> gaze(b, x, y, z, 15 + 12 * rand(s, 5), turn);
            case "tidal_hands" -> hands(b, x, y, z, s);
            case "tidal_face" -> face(b, x, y, z, 17 + 15 * rand(s, 5), turn);
            case "tidal_graves" -> graves(b, x, (int) Math.round(y), z, s);
            case "tidal_stair" -> stair(b, x, (int) Math.round(y), z, 150 + (int) (170 * rand(s, 5)), turn);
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

    // ---------------------------------------------------------------- lo que no deberia estar

    /** Una boca en el piso, con dos hileras de dientes y algo que mira desde el fondo de la garganta. */
    private static void maw(Brush b, double x, double y, double z, double r) {
        b.solid(x - r - 12, y - 1.8 * r, z - r - 12, x + r + 12, y + 9, z + r + 12, (px, py, pz) -> {
            double d = Math.hypot(px - x, pz - z);
            return d > r + 11 ? 1 : py - y - 7.5 * Math.exp(-Brush.sq((d - r - 1) / 4.5)); // los labios
        }, (px, py, pz, depth) -> Math.abs(noise(px / 9.0 + py / 8.0, pz / 9.0, 470)) < 0.14 ? VEINED : FLESH);
        b.ball(x, y + 3, z, r, 1.55 * r, r, Brush.plain(WATER));
        for (int ring = 0; ring < 2; ring++) {
            double w = r * (0.97 - 0.13 * ring), base = y + 4 - 0.55 * r * ring;
            int n = (int) (w * 6.28 / 4.2);
            for (int i = 0; i < n; i++) {
                double a = (i + 0.5 * ring) * 6.28 / n, tall = 0.42 * r * (0.75 + 0.25 * Math.sin(i * 2.1));
                b.limb(x + w * Math.cos(a), base, z + w * Math.sin(a), 1.7, x + (w - 0.55 * tall) * Math.cos(a), base + tall, z + (w - 0.55 * tall) * Math.sin(a), 0.35, Brush.plain(BONE));
            }
        }
        eyeball(b, x, y - 1.28 * r, z, 0.36 * r, 0);
    }

    /** Un ojo enterrado que mira para arriba. */
    private static void gaze(Brush b, double x, double y, double z, double r, double turn) {
        b.solid(x - r - 7, y - 6, z - r - 7, x + r + 7, y + 7, z + r + 7, (px, py, pz) -> {
            double d = Math.hypot(px - x, pz - z);
            return d > r + 6.5 ? 1 : py - y - 6 * Math.exp(-Brush.sq((d - r - 1.5) / 2.8)); // los parpados
        }, (px, py, pz, depth) -> Math.floorMod((int) (Math.atan2(pz - z, px - x) * 14), 3) == 0 ? VEINED : FLESH);
        eyeball(b, x, y - 0.55 * r, z, r, turn);
    }

    /** Blanco, iris que alumbra y una pupila partida, siempre hacia arriba. */
    private static void eyeball(Brush b, double x, double y, double z, double r, double turn) {
        double ct = Math.cos(turn), st = Math.sin(turn);
        b.ball(x, y, z, r, r, r, (px, py, pz, depth) -> {
            double u = (px - x) * ct + (pz - z) * st, w = (pz - z) * ct - (px - x) * st, d = Math.hypot(u, w) / r, a = Math.atan2(w, u);
            if (depth > 2 || py < y) {
                return SKIN;
            }
            boolean slit = Math.abs(w) / r < 0.10 * Math.sqrt(Math.max(0, 1 - Brush.sq(u / r / 0.42)));
            return slit || d > 0.46 && d < 0.51 ? BLACK : d < 0.46 ? Math.floorMod((int) Math.floor(a * 9), 3) == 0 ? GLOOM : LUMEN : Math.abs(noise(a * 5, d * 4, 471)) < 0.07 ? VEINED : SKIN;
        });
    }

    private static void hands(Brush b, double x, double y, double z, int s) {
        int n = 1 + (int) (4.6 * rand(s, 6));
        for (int i = 0; i < n; i++) {
            double a = i * 2.4 + rand(s, 7) * 6.28, d = i == 0 ? 0 : 20 + 9 * i;
            hand(b, x + d * Math.cos(a), y, z + d * Math.sin(a), (i == 0 ? 15 : 8) + 9 * rand(s, 10 + i), rand(s, 20 + i) * 6.28, rand(s, 30 + i));
        }
    }

    /** Una mano que sale del piso; grip: de 0, abierta, a 1, cerrandose. */
    private static void hand(Brush b, double x, double y, double z, double r, double turn, double grip) {
        double fx = Math.cos(turn), fz = Math.sin(turn), sx = -fz, sz = fx, wrist = y + 0.9 * r, knuckles = wrist + 1.15 * r;
        Brush.Paint skin = (px, py, pz, depth) -> Math.abs(noise(px / 5.0 + py / 7.0, pz / 5.0, 472)) < 0.06 ? VEINED : SKIN;
        b.limb(x, y - 3, z, 0.36 * r, x, wrist, z, 0.27 * r, skin);
        b.solid(x - r, wrist - 0.2 * r, z - r, x + r, knuckles + 0.2 * r, z + r, (px, py, pz) -> {
            double u = (px - x) * fx + (pz - z) * fz, w = (px - x) * sx + (pz - z) * sz, v = (py - wrist) / (knuckles - wrist), wide = (0.34 + 0.22 * clamp(v, 0, 1)) * r;
            return (Math.sqrt(Brush.sq(u / (0.21 * r)) + Brush.sq(w / wide) + Math.pow(Math.abs(2 * v - 1), 5)) - 1) * 0.21 * r;
        }, skin);
        for (int i = 0; i < 5; i++) {
            boolean thumb = i == 4;
            double off = thumb ? 0.5 : (i - 1.5) * 0.29, long_ = (thumb ? 0.36 : 0.52 - 0.07 * Math.abs(i - 1.3)) * r, w = (thumb ? 0.14 : 0.125) * r;
            double px = x + sx * off * r, pz = z + sz * off * r, py = thumb ? wrist + 0.35 * r : knuckles - 0.1 * r, bend = thumb ? 0.5 : 0.12 + 0.2 * grip;
            for (int k = 0; k < 3; k++) {
                double aside = thumb ? 0.62 - 0.25 * k : (i - 1.5) * 0.10, ahead = Math.sin(bend), up = Math.cos(bend), l = long_ * (1 - 0.14 * k);
                double nx = px + (fx * ahead + sx * aside) * l, ny = py + up * l, nz = pz + (fz * ahead + sz * aside) * l;
                b.limb(px, py, pz, w * (1 - 0.13 * k), nx, ny, nz, w * (0.87 - 0.13 * k), skin);
                px = nx;
                py = ny;
                pz = nz;
                bend += 0.25 + 0.75 * grip;
            }
        }
    }

    /** Una cara a medio enterrar, boca arriba, con la boca abierta. */
    private static void face(Brush b, double x, double y, double z, double r, double turn) {
        double ct = Math.cos(turn), st = Math.sin(turn);
        b.solid(x - 1.3 * r, y - 0.5 * r, z - 1.3 * r, x + 1.3 * r, y + 0.75 * r, z + 1.3 * r, (px, py, pz) -> {
            double u = (px - x) * ct + (pz - z) * st, w = (pz - z) * ct - (px - x) * st, v = py - y; // u: hacia la frente
            double jaw = u < 0 ? 1 - 0.22 * Brush.sq(u / r) : 1, head = (Math.sqrt(Brush.sq(u / (1.22 * r)) + Brush.sq(w / (0.80 * r * jaw)) + Brush.sq(v / (0.46 * r))) - 1) * 0.46 * r;
            double brow = Math.sqrt(Brush.sq((u - 0.46 * r) / 1.1) + Brush.sq((Math.abs(w) - 0.30 * r) / 2.0) + Brush.sq(v - 0.42 * r)) - 0.09 * r;
            double t = clamp((0.40 * r - u) / (0.52 * r), 0, 1), nose = Math.sqrt(Brush.sq(w / (0.7 + 0.8 * t)) + Brush.sq(v - 0.40 * r - 0.15 * r * t) + Brush.sq(Math.max(0, u - 0.40 * r) + Math.max(0, -0.12 * r - u))) - 0.085 * r;
            double eyes = Math.sqrt(Brush.sq(u - 0.28 * r) + Brush.sq((Math.abs(w) - 0.32 * r) / 1.35) + Brush.sq((v - 0.44 * r) / 1.6)) - 0.145 * r;
            double mouth = Math.sqrt(Brush.sq((u + 0.55 * r) / 1.25) + Brush.sq(w / 1.1) + Brush.sq((v - 0.40 * r) / 2.4)) - 0.19 * r;
            return Math.max(Math.min(head, Math.min(brow, nose)), Math.max(-eyes, -mouth));
        }, (px, py, pz, depth) -> Math.abs(noise(px / 7.0, pz / 7.0, 473)) < 0.05 ? VEINED : SKIN);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(x + 0.28 * r * ct - 0.32 * r * side * st, y + 0.24 * r, z + 0.28 * r * st + 0.32 * r * side * ct, 0.09 * r, 0.06 * r, 0.09 * r, Brush.plain(LUMEN));
        }
    }

    /** Lapidas todas iguales, en filas perfectas, mirando para el mismo lado. Menos una. */
    private static void graves(Brush b, int x, int y, int z, int s) {
        int odd = (int) (rand(s, 6) * 289);
        for (int i = 0; i < 289; i++) {
            int px = x + (i % 17 - 8) * 6, pz = z + (i / 17 - 8) * 6;
            if (i == odd) {
                b.box(px, y - 1, pz - 1, px, y, pz + 1, WATER); // un pozo abierto
                b.box(px, y + 1, pz + 2, px, y + 1, pz + 2, CHEST);
            } else {
                b.box(px - 1, y + 1, pz, px + 1, y + 4, pz, (qx, qy, qz, depth) -> qx == px && qy == y + 3 ? FACE : OBSIDIAN);
            }
        }
    }

    /** Una escalera caracol que sube hacia la oscuridad y termina en una puerta sin nada del otro lado. */
    private static void stair(Brush b, int x, int y, int z, int high, double turn) {
        b.pipe(x, z, 1.5, y, y + high, 0, Brush.plain(BRICKS));
        for (int k = 0; k < high * 2; k++) {
            double a = turn + k * 0.12, py = y + 1 + k / 2;
            for (double d = 1.5; d <= 6; d += 0.7) {
                b.set(x + d * Math.cos(a), py, z + d * Math.sin(a), d > 5.2 && k % 26 == 0 ? GLYPH : BRICKS);
            }
        }
        b.pipe(x, z, 6.5, y + high, y + high, 0, Brush.plain(BRICKS));
        b.box(x - 2, y + high + 1, z, x + 2, y + high + 6, z, (px, py, pz, depth) -> Math.abs(px - x) < 2 && py < y + high + 6 ? BLACK : GLYPH);
    }

    // ---------------------------------------------------------------- lo que vive

    /** Salen de la fosa y algunos llegan hasta arriba del agua. */
    private void tentacles(Brush b, int x, double y, int z, int s) {
        int n = 3 + (int) (4 * rand(s, 6));
        for (int i = 0; i < n; i++) {
            double a = i * 6.28 / n + rand(s, 10 + i), px = x + 9 * Math.cos(a), pz = z + 9 * Math.sin(a), py = y - 4, r = 4.2 + 2.6 * rand(s, 20 + i), goal = rand(s, 30 + i) < 0.3 ? SEA + 10 - y : 60 + 420 * rand(s, 40 + i) * rand(s, 40 + i);
            r *= 1 + goal / 900;
            double lean = 0.35 + 0.5 * rand(s, 50 + i), spin = (rand(s, 60 + i) - 0.5) * 0.5;
            int steps = 16 + (int) (goal / 30);
            double thin = Math.pow(0.90, 16.0 / steps), aside = 7 * lean * 16 / steps;
            for (int k = 0; k < steps; k++) {
                double t = (k + 1.0) / steps, curl = t > 0.72 ? (t - 0.72) * 9 : 0;
                double nx = px + aside * Math.cos(a), nz = pz + aside * Math.sin(a), ny = py + goal / steps * (curl > 0 ? Math.cos(curl * 1.3) * 1.2 : 1.05), nr = Math.max(0.6, r * thin);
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
        int zone = zone(x, z);
        boolean lit = isLit(x, z, s);
        if (zone == SILENCE && trench(x, z) < 0.3) {
            return; // ahi no crece nada
        }
        if (zone == MEAT) { // tallos que terminan en un ojo
            for (int k = 0; k < 3 && pick < 0.5; k++) {
                double a = k * 2.1 + s, px = x + 3.5 * k * Math.cos(a), pz = z + 3.5 * k * Math.sin(a), py = top(px, pz), h = 5 + 11 * rand(s, 60 + k), lean = 2.5 * (rand(s, 65 + k) - 0.5);
                b.limb(px, py - 1, pz, 1.0, px + lean, py + h, pz - lean, 0.6, Brush.plain(VEINED));
                b.ball(px + lean, py + h + 1, pz - lean, 1.7, 1.7, 1.7, (qx, qy, qz, depth) -> depth < 1.2 && (hash(qx, qy, qz) & 1) == 0 ? EYE : SKIN);
            }
            return;
        }
        if (reef < 0.3 && !isGlowing(x, z)) {
            if (pick < 0.30) {
                branches(b, x, y, z, s, 0.75, coral(lit, pick < 0.12 ? LUMEN : GLOOM, s));
            } else if (pick < 0.44) {
                b.ball(x, y, z, 3 + 3 * rand(s, 5), 2 + 2.5 * rand(s, 6), 3 + 3 * rand(s, 7), (px, py, pz, depth) -> depth < 1 && noise(px / 3.0, pz / 3.0, 443) > 0.45 ? SCULK : STONE);
            }
            return;
        }
        boolean blue = noise(x / 90.0, z / 90.0, 444) > 0;
        short main = coral(lit, blue ? LUMEN : GLOOM, s), other = coral(lit, blue ? GLOOM : LUMEN, s);
        if (pick < 0.34) {
            double h = 7 + 9 * rand(s, 5), r = 6 + 6 * rand(s, 6);
            b.limb(x, y - 2, z, 2.2, x + 1, y + h, z, 1.3, Brush.plain(STONE));
            for (int k = 0; k < 3; k++) { // mesas, una arriba de la otra
                double w = r * (1 - 0.27 * k), ty = y + h + 3.2 * k - 3, ox = 2.5 * Math.cos(k * 2.2 + s), oz = 2.5 * Math.sin(k * 2.2 + s);
                b.ball(x + ox, ty, z + oz, w, 1.3, w, (px, py, pz, depth) -> py > ty ? main : STONE);
                for (int q = 0; q < 5; q++) {
                    b.set(x + ox + (w - 1.5) * Math.cos(q * 1.26), ty + 2, z + oz + (w - 1.5) * Math.sin(q * 1.26), lit ? FAN : DULL_WEED[(s >>> q & 7) % DULL_WEED.length]);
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
        boolean wood = zone(x, z) == FOREST;
        double pick = rand(s, 3), forest = field(x, z, 120, 450) + (wood ? 0.45 : 0), reef = reef(x, z), deep = trench(x, z);
        int y = (int) Math.round(top(x, z));
        if (y > SEA) {
            if (pick < 0.05 && b.c.get(x, y + 1, z) == HeavenCanvas.AIR) {
                b.c.set(x, y + 1, z, THORN);
            }
        } else if (y > SEA - 8 || town(x, z) > 0.6 && pick > 0.1) {
            return;
        } else if (zone(x, z) >= MEAT && deep < 0.3) {
            return;
        } else if (forest > 0.36 && deep < 0.3 && pick < 0.62 && !isGlowing(x, z)) {
            int h = (int) Math.min(SEA - 6 - y, 7 + (wood ? 95 : 26) * rand(s, 4) * ease(0.3, 0.8, forest));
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
        } else if (reef > 0.4 || isGlowing(x, z) ? pick < 0.42 : deep > 0.5 ? pick < 0.10 : pick < 0.045) {
            plant(b, x, z, !isLit(x, z, s) ? DULL_WEED[(int) (rand(s, 6) * DULL_WEED.length)] : rand(s, 5) < 0.5 ? FAN : rand(s, 5) < 0.8 ? LURE : WORMS);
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

    /** Una isla que no llega a la superficie ni toca el fondo: queda suspendida en el agua, con su pradera arriba y la roca colgando abajo. */
    private void adrift(Brush b, int x, int z, int s) {
        double r = 9 + 15 * rand(s, 5), floor = 0;
        for (int i = 0; i < 9; i++) {
            floor = Math.max(floor, top(x + (i % 3 - 1) * r, z + (i / 3 - 1) * r));
        }
        double thick = 0.75 * r, room = SEA - 16 - floor - thick - 12;
        if (rand(s, 3) > 0.55 || room < 6 || town(x, z) > 0) {
            return;
        }
        double y = floor + thick + 12 + room * rand(s, 4);
        boolean lit = isLit(x, z, s);
        b.solid(x - r - 3, y - thick * 1.6, z - r - 3, x + r + 3, y + 3, z + r + 3, (px, py, pz) -> {
            double far = Math.hypot(px - x, pz - z) / (r * (1 + 0.22 * noise(px / 9.0, pz / 9.0, 434))), up = py - y - 1.6 * noise(px / 11.0, pz / 11.0, 435);
            double hang = thick * (1 - far * far) * (0.65 + 0.6 * Math.abs(noise(px / 4.5, pz / 4.5, 436))); // abajo, puntas de roca
            return Math.max(up, Math.max(-up - hang, (far - 1) * r));
        }, (px, py, pz, depth) -> py > y - 2.5 ? SILT : rock(px, py, pz, 0));
        for (int i = 0; i < r * r * 0.9; i++) {
            double a = rand(s, 100 + i) * 6.28, d = r * 0.9 * Math.sqrt(rand(s, 600 + i));
            int px = (int) Math.floor(x + d * Math.cos(a)), pz = (int) Math.floor(z + d * Math.sin(a));
            if (px < b.c.x0 || px >= b.c.x0 + 16 || pz < b.c.z0 || pz >= b.c.z0 + 16) {
                continue;
            }
            for (int py = (int) y + 3; py > y - 4; py--) {
                if (b.c.get(px, py, pz) == SILT && b.c.get(px, py + 1, pz) == WATER) {
                    int high = i % 6 == 0 ? 3 + (int) (7 * rand(s, 1200 + i)) : 0;
                    for (int k = 1; k <= high; k++) {
                        b.c.set(px, py + k, pz, k == high ? KELP_TIP : KELP);
                    }
                    if (high == 0) {
                        b.c.set(px, py + 1, pz, lit ? FAN : DULL_WEED[i % DULL_WEED.length]);
                    }
                    break;
                }
            }
        }
    }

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
