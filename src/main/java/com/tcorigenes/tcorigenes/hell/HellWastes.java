// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.heaven.Sight;
import com.tcorigenes.tcorigenes.hell.HellShape.Limb;
import java.util.ArrayList;
import java.util.List;
import static com.tcorigenes.tcorigenes.heaven.HeavenCanvas.id;
import static com.tcorigenes.tcorigenes.hell.HellShape.S;
import static com.tcorigenes.tcorigenes.hell.HellShape.clamp;
import static com.tcorigenes.tcorigenes.hell.HellShape.hash;
import static com.tcorigenes.tcorigenes.hell.HellShape.noise;
import static com.tcorigenes.tcorigenes.hell.HellShape.rand;
import static com.tcorigenes.tcorigenes.hell.HellShape.smooth;
import static com.tcorigenes.tcorigenes.hell.HellShape.sq;

/**
 * El Infierno lejos del cuerpo de Deiros: no termina nunca, y es distinto en cada mundo. Es donde cayeron los otros angeles que lo siguieron. Todo en
 * bloques reales. Sin clases de Minecraft, como HellShape.
 */
public final class HellWastes {
    /** Semilla del mundo (ver MapUpdate). */
    public static volatile int seed;
    /** Hasta donde manda el cuerpo de Deiros y desde donde manda el paramo, medido desde el centro del cuerpo. */
    static final double FROM = 950, TO = 1230;
    private static final int LAKE = HellShape.LAKE;
    private static final int CELL = 172, SCRUB = 38, WOOD = 14;

    private static final short BONE = id("bone_block[axis=y]"), BASALT = id("basalt[axis=y]"), SMOOTH_BASALT = id("smooth_basalt"), BLACKSTONE = id("blackstone"), TUFF = id("tuff");
    private static final short SOUL = id("soul_soil"), MAGMA = id("magma_block"), LAVA = id("lava"), LIGHT = id("shroomlight"), WART = id("nether_wart_block"), RED = id("red_concrete");
    private static final short HYPHAE = id("crimson_hyphae[axis=y]"), RED_CLAY = id("red_terracotta"), PACKED = id("packed_ice"), BLUE = id("blue_ice"), SNOW = id("snow_block");
    private static final short BRICKS = id("polished_blackstone_bricks"), CRACKED = id("cracked_polished_blackstone_bricks"), RED_BRICKS = id("red_nether_bricks"), GILDED = id("gilded_blackstone");
    private static final short BRICK_SLAB = id("polished_blackstone_brick_slab[type=bottom]"), BARS = id("iron_bars"), FIRE = id("soul_fire"), SOUL_LANTERN = id("soul_lantern[hanging=false]");
    private static final short CHEST = id("chest[facing=north]"), OBSIDIAN = id("obsidian"), CRYING = id("crying_obsidian"), DEEP = id("deepslate");

    private static final short ORE = id("tcorigenes:cosmisium_ore"), SOUL_SAND = id("soul_sand");
    /** De cada cien pedazos de mapa del bosque de almas, cuantos tienen una veta de cosmisium: sale un 60% menos que el diamante. */
    private static final double VEINS = 0.42;

    private HellWastes() {
    }

    // ---------------------------------------------------------------- que hay en cada lugar

    private static double field(double x, double z, double size, int salt) {
        int s = seed + salt * 7919;
        return noise(x / size, z / size, s) + 0.45 * noise(x / size * 2.3, z / size * 2.3, s + 1);
    }

    /** 0 en lo de Deiros, 1 en el paramo. */
    static double wild(double x, double z) {
        return smooth(clamp((Math.hypot(x, z - 40 * S) - FROM) / (TO - FROM), 0, 1));
    }

    private static double sea(double x, double z) {
        return smooth(clamp((-0.36 - field(x, z, 560, 1)) / 0.14, 0, 1));
    }

    private static double frost(double x, double z) {
        return smooth(clamp((field(x, z, 640, 2) - 0.34) / 0.1, 0, 1)) * (1 - sea(x, z));
    }

    private static double flesh(double x, double z) {
        return smooth(clamp((field(x, z, 560, 3) - 0.34) / 0.1, 0, 1)) * (1 - sea(x, z)) * (1 - frost(x, z));
    }

    private static double peaks(double x, double z) {
        return smooth(clamp((field(x, z, 540, 4) - 0.10) / 0.4, 0, 1)) * (1 - sea(x, z)) * (1 - frost(x, z)) * (1 - 0.7 * flesh(x, z));
    }

    /** El bosque de almas: los que se quitaron la vida, uno al lado del otro. */
    private static double souls(double x, double z) {
        return smooth(clamp((field(x, z, 430, 6) - 0.30) / 0.1, 0, 1)) * (1 - sea(x, z)) * (1 - frost(x, z)) * (1 - flesh(x, z)) * (1 - peaks(x, z));
    }

    /** El bioma del paramo en ese lugar. */
    static HellShape.Zone zone(double x, double z) {
        return sea(x, z) > 0.5 ? HellShape.Zone.FIRE : frost(x, z) > 0.5 ? HellShape.Zone.FROST : flesh(x, z) > 0.5 ? HellShape.Zone.FLESH
                : souls(x, z) > 0.5 ? HellShape.Zone.SOULS : field(x, z, 300, 5) > 0.45 ? HellShape.Zone.FEATHERS : HellShape.Zone.ASH;
    }

    /** Altura del suelo. Lo que queda debajo de LAKE se llena de lava. */
    static double top(double x, double z) {
        double sea = sea(x, z), frost = frost(x, z), flesh = flesh(x, z), peaks = peaks(x, z);
        double h = 118 + 11 * noise(x / 120, z / 120, 101) + 5 * noise(x / 37, z / 37, 102) + 1.6 * noise(x / 11, z / 11, 103);
        h += flesh * (9 * Math.abs(noise(x / 21, z / 21, 104)) - 2);
        if (peaks > 0) {
            double ridge = 1 - Math.min(1, Math.abs(noise(x / 150, z / 150, 105) + 0.45 * noise(x / 58, z / 58, 106)));
            int cx = (int) Math.floor(x / 5), cz = (int) Math.floor((z + cx % 2 * 2.5) / 5); // columnas de basalto
            h += peaks * (Math.pow(ridge, 2.6) * 165 + 7 * rand(hash(cx, 107, cz), 1));
        }
        double river = Math.abs(noise(x / 330, z / 330, seed + 108) + 0.3 * noise(x / 90, z / 90, 109));
        double bed = smooth(clamp((0.115 - river) / 0.07, 0, 1)) * (1 - frost);
        h += (LAKE - 7 - h) * bed;
        if (sea > 0) {
            double isle = Math.max(0, noise(x / 46, z / 46, 110) + 0.5 * noise(x / 15, z / 15, 111) - 0.5);
            h += (84 + 12 * noise(x / 40, z / 40, 112) + 125 * isle - h) * sea;
        }
        return h + (LAKE + 3 + 1.3 * noise(x / 26, z / 26, 113) - h) * frost;
    }

