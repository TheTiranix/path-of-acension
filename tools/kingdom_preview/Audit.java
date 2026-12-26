// Revisa las ciudades sin abrir el juego: cuartos a los que no se llega caminando y bloques que flotan. Uso: ver audit.sh; "salas <semillas>" cuenta las salas
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.*;

public final class Audit {
    static final String[] ALL = {"pater_1", "pater_2", "filis", "deiros_1", "deiros_2", "luna", "meidris_1", "meidris_2", "hereje"};

    /** "reino" es el casco "reino+2" su barrio 2, con los cuatro puestos, y "reino+5" una avanzada. */
    static Blueprint plan(String city, int size, long seed) {
        String[] part = city.split("\\+");
        return part.length == 1 ? Cities.build(city, size, seed) : part[1].equals("5") ? OutpostPlan.build(part[0], seed) : Cities.buildSuburb(part[0], size, seed, Integer.parseInt(part[1]), new Town(part[0], size, seed, 15));
    }

    public static void main(String[] args) {
        if (args[0].equals("corte")) { cut(args); return; }
        if (args[0].equals("salas")) { // cuantas salas de cada uso; * en un edificio principal
            for (String city : args.length > 2 ? args[2].split(",") : ALL) for (int size = 0; size < 3; size++) for (long seed = 1; seed <= Long.parseLong(args[1]); seed++) { Blueprint bp = plan(city, size, seed);
                int arms = bp.rooms.getOrDefault("ARMORY", 0) + bp.rooms.getOrDefault("ARMORY*", 0), heal = bp.rooms.getOrDefault("INFIRMARY", 0) + bp.rooms.getOrDefault("INFIRMARY*", 0);
                System.out.printf("%-10s %d s%d muralla=%.0f armas=%d (principales %d) curaciones=%d herrerias=%d soportes=%d %s%n", city, size, seed, bp.wall, arms, bp.rooms.getOrDefault("ARMORY*", 0), heal, bp.rooms.getOrDefault("HERRERIA", 0), bp.stands.size(),
                        bp.wall > 0 && (arms < 2 || heal < 2 || bp.rooms.getOrDefault("HERRERIA", 0) < 1) ? "<<< FALTA " + bp.rooms : ""); if (args.length > 2) { Walk w = new Walk(bp); for (int c = 0; c < w.kinds.length; c++) if (bp.name(bp.get(w.x(c), w.y(c), w.z(c))).contains("lava_cauldron")) System.out.println("   fragua en " + w.x(c) + " " + w.y(c) + " " + w.z(c)); } }
            return;
        }
        if (args[0].equals("lugares")) { // que sabe indicar la gente en cada ciudad; se marca lo que no tiene una celda pisable de la calle a menos de 4 bloques
            for (String city : ALL) for (int size = 0; size < 3; size++) { Blueprint bp = plan(city, size, Long.parseLong(args[1])); Walk w = new Walk(bp); List<String> bad = new ArrayList<>();
                bp.places.forEach((name, all) -> { for (int[] p : all) { boolean near = false; for (int x = -4; x <= 4; x++) for (int y = -3; y <= 3; y++) for (int z = -4; z <= 4; z++) { int a = p[0] + x, b = p[1] + y, c = p[2] + z; near |= Math.abs(a) < bp.radius && Math.abs(c) < bp.radius && b >= bp.minY && b < bp.maxY && w.zone[w.cell(a, b, c)] == w.street; } if (!near) bad.add(name + " en " + Arrays.toString(p)); } });
                System.out.println(city + " " + size + ": " + bp.places.entrySet().stream().map(e -> e.getKey() + (e.getValue().size() > 1 ? " x" + e.getValue().size() : "")).toList() + (bad.isEmpty() ? "" : "  <<< SIN ACCESO " + bad)); }
            return;
        }
        boolean detail = args.length > 3;
        for (String city : args[0].equals("todas") ? ALL : args[0].split(",")) {
            for (int size : args[1].equals("todos") ? new int[] {0, 1, 2} : new int[] {Integer.parseInt(args[1])}) {
                for (long seed = 1; seed <= Long.parseLong(args[2]); seed++) {
                    long t = System.nanoTime();
                    Blueprint bp = plan(city, size, seed);
                    long built = System.nanoTime() - t;
                    t = System.nanoTime();
                    Walk w = new Walk(bp);
                    long walked = System.nanoTime() - t;
                    Map<Integer, int[]> rooms = new TreeMap<>();
                    for (int c = 0; c < w.zone.length; c++) {
                        int id = w.zone[c];
                        if (id == 0 || id == w.street) continue;
                        int x = w.x(c), y = w.y(c), z = w.z(c);
                        if (w.sizes[id] <= 16 && ontop(bp.name(y > bp.minY ? bp.get(x, y - 1, z) : 0))) continue; // arriba de una mesa o de un dosel
                        int[] r = rooms.computeIfAbsent(id, k -> new int[] {x, y, z, 0, 0, 0, 0, 0});
                        if (w.indoors(x, y, z)) r[7]++;
                        if (Walk.open(w.at(x, y + 2, z)) && Walk.open(w.at(x, y + 3, z))) r[6]++;
                        if (roofed(w, x, y, z)) r[3]++;
                        for (int d = 0; d < 4; d++) if (home(bp.name(bp.get(x + Blueprint.dx(d), y, z + Blueprint.dz(d))))) r[4]++;
                    }
                    for (Blueprint.Spot s : bp.people) { int id = w.zone[w.cell(s.x(), s.y(), s.z())]; if (id != 0 && id != w.street && rooms.containsKey(id)) rooms.get(id)[5]++; }
                    int closed = 0, cells = 0; List<String> list = new ArrayList<>();
                    for (var e : rooms.entrySet()) {
                        int[] r = e.getValue(); int n = w.sizes[e.getKey()];
                        if (!square(w, e.getKey(), r)) continue; // un hueco de una celda de ancho bajo un techo, o agua
                        if (n >= 4 && r[3] * 2 > n && (r[4] > 0 || r[5] > 0 || n >= 14 && r[6] * 5 > n * 2) && r[7] * 2 > n || r[5] > 0) { closed++; cells += n; list.add(String.format("   cuarto %d celdas en %d %d %d techo=%d muebles=%d gente=%d", n, r[0], r[1], r[2], r[3], r[4], r[5])); }
                    }
                    List<String> loose = new ArrayList<>(); int floating = floating(bp, loose);
                    byte[] light = Finish.light(w); int road = 0, dim = 0, in = 0, dark = 0;
                    for (int c = 0; c < light.length; c++) if (w.zone[c] == w.street) { int x = w.x(c), y = w.y(c), z = w.z(c); if (y == 1 && bp.isRoad(x, z)) { road++; if (light[c] < 7) dim++; } else if (y > 0 && roofed(w, x, y, z)) { in++; if (light[c] < 5) dark++; } }
                    int coffers = 0, hidden = 0;
                    for (int c = 0; c < w.zone.length; c++) if (bp.name(bp.get(w.x(c), w.y(c), w.z(c))).startsWith("tcorigenes:private_chest")) { coffers++; boolean ok = false; for (int d = 0; d < 4; d++) ok |= w.zone[w.cell(w.x(c) + Blueprint.dx(d), w.y(c), w.z(c) + Blueprint.dz(d))] == w.street; if (!ok) hidden++; }
                    long archers = bp.people.stream().filter(Blueprint.Spot::archer).count(), lost = bp.people.stream().filter(q -> q.archer() && w.zone[w.cell(q.x(), q.y(), q.z())] != w.street).count();
                    System.out.printf("%-10s %d semilla %d: arqueros=" + archers + " (sin acceso " + lost + ") cofres=" + coffers + " (sin acceso " + hidden + ") soportes=" + bp.stands.size() + " guardias=" + bp.people.stream().filter(p -> p.guard() && !p.archer()).count() + "+" + archers + " calle=" + bp.people.stream().filter(p -> !p.archer() && bp.top(p.x(), p.z()) < p.y()).count() + "(" + bp.people.stream().filter(p -> p.guard() && !p.archer() && bp.top(p.x(), p.z()) < p.y()).count() + "g) gente=" + bp.people.size() + " cerrados=%d (%d celdas) flotando=%d calle=%d calles oscuras=%d%% cuartos oscuros=%d%% encimados=%d | %d ms + %d ms%n", city, size, seed, closed, cells, floating, w.sizes[w.street], dim * 100 / Math.max(1, road), dark * 100 / Math.max(1, in), bp.overlaps, built / 1000000, walked / 1000000);
                    List<String> masses = new ArrayList<>(), jumps = new ArrayList<>(), bare = new ArrayList<>();
                    int solid = masses(w, masses), hops = jumps(w, jumps), empty = bare(w, bare), ladders = 0;
                    for (int c = 0; c < w.kinds.length; c++) if (w.kinds[c] == Walk.LADDER && w.at(w.x(c), w.y(c) - 1, w.z(c)) != Walk.LADDER) ladders++;
                    List<String> gates = gates(w); if (!gates.isEmpty()) { System.out.println("           puertas sueltas=" + gates.size()); if (detail) gates.forEach(System.out::println); }
                    List<String> steep = new ArrayList<>(); int blocked = climbs(w, steep);
                    System.out.printf("           macizos=%d (%d bloques) saltos=%d salas vacias=%d escaleras de mano=%d escalinatas cortadas=%d%n", masses.size(), solid, hops, empty, ladders, blocked);
                    if (detail) steep.forEach(System.out::println);
                    if (detail) { masses.stream().limit(25).forEach(System.out::println); jumps.stream().limit(25).forEach(System.out::println); bare.stream().limit(25).forEach(System.out::println); }
                    if (detail) { list.stream().limit(60).forEach(System.out::println); loose.stream().limit(60).forEach(System.out::println); }
                }
            }
        }
    }

