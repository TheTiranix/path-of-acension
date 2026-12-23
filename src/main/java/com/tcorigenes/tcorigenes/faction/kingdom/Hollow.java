// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.List;

/**
 * Ahueca lo que un edificio tiene de macizo (el cuerpo de una piramide, la base de una torre, un tronco enorme) y deja pisos de salas adentro, con dos
 * bloques de pared y de losa. Los tabiques y los muebles los pone Interiors; las puertas y las escaleras, Finish.
 */
final class Hollow {
    private static final int WALL = 2, HIGH = 4;
    /** Una planta mas chica que esto no vale la pena. */
    private static final int LEAST = 16;

    private Hollow() {
    }

    static int carve(Blueprint bp, Walk walk, String floor) {
        int n = bp.radius * 2 + 1;
        Blueprint.Mix tiles = bp.mix(floor);
        int rooms = 0;
        for (int y = 1; y + HIGH < bp.maxY; y++) {
            boolean[] deep = new boolean[n * n];
            int some = 0;
            for (int i = 0; i < deep.length; i++) {
                deep[i] = deep(walk, i % n - bp.radius, y, i / n - bp.radius);
                some += deep[i] ? 1 : 0;
            }
            if (some < LEAST) {
                continue;
            }
            // pared afuera, y despues sin las puntas de menos de tres de ancho
            boolean[] in = grow(shrink(shrink(deep, n, WALL), n, 1), n);
            for (int i = 0; i < in.length; i++) {
                List<Integer> part = in[i] ? take(in, i, n) : List.of();
                if (part.size() < LEAST) {
                    continue;
                }
                rooms++;
                for (int c : part) {
                    int x = c % n - bp.radius;
                    int z = c / n - bp.radius;
                    set(bp, walk, x, y - 1, z, bp.pick(tiles, x, y - 1, z));
                    for (int k = 0; k < HIGH; k++) {
                        set(bp, walk, x, y + k, z, Blueprint.AIR);
                    }
                    bp.carved.set(walk.cell(x, y, z));
                }
            }
        }
        return rooms;
    }

    private static void set(Blueprint bp, Walk walk, int x, int y, int z, short id) {
        bp.set(x, y, z, id);
        walk.kinds[walk.cell(x, y, z)] = Walk.kind(bp, id);
    }

    /** Todo macizo desde la losa del piso hasta la del techo. */
    private static boolean deep(Walk walk, int x, int y, int z) {
        for (int k = -WALL; k <= HIGH; k++) {
            if (!rock(walk, x, y + k, z, k >= 0)) {
                return false;
            }
        }
        return true;
    }

    /** Bloque entero puesto por la ciudad; si no hace falta que lo sea, tambien vale el terreno. */
    private static boolean rock(Walk walk, int x, int y, int z, boolean own) {
        if (walk.at(x, y, z) != Walk.FULL) {
            return false;
        }
        short id = y < walk.bp.minY ? Blueprint.EMPTY : walk.bp.get(x, y, z);
        return id <= Blueprint.NATURAL ? !own : !walk.bp.name(id).contains("_leaves");
    }

    private static boolean[] shrink(boolean[] in, int n, int by) {
        boolean[] out = new boolean[in.length];
        for (int i = 0; i < in.length; i++) {
            boolean all = in[i] && i % n >= by && i % n < n - by && i / n >= by && i / n < n - by;
            for (int dz = -by; all && dz <= by; dz++) {
                for (int dx = -by; all && dx <= by; dx++) {
                    all = in[i + dz * n + dx];
                }
            }
            out[i] = all;
        }
        return out;
    }

    private static boolean[] grow(boolean[] in, int n) {
        boolean[] out = new boolean[in.length];
        for (int i = 0; i < in.length; i++) {
            for (int k = 0; in[i] && k < 9; k++) {
                out[i + (k / 3 - 1) * n + k % 3 - 1] = true;
            }
        }
        return out;
    }

    private static List<Integer> take(boolean[] in, int from, int n) {
        List<Integer> out = new ArrayList<>();
        out.add(from);
        in[from] = false;
        for (int i = 0; i < out.size(); i++) {
            for (int step : new int[] {1, -1, n, -n}) {
                int c = out.get(i) + step;
                if (in[c]) {
                    in[c] = false;
                    out.add(c);
                }
            }
        }
        return out;
    }
}
