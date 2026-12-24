// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cambia las escaleras de mano por escaleras de verdad donde entran: rectas contra una pared o en caracol, con su hueco en el piso de arriba y su
 * baranda. Prueba cada obra y la deshace si por ella algun lugar quedara sin acceso; donde no entra ninguna queda la de mano. Entre las columnas de
 * una galeria abierta tambien queda la de mano: la otra es una caja que tapa el paso y rompe la simetria.
 */
final class Flights {
    private static final int REACH = 7, TURNS = 4, LOWEST = 3, HIGHEST = 9, TRIES = 24;

    private record Step(int x, int z, int dir) {
    }

    /** Una escalera posible: de donde se arranca, los escalones y a donde se sale. */
    private record Plan(int px, int pz, List<Step> steps, int ax, int az, double cost) {
    }

    private final Finish finish;
    private final Blueprint bp;
    private final Walk walk;
    private final Set<Integer> people = new HashSet<>();
    private final List<int[]> undo = new ArrayList<>();
    private final List<Plan> plans = new ArrayList<>();
    /** El tramo de ahora: columna de la escalera de mano y los dos pisos que une. */
    private int lx, lz, low, high;

    private Flights(Finish finish, Blueprint bp, Walk walk) {
        this.finish = finish;
        this.bp = bp;
        this.walk = walk;
        for (Blueprint.Spot s : bp.people) {
            people.add(walk.cell(s.x(), s.y(), s.z()));
        }
    }

    static int build(Finish finish, Blueprint bp, Walk walk) {
        Flights all = new Flights(finish, bp, walk);
        List<int[]> runs = new ArrayList<>();
        for (int c = 0; c < walk.kinds.length; c++) {
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            if (!all.ladder(x, y, z) || all.ladder(x, y - 1, z)) {
                continue;
            }
            int from = y;
            for (int k = y + 1; all.ladder(x, k - 1, z); k++) {
                if (all.landing(x, k, z)) {
                    if (k - from >= LOWEST && k - from <= HIGHEST) {
                        runs.add(new int[] {x, z, from, k});
                    }
                    from = k;
                }
            }
        }
        int done = 0;
        for (int[] r : runs) {
            done += all.replace(r[0], r[1], r[2], r[3]) ? 1 : 0;
        }
        return done;
    }

    private boolean ladder(int x, int y, int z) {
        return walk.at(x, y, z) == Walk.LADDER && bp.name(bp.get(x, y, z)).startsWith("ladder");
    }

    /** A esa altura se puede bajar de la escalera de mano a algun costado. */
    private boolean landing(int x, int y, int z) {
        for (int d = 0; d < 4; d++) {
            if (stand(x + Blueprint.dx(d), y, z + Blueprint.dz(d))) {
                return true;
            }
        }
        return false;
    }

    private boolean stand(int x, int y, int z) {
        return walk.at(x, y, z) == Walk.AIR && walk.feet(x, y, z) == (y - bp.minY) * 2 && walk.at(x, y - 1, z) != Walk.LADDER;
    }

    private boolean replace(int x, int z, int from, int to) {
        lx = x;
        lz = z;
        low = from;
        high = to;
        plans.clear();
        // solo desde donde ya se llegaba a la escalera de mano, y del mismo lado de la pared
        Set<Integer> before = reach(lx, lz);
        boolean inside = walk.indoors(lx, low, lz);
        for (int px = x - REACH; px <= x + REACH; px++) {
            for (int pz = z - REACH; pz <= z + REACH; pz++) {
                for (int d = 0; stand(px, low, pz) && before.contains(walk.cell(px, low, pz)) && walk.indoors(px, low, pz) == inside && d < 4; d++) {
                    search(px, pz, new ArrayList<>(), px + Blueprint.dx(d), pz + Blueprint.dz(d), d, 0, 0);
                }
            }
        }
        plans.sort(Comparator.comparingDouble(Plan::cost));
        for (int i = 0; i < plans.size() && i < TRIES; i++) {
            // los mejores se parecen mucho entre si: despues de los primeros, probar mas espaciado
            Plan p = plans.get(i < 8 ? i : Math.min(plans.size() - 1, i * i / 6));
            if (works(p, before, inside)) {
                if (!inside && isGallery()) {
                    clear();
                    return false;
                }
                return true;
            }
        }
        return false;
    }