    /** Los bloques de esa linea, dos para cada lado. */
    private static String row(Walk w, int x, int y, int z, boolean along) {
        StringBuilder out = new StringBuilder();
        for (int d = -2; d <= 2; d++) out.append(Blueprint.base(w.bp.name(w.bp.get(x + (along ? d : 0), y, z + (along ? 0 : d))))).append(d < 2 ? "," : "");
        return out.toString();
    }

    /** Puertas (comunes y de valla) que de algun costado no se apoyan en nada: quedan flotando en medio del paso. */
    static List<String> gates(Walk w) {
        List<String> out = new ArrayList<>();
        for (int c = 0; c < w.kinds.length; c++) {
            if (w.kinds[c] != Walk.DOOR) continue;
            int x = w.x(c), y = w.y(c), z = w.z(c); String s = w.bp.name(w.bp.get(x, y, z));
            if (!Blueprint.base(s).endsWith("_fence_gate") && !(Blueprint.base(s).endsWith("_door") && s.contains("half=lower"))) continue;
            boolean along = s.contains("facing=south") || s.contains("facing=north");
            for (int side = -1; side <= 1; side += 2) { byte k = w.at(x + (along ? side : 0), y, z + (along ? 0 : side)); if (Walk.open(k) && k != Walk.DOOR) { out.add("   puerta suelta (" + Blueprint.base(s) + ") en " + x + " " + y + " " + z + " mira " + (along ? "z" : "x") + " | " + row(w, x, y, z, along) + " | arriba " + row(w, x, y + 1, z, along) + " | dintel " + row(w, x, y + 2, z, along)); break; } }
        }
        return out;
    }