    /** El bloque de una columna: deep es cuanto falta para la superficie, o -1 para dejar el que ya estaba. */
    static short skin(int x, int z, int y, int deep, double patch) {
        if (deep > 9) {
            return -1;
        }
        double frost = frost(x, z), grain = 0.25 * (rand(hash(x, 114, z), 1) - 0.5);
        if (frost + grain > 0.5) {
            double crack = Math.abs(noise(x / 34.0, z / 34.0, 115) + 0.4 * noise(x / 11.0, z / 11.0, 116));
            return crack < 0.035 ? BLUE : deep == 0 && patch > 0.35 ? SNOW : crack < 0.09 ? id("light_blue_concrete") : PACKED;
        }
        if (flesh(x, z) + grain > 0.5) {
            double n = noise(x / 13.0, z / 13.0, 117), vein = Math.abs(noise(x / 19.0, z / 19.0, 118));
            return deep < 2 && vein < 0.03 ? LIGHT : n > 0.45 ? RED : n > 0 ? WART : n > -0.4 ? HYPHAE : RED_CLAY;
        }
        if (y > 140 && peaks(x, z) > 0.15) {
            double hot = Math.abs(noise(x / 24.0, z / 24.0 + y / 40.0, 119));
            return hot < 0.03 ? MAGMA : hot > 0.45 ? BLACKSTONE : rand(hash(x, y >> 2, z), 2) > 0.3 ? BASALT : SMOOTH_BASALT;
        }
        if (y >= LAKE && deep < 5 && souls(x, z) + grain > 0.5) {
            return noise(x / 9.0, z / 9.0, 120) > 0.25 ? SOUL_SAND : SOUL;
        }
        return y < LAKE ? deep < 2 ? MAGMA : BLACKSTONE : -1;
    }

    /** Hay grietas de lava: no en el hielo ni en la carne ni en el mar. */
    static boolean cracks(double x, double z) {
        return frost(x, z) + flesh(x, z) + sea(x, z) < 0.1;
    }

    // ---------------------------------------------------------------- lo que quedo de los que cayeron con el

    static void decorate(HellShape h) {
        int mx = h.c.x0 + 8, mz = h.c.z0 + 8;
        if (wild(mx, mz) <= 0) {
            return;
        }
        for (int i = Math.floorDiv(mx - 100, CELL); i <= Math.floorDiv(mx + 100, CELL); i++) {
            for (int j = Math.floorDiv(mz - 100, CELL); j <= Math.floorDiv(mz + 100, CELL); j++) {
                int s = hash(i, seed + 201, j);
                int x = (int) ((i + 0.25 + 0.5 * rand(s, 1)) * CELL), z = (int) ((j + 0.25 + 0.5 * rand(s, 2)) * CELL);
                if (rand(s, 3) < 0.86 && wild(x, z) > 0.9) {
                    landmark(h, x, z, s);
                }
            }
        }
        vein(h, mx, mz);
        scatter(h, mx, mz, SCRUB, 202, false);
        scatter(h, mx, mz, WOOD, 205, true); // el bosque va tupido
    }

    /** Lo que crece suelto, uno por cuadro de size bloques. */
    private static void scatter(HellShape h, int mx, int mz, int size, int salt, boolean forest) {
        for (int i = Math.floorDiv(mx - 24, size); i <= Math.floorDiv(mx + 24, size); i++) {
            for (int j = Math.floorDiv(mz - 24, size); j <= Math.floorDiv(mz + 24, size); j++) {
                int s = hash(i, seed + salt, j);
                int x = (int) ((i + 0.1 + 0.8 * rand(s, 1)) * size), z = (int) ((j + 0.1 + 0.8 * rand(s, 2)) * size);
                if (wild(x, z) > 0.6 && Math.abs(x - mx) < 28 && Math.abs(z - mz) < 28 && (zone(x, z) == HellShape.Zone.SOULS) == forest) {
                    scrub(h, x, z, s);
                }
            }
        }
    }

    /** El cosmisium, bien abajo del bosque de almas. */
    private static void vein(HellShape h, int mx, int mz) {
        int s = hash(mx, seed + 203, mz);
        if (rand(s, 1) > VEINS || wild(mx, mz) < 0.9 || souls(mx, mz) < 0.5) {
            return;
        }
        int x = mx - 6 + (int) (12 * rand(s, 2)), y = 14 + (int) (62 * rand(s, 3)), z = mz - 6 + (int) (12 * rand(s, 4));
        for (int k = 0; k < 3 + (s & 1); k++) {
            if (h.c.get(x, y, z) != HeavenCanvas.AIR && h.c.get(x, y, z) != LAVA) {
                h.c.set(x, y, z, ORE);
            }
            int way = s >>> 3 + 2 * k & 3;
            x += way == 0 ? 1 : 0;
            y += way == 1 ? 1 : 0;
            z += way > 1 ? way == 2 ? 1 : -1 : 0;
        }
    }

    private static int[] landing;
    private static int landingSeed;

    /** Donde cae el que llega: en tierra firme del paramo, a entre 3000 y 5000 bloques de Deiros, siempre el mismo lugar en cada mundo. {x, z}. */
    static int[] landing() {
        if (landing == null || landingSeed != seed) {
            landingSeed = seed;
            landing = findLanding();
        }
        return landing;
    }

    private static int[] findLanding() {
        for (int k = 0; k < 400; k++) {
            int s = hash(k, seed + 204, 5);
            double a = rand(s, 1) * Math.PI * 2, far = 3100 + 1800 * rand(s, 2), x = far * Math.cos(a), z = far * Math.sin(a);
            boolean firm = true;
            for (int q = 0; q < 9; q++) {
                double px = x + 14 * (q % 3 - 1), pz = z + 14 * (q / 3 - 1), top = top(px, pz);
                firm &= top > LAKE + 5 && top < 150 && zone(px, pz) != HellShape.Zone.FIRE && zone(px, pz) != HellShape.Zone.FLESH;
            }
            if (firm) {
                return new int[] {(int) x, (int) z};
            }
        }
        return new int[] {0, HellShape.FALL_Z};
    }

