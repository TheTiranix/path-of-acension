// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Alcantarillas bajo las calles de villas y capitales: una cisterna redonda en el centro, cuatro galerias que salen de ella con su canal y una vereda
 * de cada lado, un anillo que las une, y en la punta de cada galeria un escondite distinto. Se baja por bocas con tapa y escalera de mano. Si en el
 * camino hay un sotano, un pozo o un lago, la galeria termina antes, en una reja.
 */
final class Sewers {
    /** Fondo del canal, agua (y piso de la vereda), donde se camina, ultima capa libre y techo. */
    private static final int BED = -12, WATER = -11, STAND = -10, HIGH = -7, ROOF = -6;
    private static final byte NONE = 0, CHANNEL = 1, GRATE = 2, SIDEWALK = 3, WALL = 4;

    private final Blueprint bp;
    private final Random rnd;
    private final String brick;
    private final String slab;
    private final String stairs;
    private final String liquid;
    private final String lantern;
    private final int n;
    private final byte[] plan;
    /** Columnas sin nada construido a esa profundidad. */
    private final boolean[] free;
    /** Centro de la cisterna. */
    private int cx, cz;

    private Sewers(Blueprint bp, Random rnd, String brick, String stem, String liquid, String lantern) {
        this.bp = bp;
        this.rnd = rnd;
        this.brick = brick;
        this.slab = stem + "_slab[type=top]";
        this.stairs = stem + "_stairs[facing=%s,half=top]";
        this.liquid = liquid;
        this.lantern = lantern;
        this.n = bp.radius * 2 + 1;
        this.plan = new byte[n * n];
        this.free = new boolean[n * n];
        for (int i = 0; i < free.length; i++) {
            int x = i % n - bp.radius;
            int z = i / n - bp.radius;
            free[i] = bp.isLand(x, z);
            for (int y = BED - 1; free[i] && y <= ROOF + 1; y++) {
                free[i] = bp.get(x, y, z) == Blueprint.EMPTY || bp.get(x, y, z) == Blueprint.NATURAL;
            }
        }
    }

    static void dig(Blueprint bp, Random rnd, String brick, String stem, String liquid, String lantern) {
        new Sewers(bp, rnd, brick, stem, liquid, lantern).dig();
    }

    private void dig() {
        int most = bp.radius * 7 / 10;
        int[] reach = null;
        double best = 0;
        // el centro de la ciudad, o si ahi abajo ya hay algo, el lugar cercano de donde salgan galerias mas largas
        for (int off = 0; off <= bp.radius / 2; off += 4) {
            for (int d = 0; d < 4; d++) {
                int[] far = clear(Blueprint.dx(d) * off, Blueprint.dz(d) * off, 8) ? reach(Blueprint.dx(d) * off, Blueprint.dz(d) * off, most) : new int[4];
                double worth = far[0] + far[1] + far[2] + far[3] - off * 1.5;
                if (worth > best) {
                    best = worth;
                    reach = far;
                    cx = Blueprint.dx(d) * off;
                    cz = Blueprint.dz(d) * off;
                }
            }
        }
        if (reach == null) {
            return;
        }
        // primero los anillos y despues las galerias, para que las rejillas de los cruces queden donde pasa la vereda
        int ring = bp.radius * 2 / 5;
        for (int d = 0; d < 4; d++) {
            int side = d + 1 & 3;
            if (reach[d] < ring + 6 || reach[side] < ring + 6) {
                continue;
            }
            List<int[]> path = new ArrayList<>();
            for (int i = 0; i <= ring; i++) {
                path.add(new int[] {cx + Blueprint.dx(d) * ring + Blueprint.dx(side) * i, cz + Blueprint.dz(d) * ring + Blueprint.dz(side) * i});
            }
            for (int i = ring - 1; i >= 0; i--) {
                path.add(new int[] {cx + Blueprint.dx(d) * i + Blueprint.dx(side) * ring, cz + Blueprint.dz(d) * i + Blueprint.dz(side) * ring});
            }
            if (path.stream().allMatch(p -> clear(p[0], p[1], 4))) {
                path.forEach(p -> gallery(p[0], p[1]));
            }
        }
        for (int d = 0; d < 4; d++) {
            for (int t = 0; t <= reach[d]; t++) {
                gallery(cx + Blueprint.dx(d) * t, cz + Blueprint.dz(d) * t);
            }
        }
        for (int d = 0; d < 4; d++) {
            for (int s : new int[] {-2, 2}) {
                for (int t = 7; t <= reach[d]; t++) {
                    int x = cx + Blueprint.dx(d) * t + Blueprint.dx(d + 1 & 3) * s;
                    int z = cz + Blueprint.dz(d) * t + Blueprint.dz(d + 1 & 3) * s;
                    plan[at(x, z)] = plan[at(x, z)] == CHANNEL ? GRATE : plan[at(x, z)];
                }
            }
        }
        cistern();
        List<int[]> mouths = mouths();
        if (mouths.isEmpty()) {
            return; // sin por donde bajar no tiene sentido
        }
        for (int i = 0; i < plan.length; i++) {
            if (plan[i] != NONE) {
                column(i % n - bp.radius, i / n - bp.radius, plan[i]);
            }
        }
        for (int d = 0; d < 4; d++) {
            if (reach[d] >= 14) {
                den(d, reach[d]);
                lamps(d, reach[d]);
            }
        }
        mouths.forEach(m -> manhole(m[0], m[1], m[2]));
        mouths.forEach(m -> bp.place("alcantarilla", m[0], 1, m[1]));
    }

