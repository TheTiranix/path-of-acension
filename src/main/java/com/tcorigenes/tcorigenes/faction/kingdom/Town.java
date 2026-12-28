// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.IntPredicate;

/**
 * Una ciudad entera vista desde arriba: el casco (parte 0) y los barrios que lo rodean (1 a 4, uno por cuadrante), y de quien es cada columna. Con los
 * cuatro barrios mide el doble de lado que el casco y repite su contorno. Cada parte se dibuja y se construye por separado.
 */
final class Town {
    /** Franja de terreno alrededor de la ciudad que se acomoda en pendiente. */
    static final int EDGE = 20;
    /** Aire entre el casco y una isla de afuera. */
    static final int GAP = 8;
    private static final int BRIDGE = 3;

    final int core;
    final int radius;
    final int quarters;
    final boolean floating;
    /** El casco dibujado sin terminar: de aca sale su contorno. */
    private final Blueprint sketch;
    private final long seed;
    private final int n;
    private final byte[] owner;
    private final byte[] edge;
    private final byte[] depth;
    private final byte[] apart;
    /** Puente de cada isla al casco: desde, hasta (en x, z) y si va de este a oeste. */
    private final int[][] bridges = new int[5][];

    Town(String id, int size, long seed, int quarters) {
        this.core = Cities.RADIUS[size];
        this.radius = core * 2;
        this.quarters = quarters;
        this.floating = id.equals("pater_2") || id.equals("nythros_2");
        this.sketch = Cities.sketch(id, size, seed);
        this.seed = seed;
        this.n = (radius + EDGE) * 2 + 1;
        this.owner = new byte[n * n];
        for (int i = 0; i < owner.length; i++) {
            owner[i] = (byte) (sketch.isLand(x(i), z(i)) ? 0 : -1);
        }
        this.apart = distances(n, i -> owner[i] == 0, null);
        List<List<double[][]>> contours = new ArrayList<>();
        for (int part = 0; part <= 4; part++) {
            contours.add(part == 0 ? List.of() : outlines(part));
        }
        for (int i = 0; i < owner.length; i++) {
            int part = quadrant(x(i), z(i));
            if (owner[i] < 0 && has(part) && Math.abs(x(i)) <= radius && Math.abs(z(i)) <= radius && belongs(contours.get(part), x(i), z(i), i)) {
                owner[i] = (byte) part;
            }
        }
        for (int part = 1; part <= 4; part++) {
            whole(part);
            if (floating && has(part)) {
                bridge(part);
            }
        }
        this.depth = distances(n, i -> owner[i] < 0, null);
        this.edge = distances(n, i -> owner[i] >= 0, owner);
    }

    private int x(int i) {
        return i % n - radius - EDGE;
    }

    private int z(int i) {
        return i / n - radius - EDGE;
    }

    private int index(int x, int z) {
        int r = radius + EDGE;
        return Math.abs(x) > r || Math.abs(z) > r ? -1 : (z + r) * n + x + r;
    }

    // ------------------------------------------------------------------ cuadrantes

    /** Hacia donde queda un barrio: 1 o -1. */
    static int sideX(int part) {
        return (part - 1 & 1) != 0 ? 1 : -1;
    }

    static int sideZ(int part) {
        return (part - 1 & 2) != 0 ? 1 : -1;
    }

    static int quadrant(int x, int z) {
        return 1 + (x >= 0 ? 1 : 0) + (z >= 0 ? 2 : 0);
    }

    boolean has(int part) {
        return part == 0 || (quarters >> part - 1 & 1) != 0;
    }

    /** Contorno de un barrio, en coordenadas de la ciudad: el del casco al doble, o el de su isla. */
    List<double[][]> outlines(int part) {
        if (floating) {
            Random rnd = new Random(seed * 31 + part);
            double cx = sideX(part) * core * 1.24;
            double cz = sideZ(part) * core * 1.24;
            double[][] p = new double[14][];
            for (int i = 0; i < p.length; i++) {
                double r = core * (0.52 + rnd.nextDouble() * 0.16);
                p[i] = new double[] {cx + Math.cos(i * Math.PI * 2 / p.length) * r, cz + Math.sin(i * Math.PI * 2 / p.length) * r};
            }
            return Collections.singletonList(p);
        }
        List<double[][]> out = new ArrayList<>();
        for (double[][] p : sketch.outlines()) {
            out.add(Arrays.stream(p).map(q -> new double[] {q[0] * 2, q[1] * 2}).toArray(double[][]::new));
        }
        return out;
    }

    private boolean belongs(List<double[][]> contour, int x, int z, int i) {
        if (floating) {
            return apart[i] >= GAP && contour.stream().anyMatch(p -> inside(p, x, z));
        }
        double rough = sketch.far(x / 2, z / 2);
        return rough < core - 2 || rough <= core + 2 && sketch.far(x / 2.0, z / 2.0) <= core;
    }

