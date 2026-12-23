// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Arrays;

/**
 * Por donde se camina en un plano sin saltar: escaleras, losas, puertas y escaleras de mano cuentan; un escalon de bloque entero, no.
 * Cada lugar donde se puede estar parado es una celda (la de los pies) y las que se comunican caminando comparten numero de zona.
 */
final class Walk {
    static final byte AIR = 0, FULL = 1, PASS = 2, LOW = 3, STAIR = 4, TOP = 5, LADDER = 6, FENCE = 7, THING = 8, WATER = 9, DOOR = 10, LAVA = 11;
    private static final String[] SOFT = {"torch", "carpet", "button", "lever", "vine", "rail", "sign", "banner", "grass", "fern", "bush", "sapling", "flower",
            "tulip", "poppy", "dandelion", "cornflower", "allium", "orchid", "daisy", "bluet", "rose", "peony", "lilac", "roots", "fungus", "sprouts", "petals",
            "mushroom", "wart", "wheat", "carrots", "potatoes", "beetroots", "pressure_plate", "tripwire", "lichen", "cobweb", "kelp", "propagule", "sunflower",
            "bubble", "sugar_cane", "spore", "coral_fan", "scaffolding", "snow[", "lily"};

    final Blueprint bp;
    final int size;
    final int area;
    final int height;
    final byte[] kinds;
    /** Lo mas alto que tapa el cielo en cada columna. */
    private final int[] roof;
    /** Cuantas celdas hay hasta un poco mas arriba del techo mas alto: de ahi para arriba es todo aire. */
    final int cells;
    /** Zona de cada celda, 0 si ahi no se puede estar. */
    int[] zone;
    /** Celdas de cada zona. */
    int[] sizes = new int[256];
    int zones;
    /** La zona de la calle. */
    int street;