    private int at(int x, int z) {
        return (z + bp.radius) * n + x + bp.radius;
    }

    /** Terreno de la ciudad sin nada construido a esa profundidad, hasta r celdas alrededor. */
    private boolean clear(int x, int z, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (!bp.inside(x + dx, z + dz) || !free[at(x + dx, z + dz)]) {
                    return false;
                }
            }
        }
        return true;
    }

    private int[] reach(int x, int z, int most) {
        int[] out = new int[4];
        for (int d = 0; d < 4; d++) {
            int t = 9;
            while (t < most && clear(x + Blueprint.dx(d) * (t + 1), z + Blueprint.dz(d) * (t + 1), 4)) {
                t++;
            }
            out[d] = t;
        }
        return out;
    }

    /** Un tramo: canal de tres, veredas y paredes; donde se cruzan dos gana lo mas abierto. */
    private void gallery(int x, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int far = Math.max(Math.abs(dx), Math.abs(dz));
                byte kind = far <= 1 ? CHANNEL : far == 2 ? SIDEWALK : WALL;
                int c = at(x + dx, z + dz);
                plan[c] = plan[c] == NONE || kind < plan[c] ? kind : plan[c];
            }
        }
    }

    private void cistern() {
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                double r = Math.sqrt(x * x + z * z);
                int c = at(cx + x, cz + z);
                if (r <= 3.4) {
                    plan[c] = CHANNEL;
                } else if (r <= 6.4) {
                    plan[c] = plan[c] == CHANNEL && (Math.abs(x) <= 1 || Math.abs(z) <= 1) ? r > 4.6 ? CHANNEL : GRATE : SIDEWALK;
                } else if (r <= 7.5 && plan[c] == NONE) {
                    plan[c] = WALL;
                }
            }
        }
    }

    private void b(int x, int y, int z, String spec) {
        bp.set(x, y, z, bp.pick(bp.mix(spec), x, y, z));
    }

    private void column(int x, int z, byte kind) {
        b(x, BED, z, brick);
        b(x, ROOF, z, brick);
        if (kind == WALL) {
            for (int y = WATER; y < ROOF; y++) {
                b(x, y, z, brick);
            }
            return;
        }
        b(x, WATER, z, kind == CHANNEL ? liquid : kind == GRATE ? slab : brick);
        for (int y = STAND; y <= HIGH; y++) {
            b(x, y, z, "air");
        }
        if (kind == SIDEWALK) {
            // el arranque de la boveda, y cada tanto musgo, telarañas o goteras
            for (int d = 0; d < 4; d++) {
                if (plan(x + Blueprint.dx(d), z + Blueprint.dz(d)) == WALL && Math.floorMod(x * 7 + z * 13, 9) != 0) {
                    b(x, HIGH, z, String.format(stairs, Blueprint.DIRS[d]));
                    return;
                }
            }
        }
        if (rnd.nextInt(40) == 0) {
            b(x, HIGH, z, "cobweb");
        }
    }

    private byte plan(int x, int z) {
        return bp.inside(x, z) ? plan[at(x, z)] : NONE;
    }

    /** Faroles en las veredas, alternando de lado. */
    private void lamps(int d, int reach) {
        for (int t = 10, s = 2; t < reach - 2; t += 9, s = -s) {
            int x = cx + Blueprint.dx(d) * t + Blueprint.dx(d + 1 & 3) * s;
            int z = cz + Blueprint.dz(d) * t + Blueprint.dz(d + 1 & 3) * s;
            b(x, HIGH, z, lantern + "[hanging=true]");
        }
    }

    /** Donde van las bocas: sobre una vereda y al aire libre, en la calle si se puede, y repartidas. */
    private List<int[]> mouths() {
        List<int[]> out = new ArrayList<>();
        for (boolean road : new boolean[] {true, false}) {
            for (int c = 0; c < plan.length && (road || out.isEmpty()); c++) {
                int x = c % n - bp.radius;
                int z = c / n - bp.radius;
                for (int d = 0; plan[c] == SIDEWALK && d < 4; d++) {
                    if (plan(x + Blueprint.dx(d), z + Blueprint.dz(d)) == WALL && open(x, z) && (!road || bp.isRoad(x, z))
                            && out.stream().allMatch(m -> Math.abs(m[0] - x) + Math.abs(m[1] - z) >= 26)) {
                        out.add(new int[] {x, z, d});
                    }
                }
            }
        }
        return out;
    }

    /** Boca de tormenta: tapa en la calle y escalera de mano hasta la vereda; back es hacia la pared de la galeria. */
    private void manhole(int x, int z, int back) {
        for (int y = ROOF; y < 0; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (bp.get(x + dx, y, z + dz) <= Blueprint.NATURAL) {
                        b(x + dx, y, z + dz, brick);
                    }
                }
            }
        }
        for (int y = STAND; y < 0; y++) {
            b(x + Blueprint.dx(back), y, z + Blueprint.dz(back), brick);
            b(x, y, z, "ladder[facing=" + Blueprint.DIRS[back + 2 & 3] + "]");
        }
        b(x, 0, z, "spruce_trapdoor[facing=" + Blueprint.DIRS[back + 2 & 3] + ",half=top,open=false]");
    }

    /** Al aire libre y sin nada encima. */
    private boolean open(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (bp.top(x + dx, z + dz) > 0 || !bp.isLand(x + dx, z + dz) || bp.name(bp.get(x + dx, 0, z + dz)).startsWith("water")) {
                    return false;
                }
            }
        }
        return true;
    }

    /** El escondite del final: contrabandistas, una cripta, un ermitaño o un criadero de hongos. */
    private void den(int d, int reach) {
        Kit k = new Kit(bp, rnd).at(cx + Blueprint.dx(d) * (reach - 3), STAND, cz + Blueprint.dz(d) * (reach - 3), d);
        // la pared con reja que lo separa de la galeria; detras el canal se tapa
        k.box(-2, -1, -4, 2, -1, 3, brick);
        k.box(-2, 0, -4, 2, 3, -4, brick);
        k.box(-1, 0, -4, 1, 2, -4, "iron_bars");
        k.door(2, 0, -4, "spruce");
        k.air(-2, 0, -3, 2, 3, 3);
        k.b(0, 3, 0, lantern + "[hanging=true]");
        switch (d) {
            case 0 -> {
                k.box(-2, 0, 3, -1, 1, 3, "barrel[facing=up]");
                k.box(1, 0, 3, 2, 1, 3, "barrel[facing=up]");
                k.b(0, 0, 3, "spruce_slab[type=top]");
                k.b(0, 1, 3, "red_candle[candles=2,lit=true]");
                k.b(-2, 0, 0, "red_bed[facing=north,part=head]");
                k.b(-2, 0, 1, "red_bed[facing=north,part=foot]");
                k.b(2, 0, 1, "spruce_slab[type=top]");
                k.b(2, 0, 2, "spruce_stairs[facing=south,half=bottom]");
            }
            case 1 -> {
                for (int s : new int[] {-1, 1}) {
                    k.box(s * 2, 0, 0, s * 2, 0, 2, "stone_brick_slab[type=bottom]");
                    k.b(s * 2, 0, 3, "skeleton_skull[rotation=0]");
                    k.b(s * 2, 0, -2, "candle[candles=3,lit=true]");
                }
                k.b(0, 0, 3, "chiseled_stone_bricks");
                k.b(0, 1, 3, "soul_lantern[hanging=false]");
            }
            case 2 -> {
                k.b(0, 0, 2, "campfire[facing=north,lit=true]");
                k.b(-2, 0, 3, "white_bed[facing=south,part=head]");
                k.b(-2, 0, 2, "white_bed[facing=south,part=foot]");
                k.b(2, 0, 3, "cauldron");
                k.box(2, 0, 1, 2, 1, 1, "bookshelf");
                k.b(-2, 0, -1, "decorated_pot[facing=east]");
            }
            default -> {
                k.box(-2, -1, 0, 2, -1, 3, "mycelium[snowy=false]");
                for (int x = -2; x <= 2; x += 2) {
                    k.b(x, 0, 3, "red_mushroom|brown_mushroom");
                    k.b(x, 0, 1, "brown_mushroom|red_mushroom");
                }
                k.b(2, 0, -2, "composter");
                k.b(-2, 0, -2, "barrel[facing=up]");
            }
        }
    }
}
