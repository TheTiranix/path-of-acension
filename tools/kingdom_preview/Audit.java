// Revisa las ciudades sin abrir el juego: cuartos a los que no se llega caminando y bloques que flotan. Uso: ver audit.sh
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.*;

public final class Audit {
    static final String[] ALL = {"pater_1", "pater_2", "filis", "deiros_1", "deiros_2", "luna", "meidris_1", "meidris_2", "hereje"};

    public static void main(String[] args) {
        boolean detail = args.length > 3;
        for (String city : args[0].equals("todas") ? ALL : args[0].split(",")) {
            for (int size : args[1].equals("todos") ? new int[] {0, 1, 2} : new int[] {Integer.parseInt(args[1])}) {
                for (long seed = 1; seed <= Long.parseLong(args[2]); seed++) {
                    long t = System.nanoTime();
                    Blueprint bp = Cities.build(city, size, seed);
                    long built = System.nanoTime() - t;
                    t = System.nanoTime();
                    Walk w = new Walk(bp);
                    long walked = System.nanoTime() - t;
                    Map<Integer, int[]> rooms = new TreeMap<>();
                    for (int c = 0; c < w.zone.length; c++) {
                        int id = w.zone[c];
                        if (id == 0 || id == w.street) continue;
                        int x = w.x(c), y = w.y(c), z = w.z(c);
                        int[] r = rooms.computeIfAbsent(id, k -> new int[] {x, y, z, 0, 0, 0, 0, 0});
                        if (w.indoors(x, y, z)) r[7]++;
                        if (Walk.open(w.at(x, y + 2, z)) && Walk.open(w.at(x, y + 3, z))) r[6]++;
                        if (roofed(w, x, y, z)) r[3]++;
                        for (int d = 0; d < 4; d++) if (home(bp.name(bp.get(x + Blueprint.dx(d), y, z + Blueprint.dz(d))))) r[4]++;
                    }
                    for (Blueprint.Spot s : bp.people) { int id = w.zone[w.cell(s.x(), s.y(), s.z())]; if (id != 0 && id != w.street) rooms.get(id)[5]++; }
                    int closed = 0, cells = 0; List<String> list = new ArrayList<>();
                    for (var e : rooms.entrySet()) {
                        int[] r = e.getValue(); int n = w.sizes[e.getKey()];
                        if (n >= 4 && r[3] * 2 > n && (r[4] > 0 || r[5] > 0 || n >= 14 && r[6] * 5 > n * 2) && r[7] * 2 > n || r[5] > 0) { closed++; cells += n; list.add(String.format("   cuarto %d celdas en %d %d %d techo=%d muebles=%d gente=%d", n, r[0], r[1], r[2], r[3], r[4], r[5])); }
                    }
                    List<String> loose = new ArrayList<>(); int floating = floating(bp, loose);
                    byte[] light = Finish.light(w); int road = 0, dim = 0, in = 0, dark = 0;
                    for (int c = 0; c < light.length; c++) if (w.zone[c] == w.street) { int x = w.x(c), y = w.y(c), z = w.z(c); if (y == 1 && bp.isRoad(x, z)) { road++; if (light[c] < 7) dim++; } else if (y > 0 && roofed(w, x, y, z)) { in++; if (light[c] < 5) dark++; } }
                    int coffers = 0, hidden = 0;
                    for (int c = 0; c < w.zone.length; c++) if (bp.name(bp.get(w.x(c), w.y(c), w.z(c))).startsWith("tcorigenes:private_chest")) { coffers++; boolean ok = false; for (int d = 0; d < 4; d++) ok |= w.zone[w.cell(w.x(c) + Blueprint.dx(d), w.y(c), w.z(c) + Blueprint.dz(d))] == w.street; if (!ok) hidden++; }
                    long archers = bp.people.stream().filter(Blueprint.Spot::archer).count(), lost = bp.people.stream().filter(q -> q.archer() && w.zone[w.cell(q.x(), q.y(), q.z())] != w.street).count();
                    System.out.printf("%-10s %d semilla %d: arqueros=" + archers + " (sin acceso " + lost + ") cofres=" + coffers + " (sin acceso " + hidden + ") soportes=" + bp.stands.size() + " guardias=" + bp.people.stream().filter(p -> p.guard() && !p.archer()).count() + "+" + archers + " calle=" + bp.people.stream().filter(p -> !p.archer() && bp.top(p.x(), p.z()) < p.y()).count() + "(" + bp.people.stream().filter(p -> p.guard() && !p.archer() && bp.top(p.x(), p.z()) < p.y()).count() + "g) gente=" + bp.people.size() + " cerrados=%d (%d celdas) flotando=%d calle=%d calles oscuras=%d%% cuartos oscuros=%d%% encimados=%d | %d ms + %d ms%n", city, size, seed, closed, cells, floating, w.sizes[w.street], dim * 100 / Math.max(1, road), dark * 100 / Math.max(1, in), bp.overlaps, built / 1000000, walked / 1000000);
                    if (detail) { list.stream().limit(60).forEach(System.out::println); loose.stream().limit(60).forEach(System.out::println); }
                }
            }
        }
    }