    /** Cada escalinata se sube por lo suyo, del pie a la cima sin salir de ella: que se llegue arriba por otro lado no alcanza. */
    static int climbs(Walk w, List<String> out) {
        Map<Integer, int[]> runs = new TreeMap<>(); Map<Integer, int[]> where = new HashMap<>();
        for (int[] c : w.bp.climbs) {
            int[] n = runs.computeIfAbsent(c[6], k -> new int[2]);
            int y0 = foot(w, c[0], c[1], c[2]), y1 = foot(w, c[3], c[4], c[5]);
            if (y0 == Integer.MIN_VALUE && y1 == Integer.MIN_VALUE) continue; // quedo afuera de este plano
            n[1]++; where.putIfAbsent(c[6], c);
            if (y0 == Integer.MIN_VALUE || y1 == Integer.MIN_VALUE) continue;
            int lx = Math.min(c[0], c[3]) - 1, hx = Math.max(c[0], c[3]) + 1, lz = Math.min(c[2], c[5]) - 1, hz = Math.max(c[2], c[5]) + 1;
            Deque<int[]> queue = new ArrayDeque<>(); Set<Integer> seen = new HashSet<>(); queue.add(new int[] {c[0], y0, c[2]}); seen.add(w.cell(c[0], y0, c[2])); boolean up = false;
            while (!queue.isEmpty() && !up) {
                int[] p = queue.poll(); up = p[0] == c[3] && p[1] == y1 && p[2] == c[5];
                for (int d = 0; d < 4; d++) for (int y = p[1] - 1; y <= p[1] + 1; y++) {
                    int x = p[0] + Blueprint.dx(d), z = p[2] + Blueprint.dz(d);
                    if (x >= lx && x <= hx && z >= lz && z <= hz && w.joined(p[0], p[1], p[2], d, y) && seen.add(w.cell(x, y, z))) queue.add(new int[] {x, y, z});
                }
            }
            if (up) n[0]++;
        }
        int bad = 0;
        for (var e : runs.entrySet()) { int[] n = e.getValue(); if (n[1] > 0 && n[0] == 0) { bad++; int[] c = where.get(e.getKey()); out.add("   escalinata cortada en " + c[0] + " " + c[1] + " " + c[2] + " hacia " + c[3] + " " + c[4] + " " + c[5] + ": suben " + n[0] + " de " + n[1] + " columnas"); } }
        return bad;
    }

