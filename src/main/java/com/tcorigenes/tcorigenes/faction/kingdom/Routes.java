// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.jetbrains.annotations.Nullable;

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

    /** De que otra parte de la ciudad es esa columna (ver Town); -1 si es de esta o de ninguna. */
    interface Beyond {
        int at(int x, int z);
    }

    /**
     * Los proximos pasos (en coordenadas del plano) de from hacia donde esta who, o null si no se llega caminando. El calculo se rehace cada medio segundo
     * como mucho, y si who se movio poco los pasos viejos sirven igual. Con beyond, who esta en otra parte de la ciudad, there: se va hasta el limite con
     * ella por donde quede menos camino, o hasta el casco si no se tocan.
     */
    @Nullable
    List<int[]> toward(UUID who, int[] at, int[] from, int most, long now, @Nullable Beyond beyond, int there) {
        int start = near(from[0], from[1], from[2], 1);
        if (start < 0) {
            return null;
        }
        Field field = fields.computeIfAbsent(who, id -> new Field());
        field.asked = now;
        if (field.steps == null || now - field.made >= 10) {
            int goal = beyond == null ? near(at[0], at[1], at[2], DROP) : -2 - Math.floorMod(((at[0] >> 2) * 4001 + (at[2] >> 2)) * 5 + there, 1 << 28);
            if (goal != -1 && goal != field.goal || field.steps == null) {
                field.goal = goal;
                field.steps = goal == -1 ? new short[0] : beyond == null ? flood(new int[] {goal}, null) : flood(exits(beyond, there), at);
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
            if (best == i) {
                break;
            }
            i = best;
            out.add(place(i));
        }
        int[] last = place(i);
        int next = beyond == null || touching(beyond, there).length > 0 ? there : 0;
        for (int d = 0; beyond != null && out.size() < most && d < 4; d++) {
            if (opens(beyond, last, d, next)) {
                for (int k = 1; k <= CROSS; k++) { // cruza el limite: del otro lado sigue con el mapa de esa parte
                    out.add(new int[] {last[0] + Blueprint.dx(d) * k, last[1], last[2] + Blueprint.dz(d) * k});
                }
                break;
            }
        }
        return out;
    }

    private static final int CROSS = 3;

    /** Yendo para ese lado se entra en la otra parte y se sigue adentro: hay flecos de una o dos columnas que no llevan a ningun lado. */
    private static boolean opens(Beyond beyond, int[] from, int d, int part) {
        for (int k = 1; k <= CROSS; k++) {
            if (beyond.at(from[0] + Blueprint.dx(d) * k, from[2] + Blueprint.dz(d) * k) != part) {
                return false;
            }
        }
        return true;
    }

    /** Por parte de la ciudad: las celdas a ras del suelo que la tocan. */
    private final int[][] touching = new int[5][];

    private int[] touching(Beyond beyond, int part) {
        if (touching[part] == null) {
            touching[part] = IntStream.range(0, cells.length).filter(i -> {
                int[] p = place(i);
                boolean edge = false;
                for (int d = 0; d < 4; d++) {
                    edge |= opens(beyond, p, d, part);
                }
                return edge && p[1] == 1 && beyond.at(p[0], p[2]) < 0;
            }).toArray();
        }
        return touching[part];
    }

    /** Por donde se sale hacia esa parte: directo si se tocan; si no, por el casco, que toca a todas. */
    private int[] exits(Beyond beyond, int part) {
        return touching(beyond, part).length > 0 ? touching(beyond, part) : touching(beyond, 0);
    }

    private int[] place(int i) {
        return new int[] {walk.x(cells[i]), walk.y(cells[i]), walk.z(cells[i])};
    }

    /**
     * Las celdas se tocan en los dos sentidos: contar desde las metas da lo que falta desde cada una. Con at, desde cada meta falta ademas lo que haya en
     * linea recta hasta ahi.
     */
    private short[] flood(int[] goals, @Nullable int[] at) {
        short[] steps = new short[cells.length];
        Arrays.fill(steps, (short) -1);
        int[] queue = new int[cells.length];
        int tail = 0;
        int[] cost = new int[goals.length];
        Integer[] order = new Integer[goals.length];
        for (int g = 0; g < goals.length; g++) {
            int[] p = place(goals[g]);
            cost[g] = at == null ? 0 : (int) Math.hypot(p[0] - at[0], p[2] - at[2]);
            order[g] = g;
        }
        Arrays.sort(order, Comparator.comparingInt(g -> cost[g]));
        int entered = 0;
        for (int head = 0; head < tail || entered < goals.length; ) {
            if (entered < goals.length && (head == tail || cost[order[entered]] <= steps[queue[head]])) {
                int g = order[entered++];
                if (steps[goals[g]] < 0) {
                    steps[goals[g]] = (short) cost[g];
                    queue[tail++] = goals[g];
                }
                continue;
            }
            int i = queue[head++];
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