    static boolean roofed(Walk w, int x, int y, int z) {
        for (int i = 2; i < 16; i++) if (!Walk.open(w.at(x, y + i, z))) return true;
        return false;
    }

    static boolean home(String s) {
        return s.matches("(chest|barrel|crafting|loom|furnace|.*_bed|bookshelf|lectern|anvil|cauldron|smithing|brewing|enchanting|composter|cartography|fletching|smoker|stonecutter|grindstone|decorated_pot|wall_torch|.*lantern|candle|.*campfire|chiseled_book).*");
    }

    static int floating(Blueprint bp, List<String> out) {
        int r = bp.radius, n = r * 2 + 1, h = bp.maxY - bp.minY + 1, area = n * n; int[] mark = new int[area * h]; int[] queue = new int[area * h / 2]; int id = 0, count = 0;
        List<int[]> parts = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) for (int s = 0; s < mark.length; s++) {
            int y = s / area + bp.minY; if (mark[s] != 0 || pass == 0 && y > 0 || !there(bp, s % n - r, y, s % area / n - r)) continue;
            if (pass == 0 && bp.stair != null && id > 0) { } // la ciudad flotante no tiene piso firme: cuenta el pedazo mas grande
            int head = 0, tail = 0; queue[tail++] = s; mark[s] = ++id;
            while (head < tail) {
                int c = queue[head++], x = c % n - r, cy = c / area + bp.minY, z = c % area / n - r;
                for (int k = 0; k < 6; k++) {
                    int nx = x + (k < 4 ? Blueprint.dx(k) : 0), ny = cy + (k == 4 ? 1 : k == 5 ? -1 : 0), nz = z + (k < 4 ? Blueprint.dz(k) : 0);
                    if (!bp.inside(nx, nz) || ny < bp.minY || ny > bp.maxY || !there(bp, nx, ny, nz)) continue;
                    int q = (ny - bp.minY) * area + (nz + r) * n + nx + r; if (mark[q] == 0) { mark[q] = id; queue[tail++] = q; }
                }
            }
            if (pass == 1 || bp.stair != null) parts.add(new int[] {tail, s % n - r, y, s % area / n - r});
        }
        if (bp.stair != null && !parts.isEmpty()) parts.remove(parts.stream().max(Comparator.comparingInt(p -> p[0])).get());
        for (int[] p : parts) { count++; out.add(String.format("   flota %d bloques en %d %d %d: %s", p[0], p[1], p[2], p[3], bp.name(bp.get(p[1], p[2], p[3])))); }
        return count;
    }

    static boolean there(Blueprint bp, int x, int y, int z) { short id = bp.get(x, y, z); return id > Blueprint.AIR || id == Blueprint.EMPTY && y <= 0 && bp.stair == null; }
}