    static int foot(Walk w, int x, int y, int z) {
        for (int d : new int[] {0, 1, -1}) if (w.feet(x, y + d, z) >= 0) return y + d;
        return Integer.MIN_VALUE;
    }

    /** Partes rellenas: bloques puestos por la ciudad a 3 o mas de cualquier hueco, en pedazos de 60 o mas. */
    static int masses(Walk w, List<String> out) {
        int n = w.kinds.length; byte[] far = new byte[n]; int[] queue = new int[n]; int tail = 0;
        for (int c = 0; c < n; c++) if (w.kinds[c] != Walk.FULL || w.bp.name(w.bp.get(w.x(c), w.y(c), w.z(c))).contains("_leaves")) { far[c] = 1; queue[tail++] = c; }
        for (int head = 0; head < tail; head++) {
            int c = queue[head], x = w.x(c), y = w.y(c), z = w.z(c);
            if (far[c] > 3) continue;
            for (int k = 0; k < 6; k++) {
                int nx = x + (k < 4 ? Blueprint.dx(k) : 0), ny = y + (k == 4 ? 1 : k == 5 ? -1 : 0), nz = z + (k < 4 ? Blueprint.dz(k) : 0);
                if (!w.bp.inside(nx, nz) || ny < w.bp.minY || ny > w.bp.maxY) continue;
                int q = w.cell(nx, ny, nz); if (far[q] == 0) { far[q] = (byte) (far[c] + 1); queue[tail++] = q; }
            }
        }
        boolean[] core = new boolean[n]; int total = 0;
        for (int c = 0; c < n; c++) core[c] = far[c] == 0 && w.y(c) > 0 && w.bp.get(w.x(c), w.y(c), w.z(c)) > Blueprint.NATURAL;
        List<int[]> found = new ArrayList<>();
        for (int s = 0; s < n; s++) {
            if (!core[s]) continue;
            int head = 0; tail = 0; queue[tail++] = s; core[s] = false; int[] b = {999, -999, 999, -999, 999, -999};
            while (head < tail) {
                int c = queue[head++], x = w.x(c), y = w.y(c), z = w.z(c);
                b[0] = Math.min(b[0], x); b[1] = Math.max(b[1], x); b[2] = Math.min(b[2], y); b[3] = Math.max(b[3], y); b[4] = Math.min(b[4], z); b[5] = Math.max(b[5], z);
                for (int k = 0; k < 6; k++) {
                    int nx = x + (k < 4 ? Blueprint.dx(k) : 0), ny = y + (k == 4 ? 1 : k == 5 ? -1 : 0), nz = z + (k < 4 ? Blueprint.dz(k) : 0);
                    if (w.bp.inside(nx, nz) && ny > 0 && ny <= w.bp.maxY && core[w.cell(nx, ny, nz)]) { core[w.cell(nx, ny, nz)] = false; queue[tail++] = w.cell(nx, ny, nz); }
                }
            }
            if (tail >= 60) { total += tail; found.add(new int[] {tail, b[0], b[1], b[2], b[3], b[4], b[5]}); }
        }
        found.sort((p, q) -> q[0] - p[0]);
        for (int[] f : found) out.add(String.format("   macizo de %d: x %d..%d y %d..%d z %d..%d", f[0], f[1], f[2], f[3], f[4], f[5], f[6]));
        return total;
    }

