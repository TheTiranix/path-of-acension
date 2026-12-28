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
 * Ashen Realm: un desierto de arena blanca quemada por el sol. Dunas con su cara de viento y su cara de derrumbe, salares, mesetas, un desierto rojo, campos de
 * cristal, y lo que quedo de los que adoraban a ese sol.
 */
public final class AshenShape extends Realm {
    public static final AshenShape REALM = new AshenShape();

    private static final short SAND = own("ashen_sand"), STONE = own("ashen_sandstone[axis=y]"), BRICKS = own("ashen_bricks"), CARVING = own("ashen_sun_carving"), SALT = own("cracked_salt");
    private static final short SUN = own("sun_crystal"), SKY = own("sky_crystal"), SUN_CLUSTER = own("sun_crystal_cluster[waterlogged=false]"), SKY_CLUSTER = own("sky_crystal_cluster[waterlogged=false]");
    private static final short CACTUS = own("ashen_cactus"), BLOOM = own("cactus_bloom[waterlogged=false]"), REED = own("glass_reed[waterlogged=false]"), EYE = own("eye_bulb[waterlogged=false]"), BRUSH = own("ember_brush[waterlogged=false]");
    private static final short YELLOW = id("sand"), YELLOW_STONE = id("sandstone"), RED = id("red_sand"), RED_STONE = id("red_sandstone"), CLAY = id("orange_terracotta"), BROWN = id("terracotta"), PALE = id("white_terracotta");
    private static final short BEDROCK = id("bedrock"), BONE = id("bone_block[axis=y]"), GOLD = id("gold_block"), WATER = id("water"), CHEST = id("chest[facing=north]"), CALCITE = id("calcite");
    private static final short TURF = own("oasis_turf"), LOG = own("oasis_palm_log[axis=y]"), FROND = own("oasis_palm_fronds"), LILY = own("oasis_lily[waterlogged=false]"), FRUIT = id("pearlescent_froglight[axis=y]");
    private static final short FAN = own("lumen_fan[waterlogged=false]"), DEEP_FAN = own("lumen_fan[waterlogged=true]"), DEEP_REED = own("glass_reed[waterlogged=true]");

    private AshenShape() {
        super(0, 255, 300, 531, "ashen_dunes", "ashen_salt_flats", "ashen_red_waste", "ashen_crystal_fields", "ashen_mesas", "ashen_oasis");
    }

    // ---------------------------------------------------------------- el oasis

    /** Uno cada tantisimo: el lado de su celda, cuanto mide la laguna y hasta donde llega el verde. Es el unico lugar con agua. */
    private static final double OASIS = 2600, LAKE = 60, GREEN = 296;
    private static final double ISLET_X = 21, ISLET_Z = -16;

    /** El oasis de esa celda: {x, z, semilla}, o null. */
    private static int[] oasis(double x, double z) {
        int i = (int) Math.floor(x / OASIS), j = (int) Math.floor(z / OASIS), s = hash(i, seed + 505, j);
        return rand(s, 3) > 0.5 ? null : new int[] {(int) ((i + 0.2 + 0.6 * rand(s, 1)) * OASIS), (int) ((j + 0.2 + 0.6 * rand(s, 2)) * OASIS), s};
    }