    private static boolean inside(double[][] p, double x, double z) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            in ^= p[i][1] > z != p[j][1] > z && x < (p[j][0] - p[i][0]) * (z - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0];
        }
        return in;
    }

    /** Los huecos de pocas columnas que quedan entre el casco y sus muelles no son un barrio: cada uno es un solo pedazo, el mas grande. */
    private void whole(int part) {
        int[] piece = new int[owner.length];
        int[] queue = new int[owner.length];
        int pieces = 0;
        int best = 0;
        int most = 0;
        for (int start = 0; start < owner.length; start++) {
            if (owner[start] != part || piece[start] != 0) {
                continue;
            }
            int tail = 0;
            queue[tail++] = start;
            piece[start] = ++pieces;
            for (int head = 0; head < tail; head++) {
                for (int next : new int[] {queue[head] - 1, queue[head] + 1, queue[head] - n, queue[head] + n}) {
                    if (owner[next] == part && piece[next] == 0) { // ningun barrio llega a la franja de afuera: no se sale de la grilla
                        piece[next] = pieces;
                        queue[tail++] = next;
                    }
                }
            }
            if (tail > most) {
                most = tail;
                best = pieces;
            }
        }
        for (int i = 0; i < owner.length; i++) {
            if (owner[i] == part && piece[i] != best) {
                owner[i] = -1;
            }
        }
    }

    // ------------------------------------------------------------------ puentes

    /** El lugar mas angosto entre la isla y el casco, derecho en x o en z, y las columnas que ocupa pasan a ser del barrio. */
    private void bridge(int part) {
        int[] best = null;
        double least = Double.MAX_VALUE;
        for (int axis = 0; axis < 2; axis++) {
            int along = axis == 0 ? sideX(part) : sideZ(part);
            int across = axis == 0 ? sideZ(part) : sideX(part);
            for (int row = BRIDGE + 2; row < radius - BRIDGE; row++) {
                int from = radius;
                int deep = 0;
                int to = 0;
                boolean ok = true;
                for (int w = -BRIDGE; w <= BRIDGE && ok; w++) {
                    int a = -1;
                    int b = -1;
                    for (int t = 0; t <= radius; t++) {
                        int o = at(axis, t * along, (row + w) * across);
                        if (o == 0) {
                            a = t;
                            b = -1;
                        } else if (o == part && b < 0) {
                            b = t;
                        }
                    }
                    ok = a > 0 && b > a;
                    from = Math.min(from, a);
                    deep = Math.max(deep, a);
                    to = Math.max(to, b);
                }
                double cost = to - from + (deep - from) * 2;
                if (ok && cost < least) {
                    least = cost;
                    best = new int[] {axis, (from - BRIDGE) * along, (to + BRIDGE) * along, row * across};
                }
            }
        }
        if (best == null) {
            return;
        }
        bridges[part] = best;
        int step = best[2] > best[1] ? 1 : -1;
        for (int t = best[1]; t != best[2] + step; t += step) {
            for (int w = -BRIDGE; w <= BRIDGE; w++) {
                int i = best[0] == 0 ? index(t, best[3] + w) : index(best[3] + w, t);
                owner[i] = (byte) part;
            }
        }
    }

    private int at(int axis, int t, int row) {
        int i = axis == 0 ? index(t, row) : index(row, t);
        return i < 0 ? -1 : owner[i];
    }

    /** {0 si va por x o 1 si va por z, donde empieza en el casco, donde termina en la isla, y la otra coordenada}; null si no tiene. */
    int[] bridgeOf(int part) {
        return bridges[part];
    }

    // ------------------------------------------------------------------ preguntas

    /** La parte de esa columna; afuera de la ciudad, la mas cercana. */
    int owner(int x, int z) {
        int i = index(x, z);
        return i < 0 ? 0 : owner[i];
    }

    /** Distancia a la ciudad: 0 adentro, 127 lejos. */
    int edge(int x, int z) {
        int i = index(x, z);
        return i < 0 ? 127 : edge[i];
    }

    boolean isLand(int x, int z) {
        return edge(x, z) == 0;
    }

    /** Distancia hasta salir de la ciudad. */
    int depth(int x, int z) {
        int i = index(x, z);
        return i < 0 ? 0 : depth[i];
    }

    /** Distancia al casco. */
    int apart(int x, int z) {
        int i = index(x, z);
        return i < 0 ? 127 : apart[i];
    }

    /**
     * Distancia de cada columna de una grilla de n por n a la mas cercana que cumpla, en bloques. Dos pasadas: 3 por paso recto y 4 por diagonal. Con
     * label, cada una se queda ademas con la etiqueta de esa columna mas cercana.
     */
    static byte[] distances(int n, IntPredicate zero, byte[] label) {
        int[] d = new int[n * n];
        for (int i = 0; i < d.length; i++) {
            d[i] = zero.test(i) ? 0 : 9999;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < d.length; k++) {
                int i = pass == 0 ? k : d.length - 1 - k;
                int s = pass == 0 ? -1 : 1;
                int x = i % n;
                int z = i / n;
                boolean side = x + s >= 0 && x + s < n;
                boolean back = z + s >= 0 && z + s < n;
                boolean other = x - s >= 0 && x - s < n;
                for (int j = 0; j < 4; j++) {
                    boolean ok = j == 0 ? side : j == 1 ? back : j == 2 ? back && side : back && other;
                    int from = j == 0 ? i + s : j == 1 ? i + s * n : j == 2 ? i + s * n + s : i + s * n - s;
                    int cost = j < 2 ? 3 : 4;
                    if (ok && d[from] + cost < d[i]) {
                        d[i] = d[from] + cost;
                        if (label != null) {
                            label[i] = label[from];
                        }
                    }
                }
            }
        }
        byte[] out = new byte[d.length];
        for (int i = 0; i < d.length; i++) {
            out[i] = (byte) Math.min(127, (d[i] + 2) / 3);
        }
        return out;
    }
}
