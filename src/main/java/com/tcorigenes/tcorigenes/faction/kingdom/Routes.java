// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * El mapa de pasos de una ciudad ya armada: que celdas se caminan y cuales se tocan (ver Walk), guardado lo mas chico posible. Para perseguir a alguien
 * se calcula una sola vez a cuantos pasos queda cada celda de la suya, y con eso toda la ciudad sabe por donde ir: puertas, torres y escaleras de mano.
 */
public final class Routes {
    /** Mas lejos que esto de una celda conocida, el que se persigue esta en un lugar al que no se llega caminando. */
    private static final int REACH = 3;
    private static final int DROP = 10;
    private static final int KEEP = 200;

    /** Los pasos que faltan desde cada celda hasta la de alguien. */
    private static final class Field {
        private int goal = -1;
        private short[] steps;
        private long made;
        private long asked;
    }

    private final Walk walk;
    /** Celdas en orden, y donde empiezan en next las vecinas de cada una. */
    private final int[] cells;
    private final int[] first;
    private final int[] next;
    private final Map<UUID, Field> fields = new HashMap<>();

    Routes(Walk walk) {
        this.walk = walk;
        int n = 0;
        int[] all = new int[Math.max(16, walk.sizes[walk.street])];
        for (int c = walk.area; c < walk.cells; c++) {
            if (walk.zone[c] == walk.street) {
                all[n++] = c;
            }
        }
        cells = Arrays.copyOf(all, n);
        first = new int[n + 1];
        int[] edges = new int[n * 5];
        int e = 0;
        for (int i = 0; i < n; i++) {
            first[i] = e;
            int x = walk.x(cells[i]);
            int y = walk.y(cells[i]);
            int z = walk.z(cells[i]);
            if (e + 14 > edges.length) {
                edges = Arrays.copyOf(edges, edges.length * 2);
            }
            for (int ny = y - 1; ny <= y + 1; ny++) {
                for (int d = 0; d < 4; d++) {
                    int to = ny > walk.bp.minY && ny <= walk.bp.maxY && walk.joined(x, y, z, d, ny) ? index(x + Blueprint.dx(d), ny, z + Blueprint.dz(d)) : -1;
                    if (to >= 0) {
                        edges[e++] = to;
                    }
                }
                int to = ny != y && ny > walk.bp.minY && ny <= walk.bp.maxY && walk.climbs(x, Math.min(y, ny), z) ? index(x, ny, z) : -1;
                if (to >= 0) {
                    edges[e++] = to;
                }
            }
        }
        first[n] = e;
        next = Arrays.copyOf(edges, e);
        walk.forget();
    }

    private int index(int x, int y, int z) {
        if (!walk.bp.inside(x, z) || y <= walk.bp.minY || y > walk.bp.maxY) {
            return -1;
        }
        int i = Arrays.binarySearch(cells, walk.cell(x, y, z));
        return i < 0 ? -1 : i;
    }

    /** La celda que pisa el que esta en ese bloque, o la mas cercana si esta en un borde, arriba de un mueble, subido a algo o en el aire. */
    private int near(int x, int y, int z, int down) {
        for (int r = 0; r <= REACH; r++) {
            for (int dy = 1; dy >= -(r == 0 ? down : Math.min(down, 2)); dy--) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        int i = Math.max(Math.abs(dx), Math.abs(dz)) == r ? index(x + dx, y + dy, z + dz) : -1;
                        if (i >= 0) {
                            return i;
                        }
                    }
                }
            }
        }
        return -1;
    }

    /**
     * Los proximos pasos (en coordenadas del plano) de from hacia donde esta who, o null si no se llega caminando. El calculo se rehace cada medio segundo
     * como mucho, y si who se movio poco los pasos viejos sirven igual.
     */
    @org.jetbrains.annotations.Nullable
    List<int[]> toward(UUID who, int[] at, int[] from, int most, long now) {
        int start = near(from[0], from[1], from[2], 1);
        if (start < 0) {
            return null;
        }
        Field field = fields.computeIfAbsent(who, id -> new Field());
        field.asked = now;
        if (field.steps == null || now - field.made >= 10) {
            int goal = near(at[0], at[1], at[2], DROP);
            if (goal >= 0 && goal != field.goal || field.steps == null) {
                field.goal = goal;
                field.steps = goal < 0 ? new short[0] : flood(goal);
            }
            field.made = now;
            fields.values().removeIf(old -> now - old.asked > KEEP);
        }
        if (field.steps.length == 0 || field.steps[start] < 0) {
            return null;
        }
        List<int[]> out = new ArrayList<>();
        int i = start;
        out.add(place(i));
        while (out.size() <= most && field.steps[i] > 0) {
            int best = i;
            for (int e = first[i]; e < first[i + 1]; e++) {
                if (field.steps[next[e]] >= 0 && field.steps[next[e]] < field.steps[best]) {
                    best = next[e];
                }
            }
            i = best;
            out.add(place(i));
        }
        return out;
    }

    private int[] place(int i) {
        return new int[] {walk.x(cells[i]), walk.y(cells[i]), walk.z(cells[i])};
    }

    /** Las celdas se tocan en los dos sentidos: contar desde la meta da lo que falta desde cada una. */
    private short[] flood(int goal) {
        short[] steps = new short[cells.length];
        Arrays.fill(steps, (short) -1);
        int[] queue = new int[cells.length];
        int tail = 1;
        queue[0] = goal;
        steps[goal] = 0;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            for (int e = first[i]; e < first[i + 1]; e++) {
                if (steps[next[e]] < 0) {
                    steps[next[e]] = (short) (steps[i] + 1);
                    queue[tail++] = next[e];
                }
            }
        }
        return steps;
    }

    /** Un escalon son dos celdas, la mitad baja y la alta: queda solo la alta. Parado arriba, la baja nunca se da por alcanzada. */
    void smooth(List<int[]> steps) {
        for (int i = steps.size() - 1; i >= 0; i--) {
            int[] low = steps.get(i);
            if (walk.at(low[0], low[1], low[2]) == Walk.STAIR && (i > 0 && isAbove(steps.get(i - 1), low) || i + 1 < steps.size() && isAbove(steps.get(i + 1), low))) {
                steps.remove(i);
            }
        }
    }

    private static boolean isAbove(int[] high, int[] low) {
        return high[0] == low[0] && high[2] == low[2] && high[1] == low[1] + 1;
    }

    /** De una celda a otra se va derecho, a la misma altura y sin rozar nada. */
    boolean isStraight(int[] a, int[] b) {
        if (a[1] != b[1]) {
            return false;
        }
        double far = Math.hypot(b[0] - a[0], b[2] - a[2]);
        for (double t = 0.0; t <= far; t += 0.4) {
            double x = a[0] + 0.5 + (b[0] - a[0]) * t / far;
            double z = a[2] + 0.5 + (b[2] - a[2]) * t / far;
            for (int side = 0; side < 4; side++) {
                int cx = (int) Math.floor(x + (side % 2 == 0 ? -0.35 : 0.35));
                int cz = (int) Math.floor(z + (side < 2 ? -0.35 : 0.35));
                if (index(cx, a[1], cz) < 0 || walk.at(cx, a[1], cz) == Walk.DOOR || walk.at(cx, a[1], cz) == Walk.LADDER) {
                    return false;
                }
            }
        }
        return true;
    }

    int size() {
        return cells.length;
    }
}