    /** Lugares abiertos o cubiertos de 6 celdas o mas a los que solo se llega saltando un bloque desde donde se camina. */
    static int jumps(Walk w, List<String> out) {
        Map<Integer, int[]> from = new TreeMap<>();
        for (int c = 0; c < w.zone.length; c++) {
            if (w.zone[c] != w.street) continue;
            int x = w.x(c), y = w.y(c), z = w.z(c), a = w.feet(x, y, z);
            for (int d = 0; d < 4; d++) for (int ny = y - 1; ny <= y + 1; ny++) {
                int nx = x + Blueprint.dx(d), nz = z + Blueprint.dz(d), b = w.feet(nx, ny, nz);
                if (b >= 0 && b - a == 2 && w.zone[w.cell(nx, ny, nz)] != w.street && w.sizes[w.zone[w.cell(nx, ny, nz)]] >= 6 && Walk.open(w.at(x, y + 2, z))
                        && !w.bp.name(w.bp.get(nx, ny - 1, nz)).matches(".*(_leaves|farmland|bee_nest|_ice|_slab.type=top).*") && !home(w.bp.name(w.bp.get(nx, ny - 1, nz)))) from.putIfAbsent(w.zone[w.cell(nx, ny, nz)], new int[] {nx, ny, nz});
            }
        }
        for (var e : from.entrySet()) { int[] p = e.getValue(); out.add(String.format("   salto a un lugar de %d en %d %d %d sobre %s", w.sizes[e.getKey()], p[0], p[1], p[2], w.bp.name(w.bp.get(p[0], p[1] - 1, p[2])))); }
        return from.size();
    }

    /** Pisos techados de 40 celdas o mas con menos de una cosa cada 14. */
    static int bare(Walk w, List<String> out) {
        boolean[] in = new boolean[w.zone.length]; int count = 0;
        for (int c = 0; c < in.length; c++) in[c] = w.zone[c] == w.street && w.y(c) > 0 && w.kinds[c] != Walk.STAIR && w.indoors(w.x(c), w.y(c), w.z(c));
        for (int s = 0; s < in.length; s++) {
            if (!in[s]) continue;
            ArrayDeque<Integer> q = new ArrayDeque<>(); q.add(s); in[s] = false; int n = 0; Set<Integer> things = new HashSet<>();
            while (!q.isEmpty()) {
                int c = q.poll(), x = w.x(c), y = w.y(c), z = w.z(c); n++;
                if (w.kinds[c] == Walk.PASS) things.add(c);
                for (int d = 0; d < 4; d++) {
                    int nx = x + Blueprint.dx(d), nz = z + Blueprint.dz(d); if (!w.bp.inside(nx, nz)) continue;
                    int k = w.cell(nx, y, nz); byte kind = w.kinds[k];
                    if (in[k]) { in[k] = false; q.add(k); } else if (kind == Walk.THING || kind == Walk.STAIR || kind == Walk.LOW || kind == Walk.TOP || kind == Walk.FULL && Walk.open(w.at(nx, y + 2, nz))) things.add(k);
                }
            }
            if (n >= 40 && things.size() * 14 < n) { count++; out.add(String.format("   sala vacia de %d (%d cosas) en %d %d %d", n, things.size(), w.x(s), w.y(s), w.z(s))); }
        }
        return count;
    }