    /** La escalera de mano sale de un lugar abierto a los costados pero con techo. Se mira con la obra ya hecha: el techo de al lado sigue estando. */
    private boolean isGallery() {
        for (int d = 0; d < 4; d++) {
            for (int y = low + 2; y < high + 2; y++) {
                if (walk.at(lx + Blueprint.dx(d) * 2, y, lz + Blueprint.dz(d) * 2) == Walk.FULL && walk.at(lx + Blueprint.dx(d) * 2, low, lz + Blueprint.dz(d) * 2) == Walk.AIR) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Deshace la obra, y anota el lugar para que en las ciudades ya hechas tambien se saque. */
    private void clear() {
        int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (int[] u : undo) {
            for (int i = 0; i < 3; i++) {
                box[i] = Math.min(box[i], u[i]);
                box[i + 3] = Math.max(box[i + 3], u[i]);
            }
        }
        back(0);
        bp.redone.add(box);
    }

    private void search(int px, int pz, List<Step> path, int x, int z, int d, int turns, int open) {
        int i = path.size();
        if (Math.abs(x - lx) > REACH || Math.abs(z - lz) > REACH || !fits(x, z, i) || path.stream().anyMatch(s -> s.x == x && s.z == z)) {
            return;
        }
        boolean wall = walk.at(x + Blueprint.dx(d + 1 & 3), low + i, z + Blueprint.dz(d + 1 & 3)) == Walk.FULL
                || walk.at(x + Blueprint.dx(d + 3 & 3), low + i, z + Blueprint.dz(d + 3 & 3)) == Walk.FULL;
        open += wall ? 0 : 1;
        path.add(new Step(x, z, d));
        for (int k = 0; k < 4; k++) {
            int e = d + k & 3;
            int t = turns + (k == 0 ? 0 : 1);
            int nx = x + Blueprint.dx(e);
            int nz = z + Blueprint.dz(e);
            if (k == 2 || t > TURNS || nx == px && nz == pz) {
                continue;
            }
            if (i + 1 < high - low) {
                search(px, pz, path, nx, nz, e, t, open);
            } else if (stand(nx, high, nz) && path.stream().noneMatch(s -> s.x == nx && s.z == nz) && (nx != lx || nz != lz)) {
                plans.add(new Plan(px, pz, List.copyOf(path), nx, nz, t * 2.5 + open * 2.0 + Math.hypot(path.get(0).x - lx, path.get(0).z - lz) * 0.4));
            }
        }
        path.remove(i);
    }

    /** Si en esa columna entra el escalon i, con lugar para la cabeza. */
    private boolean fits(int x, int z, int i) {
        if (i == 0 ? !stand(x, low, z) : i < 3 && people.contains(walk.cell(x, low, z)) || low == 1 && bp.isRoad(x, z)) {
            return false;
        }
        int slab = 0;
        while (slab < 3 && walk.at(x, high - 1 - slab, z) == Walk.FULL) {
            slab++;
        }
        for (int y = low + i; y <= low + i + 3; y++) {
            byte kind = walk.at(x, y, z);
            boolean mine = x == lx && z == lz && y < high && kind == Walk.LADDER;
            boolean floor = kind == Walk.FULL && y < high && y >= high - slab && walk.at(x, high, z) == Walk.AIR && !people.contains(walk.cell(x, high, z));
            if (kind != Walk.AIR && !mine && !floor) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ obra

    private void put(int x, int y, int z, String state) {
        undo.add(new int[] {x, y, z, bp.get(x, y, z)});
        finish.put(x, y, z, state);
    }

    private void back(int to) {
        while (undo.size() > to) {
            int[] u = undo.remove(undo.size() - 1);
            finish.put(u[0], u[1], u[2], bp.name((short) u[3]));
        }
    }

    private boolean works(Plan p, Set<Integer> before, boolean inside) {
        undo.clear();
        String slab = bp.name(bp.get(p.ax, high - 1, p.az));
        String stem = Finish.stem(Blueprint.base(slab));
        String kind = (stem == null ? finish.wood() : stem) + "_stairs[facing=";
        // la escalera de mano se va, y se tapa su agujero en el piso
        int front = walk.facing(lx, low, lz);
        for (int y = low; y < high; y++) {
            short next = bp.get(lx + Blueprint.dx(front), y, lz + Blueprint.dz(front));
            put(lx, y, lz, y > low && bp.isFull(next) && next > Blueprint.NATURAL ? bp.name(next) : "air");
        }
        for (int i = 0; i < p.steps.size(); i++) {
            Step s = p.steps.get(i);
            for (int y = low + i + 1; y < Math.min(high, low + i + 4); y++) {
                put(s.x, y, s.z, "air");
            }
            put(s.x, low + i, s.z, kind + Blueprint.DIRS[s.dir] + ",half=bottom]");
            if (inside && i > 0 && walk.at(s.x, low + i - 1, s.z) == Walk.AIR) {
                put(s.x, low + i - 1, s.z, kind + Blueprint.DIRS[s.dir + 2 & 3] + ",half=top]");
            }
            for (int y = low + i - 1; !inside && y >= low && walk.at(s.x, y, s.z) == Walk.AIR; y--) {
                put(s.x, y, s.z, slab);
            }
        }
        if (!keeps(p, before)) {
            back(0);
            return false;
        }
        rail(p, before);
        return true;
    }

    /** Baranda alrededor del hueco, si deja pasar. */
    private void rail(Plan p, Set<Integer> before) {
        int mark = undo.size();
        for (int i = Math.max(0, p.steps.size() - 4); i < p.steps.size() - 1; i++) {
            Step s = p.steps.get(i);
            for (int d = 0; d < 4; d++) {
                int x = s.x + Blueprint.dx(d);
                int z = s.z + Blueprint.dz(d);
                if (walk.at(s.x, high - 1, s.z) != Walk.FULL && stand(x, high, z) && (x != p.ax || z != p.az) && !people.contains(walk.cell(x, high, z))) {
                    put(x, high, z, finish.wood() + "_fence");
                }
            }
        }
        if (!keeps(p, before)) {
            back(mark);
        }
    }

    /** Todo a lo que se llegaba caminando por ahi cerca sigue teniendo paso, y se sube de un piso al otro. */
    private boolean keeps(Plan p, Set<Integer> before) {
        Set<Integer> now = reach(p.px, p.pz);
        if (!now.contains(walk.cell(p.ax, high, p.az))) {
            return false;
        }
        for (int c : before) {
            int x = walk.x(c);
            int z = walk.z(c);
            // los que ya no se pisan son los del hueco y los escalones; mas abajo del primer piso no se toca nada
            if (!now.contains(c) && (walk.y(c) < low || walk.feet(x, walk.y(c), z) >= 0)) {
                return false;
            }
        }
        return true;
    }

    private Set<Integer> reach(int fromX, int fromZ) {
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(walk.cell(fromX, low, fromZ));
        seen.add(queue.peek());
        while (!queue.isEmpty()) {
            int c = queue.poll();
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            for (int ny = Math.max(low - 2, y - 1); ny <= Math.min(high + 2, y + 1); ny++) {
                for (int d = 0; d < 4; d++) {
                    int nx = x + Blueprint.dx(d);
                    int nz = z + Blueprint.dz(d);
                    if (Math.abs(nx - lx) <= REACH + 9 && Math.abs(nz - lz) <= REACH + 9 && bp.inside(nx, nz) && walk.joined(x, y, z, d, ny) && seen.add(walk.cell(nx, ny, nz))) {
                        queue.add(walk.cell(nx, ny, nz));
                    }
                }
                if (ny != y && walk.climbs(x, Math.min(y, ny), z) && seen.add(walk.cell(x, ny, z))) {
                    queue.add(walk.cell(x, ny, z));
                }
            }
        }
        return seen;
    }
}