    Walk(Blueprint bp) {
        this.bp = bp;
        this.size = bp.radius * 2 + 1;
        this.area = size * size;
        this.height = bp.maxY - bp.minY + 1;
        this.kinds = new byte[area * height];
        this.zone = new int[area * height];
        this.roof = new int[area];
        Arrays.fill(roof, bp.minY - 1);
        byte[] known = new byte[bp.paletteSize()];
        Arrays.fill(known, (byte) -1);
        for (int y = bp.minY; y <= bp.maxY; y++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                for (int x = -bp.radius; x <= bp.radius; x++) {
                    short id = bp.get(x, y, z);
                    byte kind = known[id] >= 0 ? known[id] : (known[id] = kind(bp, id));
                    kinds[cell(x, y, z)] = id == Blueprint.EMPTY && y <= 0 && bp.stair == null ? FULL : kind;
                    if (!open(kind)) {
                        roof[(z + bp.radius) * size + x + bp.radius] = y;
                    }
                }
            }
        }
        this.cells = used();
        flood();
    }

    /** Las zonas pesan varios megas y una vez hecho el mapa de pasos (Routes) no hacen falta. */
    void forget() {
        zone = null;
    }

    private int used() {
        return area * Math.min(height, Arrays.stream(roof).max().orElse(0) - bp.minY + 5);
    }

    /** El mismo plano despues de algunas obras: aprovecha los tipos de bloque, que Finish.put mantiene al dia, y vuelve a recorrerlo. */
    Walk(Walk old) {
        this.bp = old.bp;
        this.size = old.size;
        this.area = old.area;
        this.height = old.height;
        this.kinds = old.kinds;
        this.zone = new int[area * height];
        this.roof = new int[area];
        for (int c = 0; c < area; c++) {
            int y = height - 1;
            while (y >= 0 && open(kinds[y * area + c])) {
                y--;
            }
            roof[c] = y + bp.minY;
        }
        this.cells = used();
        flood();
    }

    static byte kind(Blueprint bp, short id) {
        if (id <= Blueprint.AIR) {
            return AIR;
        }
        if (id == Blueprint.NATURAL) {
            return FULL;
        }
        String state = bp.name(id);
        String base = Blueprint.base(state);
        if (base.endsWith("_door") || base.endsWith("_fence_gate") || base.endsWith("_trapdoor")) {
            return DOOR;
        }
        if (base.endsWith("_slab")) {
            return state.contains("type=bottom") ? LOW : TOP;
        }
        if (base.endsWith("_stairs")) {
            return state.contains("half=top") ? TOP : STAIR;
        }
        if (base.equals("ladder") || base.equals("vine")) {
            return LADDER;
        }
        if (base.equals("water") || base.equals("lava")) {
            return base.equals("water") ? WATER : LAVA;
        }
        if (base.endsWith("_fence") || base.endsWith("_wall") || base.endsWith("_pane") || base.equals("iron_bars")) {
            return FENCE;
        }
        if (bp.isFull(id) || base.equals("farmland") || base.equals("dirt_path") || base.endsWith("_leaves")) {
            return FULL;
        }
        for (String soft : SOFT) {
            if (state.contains(soft)) {
                return PASS;
            }
        }
        return THING;
    }

    int cell(int x, int y, int z) {
        return (y - bp.minY) * area + (z + bp.radius) * size + x + bp.radius;
    }

    int x(int cell) {
        return cell % size - bp.radius;
    }

    int y(int cell) {
        return cell / area + bp.minY;
    }

    int z(int cell) {
        return cell % area / size - bp.radius;
    }

    byte at(int x, int y, int z) {
        return y > bp.maxY || !bp.inside(x, z) ? AIR : y < bp.minY ? FULL : kinds[cell(x, y, z)];
    }

    static boolean open(byte kind) {
        return kind == AIR || kind == PASS || kind == DOOR || kind == LADDER || kind == WATER;
    }

    static boolean solid(byte kind) {
        return kind == FULL || kind == STAIR || kind == TOP;
    }

    /** Altura de los pies en medios bloques, o -1 si en esa celda no se puede estar parado. */
    int feet(int x, int y, int z) {
        if (!bp.inside(x, z) || y <= bp.minY || y > bp.maxY) {
            return -1;
        }
        byte here = kinds[cell(x, y, z)];
        if (here == FULL || !open(at(x, y + 1, z))) {
            return -1;
        }
        int up = (y - bp.minY) * 2;
        if (here == LOW || here == STAIR) {
            return open(at(x, y + 2, z)) ? up + 1 : -1;
        }
        byte below = at(x, y - 1, z); // arriba de todo de una escalera de mano tambien se hace pie, para salir al costado
        return open(here) && (here == LADDER || here == WATER || solid(below) || below == LADDER || below == DOOR && hatch(x, y - 1, z)) ? up : -1;
    }

    /** Si de una celda se pasa caminando a la de al lado (d = hacia donde queda la segunda). Vale en los dos sentidos. */
    boolean joined(int x, int y, int z, int d, int ny) {
        int nx = x + Blueprint.dx(d);
        int nz = z + Blueprint.dz(d);
        int a = feet(x, y, z);
        int b = feet(nx, ny, nz);
        return a >= 0 && b >= 0 && Math.abs(a - b) <= 1 && passes(x, y, z, d, nx, ny, nz, a, b);
    }

    private boolean passes(int x, int y, int z, int d, int nx, int ny, int nz, int a, int b) {
        if (a != b && !open(a < b ? at(x, y + 2, z) : at(nx, ny + 2, nz))) {
            return false; // no hay lugar para la cabeza al subir
        }
        // a la parte baja de una escalera no se entra por atras
        return !(at(nx, ny, nz) == STAIR && a < b && facing(nx, ny, nz) == (d + 2 & 3)) && !(at(x, y, z) == STAIR && b < a && facing(x, y, z) == d);
    }

    int facing(int x, int y, int z) {
        String state = bp.name(bp.get(x, y, z));
        int i = state.indexOf("facing=");
        return i < 0 ? -1 : Blueprint.dir(state.substring(i + 7).split("[,\\]]")[0]);
    }

    private void flood() {
        int[] queue = new int[zone.length / 4];
        int best = 0;
        short[] feet = new short[zone.length]; // una sola vez por celda: al recorrer se pregunta por cada una desde todas las de al lado
        Arrays.fill(feet, (short) -1);
        for (int y = bp.minY + 1, c = area; c < cells; y++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                for (int x = -bp.radius; x <= bp.radius; x++, c++) {
                    if (kinds[c] != FULL) {
                        feet[c] = (short) feet(x, y, z);
                    }
                }
            }
        }
        for (int start = area; start < cells; start++) {
            if (zone[start] != 0 || feet[start] < 0) {
                continue;
            }
            int id = ++zones;
            if (zones >= sizes.length) {
                sizes = Arrays.copyOf(sizes, sizes.length * 2);
            }
            int head = 0;
            int tail = 0;
            int roads = 0;
            queue[tail++] = start;
            zone[start] = id;
            while (head < tail) {
                int c = queue[head++];
                int x = x(c);
                int y = y(c);
                int z = z(c);
                roads += y == 1 && bp.isRoad(x, z) ? 1 : 0;
                for (int d = 0; d < 4; d++) {
                    int nx = x + Blueprint.dx(d);
                    int nz = z + Blueprint.dz(d);
                    if (!bp.inside(nx, nz)) {
                        continue;
                    }
                    for (int ny = Math.max(y - 1, bp.minY + 1); ny <= Math.min(y + 1, bp.maxY); ny++) {
                        int q = cell(nx, ny, nz);
                        if (feet[q] >= 0 && zone[q] == 0 && Math.abs(feet[c] - feet[q]) <= 1 && passes(x, y, z, d, nx, ny, nz, feet[c], feet[q])) {
                            zone[q] = id;
                            queue[tail++] = q;
                        }
                    }
                }
                for (int ny = y - 1; ny <= y + 1; ny += 2) {
                    if (ny > bp.minY && ny <= bp.maxY && zone[cell(x, ny, z)] == 0 && climbs(x, Math.min(y, ny), z)) {
                        zone[cell(x, ny, z)] = id;
                        queue[tail++] = cell(x, ny, z);
                    }
                }
            }
            sizes[id] = tail;
            if (roads > best) {
                best = roads;
                street = id;
            }
        }
    }

    /** Tapa sobre una escalera de mano: cerrada se pisa, abierta se sube por ella. */
    private boolean hatch(int x, int y, int z) {
        return at(x, y, z) == DOOR && at(x, y - 1, z) == LADDER;
    }

    /** De la celda y a la de arriba: por una escalera de mano, por el agua, o de la mitad baja de una escalera a la alta. */
    boolean climbs(int x, int y, int z) {
        byte low = at(x, y, z);
        return (low == LADDER || low == WATER || low == STAIR || hatch(x, y, z)) && feet(x, y, z) >= 0 && feet(x, y + 1, z) >= 0;
    }

    /** Adentro de algo: para ningun lado se sale a cielo abierto antes de chocar con una pared. Un alero tiene techo pero no es un cuarto. */
    boolean indoors(int x, int y, int z) {
        for (int d = 0; d < 4; d++) {
            for (int i = 1; i <= 16; i++) {
                int nx = x + Blueprint.dx(d) * i;
                int nz = z + Blueprint.dz(d) * i;
                if (!open(at(nx, y + 1, nz))) {
                    break;
                }
                if (!bp.inside(nx, nz) || roof[(nz + bp.radius) * size + nx + bp.radius] < y + 2) {
                    return false;
                }
            }
        }
        return true;
    }
}