    /** corte <reino> <tamaño> <semilla> x,y,z,radio[,pisos]...: planta en texto. # macizo, . piso de la calle, ? piso sin acceso, S escalera, _ losa, H mano, D puerta, | reja, o cosa, , alfombra */
    static void cut(String[] a) {
        Blueprint bp = Cities.build(a[1], Integer.parseInt(a[2]), Long.parseLong(a[3])); Walk w = new Walk(bp);
        for (int i = 4; i < a.length; i++) {
            int[] p = Arrays.stream(a[i].split(",")).mapToInt(Integer::parseInt).toArray(); int r = p[3], floors = p.length > 4 ? p[4] : 1;
            for (int y = p[1]; y < p[1] + floors; y++) {
                System.out.println("== y=" + y + " x " + (p[0] - r) + ".." + (p[0] + r) + " z desde " + (p[2] - r));
                Map<String, Integer> seen = new TreeMap<>();
                for (int z = p[2] - r; z <= p[2] + r; z++) {
                    StringBuilder line = new StringBuilder();
                    for (int x = p[0] - r; x <= p[0] + r; x++) {
                        if (!bp.inside(x, z)) { line.append(' '); continue; }
                        byte k = w.at(x, y, z); int zone = w.zone[w.cell(x, y, z)]; String b = bp.get(x, y, z) <= Blueprint.NATURAL ? "" : Blueprint.base(bp.name(bp.get(x, y, z)));
                        if (k != Walk.AIR && !b.isEmpty()) seen.merge(b, 1, Integer::sum);
                        if (k == Walk.STAIR) { line.append("v<^>".charAt(w.facing(x, y, z))); continue; }
                        line.append(k == Walk.AIR ? zone == 0 ? ' ' : zone == w.street ? '.' : '?' : " #,_S\"H|o~DL".charAt(k));
                    }
                    System.out.println(line);
                }
                System.out.println(seen);
            }
        }
    }

    static boolean square(Walk w, int id, int[] at) {
        for (int c = w.cell(at[0], at[1], at[2]); c < w.zone.length && w.y(c) < at[1] + 3; c++)
            if (w.zone[c] == id && w.kinds[c] != Walk.WATER && w.x(c) < w.bp.radius && w.z(c) < w.bp.radius && w.zone[c + 1] == id && w.zone[c + w.size] == id && w.zone[c + w.size + 1] == id) return true;
        return false;
    }

    static boolean ontop(String s) {
        return home(s) || s.contains("_slab[type=top]") || s.contains("_wool");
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
            int head = 0, tail = 0; queue[tail++] = s; mark[s] = ++id; boolean leans = false;
            while (head < tail) {
                int c = queue[head++], x = c % n - r, cy = c / area + bp.minY, z = c % area / n - r; leans |= leans(bp, x, cy, z, mark, area, n, id);
                for (int k = 0; k < 6; k++) {
                    int nx = x + (k < 4 ? Blueprint.dx(k) : 0), ny = cy + (k == 4 ? 1 : k == 5 ? -1 : 0), nz = z + (k < 4 ? Blueprint.dz(k) : 0);
                    if (!bp.inside(nx, nz) || ny < bp.minY || ny > bp.maxY || !there(bp, nx, ny, nz)) continue;
                    int q = (ny - bp.minY) * area + (nz + r) * n + nx + r; if (mark[q] == 0) { mark[q] = id; queue[tail++] = q; }
                }
            }
            if ((pass == 1 || bp.stair != null) && !leans) parts.add(new int[] {tail, s % n - r, y, s % area / n - r});
        }
        if (bp.stair != null && !parts.isEmpty()) parts.remove(parts.stream().max(Comparator.comparingInt(p -> p[0])).get());
        for (int[] p : parts) { count++; out.add(String.format("   flota %d bloques en %d %d %d: %s", p[0], p[1], p[2], p[3], bp.name(bp.get(p[1], p[2], p[3])))); }
        return count;
    }

    /** Faldon de techo: una escalera que sigue en diagonal a la de otro pedazo. No flota aunque no se toquen de cara. */
    static boolean leans(Blueprint bp, int x, int y, int z, int[] mark, int area, int n, int id) {
        String s = bp.name(bp.get(x, y, z)); int i = s.indexOf("_stairs[facing="); if (i < 0) return false;
        int d = Blueprint.dir(s.substring(i + 15).split("[,\\]]")[0]);
        for (int k : new int[] {1, -1}) {
            int nx = x + Blueprint.dx(d) * k, ny = y + (s.contains("half=top") ? -k : k), nz = z + Blueprint.dz(d) * k;
            if (bp.inside(nx, nz) && ny >= bp.minY && ny <= bp.maxY && there(bp, nx, ny, nz) && mark[(ny - bp.minY) * area + (nz + bp.radius) * n + nx + bp.radius] != id && (bp.isFull(bp.get(nx, ny, nz)) || bp.name(bp.get(nx, ny, nz)).contains("_stairs"))) return true;
        }
        return false;
    }

    static boolean there(Blueprint bp, int x, int y, int z) { short id = bp.get(x, y, z); return id > Blueprint.AIR || id == Blueprint.EMPTY && y <= 0 && bp.stair == null; }
}