    /** Si a esa region del mapa (512 x 512 bloques) la toca un oasis, o la tocaba uno de los de antes, que eran chicos y estaban un poco corridos (ver hell.MapUpdate). */
    public static boolean isOasisRegion(int regionX, int regionZ) {
        for (int i = Math.floorDiv(regionX * 512 - 600, (int) OASIS); i <= Math.floorDiv(regionX * 512 + 1112, (int) OASIS); i++) {
            for (int j = Math.floorDiv(regionZ * 512 - 600, (int) OASIS); j <= Math.floorDiv(regionZ * 512 + 1112, (int) OASIS); j++) {
                int s = hash(i, seed + 505, j);
                if (rand(s, 3) <= 0.5 && (reaches(regionX, regionZ, (i + 0.2 + 0.6 * rand(s, 1)) * OASIS, (j + 0.2 + 0.6 * rand(s, 2)) * OASIS, GREEN * 1.6)
                        || reaches(regionX, regionZ, (i + 0.15 + 0.7 * rand(s, 1)) * OASIS, (j + 0.15 + 0.7 * rand(s, 2)) * OASIS, 120))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean reaches(int regionX, int regionZ, double x, double z, double r) {
        return Math.hypot(x - clamp(x, regionX * 512, regionX * 512 + 512), z - clamp(z, regionZ * 512, regionZ * 512 + 512)) <= r;
    }

    private static double away(int[] o, double x, double z) {
        return o == null ? 1e9 : Math.hypot(x - o[0], z - o[1]);
    }

    /** Lo mismo, con el borde irregular. */
    private static double shore(int[] o, double x, double z) {
        return away(o, x, z) * (1 + 0.17 * noise(x / 74, z / 74, 506) + 0.045 * noise(x / 17, z / 17, 507));
    }

    /** Hasta donde llega el agua: en un bajo, para que las dunas lo rodeen. */
    private static int water(int[] o) {
        return (int) Math.round(70 + 12 * noise(o[0] / 420.0, o[1] / 420.0, seed + 515) + 4 * noise(o[0] / 130.0, o[1] / 130.0, seed + 516));
    }

    /** 1 donde esta verde, 0 en el desierto. */
    private static double lush(double x, double z) {
        int[] o = oasis(x, z);
        return away(o, x, z) > GREEN * 1.5 ? 0 : ease(GREEN, GREEN * 0.72, shore(o, x, z));
    }

    @Override
    public List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = super.sights(x, z, reach);
        for (double px = x - reach; px < x + reach + OASIS; px += OASIS) {
            for (double pz = z - reach; pz < z + reach + OASIS; pz += OASIS) {
                int[] o = oasis(px, pz);
                if (o != null) {
                    out.add(new Sight("ashen_oasis", o[0], o[1]));
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- que hay en cada lugar

    private static double salt(double x, double z) {
        return ease(0.36, 0.52, field(x, z, 620, 501));
    }

    private static double red(double x, double z) {
        return ease(0.22, 0.38, field(x, z, 760, 502)) * (1 - salt(x, z));
    }

    private static double mesas(double x, double z) {
        return ease(0.26, 0.46, field(x, z, 540, 503)) * (1 - salt(x, z));
    }

    private static double crystals(double x, double z) {
        return ease(0.42, 0.58, field(x, z, 480, 504)) * (1 - salt(x, z)) * (1 - mesas(x, z));
    }

    /** Una duna de perfil: sube despacio del lado del viento y se derrumba del otro. */
    private static double dune(double phase) {
        double t = phase - Math.floor(phase);
        return t < 0.74 ? Math.pow(t / 0.74, 1.55) : 1 - Math.pow((t - 0.74) / 0.26, 0.85);
    }

    private static double dunes(double x, double z) {
        double wx = x + 58 * noise(x / 190, z / 190, 510) + 14 * noise(x / 60, z / 60, 511), wz = z + 58 * noise(x / 190, z / 190, 512);
        double tall = 5 + 21 * ease(-0.45, 0.6, field(x, z, 330, 513)), pass = 0.55 + 0.45 * noise(x / 105, z / 75, 514); // la cresta sube y baja
        return tall * dune(wx * 0.0118 + wz * 0.0052) * (0.55 + 0.45 * pass) + 3.2 * dune(wx * 0.041 - wz * 0.013 + 0.3) * (0.6 + 0.4 * pass);
    }

    @Override
    public double top(double x, double z) {
        double salt = salt(x, z), mesas = mesas(x, z), red = red(x, z), base = 74 + 12 * noise(x / 420, z / 420, seed + 515) + 4 * noise(x / 130, z / 130, seed + 516);
        double h = base + dunes(x, z) * (1 - 0.35 * red) * (1 - 0.6 * mesas);
        if (mesas > 0) {
            double n = noise(x / 88, z / 88, seed + 517) + 0.42 * noise(x / 31, z / 31, 518), wall = ease(0.10, 0.19, n), second = ease(0.42, 0.50, n);
            double cut = ease(0.10, 0.045, Math.abs(noise(x / 105, z / 105, 519) + 0.25 * noise(x / 30, z / 30, 520))); // los cañones que las parten
            h = lerp(h, base + 4 + (34 + 7 * noise(x / 60, z / 60, 521)) * wall + 22 * second + 1.4 * noise(x / 9, z / 9, 522), mesas * wall);
            h -= mesas * cut * (h - base + 4) * 0.94;
        }
        if (salt > 0) {
            h = lerp(h, base - 7 + 0.45 * noise(x / 50, z / 50, 523), salt);
        }
        int[] o = oasis(x, z);
        double away = away(o, x, z);
        if (away < GREEN * 1.6) {
            double t = shore(o, x, z) / LAKE, level = water(o);
            double low = t < 1 ? level - 0.7 - 8.5 * (1 - t * t) + 10.5 * ease(13, 4, Math.hypot(x - o[0] - ISLET_X, z - o[1] - ISLET_Z)) // con su islote
                    : level + 0.8 + 2.6 * ease(1, 1.8, t) + (1.1 * noise(x / 13, z / 13, 508) + 6.5 * noise(x / 58, z / 58, 509)) * ease(1.15, 1.9, t); // lomas, y charcos en los bajos
            h = lerp(h, low, ease(GREEN * 1.6, GREEN * 0.9, away));
            h = Math.max(h, lerp(h, level + 1.6, ease(GREEN * 0.72, GREEN * 0.9, away) * ease(GREEN * 1.6, GREEN * 1.35, away))); // el borde siempre tapa el agua
        }
        return h;
    }

    @Override
    public int biome(int x, int y, int z) {
        return lush(x, z) > 0.3 ? 5 : salt(x, z) > 0.5 ? 1 : crystals(x, z) > 0.5 ? 3 : red(x, z) > 0.5 ? 2 : mesas(x, z) > 0.5 ? 4 : 0;
    }

    @Override
    public HeavenCanvas draw(int chunkX, int chunkZ) {
        Brush b = new Brush(chunkX, chunkZ, minY, maxY);
        for (int z = b.c.z0; z < b.c.z0 + 16; z++) {
            for (int x = b.c.x0; x < b.c.x0 + 16; x++) {
                int top = (int) Math.round(top(x, z));
                double slope = Math.abs(top(x + 1, z) - top(x - 1, z)) + Math.abs(top(x, z + 1) - top(x, z - 1)), grain = rand(hash(x, 530, z), 1);
                double red = red(x, z) + 0.35 * (grain - 0.5), salt = salt(x, z) + 0.25 * (grain - 0.5), warm = noise(x / 95.0, z / 95.0, 524) + 0.5 * noise(x / 24.0, z / 24.0, 525) + 0.45 * (grain - 0.5);
                boolean rust = red > 0.5, bare = slope > 3.4 + grain && mesas(x, z) > 0.05;
                short loose = rust ? RED : salt > 0.5 ? SALT : warm > 0.42 ? YELLOW : SAND;
                double tilt = 2.2 * noise(x / 70.0, z / 70.0, 526), lush = lush(x, z);
                int[] o = lush > 0 ? oasis(x, z) : null;
                int water = o == null ? minY : water(o);
                boolean green = top > water && lush > 0.35 + 0.5 * grain && shore(o, x, z) > LAKE * 1.07; // en la orilla queda una playita
                loose = lush > 0.5 ? top < water - 2 && grain < 0.5 ? CALCITE : YELLOW : loose;
                bare &= lush < 0.2;
                for (int y = 0; y <= Math.min(maxY, top); y++) {
                    short block;
                    if (y < 1 + (hash(x, y, z) & 1)) {
                        block = BEDROCK;
                    } else if (!bare && top - y < 4) {
                        block = green && y == top ? TURF : loose;
                    } else { // capas de colores en la roca
                        int layer = Math.floorMod(hash((int) Math.floor((y + tilt) / 2.4), 527, 0), 12);
                        block = rust ? layer < 4 ? RED_STONE : layer < 7 ? CLAY : layer < 10 ? BROWN : PALE : layer < 7 ? STONE : layer < 9 ? YELLOW_STONE : layer < 11 ? PALE : CALCITE;
                    }
                    b.c.set(x, y, z, block);
                }
                for (int y = top + 1; y <= water; y++) {
                    b.c.set(x, y, z, WATER);
                }
            }
        }
        int[] o = oasis(b.c.x0 + 8, b.c.z0 + 8);
        if (away(o, b.c.x0 + 8, b.c.z0 + 8) < GREEN + 40) {
            oasis(b, o);
        }
        spots(b.c, 15, 30, 534, (x, z, s) -> {
            int[] lake = oasis(x, z);
            if (rand(s, 5) < 0.42 && lush(x, z) > 0.6 && shore(lake, x, z) > LAKE * 2.2 && top(x, z) > water(lake)) {
                palm(b, x, z, 8 + 7 * rand(s, 6), Math.PI * 2 * rand(s, 7), s);
            }
        });
        spots(b.c, 300, 90, 531, (x, z, s) -> {
            String what = landmark(x, z, s);
            if (what != null) {
                build(b, what, x, z, s);
            }
        });
        spots(b.c, 30, 14, 532, (x, z, s) -> growth(b, x, z, s));
        spots(b.c, 6, 1, 533, (x, z, s) -> weed(b, x, z, s));
        return b.c;
    }

    // ---------------------------------------------------------------- lo que crece

    private void set(Brush b, double x, double z, int up, short block) {
        if (x < b.c.x0 || x >= b.c.x0 + 16 || z < b.c.z0 || z >= b.c.z0 + 16) {
            return;
        }
        int px = (int) Math.floor(x), pz = (int) Math.floor(z), y = (int) Math.round(top(px, pz)) + up;
        if (b.c.get(px, y, pz) == HeavenCanvas.AIR && b.c.get(px, y - 1, pz) != HeavenCanvas.AIR) {
            b.c.set(px, y, pz, block);
        }
    }

    private void weed(Brush b, int x, int z, int s) {
        double pick = rand(s, 3), dense = field(x, z, 150, 540);
        if (lush(x, z) > 0.4) {
            double kind = rand(s, 4);
            int deep = water(oasis(x, z)) - (int) Math.round(top(x, z));
            if (deep > 0) {
                if (pick < 0.30 && x >= b.c.x0 && x < b.c.x0 + 16 && z >= b.c.z0 && z < b.c.z0 + 16) {
                    b.c.set(x, water(oasis(x, z)) - deep + 1, z, deep == 1 || kind < 0.3 ? DEEP_REED : DEEP_FAN);
                }
            } else if (pick < 0.62) {
                set(b, x, z, 1, kind < 0.34 ? LILY : kind < 0.66 ? REED : kind < 0.86 ? FAN : kind < 0.94 ? EYE : BRUSH);
            }
            return;
        }
        if (crystals(x, z) > 0.4) {
            if (pick < 0.16) {
                set(b, x, z, 1, noise(x / 60.0, z / 60.0, 541) > 0 ? SUN_CLUSTER : SKY_CLUSTER);
            }
        } else if (salt(x, z) > 0.5) {
            if (pick < 0.012) {
                set(b, x, z, 1, SKY_CLUSTER);
            }
        } else if (dense > 0.1 && pick < 0.07 + 0.18 * dense) {
            double kind = rand(s, 4);
            set(b, x, z, 1, red(x, z) > 0.5 ? kind < 0.8 ? BRUSH : EYE : kind < 0.45 ? REED : kind < 0.75 ? BRUSH : EYE);
        } else if (pick < 0.012) {
            set(b, x, z, 1, BRUSH);
        }
    }

    private void growth(Brush b, int x, int z, int s) {
        double y = top(x, z), pick = rand(s, 3), slope = Math.abs(top(x + 3, z) - top(x - 3, z)) + Math.abs(top(x, z + 3) - top(x, z - 3));
        if (slope > 7 || lush(x, z) > 0) {
            return;
        }
        if (crystals(x, z) > 0.45) {
            spire(b, x, y, z, s, pick < 0.62 ? 1.0 + rand(s, 5) : 0.6, noise(x / 60.0, z / 60.0, 541) + 0.5 * (rand(s, 6) - 0.5) > 0 ? SUN : SKY);
        } else if (salt(x, z) > 0.4) {
            return;
        } else if (field(x, z, 260, 542) > -0.1 && pick < 0.36) {
            cactus(b, x, y, z, s, rand(s, 7));
        } else if (pick > 0.93 && mesas(x, z) < 0.2) {
            spire(b, x, y, z, s, 0.7, red(x, z) > 0.5 ? SUN : SKY);
        }
    }

    /** Un penacho de cristales que sale torcido de la arena. */
    private void spire(Brush b, double x, double y, double z, int s, double size, short crystal) {
        int n = 3 + (int) (4 * rand(s, 10));
        for (int i = 0; i < n; i++) {
            double a = i * 6.28 / n + rand(s, 11), h = size * (i == 0 ? 17 : 6 + 7 * rand(s, 20 + i)), out = i == 0 ? 2 : h * 0.62, r = size * (i == 0 ? 2.5 : 1.5);
            double ex = x + out * Math.cos(a), ez = z + out * Math.sin(a);
            b.limb(x + r * Math.cos(a), y - 3, z + r * Math.sin(a), r, ex, y + h * 0.72, ez, r * 0.8, Brush.plain(crystal));
            b.limb(ex, y + h * 0.72, ez, r * 0.8, x + (out * 1.3) * Math.cos(a), y + h, z + (out * 1.3) * Math.sin(a), 0.35, Brush.plain(crystal));
        }
        for (int i = 0; i < 9; i++) {
            double a = i * 0.7 + rand(s, 12), r = 3 + 5 * rand(s, 40 + i);
            set(b, x + r * Math.cos(a), z + r * Math.sin(a), 1, crystal == SUN ? SUN_CLUSTER : SKY_CLUSTER);
        }
    }

    /** Cuatro formas de cactus que no se parecen a las de aca. */
    private void cactus(Brush b, int x, double y, int z, int s, double kind) {
        Brush.Paint skin = Brush.plain(CACTUS);
        double turn = rand(s, 8) * 6.28;
        if (kind < 0.34) { // candelabro
            double h = 7 + 8 * rand(s, 9);
            b.limb(x, y - 2, z, 1.35, x, y + h, z, 1.1, skin);
            set(b, x, z, (int) h + 2, BLOOM);
            for (int i = 0; i < 4; i++) {
                double a = turn + i * 1.57, out = 3 + 1.6 * rand(s, 20 + i), at = y + h * (0.3 + 0.3 * rand(s, 30 + i)), up = at + 2 + 5 * rand(s, 40 + i), ex = x + out * Math.cos(a), ez = z + out * Math.sin(a);
                b.limb(x, at, z, 0.8, ex, at + 0.6, ez, 0.8, skin);
                b.limb(ex, at + 0.6, ez, 0.85, ex, up, ez, 0.75, skin);
                bloom(b, ex, up + 1, ez);
            }
        } else if (kind < 0.62) { // bochas, una arriba de otra
            double py = y, r = 3.2 + 1.4 * rand(s, 9), px = x, pz = z;
            for (int i = 0; i < 3; i++) {
                b.ball(px, py + r * 0.75, pz, r, r * 0.95, r, skin);
                py += r * 1.55;
                px += r * 0.3 * Math.cos(turn + i * 2);
                pz += r * 0.3 * Math.sin(turn + i * 2);
                r *= 0.68;
            }
            bloom(b, px, py + 0.4, pz);
        } else if (kind < 0.82) { // un aro clavado en la arena
            double r = 4.5 + 3 * rand(s, 9), cx = Math.cos(turn), cz = Math.sin(turn);
            b.solid(x - r - 2, y - 2, z - r - 2, x + r + 2, y + 2 * r + 2, z + r + 2, (px, py, pz) -> {
                double u = (px - x) * cx + (pz - z) * cz, w = (pz - z) * cx - (px - x) * cz, d = Math.hypot(u, py - y - r + 1.5) - r;
                return Math.hypot(d, w) - 1.2;
            }, skin);
            for (int i = 1; i < 6; i++) {
                double a = i * 0.52;
                bloom(b, x + r * Math.cos(a) * cx, y + r - 1.5 + r * Math.sin(a) + 1.6, z + r * Math.cos(a) * cz);
            }
        } else { // un abanico de dedos
            for (int i = -3; i <= 3; i++) {
                double lean = i * 0.24, h = 6 + 4 * Math.cos(i * 0.5) + 2 * rand(s, 50 + i), ex = x + h * Math.sin(lean) * Math.cos(turn), ez = z + h * Math.sin(lean) * Math.sin(turn), ey = y + h * Math.cos(lean);
                b.limb(x, y - 1, z, 1.0, ex, ey, ez, 0.7, skin);
                if (i % 2 == 0) {
                    bloom(b, ex, ey + 1.2, ez);
                }
            }
        }
    }

    private static void bloom(Brush b, double x, double y, double z) {
        int px = (int) Math.floor(x + 0.5), pz = (int) Math.floor(z + 0.5);
        if (px < b.c.x0 || px >= b.c.x0 + 16 || pz < b.c.z0 || pz >= b.c.z0 + 16) {
            return;
        }
        for (int py = (int) y + 2; py > y - 3; py--) {
            if (b.c.get(px, py - 1, pz) == CACTUS && b.c.get(px, py, pz) == HeavenCanvas.AIR) {
                b.c.set(px, py, pz, BLOOM);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- lo que quedo

    @Override
    String landmark(int x, int z, int s) {
        if (away(oasis(x, z), x, z) < GREEN + 95) {
            return null; // ahi va el oasis
        }
        double pick = rand(s, 3), slope = Math.abs(top(x + 25, z) - top(x - 25, z)) + Math.abs(top(x, z + 25) - top(x, z - 25));
        if (mesas(x, z) > 0.35) {
            return pick < 0.5 ? "ashen_arch" : null;
        }
        if (salt(x, z) > 0.5) {
            return pick < 0.35 ? "ashen_sundial" : null;
        }
        return pick < 0.20 && slope < 34 ? "ashen_pyramid" : pick < 0.36 ? "ashen_worm" : pick < 0.52 ? "ashen_colossus" : pick < 0.64 ? "ashen_sundial" : pick < 0.75 ? "ashen_arch" : null;
    }

    private void build(Brush b, String what, int x, int z, int s) {
        double y = top(x, z), turn = rand(s, 4) * 6.28;
        switch (what) {
            case "ashen_pyramid" -> pyramid(b, x, z, s);
            case "ashen_worm" -> worm(b, x, y, z, s, turn);
            case "ashen_colossus" -> colossus(b, x, y, z, s, turn);
            case "ashen_sundial" -> sundial(b, x, y, z, s);
            default -> arch(b, x, y, z, s, turn);
        }
    }

    private static final Brush.Paint MASONRY = (x, y, z, depth) -> {
        double worn = noise(x / 7.0 + y / 9.0, z / 7.0, 550);
        return depth < 1 && worn > 0.68 ? SAND : worn < -0.62 ? STONE : BRICKS;
    };

    /** Una piramide de verdad, escalonada, con la punta de cristal, una puerta y una camara adentro. La arena le tapa los pies. */
    private void pyramid(Brush b, int x, int z, int s) {
        int r = 34 + (int) (18 * rand(s, 5)), step = 3;
        int y = (int) Math.round(Math.min(Math.min(top(x + r * 0.7, z), top(x - r * 0.7, z)), Math.min(top(x, z + r * 0.7), top(x, z - r * 0.7)))) - 3;
        int high = r / 2 * step - 5;
        b.solid(x - r, y - 12, z - r, x + r, y + high, z + r, (px, py, pz) -> {
            int level = Math.max(0, Math.floorDiv((int) py - y, step));
            return Math.max(Math.abs(px - x), Math.abs(pz - z)) - (r - level * 2);
        }, (px, py, pz, depth) -> {
            int level = Math.floorDiv(py - y, step), side = Math.abs(px - x) > Math.abs(pz - z) ? pz - z : px - x;
            boolean stairs = Math.abs(side) < 3, band = level % 6 == 3 && Math.floorMod(py - y, step) == 1 && depth < 1;
            if (band && Math.floorMod(side, 5) == 0) {
                return CARVING;
            }
            return depth < 0.9 && !stairs && rand(hash(px >> 1, py, pz >> 1), 5) < 0.05 && py > y + 8 ? HeavenCanvas.AIR : MASONRY.at(px, py, pz, depth);
        });
        b.box(x - 2, y + high - 1, z - 2, x + 2, y + high + 1, z + 2, GOLD);
        b.solid(x - 3, y + high + 2, z - 3, x + 3, y + high + 9, z + 3, (px, py, pz) -> Math.abs(px - x) + Math.abs(pz - z) - 2.6 + (py - y - high - 2) * 0.38, Brush.plain(SUN));
        // escalinata por las cuatro caras: medio paso entre escalon y escalon
        for (int k = 0; k < high / step; k++) {
            for (int q = 0; q < step; q++) {
                int out = r - k * 2 + 2 - q * 2 / step, at = y + k * step + q;
                b.box(x + out - 1, y - 2, z - 2, x + out, at, z + 2, BRICKS);
                b.box(x - out, y - 2, z - 2, x - out + 1, at, z + 2, BRICKS);
                b.box(x - 2, y - 2, z - out, x + 2, at, z - out + 1, BRICKS);
            }
        }
        // la puerta al sur, un pasillo y la camara
        int door = y + 5;
        b.box(x - 5, door - 8, z + r - 7, x + 5, door + 8, z + r + 3, MASONRY);
        b.box(x - 5, door + 7, z + r + 3, x + 5, door + 7, z + r + 3, CARVING);
        b.box(x - 1, door, z + 9, x + 1, door + 4, z + r + 4, HeavenCanvas.AIR);
        b.solid(x - 11, door, z - 11, x + 11, door + 14, z + 11, (px, py, pz) -> Math.max(Math.abs(px - x), Math.abs(pz - z)) - 10.5 + Math.max(0, py - door - 6) * 0.8, Brush.plain(HeavenCanvas.AIR));
        for (int i = 0; i < 4; i++) {
            int px = x + (i % 2 * 2 - 1) * 6, pz = z + (i / 2 * 2 - 1) * 6;
            b.box(px, door, pz, px, door + 8, pz, STONE);
            b.set(px, door + 3, pz, CARVING);
        }
        b.box(x - 2, door - 1, z - 2, x + 2, door, z + 2, GOLD);
        b.box(x - 1, door + 1, z - 1, x + 1, door + 1, z + 1, CARVING);
        b.box(x, door + 2, z, x, door + 2, z, CHEST);
        for (int i = 0; i < 2; i++) { // dos agujas en la entrada
            int px = x + (i * 2 - 1) * 14, pz = z + r + 12, py = (int) Math.round(top(px, pz));
            b.solid(px - 2, py - 4, pz - 2, px + 2, py + 22, pz + 2, (qx, qy, qz) -> Math.max(Math.abs(qx - px), Math.abs(qz - pz)) - 2.2 + Math.max(0, qy - py) * 0.055, (qx, qy, qz, depth) ->
                    qy > py + 20 ? GOLD : qy % 7 == 0 && qy > py ? CARVING : MASONRY.at(qx, qy, qz, depth));
        }
    }

    /** Lo que vivia debajo de la arena: las costillas y la boca abierta. */
    private void worm(Brush b, int x, double y, int z, int s, double turn) {
        double a = turn, px = x - 42 * Math.cos(a), pz = z - 42 * Math.sin(a);
        for (int i = 0; i < 17; i++) {
            double t = i / 16.0, r = 11 * Math.sin(Math.PI * (0.16 + 0.8 * t)), cx = Math.cos(a), cz = Math.sin(a), ground = top(px, pz), sink = 0.35 * r;
            double qx = px, qz = pz;
            for (int side = -1; side <= 1; side += 2) {
                double bx = qx, by = ground - sink + r * 1.05, bz = qz;
                for (int k = 1; k <= 6; k++) {
                    double u = k / 6.0 * 2.2, nx = qx - cz * side * r * Math.sin(u), nz = qz + cx * side * r * Math.sin(u), ny = ground - sink + r * 1.05 * Math.cos(u) * (k == 6 ? 0.98 : 1);
                    b.limb(bx, by, bz, 1.25 - 0.1 * k, nx, ny, nz, 1.15 - 0.1 * k, Brush.plain(BONE));
                    bx = nx;
                    by = ny;
                    bz = nz;
                }
            }
            b.ball(qx, ground - sink + r * 1.05, qz, 1.9, 1.6, 1.9, Brush.plain(BONE));
            a += 0.07 * (rand(s, 6) - 0.5) * 3;
            px += 5.2 * Math.cos(a);
            pz += 5.2 * Math.sin(a);
        }
        double cx = Math.cos(a), cz = Math.sin(a), mx = px + 5 * cx, mz = pz + 5 * cz, my = top(mx, mz) + 6; // la boca: un aro de dientes
        b.solid(mx - 14, my - 14, mz - 14, mx + 14, my + 14, mz + 14, (qx, qy, qz) -> {
            double u = (qx - mx) * cx + (qz - mz) * cz, w = (qz - mz) * cx - (qx - mx) * cz, d = Math.hypot(w, qy - my);
            return Math.max(Math.abs(u) - 2.4, Math.abs(d - 9.5) - 1.9);
        }, (qx, qy, qz, depth) -> noise(qx / 5.0, qz / 5.0 + qy / 4.0, 551) > 0.6 ? CALCITE : BONE);
        for (int k = 0; k < 14; k++) {
            double t = k * 0.449, w = 8 * Math.cos(t), v = 8 * Math.sin(t), tip = 0.42 + 0.15 * (k % 2);
            b.limb(mx - cz * w, my + v, mz + cx * w, 1.1, mx - cz * w * tip + 4 * cx, my + v * tip, mz + cx * w * tip + 4 * cz, 0.3, Brush.plain(BONE));
        }
    }

    /** Una cabeza de piedra hundida hasta la boca, con una corona de rayos y un ojo que todavia brilla. */
    private void colossus(Brush b, int x, double y, int z, int s, double turn) {
        double cx = Math.cos(turn), cz = Math.sin(turn), r = 9 + 5 * rand(s, 5), lean = 0.28 * (rand(s, 6) - 0.5) * 2;
        double hy = y + 0.45 * r;
        b.solid(x - 2 * r, hy - 1.6 * r, z - 2 * r, x + 2 * r, hy + 2.3 * r, z + 2 * r, (px, py, pz) -> {
            double u = (px - x) * cx + (pz - z) * cz, w0 = (pz - z) * cx - (px - x) * cz, v0 = py - hy, w = w0 * Math.cos(lean) + v0 * Math.sin(lean), v = v0 * Math.cos(lean) - w0 * Math.sin(lean);
            double side = Math.abs(w), head = (Math.pow(Math.pow(Math.abs(u) / 0.92, 4) + Math.pow(side / (0.80 + 0.12 * v / r), 4) + Math.pow(Math.abs(v + 0.1 * r) / 1.25, 4), 0.25)) - r;
            double face = u - 0.85 * r; // hacia adelante
            double nose = Math.max(Math.max(Math.abs(face - 0.1 * r) - 0.14 * r, side - 0.12 * r), Math.max(-0.32 * r - v, v - 0.36 * r));
            double brow = Math.max(Math.max(Math.abs(face - 0.04 * r) - 0.12 * r, side - 0.66 * r), Math.abs(v - 0.46 * r) - 0.09 * r);
            double eyes = Math.max(Math.max(Math.abs(face) - 0.16 * r, Math.abs(side - 0.36 * r) - 0.17 * r), Math.abs(v - 0.22 * r) - 0.12 * r);
            double mouth = Math.max(Math.max(Math.abs(face) - 0.10 * r, side - 0.34 * r), Math.abs(v + 0.55 * r) - 0.05 * r);
            double crown = Math.max(Math.max(Math.abs(u) - 0.95 * r, side - 0.90 * r), Math.abs(v - 0.95 * r) - 0.16 * r);
            double ray = Math.max(Math.abs(u - 0.55 * r) - 0.12 * r, Math.hypot(w, v - 0.95 * r) - r * (Math.abs(Math.sin(Math.atan2(v - 0.95 * r, w) * 5)) > 0.55 ? 1.25 : 0.95));
            ray = v < r ? 1 : ray;
            return Math.max(Math.min(Math.min(Math.min(head, nose), Math.min(brow, crown)), ray), Math.max(-eyes, -mouth));
        }, MASONRY);
        for (int side = -1; side <= 1; side += 2) {
            if (side == 1 && rand(s, 7) < 0.6) {
                continue;
            }
            double w = 0.36 * r * side, u = 0.68 * r, v = 0.22 * r, w1 = w * Math.cos(lean) - v * Math.sin(lean), v1 = v * Math.cos(lean) + w * Math.sin(lean);
            b.ball(x + u * cx - w1 * cz, hy + v1, z + u * cz + w1 * cx, 0.15 * r, 0.12 * r, 0.15 * r, Brush.plain(SUN));
        }
        double fx = x + 1.7 * r * cx - 2.1 * r * cz, fz = z + 1.7 * r * cz + 2.1 * r * cx, fy = top(fx, fz); // y una mano, mas alla
        for (int k = 0; k < 5; k++) {
            double w = (k - 2) * 0.24 * r, h = (k == 0 ? 0.7 : 1.15 - 0.1 * Math.abs(k - 2.4)) * r, hx = fx - cz * w, hz = fz + cx * w;
            b.limb(hx, fy - 2, hz, 0.13 * r, hx + 0.12 * r * cx, fy + h * 0.6, hz + 0.12 * r * cz, 0.12 * r, MASONRY);
            b.limb(hx + 0.12 * r * cx, fy + h * 0.6, hz + 0.12 * r * cz, 0.12 * r, hx + 0.42 * r * cx, fy + h, hz + 0.42 * r * cz, 0.08 * r, MASONRY);
        }
    }

    /** Un reloj de sol del tamaño de una plaza. */
    private void sundial(Brush b, int x, double y, int z, int s) {
        int r = 19, floor = (int) Math.round(y);
        b.pipe(x, z, r, floor - 14, floor, 0, (px, py, pz, depth) -> {
            double a = Math.atan2(pz - z, px - x), d = r - depth;
            if (py < floor) {
                return depth < 1 ? BRICKS : STONE;
            }
            boolean hour = Math.abs(Math.sin(a * 6)) * d < 0.8 && d > 11 && d < 17;
            return hour ? CARVING : depth < 1.2 || Math.abs(d - 10) < 0.7 ? GOLD : MASONRY.at(px, py, pz, 5);
        });
        b.pipe(x, z, r, floor + 1, floor + 16, 0, (px, py, pz, depth) -> py < floor + 8 || b.c.get(px, py, pz) != HeavenCanvas.AIR ? HeavenCanvas.AIR : (short) -1); // la arena, afuera
        b.solid(x - 2, floor, z - 16, x + 2, floor + 20, z + 9, (px, py, pz) -> Math.max(Math.abs(px - x) - 1.2, (py - floor) - (9 - (pz - z)) * 0.82), (px, py, pz, depth) -> depth < 0.8 && (py & 3) == 0 ? CARVING : MASONRY.at(px, py, pz, depth));
        for (int i = 0; i < 8; i++) {
            double a = i * 0.785 + 0.39, px = x + 23 * Math.cos(a), pz = z + 23 * Math.sin(a), h = 5 + 9 * rand(s, 20 + i);
            b.slab(px, top(px, pz) - 3, pz, 1.3, h + 3, 1.3, a, 0.12 * (rand(s, 30 + i) - 0.5), MASONRY);
        }
    }

    /** Las palmeras alrededor del agua, una en el islote, unas piedras y cristales. */
    private void oasis(Brush b, int[] o) {
        int s = o[2];
        for (int i = 0; i < 46; i++) {
            double a = i * 2.4 + 0.5 * rand(s, 100 + i), d = LAKE * (1.10 + 0.95 * Math.pow(rand(s, 130 + i), 1.4)), x = o[0] + d * Math.cos(a), z = o[1] + d * Math.sin(a);
            if (top(x, z) > water(o)) {
                palm(b, x, z, 8 + 7 * rand(s, 160 + i), a + Math.PI + 1.2 * (rand(s, 200 + i) - 0.5), hash(s, i, 7));
            }
        }
        palm(b, o[0] + ISLET_X, o[1] + ISLET_Z, 12, 2.1, hash(s, 77, 7));
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257 + rand(s, 20 + i), d = LAKE * (1.5 + 0.7 * rand(s, 30 + i)), x = o[0] + d * Math.cos(a), z = o[1] + d * Math.sin(a), y = top(x, z), r = 1.4 + 1.6 * rand(s, 40 + i);
            if (i < 3) {
                b.ball(x, y + 0.2 * r, z, r * 1.25, r, r, Brush.plain(STONE));
            } else {
                spire(b, x, y, z, hash(s, i, 9), 0.42, SKY);
            }
        }
    }

    /** Una palmera que se tuerce hacia el agua, con hojas largas que caen y frutos que alumbran. */
    private void palm(Brush b, double x, double z, double h, double lean, int s) {
        if (Math.abs(x - b.c.x0 - 8) > 28 || Math.abs(z - b.c.z0 - 8) > 28) {
            return;
        }
        double y = top(x, z), out = 2 + 4 * rand(s, 1), px = x, py = y - 2, pz = z;
        for (int k = 1; k <= 7; k++) {
            double t = k / 7.0, nx = x + out * t * t * Math.cos(lean), nz = z + out * t * t * Math.sin(lean), ny = y + h * t;
            b.limb(px, py, pz, 1.0 - 0.36 * (t - 0.14), nx, ny, nz, 1.0 - 0.36 * t, Brush.plain(LOG));
            px = nx;
            py = ny;
            pz = nz;
        }
        int leaves = 8 + (int) (2 * rand(s, 2));
        for (int i = 0; i < leaves; i++) {
            double a = i * Math.PI * 2 / leaves + rand(s, 3), length = 5.6 + 2.4 * rand(s, 10 + i), lift = 1.6 + 1.2 * rand(s, 20 + i), ax = px, ay = py + 0.6, az = pz;
            for (int k = 1; k <= 6; k++) {
                double u = k / 6.0, bx = px + length * u * Math.cos(a), bz = pz + length * u * Math.sin(a), by = py + 0.6 + lift * 2.2 * u - (lift * 2.2 + 3.2) * u * u;
                b.limb(ax, ay, az, 0.72 - 0.1 * u, bx, by, bz, 0.66 - 0.12 * u, (qx, qy, qz, depth) -> b.c.get(qx, qy, qz) == HeavenCanvas.AIR ? FROND : (short) -1);
                ax = bx;
                ay = by;
                az = bz;
            }
        }
        b.ball(px, py + 0.8, pz, 1.5, 1.1, 1.5, Brush.plain(FROND));
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + rand(s, 4);
            b.set(px + 1.3 * Math.cos(a) + 0.5, py - 0.6, pz + 1.3 * Math.sin(a) + 0.5, FRUIT);
        }
    }

    /** Un arco que el viento fue comiendo. */
    private void arch(Brush b, int x, double y, int z, int s, double turn) {
        double span = 17 + 12 * rand(s, 5), h = 20 + 13 * rand(s, 6), cx = Math.cos(turn), cz = Math.sin(turn);
        boolean rust = red(x, z) > 0.5;
        double px = x - span * cx, pz = z - span * cz, py = top(px, pz) - 6;
        for (int k = 1; k <= 14; k++) {
            double t = k / 14.0, u = Math.cos(Math.PI * (1 - t)) * span, nx = x + u * cx, nz = z + u * cz, foot = lerp(top(x - span * cx, z - span * cz), top(x + span * cx, z + span * cz), t) - 6;
            double ny = foot + (h + 6) * Math.pow(Math.sin(Math.PI * t), 0.72), r = 3.1 + 3.4 * Math.pow(Math.abs(t - 0.5) * 2, 1.6);
            b.limb(px, py, pz, r, nx, ny, nz, r, (qx, qy, qz, depth) -> {
                int layer = Math.floorMod(hash((int) Math.floor(qy / 2.4), 527, 0), 12);
                return rust ? layer < 4 ? RED_STONE : layer < 7 ? CLAY : layer < 10 ? BROWN : PALE : layer < 7 ? STONE : layer < 9 ? YELLOW_STONE : layer < 11 ? PALE : CALCITE;
            });
            px = nx;
            py = ny;
            pz = nz;
        }
    }
}
