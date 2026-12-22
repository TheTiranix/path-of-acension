// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Los bloques de un chunk del Cielo mientras se dibuja. No usa clases de Minecraft (los bloques son textos como en los comandos) para poder
 * verlo con tools/heaven_preview sin abrir el juego. Con mirror encendido solo se dibuja la cuña x >= z >= 0 y cada bloque se repite en las
 * otras siete: de ahi sale la simetria perfecta de Pater.
 */
public final class HeavenCanvas {
    public static final int MIN_Y = 112;
    public static final int MAX_Y = 319;
    public static final short AIR = 0;

    private static final List<String> NAMES = new ArrayList<>(List.of("air"));
    private static final Map<String, Short> IDS = new ConcurrentHashMap<>(Map.of("air", AIR));

    private static final Map<Short, short[]> MIRRORS = new ConcurrentHashMap<>();

    public final int x0;
    public final int z0;
    boolean mirror;
    private final int minY;
    private final int maxY;
    private final short[] cells;

    public HeavenCanvas(int chunkX, int chunkZ) {
        this(chunkX, chunkZ, MIN_Y, MAX_Y);
    }

    /** Con otras alturas: lo usa el Infierno. */
    public HeavenCanvas(int chunkX, int chunkZ, int minY, int maxY) {
        this.x0 = chunkX << 4;
        this.z0 = chunkZ << 4;
        this.minY = minY;
        this.maxY = maxY;
        this.cells = new short[16 * 16 * (maxY - minY + 1)];
    }

    public static short id(String state) {
        Short known = IDS.get(state);
        if (known != null) {
            return known;
        }
        synchronized (NAMES) {
            return IDS.computeIfAbsent(state, s -> {
                NAMES.add(s);
                return (short) (NAMES.size() - 1);
            });
        }
    }

    public static String name(short id) {
        synchronized (NAMES) {
            return NAMES.get(id);
        }
    }

    public short get(int x, int y, int z) {
        return y < minY || y > maxY ? AIR : cells[index(x - x0, y, z - z0)];
    }

    private int index(int dx, int y, int dz) {
        return ((y - minY) << 8) | (dz << 4) | dx;
    }

    public void set(int x, int y, int z, short id) {
        if (!mirror) {
            put(x, y, z, id);
        } else if (x >= z && z >= 0) {
            short[] m = mirrors(id);
            put(x, y, z, id);
            put(-x, y, z, m[1]);
            put(x, y, -z, m[2]);
            put(-x, y, -z, m[3]);
            put(z, y, x, m[4]);
            put(-z, y, x, m[5]);
            put(z, y, -x, m[6]);
            put(-z, y, -x, m[7]);
        }
    }

    private void put(int x, int y, int z, short id) {
        int dx = x - x0;
        int dz = z - z0;
        if ((dx & ~15) == 0 && (dz & ~15) == 0 && y >= minY && y <= maxY) {
            cells[index(dx, y, dz)] = id;
        }
    }

    /** Las ocho imagenes de un bloque; el indice suma 1 si se invierte x, 2 si se invierte z y 4 si se cambian entre si. */
    private static short[] mirrors(short id) {
        return MIRRORS.computeIfAbsent(id, key -> {
            short[] out = new short[8];
            for (int i = 0; i < 8; i++) {
                out[i] = flip(key, (i & 1) != 0, (i & 2) != 0, (i & 4) != 0);
            }
            return out;
        });
    }

    /** El mismo bloque visto en el espejo: primero se cambian x y z entre si (swap) y despues se invierte cada eje. */
    private static short flip(short id, boolean flipX, boolean flipZ, boolean swap) {
        String state = name(id);
        if (!state.contains("facing=") && !state.contains("axis=")) {
            return id;
        }
        if (swap) {
            state = exchange(exchange(exchange(state, "facing=north", "facing=west"), "facing=south", "facing=east"), "axis=x", "axis=z");
        }
        if (flipX) {
            state = exchange(state, "facing=west", "facing=east");
        }
        if (flipZ) {
            state = exchange(state, "facing=north", "facing=south");
        }
        return id(state);
    }

    private static String exchange(String state, String a, String b) {
        return state.contains(a) ? state.replace(a, b) : state.replace(b, a);
    }
}