    private static int floor(double x, double z) {
        return (int) Math.round(top(x, z));
    }

    /** Las obras que hay a unos reach bloques, y los lugares de los guardianes. */
    public static List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = new ArrayList<>();
        out.add(new Sight("hell_road", 0, HellShape.FALL_Z)); // de ahi sale el camino que lleva hasta Deiros
        for (int i = Math.floorDiv(x - reach, CELL); i <= Math.floorDiv(x + reach, CELL); i++) {
            for (int j = Math.floorDiv(z - reach, CELL); j <= Math.floorDiv(z + reach, CELL); j++) {
                int s = hash(i, seed + 201, j);
                int px = (int) ((i + 0.25 + 0.5 * rand(s, 1)) * CELL), pz = (int) ((j + 0.25 + 0.5 * rand(s, 2)) * CELL);
                String what = rand(s, 3) < 0.86 && wild(px, pz) > 0.9 ? kind(px, pz, s) : null;
                if (what != null) {
                    out.add(new Sight(what, px, pz));
                }
            }
        }
        return out;
    }

    /** Que obra le toca a un lugar segun el terreno, o null. El nombre es el que busca /locate. */
    private static String kind(int x, int z, int s) {
        double pick = rand(s, 4);
        if (floor(x, z) < LAKE + 1) {
            return pick < 0.2 ? "hell_volcano" : pick < 0.45 ? "hell_impaled" : null;
        }
        HellShape.Zone zone = zone(x, z);
        if (peaks(x, z) > 0.45) {
            return pick < 0.4 ? "hell_tower" : pick < 0.75 ? "hell_volcano" : "hell_impaled";
        }
        if (zone == HellShape.Zone.FROST) {
            return pick < 0.6 ? "hell_drowned" : pick < 0.8 ? "hell_ribs" : "hell_impaled";
        }
        if (zone == HellShape.Zone.FLESH) {
            return pick < 0.4 ? "hell_maw" : pick < 0.7 ? "hell_eye" : "hell_hand";
        }
        return pick < 0.17 ? "hell_stakes" : pick < 0.31 ? "hell_tower" : pick < 0.46 ? "hell_pit" : pick < 0.60 ? "hell_gate" : pick < 0.72 ? "hell_skull"
                : pick < 0.86 ? "hell_ribs" : pick < 0.94 ? "hell_hand" : "hell_impaled";
    }

    /** Se dibuja entera y el lienzo recorta lo que no es de este chunk. */
    private static void landmark(HellShape h, int x, int z, int s) {
        String what = kind(x, z, s);
        int y = floor(x, z);
        double turn = rand(s, 5) * Math.PI * 2;
        switch (what == null ? "" : what) {
            case "hell_volcano" -> volcano(h, x, z, s);
            case "hell_impaled" -> impaled(h, x, y < LAKE + 1 ? LAKE - 14 : y, z, s, turn);
            case "hell_tower" -> tower(h, x, y, z, s);
            case "hell_drowned" -> drowned(h, x, y, z, s, turn);
            case "hell_ribs" -> ribs(h, x, z, s, turn);
            case "hell_maw" -> maw(h, x, y, z, s);
            case "hell_eye" -> stare(h, x, y, z, s);
            case "hell_hand" -> hand(h, x, y, z, s, turn);
            case "hell_stakes" -> stakes(h, x, y, z, s);
            case "hell_pit" -> pit(h, x, y, z, s);
            case "hell_gate" -> gate(h, x, y, z, s);
            case "hell_skull" -> skull(h, x, y, z, s);
            default -> {
            }
        }
    }

    /** Lo chico, entre obra y obra. */
    private static void scrub(HellShape h, int x, int z, int s) {
        int y = floor(x, z);
        if (y <= LAKE + 1 || y > 190) {
            return;
        }
        double pick = rand(s, 3), a = rand(s, 4) * Math.PI * 2;
        HellShape.Zone zone = zone(x, z);
        if (zone == HellShape.Zone.FROST) {
            if (pick < 0.4) { // alguien que quedo en el hielo hasta la cintura
                soul(h, x, y - 2, z, a);
            } else if (pick < 0.6) {
                h.limb(new Limb(x, y - 2, z, 2.4, x + 4 * Math.cos(a), y + 9 + 9 * rand(s, 5), z + 4 * Math.sin(a), 0.4), 12);
            }
            return;
        }
        if (zone == HellShape.Zone.FLESH) {
            if (pick < 0.5) {
                h.limb(new Limb(x, y - 2, z, 1.9, x + 5 * Math.cos(a), y + 6 + 9 * rand(s, 5), z + 5 * Math.sin(a), 0.5), 0);
            }
            return;
        }
        if (zone == HellShape.Zone.SOULS) {
            if (pick < 0.72) {
                tree(h, x, y, z, s);
                if (pick < 0.16 && x >= h.c.x0 && x < h.c.x0 + 16 && z + 3 >= h.c.z0 && z + 3 < h.c.z0 + 16) { // una luz al pie, por el que fue
                    h.c.set(x, floor(x, z + 3) + 1, z + 3, SOUL_LANTERN);
                }
            } else if (pick < 0.90) {
                soul(h, x, y, z, a);
            }
            return;
        }
        if (pick < 0.30) {
            tree(h, x, y, z, s);
        } else if (pick < 0.48) {
            soul(h, x, y, z, a);
        } else if (pick < 0.66) {
            h.limb(new Limb(x - 5 * Math.cos(a), y - 1, z - 5 * Math.sin(a), 1.6, x, y + 7 + 6 * rand(s, 5), z, 1.2), 0);
            h.limb(new Limb(x, y + 7 + 6 * rand(s, 5), z, 1.2, x + 6 * Math.cos(a), y + 5, z + 6 * Math.sin(a), 0.6), 0);
        } else if (pick < 0.72) {
            h.column(x, y, z, s);
        } else if (pick < 0.80) {
            stake(h, x, y, z, s, true);
        }
    }

    /** Un condenado de ceniza, inclinado. */
    private static void soul(HellShape h, double x, double y, double z, double a) {
        double cx = Math.cos(a), cz = Math.sin(a);
        h.limb(new Limb(x, y - 2, z, 2.3, x + cx * 1.4, y + 4.6, z + cz * 1.4, 1.6), 9);
        h.limb(new Limb(x + cx * 2.6, y + 6.6, z + cz * 2.6, 1.7, x + cx * 2.8, y + 6.8, z + cz * 2.8, 1.7), 0);
    }

    /** El que se quito la vida echa raices aca: un arbol negro que sangra. */
    private static void tree(HellShape h, int x, int y, int z, int s) {
        double px = x, py = y - 2, pz = z, a = rand(s, 6) * 6.28, r = 1.9;
        for (int k = 0; k < 4; k++) {
            double nx = px + 2.6 * Math.cos(a), nz = pz + 2.6 * Math.sin(a), ny = py + 4.5;
            h.limb(new Limb(px, py, pz, r, nx, ny, nz, r - 0.35), 11);
            if (k > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    double b = a + side * (0.9 + 0.7 * rand(s, 10 + k)), n = 5 + 3 * rand(s, 20 + k + side);
                    double ex = nx + n * Math.cos(b), ez = nz + n * Math.sin(b), ey = ny + 1 + 3 * rand(s, 30 + k + side);
                    h.limb(new Limb(nx, ny, nz, r - 0.7, ex, ey, ez, 0.5), 11);
                    h.limb(new Limb(ex, ey, ez, 0.5, ex + 2.5 * Math.cos(b + 1), ey + 2.6, ez + 2.5 * Math.sin(b + 1), 0.4), 11);
                }
            }
            a += 1.1 * (rand(s, 40 + k) - 0.5) * 2;
            px = nx;
            py = ny;
            pz = nz;
            r -= 0.35;
        }
    }

    private static void stake(HellShape h, int x, int y, int z, int s, boolean cage) {
        double a = rand(s, 7) * 6.28, high = 12 + 14 * rand(s, 8), ex = x + 2.5 * Math.cos(a), ez = z + 2.5 * Math.sin(a);
        h.limb(new Limb(x, y - 2, z, 1.1, ex, y + high, ez, 0.45), 11);
        if (cage) { // una jaula colgando, con alguien adentro
            int cx = (int) Math.round(ex + 4 * Math.cos(a)), cz = (int) Math.round(ez + 4 * Math.sin(a)), cy = (int) (y + high) - 8;
            h.limb(new Limb(ex, y + high, ez, 0.5, cx, y + high - 0.5, cz, 0.5), 11);
            h.box(cx, cy + 5, cz, cx, (int) (y + high) - 1, cz, id("chain[axis=y]"));
            h.box(cx - 1, cy, cz - 1, cx + 1, cy + 4, cz + 1, BARS);
            h.box(cx, cy + 1, cz, cx, cy + 3, cz, HeavenCanvas.AIR);
            h.box(cx - 1, cy, cz - 1, cx + 1, cy, cz + 1, BLACKSTONE);
            h.box(cx - 1, cy + 4, cz - 1, cx + 1, cy + 4, cz + 1, BLACKSTONE);
            h.box(cx, cy + 1, cz, cx, cy + 1, cz, id("skeleton_skull[rotation=" + (s & 15) + "]"));
        }
    }

    /** El campo de las estacas: jaulas y condenados alrededor de un altar. */
    private static void stakes(HellShape h, int x, int y, int z, int s) {
        for (int i = 0; i < 22; i++) {
            double a = i * 2.4, r = 11 + 2.1 * i * 0.9 + 4 * rand(s, 50 + i);
            int px = (int) (x + r * Math.cos(a)), pz = (int) (z + r * Math.sin(a)), py = floor(px, pz);
            if (py < LAKE + 1) {
                continue;
            }
            if (i % 3 == 0) {
                soul(h, px, py, pz, a + Math.PI);
            } else {
                stake(h, px, py, pz, hash(s, i, 7), i % 3 == 1);
            }
        }
        h.disk(x, z, 6.5, y - 8, y, BRICKS);
        h.disk(x, z, 4.5, y + 1, y + 1, RED_BRICKS);
        h.disk(x, z, 1.5, y + 2, y + 2, GILDED);
        h.box(x, y + 3, z, x, y + 3, z, CHEST);
        for (int i = 0; i < 4; i++) {
            int px = x + (i % 2 == 0 ? 4 : -4), pz = z + (i < 2 ? 4 : -4);
            h.box(px, y + 1, pz, px, y + 4, pz, BRICKS);
            h.box(px, y + 5, pz, px, y + 5, pz, SOUL_LANTERN);
        }
    }

    /** Una torre de los demonios: escalera por adentro y el cofre arriba. */
    private static void tower(HellShape h, int x, int y, int z, int s) {
        int r = 8 + (int) (4 * rand(s, 6)), high = 38 + (int) (34 * rand(s, 7)), last = high / 10 * 10;
        for (int bx = Math.max(h.c.x0, x - r - 2); bx <= Math.min(h.c.x0 + 15, x + r + 2); bx++) {
            for (int bz = Math.max(h.c.z0, z - r - 2); bz <= Math.min(h.c.z0 + 15, z + r + 2); bz++) {
                double d = Math.hypot(bx - x, bz - z), a = Math.atan2(bz - z, bx - x), turn = (a + Math.PI) / (Math.PI * 2);
                int broken = high + (int) (7 * noise(bx / 5.0, bz / 5.0, s & 255)) + (int) (6 * Math.cos(a - rand(s, 8) * 6.28));
                for (int k = -22; k <= Math.max(broken, last); k++) {
                    int by = y + k, floor = Math.floorMod(k, 10);
                    boolean wall = d <= r + (k < 3 ? 1.4 : 0.4) && d > r - 1.6;
                    if (k <= 0 ? d <= r + 1.4 : wall && k <= broken) {
                        boolean window = k > 6 && floor > 3 && floor < 7 && Math.abs(Math.sin(a * 3)) < 0.17, door = k > 0 && k < 5 && Math.abs(bx - x) < 2 && bz > z;
                        int n = hash(bx, by, bz) & 15;
                        h.c.set(bx, by, bz, window || door ? HeavenCanvas.AIR : k > 0 && floor == 9 ? RED_BRICKS : n < 9 ? BRICKS : n < 13 ? CRACKED : n < 15 ? BLACKSTONE : GILDED);
                    } else if (d <= r - 1.6 && k > 0) {
                        boolean stair = d > r - 5, story = floor == 0 && k <= last;
                        double step = (turn * 10) % 10;
                        boolean hole = turn > 0.62 && stair;
                        if (stair && k <= last && Math.abs(floor - step) < 0.5 && k < last + 1 && (k < last || step < 0.5)) {
                            h.c.set(bx, by, bz, BRICK_SLAB);
                        } else {
                            h.c.set(bx, by, bz, story && !hole ? BRICKS : HeavenCanvas.AIR);
                        }
                    }
                }
            }
        }
        h.box(x, y + last + 1, z, x, y + last + 1, z, CHEST);
        h.box(x + 2, y + last + 1, z, x + 2, y + last + 1, z, SOUL_LANTERN);
        for (int i = 0; i < 5; i++) { // garras en la punta
            double a = i * 1.257 + rand(s, 9) * 6, px = x + r * Math.cos(a), pz = z + r * Math.sin(a);
            h.limb(new Limb(px, y + high - 14, pz, 2, x + (r + 5) * Math.cos(a), y + high - 2, z + (r + 5) * Math.sin(a), 1.4), 3);
            h.limb(new Limb(x + (r + 5) * Math.cos(a), y + high - 2, z + (r + 5) * Math.sin(a), 1.4, x + (r + 2) * Math.cos(a), y + high + 11, z + (r + 2) * Math.sin(a), 0.4), 3);
        }
    }

    /** La fosa: adentro se amontonan las almas. */
    private static void pit(HellShape h, int x, int y, int z, int s) {
        int r = 15 + (int) (7 * rand(s, 6));
        for (int bx = Math.max(h.c.x0, x - r - 5); bx <= Math.min(h.c.x0 + 15, x + r + 5); bx++) {
            for (int bz = Math.max(h.c.z0, z - r - 5); bz <= Math.min(h.c.z0 + 15, z + r + 5); bz++) {
                double d = Math.hypot(bx - x, bz - z) + 1.6 * noise(bx / 5.0, bz / 5.0, 120);
                if (d > r + 3) {
                    continue;
                }
                int ground = floor(bx, bz), bottom = y - 13;
                if (d <= r) {
                    int ledge = d > r - 3 ? bottom + 6 : d > r - 5 ? bottom + 3 : bottom; // escalones para poder salir
                    int n = hash(bx, 121, bz) & 63;
                    h.box(bx, bottom - 5, bz, bx, ledge, bz, n < 40 ? SOUL : BLACKSTONE);
                    h.box(bx, ledge + 1, bz, bx, Math.max(ground, y) + 2, bz, HeavenCanvas.AIR);
                    if (d < r - 5 && n > 61) {
                        h.box(bx, bottom, bz, bx, bottom, bz, SOUL);
                        h.box(bx, bottom + 1, bz, bx, bottom + 1, bz, FIRE);
                    }
                } else {
                    h.box(bx, ground - 14, bz, bx, Math.max(ground, y), bz, BLACKSTONE);
                }
            }
        }
        for (int i = 0; i < 14; i++) { // colmillos que miran para adentro
            double a = i * 0.4488, px = x + (r + 1) * Math.cos(a), pz = z + (r + 1) * Math.sin(a);
            h.limb(new Limb(px, y - 3, pz, 2, x + (r - 4) * Math.cos(a), y + 8 + 4 * rand(s, 60 + i), z + (r - 4) * Math.sin(a), 0.5), 0);
        }
        for (int i = 0; i < 3; i++) { // cadenas para bajar o para que no suban
            double a = i * 2.1 + rand(s, 9) * 6;
            for (int k = 0; k < 13; k++) {
                h.box((int) (x + (r - 2) * Math.cos(a)), y - 12 + k, (int) (z + (r - 2) * Math.sin(a)), (int) (x + (r - 2) * Math.cos(a)), y - 12 + k, (int) (z + (r - 2) * Math.sin(a)), id("chain[axis=y]"));
            }
        }
    }

    /** Una puerta sin nada del otro lado, y la fila que no termina de pasar. */
    private static void gate(HellShape h, int x, int y, int z, int s) {
        boolean alongX = rand(s, 6) < 0.5;
        for (int side = -1; side <= 1; side += 2) {
            for (int k = -14; k <= 44; k++) {
                int w = k < 3 ? 6 : k > 38 ? 6 : 4;
                int cx = x + (alongX ? 0 : side * 13), cz = z + (alongX ? side * 13 : 0);
                h.box(cx - w, y + k, cz - w, cx + w, y + k, cz + w, k % 11 == 9 ? GILDED : k > 38 || k < 3 ? BRICKS : k % 11 == 4 ? RED_BRICKS : BLACKSTONE);
            }
        }
        int lx = alongX ? 6 : 21, lz = alongX ? 21 : 6;
        h.box(x - lx, y + 45, z - lz, x + lx, y + 50, z + lz, BRICKS);
        h.box(x - lx - 2, y + 51, z - lz - 2, x + lx + 2, y + 52, z + lz + 2, RED_BRICKS);
        h.eye(x, y + 60, z, 7.5, alongX ? 1 : 0, 0, alongX ? 0 : 1);
        for (int i = -4; i <= 4; i++) {
            h.limb(new Limb(x + (alongX ? 0 : i * 4.6), y + 52, z + (alongX ? i * 4.6 : 0), 1.7, x + (alongX ? 0 : i * 5.6), y + 60 + 9 - Math.abs(i) * 2, z + (alongX ? i * 5.6 : 0), 0.5), 0);
        }
        for (int i = 0; i < 22; i++) {
            double off = 9 + 3.6 * (i / 2), lane = (i % 2 == 0 ? 3.2 : -3.2) + rand(s, 70 + i);
            double px = x + (alongX ? off : lane), pz = z + (alongX ? lane : off);
            soul(h, px, floor(px, pz), pz, alongX ? Math.PI : -Math.PI / 2);
        }
    }

    /** Craneo de un angel, con lo que quedo de su aureola. Se entra por la boca. */
    private static void skull(HellShape h, int x, int y, int z, int s) {
        double r = 15 + 5 * rand(s, 6);
        double cy = y + r * 0.72;
        for (int bx = Math.max(h.c.x0, (int) (x - r - 2)); bx <= Math.min(h.c.x0 + 15, x + r + 2); bx++) {
            for (int bz = Math.max(h.c.z0, (int) (z - r * 1.25)); bz <= Math.min(h.c.z0 + 15, z + r * 1.25); bz++) {
                for (int by = (int) (cy - r * 1.05); by <= cy + r * 1.05; by++) {
                    double u = (bx - x) / r, v = (by - cy) / r, w = (bz - z) / r, jaw = v < -0.25 ? 1 + (-0.25 - v) * 0.7 : 1;
                    double d = Math.sqrt(sq(u * jaw * 1.12) + sq(v) + sq(w * 0.86));
                    boolean socket = Math.hypot(Math.abs(u) - 0.40, v - 0.12) < 0.25 && w > 0.2, nose = v < 0 && v > -0.34 && Math.abs(u) < 0.13 * (v + 0.4) / 0.2 && w > 0.4;
                    boolean mouth = Math.abs(u) < 0.42 && v < -0.45 && v > -0.78 && w > 0.2;
                    if (d < 0.84 && by > y || (socket || nose || mouth) && d < 1.1) {
                        boolean tooth = mouth && d > 0.86 && d < 1 && Math.floorMod(bx, 4) != 0 && v > -0.56 && Math.abs(u) > 0.12;
                        h.c.set(bx, by, bz, tooth ? BONE : HeavenCanvas.AIR);
                    } else if (d < 1) {
                        boolean split = Math.abs(u + 0.3 + 0.2 * noise(by / 4.0, bz / 4.0, 122)) < 0.04 && v > 0.1;
                        h.c.set(bx, by, bz, split ? BLACKSTONE : by <= y ? SOUL : noise(bx / 6.0 + by / 7.0, bz / 6.0, 123) > 0.55 ? TUFF : BONE);
                    }
                }
            }
        }
        h.box(x, y + 1, z - 6, x, y + 1, z - 6, CHEST);
        h.box(x - 3, y + 1, z - 6, x - 3, y + 1, z - 6, SOUL_LANTERN);
        halo(h, x + r * 0.5, y + 6, z - r * 1.1, r * 1.15, 1.15, rand(s, 7) * 5);
    }

    /** Aureola partida de radio r, inclinada. */
    private static void halo(HellShape h, double x, double y, double z, double r, double lean, double gap) {
        double last = 0;
        for (int i = 0; i <= 26; i++) {
            double a = i / 26.0 * Math.PI * 2;
            if (i > 0 && Math.abs((a + gap) % 6.283 - 1) > 0.42) {
                h.limb(new Limb(x + r * Math.cos(last), y + r * Math.sin(last) * Math.sin(lean), z + r * Math.sin(last) * Math.cos(lean), 1.5,
                        x + r * Math.cos(a), y + r * Math.sin(a) * Math.sin(lean), z + r * Math.sin(a) * Math.cos(lean), 1.5), 10);
            }
            last = a;
        }
    }

    /** Costillar de un angel tirado boca arriba, con las alas abiertas en el suelo. */
    private static void ribs(HellShape h, int x, int z, int s, double turn) {
        double length = 58 + 40 * rand(s, 6), dx = Math.cos(turn), dz = Math.sin(turn), nx = -dz, nz = dx;
        int pairs = 9;
        double px = 0, py = 0, pz = 0;
        for (int i = 0; i <= pairs + 5; i++) {
            double t = (double) i / pairs, cx = x + dx * (t - 0.5) * length, cz = z + dz * (t - 0.5) * length, y = Math.max(LAKE - 4, floor(cx, cz)) + 1;
            if (i > 0) {
                h.limb(new Limb(px, py, pz, 2.7, cx, y, cz, 2.7), 1);
            }
            px = cx;
            py = y;
            pz = cz;
            h.limb(new Limb(cx, y, cz, 1.8, cx, y + 5, cz, 0.7), 0); // apofisis
            if (i >= pairs) {
                continue;
            }
            double w = 11 + 13 * Math.sin(Math.PI * (0.18 + 0.7 * t));
            for (int side = -1; side <= 1; side += 2) {
                double broken = rand(s, 80 + i * 2 + side) < 0.25 ? 0.5 : 1, ox = cx, oy = y, oz = cz;
                for (int k = 1; k <= 7 * broken; k++) {
                    double a = Math.toRadians(-28 + 22.5 * k), out = w * Math.cos(a), up = w * 1.25 * (Math.sin(a) + 0.47);
                    double qx = cx + nx * side * out + dx * k * 0.9, qz = cz + nz * side * out + dz * k * 0.9;
                    h.limb(new Limb(ox, oy, oz, 2.2 - 0.18 * k, qx, y + up, qz, 2 - 0.18 * k), 0);
                    ox = qx;
                    oy = y + up;
                    oz = qz;
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            wing(h, x - dx * length * 0.28, z - dz * length * 0.28, nx * side + dx * 0.35, nz * side + dz * 0.35, 58, s + side, 7);
        }
        halo(h, x - dx * length * 0.72, floor(x - dx * length * 0.72, z - dz * length * 0.72) + 4, z - dz * length * 0.72, 11, 0.5, rand(s, 9) * 5);
    }

    /** Hueso de ala apoyado en el suelo, con plumas quemadas. */
    private static void wing(HellShape h, double x, double z, double dx, double dz, double length, int s, int feathers) {
        double n = Math.hypot(dx, dz), y = floor(x, z) + 3, px = x, py = y, pz = z;
        dx /= n;
        dz /= n;
        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0, cx = x + dx * length * t - dz * 9 * Math.sin(Math.PI * t), cz = z + dz * length * t + dx * 9 * Math.sin(Math.PI * t), cy = Math.max(LAKE - 2, floor(cx, cz)) + 3 + 13 * Math.sin(Math.PI * t);
            h.limb(new Limb(px, py, pz, 2.6 - 0.3 * i, cx, cy, cz, 2.3 - 0.3 * i), 1);
            if (i <= feathers) {
                double lx = dz * (17 + 9 * rand(s, 90 + i)), lz = -dx * (17 + 9 * rand(s, 90 + i));
                h.quill(cx, cy - 1, cz, lx, floor(cx + lx, cz + lz) + 1 - cy, lz, dx, dz, 9 + 3 * rand(s, 95 + i), s + i);
            }
            px = cx;
            py = cy;
            pz = cz;
        }
    }

    /** Un angel atravesado por una lanza del Cielo, colgado de las alas. */
    private static void impaled(HellShape h, int x, int y, int z, int s, double turn) {
        double lean = 9 * rand(s, 6), dx = Math.cos(turn), dz = Math.sin(turn), nx = -dz, nz = dx, high = 74 + 26 * rand(s, 7);
        h.limb(new Limb(x, y - 6, z, 4.2, x + dx * lean, y + high, z + dz * lean, 1.2), 4);
        h.limb(new Limb(x + dx * lean, y + high, z + dz * lean, 1.6, x + dx * lean * 1.1, y + high + 11, z + dz * lean * 1.1, 0.3), 5);
        double cx = x + dx * lean * 0.62, cy = y + high * 0.62, cz = z + dz * lean * 0.62;
        h.limb(new Limb(cx - dx * 5, cy - 9, cz - dz * 5, 5.2, cx + dx * 4, cy + 5, cz + dz * 4, 7), 6); // el torso
        h.limb(new Limb(cx + dx * 9, cy + 9, cz + dz * 9, 4, cx + dx * 12, cy + 6, cz + dz * 12, 4.4), 6); // la cabeza, caida
        for (int side = -1; side <= 1; side += 2) {
            double ax = cx + dx * 5 + nx * side * 7, az = cz + dz * 5 + nz * side * 7;
            h.limb(new Limb(ax, cy + 5, az, 2.6, ax + nx * side * 5 + dx * 5, cy - 9, az + nz * side * 5 + dz * 5, 1.9), 6);
            h.limb(new Limb(ax + nx * side * 5 + dx * 5, cy - 9, az + nz * side * 5 + dz * 5, 1.9, ax + nx * side * 4 + dx * 8, cy - 21, az + nz * side * 4 + dz * 8, 1.2), 6);
            double lx = cx - dx * 6 + nx * side * 3, lz = cz - dz * 6 + nz * side * 3;
            h.limb(new Limb(lx, cy - 11, lz, 3.2, lx + nx * side * 2, cy - 25, lz + nz * side * 2, 2.3), 6);
            h.limb(new Limb(lx + nx * side * 2, cy - 25, lz + nz * side * 2, 2.3, lx + nx * side - dx * 3, cy - 38, lz + nz * side - dz * 3, 1.2), 6);
            double px = cx - dx * 3, py = cy + 4, pz = cz - dz * 3;
            for (int i = 1; i <= 6; i++) { // las alas, abiertas y vencidas
                double t = i / 6.0, qx = cx - dx * 5 + nx * side * 44 * t, qy = cy + 6 + 20 * Math.sin(Math.PI * Math.pow(t, 0.7)) - 6 * t, qz = cz - dz * 5 + nz * side * 44 * t;
                h.limb(new Limb(px, py, pz, 2.4 - 0.28 * i, qx, qy, qz, 2.1 - 0.28 * i), 1);
                double drop = 24 + 12 * rand(s, 100 + i * 2 + side);
                h.quill(qx, qy, qz, nx * side * 5, -drop, nz * side * 5, nx, nz, 9, s + i * 2 + side);
                px = qx;
                py = qy;
                pz = qz;
            }
        }
        halo(h, cx + dx * 11, cy + 17, cz + dz * 11, 8, 0.35, rand(s, 8) * 5);
    }

    /** Una mano que se quiso agarrar de algo. */
    private static void hand(HellShape h, int x, int y, int z, int s, double turn) {
        double dx = Math.cos(turn), dz = Math.sin(turn), nx = -dz, nz = dx, k = 1 + 0.6 * rand(s, 6);
        h.limb(new Limb(x - dx * 6 * k, y - 8, z - dz * 6 * k, 7 * k, x, y + 20 * k, z, 5.6 * k), 6);
        for (int i = -2; i <= 2; i++) { // palma
            h.limb(new Limb(x + nx * i * 1.6 * k, y + 20 * k, z + nz * i * 1.6 * k, 3.6 * k, x + nx * i * 3.3 * k, y + 33 * k, z + nz * i * 3.3 * k, 3.2 * k), 6);
        }
        for (int i = -2; i <= 1; i++) {
            double fx = x + nx * (i + 0.5) * 4 * k, fz = z + nz * (i + 0.5) * 4 * k, long1 = (11 - Math.abs(i + 0.5) * 1.6) * k, bend = 4 + 4 * rand(s, 110 + i);
            double mx = fx + nx * (i + 0.5) * 1.3 * k + dx * bend * 0.5 * k, mz = fz + nz * (i + 0.5) * 1.3 * k + dz * bend * 0.5 * k;
            h.limb(new Limb(fx, y + 34 * k, fz, 2.5 * k, mx, y + 34 * k + long1, mz, 2.1 * k), 6);
            h.limb(new Limb(mx, y + 34 * k + long1, mz, 2.1 * k, mx + dx * bend * k, y + 34 * k + long1 * 1.55, mz + dz * bend * k, 1.2 * k), 6);
        }
        h.limb(new Limb(x + nx * 7 * k, y + 22 * k, z + nz * 7 * k, 3 * k, x + nx * 15 * k + dx * 3 * k, y + 32 * k, z + nz * 15 * k + dz * 3 * k, 2.3 * k), 6);
        h.limb(new Limb(x + nx * 15 * k + dx * 3 * k, y + 32 * k, z + nz * 15 * k + dz * 3 * k, 2.3 * k, x + nx * 15 * k + dx * 9 * k, y + 40 * k, z + nz * 15 * k + dz * 9 * k, 1.3 * k), 6);
        for (int i = 0; i < 9; i++) { // la tierra que rompio al salir
            double a = i * 0.698;
            h.limb(new Limb(x - dx * 4 + 9 * k * Math.cos(a), y - 2, z - dz * 4 + 9 * k * Math.sin(a), 2.6, x - dx * 4 + 14 * k * Math.cos(a), y + 5 + 3 * rand(s, 120 + i), z - dz * 4 + 14 * k * Math.sin(a), 1), 3);
        }
    }

    /** Un volcan: el crater tiene lava, las laderas brasas. */
    private static void volcano(HellShape h, int x, int z, int s) {
        double r = 44 + 26 * rand(s, 6), high = r * (1 + 0.35 * rand(s, 7)), mouth = 8 + 4 * rand(s, 8);
        int base = Math.max(LAKE, floor(x, z)) - 6;
        for (int bx = h.c.x0; bx < h.c.x0 + 16; bx++) {
            for (int bz = h.c.z0; bz < h.c.z0 + 16; bz++) {
                double a = Math.atan2(bz - z, bx - x), d = Math.hypot(bx - x, bz - z) + 5 * noise(bx / 15.0, bz / 15.0, 124) + 2 * noise(bx / 5.0, bz / 5.0, 125);
                if (d > r) {
                    continue;
                }
                double t = 1 - (d - mouth) / (r - mouth);
                int up = base + (int) (high * Math.pow(Math.min(1, t), 1.7)), from = Math.min(floor(bx, bz), base) - 2;
                boolean stream = Math.abs(Math.sin(a * 2.5 + 0.5 * noise(d / 9, s & 63, 126))) < 0.09 + 0.02 * mouth / Math.max(d, 1) && d > mouth;
                if (d < mouth) {
                    up = base + (int) (high * 0.86);
                }
                for (int by = from; by <= up; by++) {
                    int deep = up - by;
                    h.c.set(bx, by, bz, d < mouth && deep < 5 ? LAVA : deep < 2 && stream ? rand(hash(bx, by, bz), 3) > 0.4 ? MAGMA : LIGHT
                            : deep < 3 ? noise(bx / 9.0, bz / 9.0 + by / 9.0, 127) > 0.2 ? SMOOTH_BASALT : BASALT : d < mouth + 3 ? OBSIDIAN : BLACKSTONE);
                }
            }
        }
    }

    /** Un ojo de Deiros en el suelo: sigue mirando para arriba. */
    private static void stare(HellShape h, int x, int y, int z, int s) {
        double r = 9 + 5 * rand(s, 6), a = rand(s, 7) * 6.28;
        h.eye(x, y - r * 0.25, z, r, 0.45 * Math.cos(a), 0.89, 0.45 * Math.sin(a));
        for (int i = 0; i < 16; i++) { // parpados
            double b = i * 0.3927;
            h.limb(new Limb(x + (r + 2) * Math.cos(b), y - 3, z + (r + 2) * Math.sin(b), 3, x + (r - 1.5) * Math.cos(b), y + r * 0.42, z + (r - 1.5) * Math.sin(b), 1.6), 2);
        }
    }

    /** Una boca en la carne, con dientes en dos filas. */
    private static void maw(HellShape h, int x, int y, int z, int s) {
        double r = 13 + 7 * rand(s, 6);
        for (int bx = Math.max(h.c.x0, (int) (x - r - 6)); bx <= Math.min(h.c.x0 + 15, x + r + 6); bx++) {
            for (int bz = Math.max(h.c.z0, (int) (z - r - 6)); bz <= Math.min(h.c.z0 + 15, z + r + 6); bz++) {
                double d = Math.hypot((bx - x) * 0.8, bz - z);
                if (d > r + 5) {
                    continue;
                }
                int ground = floor(bx, bz), lip = y + (int) Math.round(4 * Math.cos((d - r - 1) / 5 * 1.57));
                if (d > r) {
                    h.box(bx, ground - 8, bz, bx, Math.max(ground, lip), bz, d < r + 2 ? RED : WART);
                } else {
                    int bottom = y - 20 - (int) (6 * (1 - d / r));
                    h.box(bx, bottom - 3, bz, bx, bottom, bz, MAGMA);
                    h.box(bx, bottom + 1, bz, bx, bottom + 4, bz, LAVA);
                    h.box(bx, bottom + 5, bz, bx, Math.max(ground, y) + 5, bz, HeavenCanvas.AIR);
                }
                if (d > r - 0.01 && d < r + 2.5) {
                    h.box(bx, y - 30, bz, bx, y, bz, (hash(bx, y, bz) & 7) == 0 ? LIGHT : RED_CLAY);
                }
            }
        }
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 18; i++) {
                double a = i * 0.349 + row * 0.17, out = r + 1 - row * 0.5, in = r * (0.72 - 0.08 * row), low = y + 2 - row * 8;
                h.limb(new Limb(x + out / 0.8 * Math.cos(a), low, z + out * Math.sin(a), 2, x + in / 0.8 * Math.cos(a), low + 7 + 3 * rand(s, 130 + i), z + in * Math.sin(a), 0.4), 0);
            }
        }
    }

    /** Un gigante congelado hasta el pecho. */
    private static void drowned(HellShape h, int x, int y, int z, int s, double turn) {
        double dx = Math.cos(turn), dz = Math.sin(turn), nx = -dz, nz = dx, k = 1.1 + 0.7 * rand(s, 6);
        h.limb(new Limb(x, y - 9 * k, z, 11 * k, x + dx * 2, y + 9 * k, z + dz * 2, 9.5 * k), 13);
        h.limb(new Limb(x - nx * 9 * k, y + 13 * k, z - nz * 9 * k, 5.5 * k, x + nx * 9 * k, y + 13 * k, z + nz * 9 * k, 5.5 * k), 13); // hombros
        h.limb(new Limb(x + dx * 3 * k, y + 20 * k, z + dz * 3 * k, 4 * k, x + dx * 7 * k, y + 27 * k, z + dz * 7 * k, 6.4 * k), 13); // cabeza
        h.limb(new Limb(x + nx * 13 * k, y + 13 * k, z + nz * 13 * k, 4.4 * k, x + nx * 22 * k + dx * 6 * k, y + 27 * k, z + nz * 22 * k + dz * 6 * k, 3.4 * k), 13); // un brazo pide ayuda
        h.limb(new Limb(x + nx * 22 * k + dx * 6 * k, y + 27 * k, z + nz * 22 * k + dz * 6 * k, 3.4 * k, x + nx * 23 * k + dx * 9 * k, y + 45 * k, z + nz * 23 * k + dz * 9 * k, 2.4 * k), 13);
        for (int i = -2; i <= 2; i++) {
            h.limb(new Limb(x + nx * (23 + i) * k + dx * 9 * k, y + 46 * k, z + nz * (23 + i) * k + dz * 9 * k, 1.2 * k, x + nx * (23 + i * 2.6) * k + dx * 11 * k, y + (55 - Math.abs(i) * 1.5) * k, z + nz * (23 + i * 2.6) * k + dz * 11 * k, 0.7 * k), 13);
        }
        h.limb(new Limb(x - nx * 13 * k, y + 13 * k, z - nz * 13 * k, 4.4 * k, x - nx * 19 * k + dx * 10 * k, y - 1, z - nz * 19 * k + dz * 10 * k, 3.4 * k), 13); // el otro se hundio
        for (int i = 0; i < 24; i++) { // astillas de hielo alrededor
            double a = i * 0.785 + rand(s, 140 + i), r = (15 + 11 * rand(s, 170 + i)) * k, px = x + r * Math.cos(a), pz = z + r * Math.sin(a);
            h.limb(new Limb(px, y - 2, pz, 2.2, px + 3 * Math.cos(a), y + 4 + 10 * rand(s, 200 + i), pz + 3 * Math.sin(a), 0.4), 12);
        }
    }
}
