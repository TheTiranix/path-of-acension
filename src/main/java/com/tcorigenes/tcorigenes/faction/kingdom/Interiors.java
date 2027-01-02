// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Hace una sala de cada interior de una ciudad ya armada: parte los grandes con tabiques y puertas y les pone uso segun donde estan. En el ala real hay
 * alcobas con dosel, salones, banquetes, bibliotecas y baños; en las murallas, armerias y cuarteles; en los templos, oratorios; en las casas, cocina y
 * dormitorio; y en cada reino una sala de curaciones. Los muebles van en espejo contra cada pared. Trabaja sobre celdas caminables, asi que sirve para
 * cualquier forma de edificio, y comprueba cada obra: si corta un paso, la deshace.
 */
final class Interiors {
    /** Materiales y colores de un reino. royal: los dos del damero y el borde de los pisos reales; trim y hearth: escaleras de molduras y de hogares; pane: con que se cierran las ventanas. */
    record Style(String wood, String wall, String color, String accent, String floor, String[] royal, String trim, String hearth, String pane, String relic) {
    }

    /** El orden es el de los cofres privados: primero donde vive la gente importante. */
    private enum Kind {
        SUITE, SALON, LIBRARY, BANQUET, BATH, BEDROOM, ARMORY, MEETING, ORATORY, GUARD, STORE, KITCHEN, INFIRMARY, HOME, HALL, GALLERY
    }

    private record Room(int[] cells, Kind kind) {
    }

    private static final Kind[] ROYAL = {Kind.BANQUET, Kind.SUITE, Kind.LIBRARY, Kind.SALON, Kind.BATH, Kind.SUITE, Kind.MEETING, Kind.KITCHEN};
    private static final Kind[] SACRED = {Kind.ORATORY, Kind.LIBRARY, Kind.BEDROOM, Kind.MEETING, Kind.STORE};
    private static final Kind[] MILITARY = {Kind.GUARD, Kind.ARMORY, Kind.BEDROOM, Kind.STORE};
    private static final Kind[] CIVIL = {Kind.MEETING, Kind.LIBRARY, Kind.KITCHEN, Kind.SALON, Kind.BEDROOM, Kind.STORE, Kind.ORATORY};

    private static final int[] MOST_COFFERS = {2, 5, 9, 1, 2, 3};
    private static final int[] LEAST_COFFERS = {1, 3, 5, 0, 1, 1};
    private static final int[] INFIRMARIES = {1, 2, 3, 0, 0, 1};
    /** En una ciudad amurallada hay por lo menos estas salas de armas en los edificios principales, y estas de curaciones. */
    private static final int WALLED = 2;
    /** Cofres con lo mejor de la ciudad y con alarma, y cofres que cualquiera puede abrir. */
    private static final int[] SECRETS = {1, 2, 4, 0, 0, 0};
    private static final int[] FREE = {1, 2, 3, 1, 1, 1};
    private static final int[] GUNS = {2, 5, 10, 0, 1, 3};
    /** Solo hay soportes con armadura en unas pocas armerias. */
    private static final int MOST_STANDS = 9;
    /** Un interior mas alto que esto es un salon de ceremonias: no se divide. */
    private static final int TALLEST = 7;
    /** Mas alto que esto ya no es un interior. */
    private static final int SKY = 48;

    private final Blueprint bp;
    private final Walk walk;
    private final Random rnd;
    private final Style style;
    private final Set<Integer> reserved = new HashSet<>();
    /** Contra que pared puede colgar un estandarte, por celda del piso; abajo no va ningun mueble. */
    private final Map<Integer, Integer> banners = new HashMap<>();
    private final List<int[]> undo = new ArrayList<>();
    /** Las salas de curaciones de siempre. */
    private final Set<int[]> first = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Las salas de armas que tiene que haber si o si. */
    private final Set<int[]> armed = Collections.newSetFromMap(new IdentityHashMap<>());
    private final int[] turn = new int[Blueprint.Wing.values().length + 1];

    private Interiors(Blueprint bp, Walk walk, Random rnd, Style style) {
        this.bp = bp;
        this.walk = walk;
        this.rnd = rnd;
        this.style = style;
        for (Blueprint.Spot s : bp.people) {
            if (bp.inside(s.x(), s.z())) {
                reserved.add(walk.cell(s.x(), s.y(), s.z()));
            }
        }
        Arrays.setAll(turn, i -> i == Blueprint.Wing.ROYAL.ordinal() ? 0 : rnd.nextInt(5));
    }

    static void furnish(Blueprint bp, Walk walk, Random rnd, Style style, int size) {
        Interiors in = new Interiors(bp, walk, rnd, style);
        List<int[]> parts = new ArrayList<>();
        for (int[] region : in.regions()) {
            parts.addAll(in.split(region));
        }
        // los mas grandes eligen primero: al ala real le tocan ahi el banquete y la alcoba principal
        parts.sort((a, b) -> b.length - a.length);
        Set<int[]> healers = in.infirmaries(parts, size);
        in.armories(parts, healers);
        List<Room> rooms = new ArrayList<>();
        for (int[] part : parts) {
            rooms.add(new Room(part, in.dress(part, healers.contains(part) ? Kind.INFIRMARY : in.armed.contains(part) ? Kind.ARMORY : null)));
        }
        rooms.forEach(room -> bp.rooms.merge(room.kind() + (in.isMain(room.cells()) ? "*" : ""), 1, Integer::sum));
        in.coffers(rooms, size);
        in.batteries(size);
    }

    // ------------------------------------------------------------------ que hay

    /** Piso liso, bajo techo y entre paredes. */
    private boolean inside(int x, int y, int z) {
        byte kind = walk.at(x, y, z);
        if (kind != Walk.AIR && kind != Walk.PASS || walk.feet(x, y, z) != level(y) || walk.zone[walk.cell(x, y, z)] != walk.street) {
            return false;
        }
        return height(x, y, z) < SKY && walk.indoors(x, y, z);
    }

    private int level(int y) {
        return (y - bp.minY) * 2;
    }

    private int height(int x, int y, int z) {
        int h = 0;
        while (h < SKY && Walk.open(walk.at(x, y + h, z))) {
            h++;
        }
        return h;
    }

    private List<int[]> regions() {
        boolean[] good = new boolean[walk.zone.length];
        for (int c = 0; c < good.length; c++) {
            good[c] = walk.zone[c] == walk.street && walk.y(c) > 0 && inside(walk.x(c), walk.y(c), walk.z(c));
        }
        List<int[]> out = new ArrayList<>();
        for (int c = 0; c < good.length; c++) {
            if (good[c]) {
                out.add(flood(c, good));
            }
        }
        out.removeIf(r -> r.length < 9);
        return out;
    }

    /** Las celdas unidas a esa en el mismo piso; las va sacando de good. */
    private int[] flood(int from, boolean[] good) {
        List<Integer> cells = new ArrayList<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(from);
        good[from] = false;
        while (!queue.isEmpty()) {
            int c = queue.poll();
            cells.add(c);
            for (int d = 0; d < 4; d++) {
                int x = walk.x(c) + Blueprint.dx(d);
                int z = walk.z(c) + Blueprint.dz(d);
                if (bp.inside(x, z) && good[walk.cell(x, walk.y(c), z)]) {
                    good[walk.cell(x, walk.y(c), z)] = false;
                    queue.add(walk.cell(x, walk.y(c), z));
                }
            }
        }
        return cells.stream().mapToInt(i -> i).toArray();
    }

    // ------------------------------------------------------------------ obra con marcha atras

    private void put(int x, int y, int z, String state) {
        put(x, y, z, bp.pick(bp.mix(state), x, y, z));
    }

    private void put(int x, int y, int z, short id) {
        undo.add(new int[] {x, y, z, bp.get(x, y, z)});
        bp.set(x, y, z, id);
        walk.kinds[walk.cell(x, y, z)] = Walk.kind(bp, id);
    }

    /** Hace la obra y la deja solo si por ella nadie pierde el paso. */
    private boolean attempt(int[] cells, Runnable job) {
        Map<Integer, Integer> before = groups(cells);
        Set<Integer> hooks = new HashSet<>(banners.keySet());
        int fixes = bp.redone.size();
        undo.clear();
        job.run();
        Map<Integer, Integer> now = groups(cells);
        Map<Integer, Integer> same = new HashMap<>();
        for (Map.Entry<Integer, Integer> e : before.entrySet()) {
            Integer group = now.get(e.getKey());
            if (group != null && !same.computeIfAbsent(e.getValue(), k -> group).equals(group)) {
                for (int i = undo.size() - 1; i >= 0; i--) {
                    int[] u = undo.get(i);
                    bp.set(u[0], u[1], u[2], (short) u[3]);
                    walk.kinds[walk.cell(u[0], u[1], u[2])] = Walk.kind(bp, (short) u[3]);
                }
                banners.keySet().retainAll(hooks);
                bp.redone.subList(fixes, bp.redone.size()).clear();
                return false;
            }
        }
        return true;
    }

    /** Que lugares se comunican caminando adentro del cuarto y dos celdas alrededor. */
    private Map<Integer, Integer> groups(int[] cells) {
        int[] b = bounds(cells);
        int y = walk.y(cells[0]);
        Map<Integer, Integer> out = new HashMap<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        int n = 0;
        for (int sx = b[0] - 2; sx <= b[1] + 2; sx++) {
            for (int sz = b[2] - 2; sz <= b[3] + 2; sz++) {
                for (int sy = y - 1; sy <= y + 1; sy++) {
                    if (walk.feet(sx, sy, sz) < 0 || out.putIfAbsent(walk.cell(sx, sy, sz), ++n) != null) {
                        continue;
                    }
                    queue.add(new int[] {sx, sy, sz});
                    while (!queue.isEmpty()) {
                        int[] c = queue.poll();
                        for (int ny = Math.max(y - 1, c[1] - 1); ny <= Math.min(y + 1, c[1] + 1); ny++) {
                            for (int d = 0; d < 4; d++) {
                                int x = c[0] + Blueprint.dx(d);
                                int z = c[2] + Blueprint.dz(d);
                                if (x >= b[0] - 2 && x <= b[1] + 2 && z >= b[2] - 2 && z <= b[3] + 2 && walk.joined(c[0], c[1], c[2], d, ny) && out.putIfAbsent(walk.cell(x, ny, z), n) == null) {
                                    queue.add(new int[] {x, ny, z});
                                }
                            }
                            if (ny != c[1] && walk.climbs(c[0], Math.min(c[1], ny), c[2]) && out.putIfAbsent(walk.cell(c[0], ny, c[2]), n) == null) {
                                queue.add(new int[] {c[0], ny, c[2]});
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ dividir

    private List<int[]> split(int[] cells) {
        int y = walk.y(cells[0]);
        int[] b = bounds(cells);
        int w = b[1] - b[0] + 1;
        int d = b[3] - b[2] + 1;
        double tall = Arrays.stream(cells).map(c -> height(walk.x(c), y, walk.z(c))).average().orElse(0);
        if (cells.length < 110 || Math.max(w, d) < 14 || tall > TALLEST) {
            return List.of(cells);
        }
        boolean cutX = w >= d;
        int middle = cutX ? (b[0] + b[1]) / 2 : (b[2] + b[3]) / 2;
        for (int off : new int[] {0, 1, -1, 2, -2, 3, -3, 4, -4}) {
            int line = middle + off;
            int[] on = Arrays.stream(cells).filter(c -> (cutX ? walk.x(c) : walk.z(c)) == line).toArray();
            long before = Arrays.stream(cells).filter(c -> (cutX ? walk.x(c) : walk.z(c)) < line).count();
            if (on.length < 3 || before < 30 || cells.length - before - on.length < 30
                    || Arrays.stream(on).anyMatch(c -> busy(c) || height(walk.x(c), y, walk.z(c)) > TALLEST + 2) || !whole(on, y, cutX) || !attempt(cells, () -> wall(on, y, cutX))) {
                continue;
            }
            boolean[] good = new boolean[walk.zone.length];
            for (int c : cells) {
                good[c] = walk.at(walk.x(c), y, walk.z(c)) == Walk.AIR || walk.at(walk.x(c), y, walk.z(c)) == Walk.PASS;
            }
            List<int[]> out = new ArrayList<>();
            for (int c : cells) {
                if (good[c]) {
                    out.addAll(split(flood(c, good)));
                }
            }
            return out;
        }
        return List.of(cells);
    }

    /** Si en esa linea la pared sale entera: sin un mueble o un fuego en el medio, que dejaria un agujero, y sin un fuego pegado. */
    private boolean whole(int[] on, int y, boolean cutX) {
        int line = cutX ? walk.x(on[0]) : walk.z(on[0]);
        int[] at = Arrays.stream(on).map(c -> cutX ? walk.z(c) : walk.x(c)).sorted().toArray();
        for (int i = 0; i < at.length; i++) {
            for (int side = -1; side <= 1; side += 2) {
                if (bp.name(bp.get(cutX ? line + side : at[i], y, cutX ? at[i] : line + side)).contains("campfire")) {
                    return false;
                }
            }
            // lo que no es del salon tiene que ser pared, tambien en las dos puntas
            for (int p : new int[] {at[i] - 1, at[i] + 1}) {
                if (Arrays.binarySearch(at, p) < 0 && !solid(cutX ? line : p, y, cutX ? p : line)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Pared hasta el techo con una puerta en el medio de cada tramo. */
    private void wall(int[] on, int y, boolean cutX) {
        int[] at = Arrays.stream(on).map(c -> cutX ? walk.z(c) : walk.x(c)).sorted().toArray();
        int line = cutX ? walk.x(on[0]) : walk.z(on[0]);
        for (int i = 0; i < at.length; i++) {
            int end = i;
            while (end + 1 < at.length && at[end + 1] == at[end] + 1) {
                end++;
            }
            int door = (at[i] + at[end]) / 2;
            for (int p = at[i]; p <= at[end]; p++) {
                int x = cutX ? line : p;
                int z = cutX ? p : line;
                int h = height(x, y, z);
                boolean gap = p == door;
                for (int k = gap ? 2 : 0; k < h; k++) {
                    put(x, y + k, z, style.wall());
                }
                if (gap) {
                    put(x, y, z, style.wood() + "_door[facing=" + (cutX ? "east" : "north") + ",half=lower,hinge=left]");
                    put(x, y + 1, z, style.wood() + "_door[facing=" + (cutX ? "east" : "north") + ",half=upper,hinge=left]");
                }
            }
            i = end;
        }
    }

    private int[] bounds(int[] cells) {
        int[] b = {99999, -99999, 99999, -99999};
        for (int c : cells) {
            b[0] = Math.min(b[0], walk.x(c));
            b[1] = Math.max(b[1], walk.x(c));
            b[2] = Math.min(b[2], walk.z(c));
            b[3] = Math.max(b[3], walk.z(c));
        }
        return b;
    }

    // ------------------------------------------------------------------ para que se usa cada sala

    private Blueprint.Wing wing(int[] cells) {
        int c = cells[cells.length / 2];
        return bp.wing(walk.x(c), walk.y(c), walk.z(c));
    }

    /** Las de curaciones: las mas cercanas al centro de tamaño comodo, sin quitarle salas al palacio ni usar un puesto de arqueros. */
    private Set<int[]> infirmaries(List<int[]> parts, int size) {
        Set<int[]> out = Collections.newSetFromMap(new IdentityHashMap<>());
        Comparator<int[]> near = Comparator.comparingDouble(p -> Math.hypot(walk.x(p[0]), walk.z(p[0])) + Math.abs(walk.y(p[0]) - 1) * 6 + Math.abs(p.length - 60) * 0.4);
        parts.stream().filter(p -> p.length >= 24 && p.length <= 180 && deep(p) >= 2 && wing(p) != Blueprint.Wing.ROYAL && wing(p) != Blueprint.Wing.MILITARY).sorted(near)
                .limit(bp.wall > 0 ? Math.max(WALLED, INFIRMARIES[size]) : INFIRMARIES[size]).forEach(out::add);
        // las que ya habia no gastaban turno; la que se suma, si: las demas salas quedan como estaban
        out.stream().sorted(near).limit(INFIRMARIES[size]).forEach(first::add);
        out.stream().filter(p -> !first.contains(p)).forEach(this::redo);
        return out;
    }

    /**
     * Las salas de armas que tiene que haber si o si, de tamaño comodo y separadas: dos en la muralla (o en lo mas centrico si no hay lugar o no hay muralla) y,
     * en las amuralladas, aparte, dos en los edificios principales, lo mas cerca de la calle que se pueda.
     */
    private void armories(List<int[]> parts, Set<int[]> healers) {
        Set<int[]> out = armed;
        if (bp.wall <= 0 && !bp.armed) {
            return;
        }
        List<int[]> all = parts.stream().filter(p -> p.length >= 9 && p.length <= 220 && !healers.contains(p) && !isFull(p) && tall(p) <= TALLEST)
                .sorted(Comparator.comparingDouble(p -> (wing(p) == null ? 1000 + Math.hypot(walk.x(p[0]), walk.z(p[0])) * 2 : wing(p) == Blueprint.Wing.MILITARY ? 0 : 40) + Math.abs(p.length - 60))).toList();
        for (int apart : new int[] {14, 0, -1}) { // en la ultima vuelta, donde son todas casas chicas, vale cualquier cuarto
            for (int[] p : all) {
                if (out.size() < WALLED && !out.contains(p) && (apart < 0 || isRoomy(p)) && out.stream().allMatch(o -> Math.hypot(walk.x(o[0]) - walk.x(p[0]), walk.z(o[0]) - walk.z(p[0])) >= apart)) {
                    out.add(p);
                }
            }
        }
        List<int[]> main = all.stream().filter(this::isMain).filter(this::isRoomy).sorted(Comparator.comparingDouble(p -> Math.abs(walk.y(p[0]) - 1) * 3 + Math.abs(p.length - 60) * 0.5)).toList();
        for (int apart : new int[] {10, 0}) {
            for (int[] p : main) {
                if (bp.wall > 0 && out.stream().filter(this::isMain).count() < WALLED && !out.contains(p) && out.stream().allMatch(o -> Math.hypot(walk.x(o[0]) - walk.x(p[0]), walk.z(o[0]) - walk.z(p[0])) >= apart)) {
                    out.add(p);
                }
            }
        }
        out.forEach(this::redo);
    }

    private boolean isRoomy(int[] cells) {
        return cells.length >= 20 && deep(cells) >= 2;
    }

    private boolean isMain(int[] cells) {
        return wing(cells) == Blueprint.Wing.ROYAL || wing(cells) == Blueprint.Wing.SACRED;
    }

    /** Para que una ciudad ya hecha tambien tenga esa sala. */
    private void redo(int[] cells) {
        int[] b = bounds(cells);
        int y = walk.y(cells[0]);
        bp.redone.add(new int[] {b[0], y, b[2], b[1], y + 2, b[3]});
    }

    private double tall(int[] cells) {
        return Arrays.stream(cells).map(c -> height(walk.x(c), walk.y(c), walk.z(c))).average().orElse(0);
    }

    /** Ya lo amueblo a mano quien dibujo el edificio. */
    private boolean isFull(int[] cells) {
        int things = 0;
        for (int c : cells) {
            for (int d = 0; d < 4; d++) {
                byte kind = walk.at(walk.x(c) + Blueprint.dx(d), walk.y(c), walk.z(c) + Blueprint.dz(d));
                things += kind == Walk.THING || kind == Walk.STAIR || kind == Walk.LOW || kind == Walk.TOP ? 1 : 0;
            }
        }
        return things * 3 > cells.length;
    }

    /** Medio ancho del cuadrado mas grande que entra. */
    private int deep(int[] cells) {
        Set<Integer> room = set(cells);
        int deep = 0;
        for (int c : cells) {
            int r = 1;
            while (r < 6 && clear(room, c, r)) {
                r++;
            }
            deep = Math.max(deep, r);
        }
        return deep;
    }

    private static Set<Integer> set(int[] cells) {
        Set<Integer> out = new HashSet<>();
        for (int c : cells) {
            out.add(c);
        }
        return out;
    }

    /** forced: para que se tiene que usar, o null si se decide aca. */
    private Kind dress(int[] cells, Kind forced) {
        int y = walk.y(cells[0]);
        Set<Integer> room = set(cells);
        int deep = deep(cells);
        Blueprint.Wing wing = wing(cells);
        boolean full = isFull(cells);
        Kind kind;
        if (first.contains(cells)) {
            kind = Kind.INFIRMARY;
        } else if (full || deep <= 2 && cells.length > 28 || cells.length < 12) {
            kind = Kind.GALLERY;
        } else if (tall(cells) > TALLEST) {
            kind = Kind.HALL;
        } else if (wing == null && cells.length < 64 && !bp.carved.get(cells[0])) {
            kind = y <= 2 ? Kind.HOME : Kind.BEDROOM;
        } else {
            Kind[] all = wing == null ? CIVIL : wing == Blueprint.Wing.ROYAL ? ROYAL : wing == Blueprint.Wing.SACRED ? SACRED : MILITARY;
            kind = all[turn[wing == null ? turn.length - 1 : wing.ordinal()]++ % all.length];
        }
        kind = forced == null ? kind : forced;
        boolean royal = wing == Blueprint.Wing.ROYAL;
        if (royal || kind == Kind.INFIRMARY || kind == Kind.ORATORY || kind == Kind.HALL) {
            attempt(cells, () -> finery(cells, room, y, royal));
        }
        Kind use = kind;
        beds(cells, y, use);
        // el centro primero y despues las paredes: si algo corta el paso se intenta sin eso
        boolean centre = !full && attempt(cells, () -> centre(cells, room, y, use));
        if (!full || royal) {
            if (!attempt(cells, () -> walls(cells, y, use, full))) {
                attempt(cells, () -> walls(cells, y, Kind.GALLERY, true));
            }
        }
        people(cells, y, kind);
        String name = switch (kind) {
            case INFIRMARY -> "curaciones";
            case SUITE, BANQUET -> "palacio";
            case ORATORY -> "templo";
            case GUARD -> "cuartel";
            case ARMORY -> "armeria";
            case LIBRARY -> "biblioteca";
            case KITCHEN -> "cocina";
            case STORE -> "deposito";
            default -> null;
        };
        if (name != null) {
            int[] b = bounds(cells);
            Arrays.stream(cells).filter(c -> pass(walk.x(c), y, walk.z(c))).boxed()
                    .min(Comparator.comparingInt(c -> Math.abs(walk.x(c) * 2 - b[0] - b[1]) + Math.abs(walk.z(c) * 2 - b[2] - b[3])))
                    .ifPresent(c -> bp.place(name, walk.x(c), y, walk.z(c)));
        }
        return centre || kind != Kind.GALLERY ? kind : Kind.GALLERY;
    }

    private void centre(int[] cells, Set<Integer> room, int y, Kind kind) {
        switch (kind) {
            case BANQUET -> table(cells, room, y, 13, 5, true);
            case MEETING -> table(cells, room, y, 9, 4, false);
            case ORATORY -> {
                if (!oratory(cells, room, y)) {
                    rug(cells, room, y, 6, 4);
                }
            }
            case ARMORY -> rack(cells, room, y);
            case GUARD, HOME -> smallTable(cells, room, y);
            case LIBRARY -> stacks(cells, room, y, "bookshelf");
            case STORE -> stacks(cells, room, y, "barrel[facing=up]");
            case KITCHEN -> counter(cells, room, y, style.wood() + "_slab[type=top]", style.wood() + "_pressure_plate", style.color() + "_candle[candles=3,lit=true]", "potted_brown_mushroom");
            case INFIRMARY -> {
                counter(cells, room, y, "smooth_stone", "brewing_stand", "potted_azure_bluet", "white_candle[candles=3,lit=true]", "brewing_stand");
                rug(cells, room, y, 5, 3);
            }
            case SALON -> sofas(cells, room, y);
            case BATH -> bath(cells, room, y);
            case SUITE, BEDROOM -> rug(cells, room, y, 6, 4);
            case HALL -> flanks(cells, room, y);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ terminaciones

    /** Piso con guarda, moldura contra el techo y una araña en el medio; en el ala real, ademas, damero. */
    private void finery(int[] cells, Set<Integer> room, int y, boolean royal) {
        List<int[]> middles = new ArrayList<>();
        for (int c : cells) {
            int x = walk.x(c);
            int z = walk.z(c);
            int wall = -1;
            for (int d = 0; d < 4; d++) {
                wall = walk.at(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) == Walk.FULL ? d : wall;
            }
            if (royal && walk.at(x, y - 1, z) == Walk.FULL && bp.get(x, y - 1, z) > Blueprint.NATURAL) {
                put(x, y - 1, z, wall >= 0 ? style.royal()[2] : style.royal()[x + z & 1]);
            }
            int top = y + height(x, y, z) - 1;
            if (wall >= 0 && top >= y + 3 && top < y + 15 && walk.at(x, top, z) == Walk.AIR && walk.at(x + Blueprint.dx(wall), top, z + Blueprint.dz(wall)) == Walk.FULL
                    && walk.at(x, top + 1, z) == Walk.FULL && !busy(c)) {
                put(x, top, z, style.trim() + "_stairs[facing=" + Blueprint.DIRS[wall] + ",half=top]");
            }
            if (top >= y + 3 && walk.at(x, top + 1, z) == Walk.FULL && walk.at(x, top, z) == Walk.AIR) {
                int r = 0;
                while (r < 6 && clear(room, c, r + 1)) {
                    r++;
                }
                if (r >= 2) {
                    middles.add(new int[] {x, top, z, r});
                }
            }
        }
        // en los lugares mas despejados, separadas
        int[] b = bounds(cells);
        middles.sort(Comparator.comparingInt(m -> -m[3] * 100 + Math.abs(m[0] * 2 - b[0] - b[1]) + Math.abs(m[2] * 2 - b[2] - b[3])));
        List<int[]> hung = new ArrayList<>();
        for (int[] m : middles) {
            if (hung.size() < 6 && hung.stream().allMatch(h -> Math.abs(h[0] - m[0]) + Math.abs(h[2] - m[2]) >= 8)) {
                hung.add(m);
                chandelier(m[0], m[1], m[2], y);
            }
        }
    }

    private void chandelier(int x, int top, int z, int y) {
        int arms = Math.max(y + 3, Math.min(top, y + 5));
        for (int i = arms + 1; i <= top; i++) {
            put(x, i, z, "chain[axis=y]");
        }
        put(x, arms, z, style.wood() + "_fence");
        for (int d = 0; d < 4; d++) {
            int ax = x + Blueprint.dx(d);
            int az = z + Blueprint.dz(d);
            if (walk.at(ax, arms, az) == Walk.AIR && walk.at(ax, arms - 1, az) == Walk.AIR) {
                put(ax, arms, az, style.wood() + "_fence");
                put(ax, arms - 1, az, "lantern[hanging=true]");
            }
        }
    }

    // ------------------------------------------------------------------ amueblar el centro

    /** Al lado de una puerta, una escalera o un cambio de nivel, o con alguien parado: ahi no va nada. */
    private boolean busy(int c) {
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        if (reserved.contains(c)) {
            return true;
        }
        for (int d = 0; d < 4; d++) {
            int nx = x + Blueprint.dx(d);
            int nz = z + Blueprint.dz(d);
            for (int dy = -1; dy <= 1; dy++) {
                byte kind = walk.at(nx, y + dy, nz);
                if (kind == Walk.DOOR || kind == Walk.LADDER || kind == Walk.STAIR && dy < 1 || dy != 0 && walk.joined(x, y, z, d, y + dy)) {
                    return true;
                }
            }
            if (walk.feet(nx, y, nz) >= 0 && !walk.indoors(nx, y, nz)) {
                return true; // arco o portal abierto
            }
        }
        return walk.at(x, y - 1, z) == Walk.LADDER || walk.at(x, y - 1, z) == Walk.STAIR;
    }

    /** Todo el cuadrado de radio r alrededor es piso libre de este cuarto. */
    private boolean clear(Set<Integer> room, int c, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = walk.x(c) + dx;
                int z = walk.z(c) + dz;
                if (!bp.inside(x, z) || !room.contains(walk.cell(x, walk.y(c), z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** El rectangulo libre mas grande, lo mas centrado que se pueda, con lugar para caminar alrededor: x, z, largo, ancho y 1 si el largo va en z. */
    private int[] middle(int[] cells, Set<Integer> room, int mostL, int mostW, int leastL, int leastW) {
        int[] b = bounds(cells);
        for (int margin = 2; margin >= 1; margin--) {
            Set<Integer> ok = new HashSet<>();
            for (int c : cells) {
                if (clear(room, c, margin) && !busy(c) && bp.get(walk.x(c), walk.y(c), walk.z(c)) <= Blueprint.AIR) {
                    ok.add(c);
                }
            }
            for (int size = mostL * mostW; size >= leastL * leastW; size--) {
                for (int l = mostL; l >= leastL; l--) {
                    int w = size / l;
                    if (w * l != size || w < leastW || w > mostW) {
                        continue;
                    }
                    int[] best = null;
                    double least = 1.0E9;
                    for (int turn = 0; turn < 2; turn++) {
                        int dx = turn == 0 ? l : w;
                        int dz = turn == 0 ? w : l;
                        for (int c : ok) {
                            double off = Math.abs(walk.x(c) * 2 + dx - 1 - b[0] - b[1]) + Math.abs(walk.z(c) * 2 + dz - 1 - b[2] - b[3]);
                            if (off < least && fits(ok, c, dx, dz)) {
                                least = off;
                                best = new int[] {walk.x(c), walk.z(c), l, w, turn};
                            }
                        }
                    }
                    if (best != null) {
                        return best;
                    }
                }
            }
        }
        return null;
    }

    private boolean fits(Set<Integer> ok, int c, int dx, int dz) {
        for (int i = 0; i < dx; i++) {
            for (int j = 0; j < dz; j++) {
                if (!bp.inside(walk.x(c) + i, walk.z(c) + j) || !ok.contains(walk.cell(walk.x(c) + i, walk.y(c), walk.z(c) + j))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Pone en coordenadas del rectangulo: a a lo largo, b a lo ancho. Las direcciones del estado se escriben como si el largo fuera de oeste a este. */
    private void set(int[] m, int a, int y, int b, String state) {
        int x = m[0] + (m[4] == 0 ? a : m[3] - 1 - b);
        int z = m[1] + (m[4] == 0 ? b : a);
        put(x, y, z, bp.rotate(bp.pick(bp.mix(state), x, y, z), m[4]));
    }

    private String chair(String facing) {
        return style.wood() + "_stairs[facing=" + facing + ",half=bottom]";
    }

    /** Mesa larga con sillas alrededor. rich: camino de mesa, vajilla y flores. */
    private void table(int[] cells, Set<Integer> room, int y, int length, int width, boolean rich) {
        int[] m = middle(cells, room, length, width, 3, 3);
        if (m == null) {
            rug(cells, room, y, 5, 3);
        } else {
            table(m, y, rich);
        }
    }

    /** En un salon de ceremonias el medio queda libre: la misma mesa a cada lado del eje, y dos pares si es largo. */
    private void flanks(int[] cells, Set<Integer> room, int y) {
        int[] b = bounds(cells);
        boolean across = b[1] - b[0] <= b[3] - b[2]; // el eje va a lo largo
        for (int half = 0; half < 2; half++) {
            int part = half;
            int cut = across ? (b[2] + b[3]) / 2 : (b[0] + b[1]) / 2;
            int[] side = Arrays.stream(cells).filter(c -> (across ? walk.x(c) * 2 < b[0] + b[1] - 4 : walk.z(c) * 2 < b[2] + b[3] - 4)
                    && ((across ? walk.z(c) : walk.x(c)) < cut) == (part == 0)).toArray();
            int[] m = side.length < 30 ? null : middle(side, set(side), 9, 4, 4, 3);
            if (m == null) {
                continue;
            }
            int dx = m[4] == 0 ? m[2] : m[3];
            int dz = m[4] == 0 ? m[3] : m[2];
            int[] other = {across ? b[0] + b[1] - m[0] - dx + 1 : m[0], across ? m[1] : b[2] + b[3] - m[1] - dz + 1, m[2], m[3], m[4]};
            Set<Integer> ok = new HashSet<>();
            for (int c : cells) {
                if (clear(room, c, 1) && !busy(c) && bp.get(walk.x(c), y, walk.z(c)) <= Blueprint.AIR) {
                    ok.add(c);
                }
            }
            if (bp.inside(other[0], other[1]) && fits(ok, walk.cell(other[0], y, other[1]), dx, dz)) {
                table(m, y, true);
                table(other, y, true);
            }
        }
    }

    private void table(int[] m, int y, boolean rich) {
        for (int a = 0; a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                boolean head = a == 0 || a == m[2] - 1;
                boolean side = b == 0 || b == m[3] - 1;
                if (head && side) {
                    continue;
                }
                if (head) {
                    set(m, a, y, b, chair(a == 0 ? "west" : "east"));
                } else if (side) {
                    set(m, a, y, b, chair(b == 0 ? "north" : "south"));
                } else {
                    set(m, a, y, b, style.wood() + "_slab[type=top]");
                    int from = Math.min(a, m[2] - 1 - a);
                    boolean mid = m[3] < 5 || b == 2;
                    String on = !mid ? style.wood() + "_pressure_plate" : from % 3 == 2 ? style.accent() + "_candle[candles=3,lit=true]"
                            : rich ? from % 3 == 0 ? "potted_red_tulip" : style.accent() + "_carpet" : "air";
                    set(m, a, y + 1, b, on);
                }
            }
        }
    }

    /** Un altar de verdad: sobre una tarima con escalones, un retablo con la reliquia del reino entre pilares encendidos, la mesa con velas y la bandeja de las ofrendas, quien oficia parado entre los dos, y los bancos de frente. */
    private boolean oratory(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 11, 7, 6, 3);
        if (m == null) {
            return false;
        }
        int w = m[3], half = w / 2, low = w % 2 == 0 ? half - 1 : half; // con un ancho par el eje son dos filas
        String stone = style.royal()[0], candles = style.color() + "_candle[candles=3,lit=true]";
        int x = m[0] + (m[4] == 0 ? 1 : w - 1 - half), z = m[1] + (m[4] == 0 ? half : 1), base = height(x, y, z) >= 5 ? y + 1 : y;
        for (int b = 0; b < w; b++) {
            int off = b < low ? low - b : Math.max(0, b - half); // cuanto se aparta del eje
            String inward = b < low ? "south" : "north";
            for (int a = 0; a < 3; a++) {
                set(m, a, y, b, a == 0 ? stone : style.wall());
            }
            set(m, 3, y, b, style.trim() + "_stairs[facing=west,half=bottom]");
            if (off == 0) {
                if (base > y) {
                    set(m, 0, base, b, stone);
                }
                set(m, 0, base + 1, b, style.relic());
                set(m, 0, base + 2, b, style.trim() + "_slab[type=bottom]");
                set(m, 2, y + 1, b, w < 5 ? stone : style.trim() + "_slab[type=top]");
                set(m, 2, y + 2, b, w < 5 ? candles : "light_weighted_pressure_plate");
            } else if (off == 1) {
                set(m, 0, y + 1, b, stone);
                if (base > y) {
                    set(m, 0, y + 2, b, style.trim() + "_stairs[facing=" + inward + ",half=bottom]");
                }
                if (w >= 5) {
                    set(m, 2, y + 1, b, style.trim() + "_stairs[facing=" + inward + ",half=top]");
                    set(m, 2, y + 2, b, candles);
                }
            } else if (off == half || b == 0) {
                set(m, 0, y + 1, b, style.wood() + "_fence");
                set(m, 0, y + 2, b, base > y ? style.wood() + "_fence" : "lantern");
                if (base > y) {
                    set(m, 0, y + 3, b, "lantern");
                }
            } else {
                set(m, 0, y + 1, b, candles);
            }
            for (int a = 4; a < m[2]; a++) {
                if (off == 0 || a % 2 == 1) {
                    set(m, a, y, b, off == 0 ? style.color() + "_carpet" : chair("east"));
                }
            }
        }
        bp.people.add(new Blueprint.Spot(x, y + 1, z, Blueprint.Job.CITIZEN));
        reserved.add(walk.cell(x, y + 1, z));
        return true;
    }

    /** Fila de herramientas de armero en el medio. */
    private void rack(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 6, 1, 2, 1);
        String[] tools = {"anvil[facing=north]", "smithing_table", "grindstone[face=floor,facing=north]", "blast_furnace[facing=south]", "stonecutter[facing=south]", "smithing_table"};
        for (int a = 0; m != null && a < m[2]; a++) {
            set(m, a, y, 0, tools[a]);
        }
    }

    /** Mesa chica con bancos y un farol. */
    private void smallTable(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 3, 3, 1, 3);
        for (int a = 0; m != null && a < m[2]; a++) {
            set(m, a, y, 0, chair("north"));
            set(m, a, y, 1, style.wood() + "_slab[type=top]");
            set(m, a, y, 2, chair("south"));
            set(m, a, y + 1, 1, a == m[2] / 2 ? "lantern[hanging=false]" : style.wood() + "_pressure_plate");
        }
    }

    /** Estanterias o pilas de dos de alto en filas, con pasillos entre medio. */
    private void stacks(int[] cells, Set<Integer> room, int y, String what) {
        int[] m = middle(cells, room, 10, 5, 1, 2);
        for (int a = 0; m != null && a < m[2]; a++) {
            // la ultima fila queda a la misma distancia de la punta que la primera
            if (a % 3 != (m[2] - 1) % 3 / 2) {
                continue;
            }
            for (int b = 0; b < m[3]; b++) {
                set(m, a, y, b, what);
                set(m, a, y + 1, b, what);
            }
        }
    }

    /** Mesada con cosas encima. */
    private void counter(int[] cells, Set<Integer> room, int y, String top, String... things) {
        int[] m = middle(cells, room, 5, 2, 2, 1);
        for (int a = 0; m != null && a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                set(m, a, y, b, top);
                set(m, a, y + 1, b, things[(Math.min(a, m[2] - 1 - a) + b) % things.length]);
            }
        }
    }

    /** Dos sillones enfrentados con una mesa baja y alfombra. */
    private void sofas(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 5, 5, 3, 5);
        if (m == null) {
            rug(cells, room, y, 5, 3);
            return;
        }
        for (int a = 0; a < m[2]; a++) {
            boolean end = a == 0 || a == m[2] - 1;
            set(m, a, y, 0, chair("north"));
            set(m, a, y, 1, (end ? style.accent() : style.color()) + "_carpet");
            set(m, a, y, 2, end ? style.accent() + "_carpet" : style.wood() + "_slab[type=top]");
            set(m, a, y, 3, (end ? style.accent() : style.color()) + "_carpet");
            set(m, a, y, 4, chair("south"));
            if (!end) {
                set(m, a, y + 1, 2, a == m[2] / 2 ? "potted_lily_of_the_valley" : style.color() + "_candle[candles=2,lit=true]");
            }
        }
    }

    /** Pileta con escalones alrededor. */
    private void bath(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 7, 6, 4, 4);
        if (m == null) {
            rug(cells, room, y, 5, 3);
            return;
        }
        for (int a = 0; a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                String in = a == 0 ? "east" : a == m[2] - 1 ? "west" : b == 0 ? "south" : b == m[3] - 1 ? "north" : null;
                set(m, a, y, b, in == null ? "water[level=0]" : style.trim() + "_stairs[facing=" + in + ",half=bottom]");
            }
        }
    }

    /** Alfombra con guarda del segundo color. */
    private void rug(int[] cells, Set<Integer> room, int y, int length, int width) {
        int[] m = middle(cells, room, length, width, 2, 2);
        for (int a = 0; m != null && a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                boolean edge = m[2] > 3 && m[3] > 2 && (a == 0 || b == 0 || a == m[2] - 1 || b == m[3] - 1);
                set(m, a, y, b, (edge ? style.accent() : style.color()) + "_carpet");
            }
        }
    }

    // ------------------------------------------------------------------ amueblar las paredes

    /** Se camina derecho por ahi. Una silla no cuenta: a una escalera no se entra por atras. */
    private boolean pass(int x, int y, int z) {
        return walk.feet(x, y, z) == level(y);
    }

    /** Si al ocupar esa celda sus vecinas siguen comunicadas entre si por alrededor. */
    private boolean spareable(int x, int y, int z) {
        int[][] ring = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
        boolean[] open = new boolean[8];
        boolean all = true;
        for (int i = 0; i < 8; i++) {
            open[i] = pass(x + ring[i][0], y, z + ring[i][1]);
            all &= open[i];
        }
        if (all) {
            return true;
        }
        int groups = 0;
        for (int i = 0; i < 8; i++) {
            if (open[i] && !open[(i + 7) % 8]) {
                boolean side = false;
                for (int j = i; open[j % 8]; j++) {
                    side |= j % 2 == 0;
                }
                groups += side ? 1 : 0;
            }
        }
        return groups == 1;
    }

    private boolean solid(int x, int y, int z) {
        return walk.at(x, y, z) == Walk.FULL && walk.at(x, y + 1, z) == Walk.FULL;
    }

    /** La pared de atras de una celda (para apoyar algo), o -1. */
    private int back(int c) {
        for (int d = 0; d < 4; d++) {
            if (solid(walk.x(c) + Blueprint.dx(d), walk.y(c), walk.z(c) + Blueprint.dz(d))) {
                return d;
            }
        }
        return -1;
    }

    private boolean usable(int c) {
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        return bp.get(x, y, z) <= Blueprint.AIR && bp.get(x, y + 1, z) <= Blueprint.AIR && !banners.containsKey(c) && !busy(c) && spareable(x, y, z);
    }

    /** Lo que va contra las paredes, de la esquina hacia el medio; "" deja un hueco. */
    private static String[] along(Kind kind) {
        return switch (kind) {
            case SUITE -> new String[] {"plant", "wardrobe", "", "shelf", "candles", "", "pot"};
            case SALON -> new String[] {"plant", "shelf", "shelf", "", "banner", "", "note_block"};
            case LIBRARY -> new String[] {"shelf", "shelf", "chiseled", "shelf", "lectern[facing=@]", "shelf"};
            case BANQUET -> new String[] {"plant", "", "banner", "", "candles", ""};
            case BATH -> new String[] {"plant", "", "candles", "", "pot"};
            case BEDROOM -> new String[] {"shelf", "bed", "candles", "bed", "barrel[facing=up]"};
            case ARMORY -> new String[] {"stack", "stand", "target", "stand", "chiseled", "fletching_table"};
            case MEETING -> new String[] {"plant", "shelf", "banner", "cartography_table", "shelf", ""};
            case ORATORY -> new String[] {"candles", "", "banner", "", "pot"};
            case GUARD -> new String[] {"stack", "stand", "bed", "barrel[facing=up]", "bed", "pot", "fletching_table"};
            case STORE -> new String[] {"stack", "stack", "hay_block[axis=y]", "", "pot", "stack"};
            case KITCHEN -> new String[] {"stack", "smoker[facing=@]", "crafting_table", "furnace[facing=@]", "water_cauldron[level=3]", "barrel[facing=up]"};
            case INFIRMARY -> new String[] {"herbs", "cot", "candles", "cot", "water_cauldron[level=3]", "cot", "shelf"};
            case HOME -> new String[] {"stack", "smoker[facing=@]", "crafting_table", "", "shelf", "plant", "loom[facing=@]"};
            case HALL -> new String[] {"pot", "", "banner", "candles", "", "plant", "", "banner", "candles", ""};
            case GALLERY -> new String[] {"", "", "banner", "", "plant", "", "candles", "", "pot"};
        };
    }

    /** Tramo por tramo de pared, lo mismo de un lado y del otro del medio. */
    private void walls(int[] cells, int y, Kind kind, boolean few) {
        Set<Integer> room = set(cells);
        Set<Integer> seen = new HashSet<>();
        List<List<Integer>> runs = new ArrayList<>();
        List<Integer> facing = new ArrayList<>();
        for (int d = 0; d < 4; d++) {
            for (int c : cells) {
                if (seen.contains(c) || !solid(walk.x(c) + Blueprint.dx(d), y, walk.z(c) + Blueprint.dz(d))) {
                    continue;
                }
                int side = d + 1 & 3;
                int from = c;
                while (part(room, seen, step(from, side + 2 & 3), d)) {
                    from = step(from, side + 2 & 3);
                }
                List<Integer> run = new ArrayList<>();
                for (int at = from; part(room, seen, at, d); at = step(at, side)) {
                    run.add(at);
                }
                seen.addAll(run);
                runs.add(run);
                facing.add(d);
            }
        }
        int focus = -1;
        for (int i = 0; i < runs.size(); i++) {
            focus = runs.get(i).size() >= 5 && (focus < 0 || runs.get(i).size() > runs.get(focus).size()) ? i : focus;
        }
        if (focus >= 0 && !few) {
            focal(runs.get(focus), facing.get(focus), y, kind);
        }
        String[] things = along(kind);
        int beds = kind == Kind.BEDROOM ? Math.max(1, Math.min(6, cells.length / 18)) : kind == Kind.GUARD || kind == Kind.INFIRMARY ? Math.max(2, Math.min(7, cells.length / 14)) : 0;
        int[] left = {Math.max(0, beds - heads(cells, y)), kind == Kind.ARMORY && (bp.stands.size() < MOST_STANDS || armed.contains(cells)) ? 3 : kind == Kind.GUARD && bp.stands.size() < 2 ? 1 : 0};
        for (int r = 0; r < runs.size(); r++) {
            List<Integer> run = runs.get(r);
            int shift = 0;
            while (run.size() < 4 && things[shift].isEmpty()) {
                shift++; // en los tramos cortos, como los de una torre redonda, sin huecos
            }
            for (int i = 0; i * 2 < run.size(); i++) {
                String thing = things[(i + shift) % things.length];
                if (!thing.isEmpty()) {
                    place(run.get(i), facing.get(r), thing, left);
                    if (run.size() - 1 - i != i) {
                        place(run.get(run.size() - 1 - i), facing.get(r), thing, left);
                    }
                }
            }
        }
        runs.sort((a, b) -> b.size() - a.size());
        int pairs = cells.length < 12 ? 0 : kind == Kind.HALL ? 2 : 1;
        for (int r = 0; r < runs.size() && pairs > 0; r++) {
            pairs -= banners(runs.get(r), y) ? 1 : 0;
        }
    }

    private int heads(int[] cells, int y) {
        int n = 0;
        for (int c : cells) {
            n += bp.name(bp.get(walk.x(c), y, walk.z(c))).contains("part=head") ? 1 : 0;
        }
        return n;
    }

    /** Donde se duerme o se cura, las camas van antes que los demas muebles: contra la pared, separadas, y solo si por ella nadie pierde el paso. */
    private void beds(int[] cells, int y, Kind kind) {
        int want = kind == Kind.BEDROOM ? Math.max(1, Math.min(6, cells.length / 16)) : kind == Kind.INFIRMARY ? Math.max(2, Math.min(6, cells.length / 14)) : kind == Kind.HOME ? 1 : 0;
        want -= want > 0 ? heads(cells, y) : 0;
        String cloth = (kind == Kind.INFIRMARY ? "white" : style.color()) + "_bed[facing=";
        List<int[]> made = new ArrayList<>();
        for (int c : cells) {
            int x = walk.x(c);
            int z = walk.z(c);
            for (int d = 0; d < 4 && made.size() < want && made.stream().allMatch(m -> Math.abs(m[0] - x) + Math.abs(m[1] - z) > 2); d++) {
                int foot = step(c, d + 2 & 3);
                if (foot < 0 || !solid(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) || !isBare(c) || !isBare(foot)) {
                    continue;
                }
                String bed = cloth + Blueprint.DIRS[d] + ",part=";
                if (attempt(cells, () -> {
                    put(x, y, z, bed + "head]");
                    put(walk.x(foot), y, walk.z(foot), bed + "foot]");
                })) {
                    made.add(new int[] {x, z});
                    bp.redone.add(new int[] {x, y, z, x, y, z});
                    bp.redone.add(new int[] {walk.x(foot), y, walk.z(foot), walk.x(foot), y, walk.z(foot)});
                }
            }
        }
    }

    private boolean isBare(int c) {
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        return bp.get(x, y, z) <= Blueprint.AIR && bp.get(x, y + 1, z) <= Blueprint.AIR && pass(x, y, z) && !busy(c);
    }

    /** Un par de estandartes en esa pared, colgados arriba y uno a cada lado del medio; si es angosta, uno solo en el medio. */
    private boolean banners(List<Integer> run, int y) {
        int n = run.size();
        int best = -1;
        for (int i = 0; i * 2 < n; i++) {
            if ((n >= 5 ? i * 2 != n - 2 : n == 3 && i == 1) && hook(run.get(i), y) >= 0 && hook(run.get(n - 1 - i), y) >= 0 && (best < 0 || Math.abs(i * 4 - n) < Math.abs(best * 4 - n))) {
                best = i;
            }
        }
        if (best < 0) {
            return false;
        }
        for (int c : best * 2 == n - 1 ? List.of(run.get(best)) : List.of(run.get(best), run.get(n - 1 - best))) {
            int d = banners.get(c);
            int at = hook(c, y);
            put(walk.x(c), at, walk.z(c), style.color() + "_wall_banner[facing=" + Blueprint.DIRS[d + 2 & 3] + "]");
            bp.redone.add(new int[] {walk.x(c), at, walk.z(c), walk.x(c), at, walk.z(c)});
        }
        return true;
    }

    /** A que altura cuelga: pegado al techo, o a dos tercios si es muy alto. -1 si ahi no va o no entra por encima de la cabeza. */
    private int hook(int c, int y) {
        if (!banners.containsKey(c)) {
            return -1;
        }
        int x = walk.x(c);
        int z = walk.z(c);
        int d = banners.get(c);
        int h = height(x, y, z);
        for (int at = y + (h <= 6 ? h - 1 : Math.max(5, h * 2 / 3)); at >= y + 2; at--) {
            // la tela tapa tambien el bloque de abajo
            if (bp.get(x, at, z) <= Blueprint.AIR && bp.get(x, at - 1, z) <= Blueprint.AIR && solid(x + Blueprint.dx(d), at - 1, z + Blueprint.dz(d))) {
                return at;
            }
        }
        return -1;
    }

    private int step(int c, int d) {
        int x = walk.x(c) + Blueprint.dx(d);
        int z = walk.z(c) + Blueprint.dz(d);
        return bp.inside(x, z) ? walk.cell(x, walk.y(c), z) : -1;
    }

    private boolean part(Set<Integer> room, Set<Integer> seen, int c, int d) {
        return c >= 0 && room.contains(c) && !seen.contains(c) && solid(walk.x(c) + Blueprint.dx(d), walk.y(c), walk.z(c) + Blueprint.dz(d));
    }

    /** La pieza principal, en el medio de la pared mas larga: cama con dosel, hogar o mostrador de pociones. */
    private void focal(List<Integer> run, int d, int y, Kind kind) {
        boolean bed = kind == Kind.SUITE;
        boolean fire = kind == Kind.SALON || kind == Kind.BANQUET || kind == Kind.HOME || kind == Kind.KITCHEN || kind == Kind.LIBRARY;
        int wide = bed ? 4 : 3;
        int deep = bed ? 3 : 1;
        if (!bed && !fire && kind != Kind.INFIRMARY) {
            return;
        }
        int in = d + 2 & 3;
        int start = (run.size() - wide) / 2;
        for (int off : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            int s = start + off;
            boolean ok = s >= 0 && s + wide <= run.size();
            for (int a = 0; ok && a < wide; a++) {
                int c = run.get(s + a);
                for (int b = 0; ok && b <= deep; b++) {
                    ok = c >= 0 && pass(walk.x(c), y, walk.z(c)) && height(walk.x(c), y, walk.z(c)) >= 3 && (b == deep || !busy(c));
                    c = ok ? step(c, in) : c;
                }
            }
            if (!ok) {
                continue;
            }
            String wallward = Blueprint.DIRS[d];
            String inward = Blueprint.DIRS[in];
            for (int a = 0; a < wide; a++) {
                int c = run.get(s + a);
                int x = walk.x(c);
                int z = walk.z(c);
                boolean end = a == 0 || a == wide - 1;
                if (bed) {
                    for (int b = 0; b < deep; b++) {
                        int bx = x + Blueprint.dx(in) * b;
                        int bz = z + Blueprint.dz(in) * b;
                        if (end && b != 1) {
                            put(bx, y, bz, style.wood() + "_fence");
                            put(bx, y + 1, bz, style.wood() + "_fence");
                        } else if (!end && b < 2) {
                            put(bx, y, bz, style.color() + "_bed[facing=" + wallward + ",part=" + (b == 0 ? "head]" : "foot]"));
                        }
                        put(bx, y + 2, bz, end || b == 2 ? style.accent() + "_wool" : style.color() + "_wool");
                    }
                } else if (fire) {
                    String brick = style.hearth() + "s";
                    put(x, y, z, end ? brick : "campfire[facing=" + inward + ",lit=true]");
                    if (end) {
                        put(x, y + 1, z, brick);
                    }
                    put(x, y + 2, z, end ? style.hearth() + "_stairs[facing=" + wallward + ",half=top]" : brick);
                } else {
                    put(x, y, z, end ? "water_cauldron[level=3]" : style.wood() + "_planks");
                    if (!end) {
                        put(x, y + 1, z, "brewing_stand");
                    }
                    put(x, y + 2, z, style.wood() + "_slab[type=top]");
                }
            }
            return;
        }
    }

    /** left: camas y armaduras que todavia pueden ir. */
    private void place(int c, int d, String thing, int[] left) {
        if (!usable(c)) {
            return;
        }
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        String wallward = Blueprint.DIRS[d];
        String inward = Blueprint.DIRS[d + 2 & 3];
        int foot = step(c, d + 2 & 3);
        switch (thing) {
            case "bed", "cot" -> {
                if (left[0]-- <= 0 || foot < 0) {
                    return;
                }
                String bed = (thing.equals("cot") ? "white" : style.color()) + "_bed[facing=" + wallward + ",part=";
                put(x, y, z, bed + "head]");
                if (pass(walk.x(foot), y, walk.z(foot)) && usable(foot)) {
                    put(walk.x(foot), y, walk.z(foot), bed + "foot]");
                } else {
                    put(x, y, z, "air");
                    left[0]++;
                }
            }
            case "stand" -> {
                if (left[1]-- > 0) {
                    bp.stands.add(new Blueprint.Stand(x, y, z, d + 2 & 3));
                    reserved.add(c);
                    walk.kinds[c] = Walk.THING;
                }
            }
            case "shelf" -> {
                put(x, y, z, "bookshelf");
                put(x, y + 1, z, "bookshelf");
            }
            case "wardrobe" -> {
                put(x, y, z, "stripped_" + style.wood() + (style.wood().equals("crimson") ? "_stem" : "_log") + "[axis=y]");
                put(x, y + 1, z, style.wood() + "_slab[type=bottom]");
            }
            case "stack" -> {
                put(x, y, z, "barrel[facing=" + inward + "]");
                put(x, y + 1, z, "barrel[facing=up]");
            }
            case "chiseled" -> {
                put(x, y, z, "chiseled_bookshelf[facing=" + inward + "]");
                put(x, y + 1, z, "lantern[hanging=false]");
            }
            case "plant", "herbs" -> {
                put(x, y, z, thing.equals("herbs") ? "smooth_stone" : style.wood() + "_slab[type=top]");
                put(x, y + 1, z, thing.equals("herbs") ? "potted_red_mushroom|potted_azure_bluet|potted_fern" : "potted_fern|potted_red_tulip|potted_cornflower|potted_allium");
            }
            case "banner" -> banners.put(c, d);
            case "candles" -> {
                put(x, y, z, style.wood() + "_slab[type=top]");
                put(x, y + 1, z, style.accent() + "_candle[candles=4,lit=true]");
            }
            case "pot" -> put(x, y, z, "decorated_pot[facing=" + inward + "]");
            default -> put(x, y, z, thing.replace("@", inward));
        }
    }

    // ------------------------------------------------------------------ gente

    private void people(int[] cells, int y, Kind kind) {
        List<Blueprint.Job> jobs = new ArrayList<>();
        switch (kind) {
            case GUARD -> jobs.addAll(List.of(Blueprint.Job.GUARD, Blueprint.Job.GUARD));
            case ARMORY -> jobs.add(Blueprint.Job.GUARD);
            case INFIRMARY -> jobs.addAll(List.of(Blueprint.Job.HEALER, Blueprint.Job.HEALER));
            case MEETING, BANQUET -> jobs.addAll(List.of(Blueprint.Job.GUARD, Blueprint.Job.CITIZEN, Blueprint.Job.CITIZEN));
            case SUITE, SALON, LIBRARY, KITCHEN, HOME, ORATORY -> jobs.add(Blueprint.Job.CITIZEN);
            case STORE -> jobs.add(Blueprint.Job.BUILDER);
            default -> {
            }
        }
        for (int tries = 0; tries < 60 && !jobs.isEmpty(); tries++) {
            int c = cells[rnd.nextInt(cells.length)];
            if (walk.at(walk.x(c), y, walk.z(c)) != Walk.WATER && pass(walk.x(c), y, walk.z(c)) && reserved.add(c)) {
                bp.people.add(new Blueprint.Spot(walk.x(c), y, walk.z(c), jobs.remove(0)));
            }
        }
    }

    // ------------------------------------------------------------------ cofres privados

    /**
     * Los secretos, en las salas mas metidas de las estructuras mas grandes y centrales, con dos centinelas cada uno. Despues los prohibidos, uno por
     * sala y primero en las de la gente importante; y los que ya habian puesto los edificios tambien, menos unos pocos cerca de la calle.
     */
    private void coffers(List<Room> rooms, int size) {
        int secrets = 0;
        List<int[]> taken = new ArrayList<>();
        for (Room room : rooms.stream().sorted(Comparator.comparingDouble(this::openness)).toList()) {
            int[] at = secrets == SECRETS[size] || taken.stream().anyMatch(t -> Math.hypot(t[0] - walk.x(room.cells()[0]), t[1] - walk.z(room.cells()[0])) < 14) ? null
                    : coffer(room.cells(), true);
            if (at != null) {
                secrets++;
                taken.add(at);
                sentries(room.cells(), at);
            }
        }
        Collections.shuffle(rooms, rnd);
        rooms.sort((a, b) -> a.kind().compareTo(b.kind()));
        int left = MOST_COFFERS[size];
        for (Room room : rooms) {
            if (left > (room.kind() == Kind.GALLERY || room.kind() == Kind.HOME ? MOST_COFFERS[size] - LEAST_COFFERS[size] : 0) && coffer(room.cells(), false) != null) {
                left--;
            }
        }
        List<int[]> open = new ArrayList<>();
        Set<Integer> wards = new HashSet<>();
        rooms.stream().filter(r -> r.kind() == Kind.INFIRMARY).forEach(r -> wards.addAll(set(r.cells())));
        for (int y = bp.minY; y <= bp.maxY; y++) {
            for (int x = -bp.radius; x <= bp.radius; x++) {
                for (int z = -bp.radius; z <= bp.radius; z++) {
                    String name = bp.name(bp.get(x, y, z));
                    if (name.startsWith("chest[")) {
                        open.add(new int[] {x, y, z});
                    } else if (name.startsWith("barrel")) {
                        bp.barrels++;
                    } else if (name.contains("_bed[") && name.contains("part=head")) {
                        (wards.contains(walk.cell(x, y, z)) ? bp.cots : bp.beds).add(new int[] {x, y, z});
                    }
                }
            }
        }
        // libres quedan los de las casas de planta baja
        open.sort(Comparator.comparingInt(c -> Math.abs(c[1] - 1) * 40 + (bp.wing(c[0], c[1], c[2]) == null ? 0 : 200) - (int) Math.hypot(c[0], c[2])));
        for (int[] c : open.subList(Math.min(FREE[size], open.size()), open.size())) {
            String name = bp.name(bp.get(c[0], c[1], c[2]));
            put(c[0], c[1], c[2], "tcorigenes:private_chest[" + name.replaceAll(".*(facing=[a-z]+).*", "$1") + ",secret=false]");
        }
    }

    /**
     * Las ballestas pesadas con su ballestero atras: en troneras de las torres y en lugares altos y al descubierto que miren para afuera, separadas entre si.
     * El material lo pone KingdomPiece.
     */
    private void batteries(int size) {
        List<int[]> spots = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();
        for (Blueprint.Spot s : bp.people) {
            for (int d = 0; s.archer() && d < 4; d++) {
                int wx = s.x() + Blueprint.dx(d);
                int wz = s.z() + Blueprint.dz(d);
                if (walk.at(wx, s.y(), wz) == Walk.LOW && walk.at(wx, s.y() + 1, wz) == Walk.AIR && pass(s.x() - Blueprint.dx(d), s.y(), s.z() - Blueprint.dz(d))) {
                    spots.add(new int[] {s.x(), s.y(), s.z(), d, 40 + s.y() + rnd.nextInt(16)});
                }
            }
        }
        for (int c = walk.area * Math.max(1, 4 - bp.minY); c < walk.cells; c++) {
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            if (walk.zone[c] != walk.street || Math.hypot(x, z) < bp.radius * 0.3 && bp.hubX == 0 || !pass(x, y, z) || reserved.contains(c)) {
                continue;
            }
            int outX = x - bp.hubX;
            int outZ = z - bp.hubZ;
            for (int d = 0; d < 4; d++) {
                if ((outX * Blueprint.dx(d) + outZ * Blueprint.dz(d)) > Math.hypot(outX, outZ) * 0.5 && commands(x, y, z, d, 5)) {
                    spots.add(new int[] {x, y, z, d, Math.min(24, y) + rnd.nextInt(16) + (bp.top(x, z) < y ? 10 : 0) - (commands(x, y, z, d, 7) ? 0 : 30)});
                }
            }
        }
        spots.sort((a, b) -> b[4] - a[4]);
        List<int[]> made = new ArrayList<>();
        for (int apart = 14; apart >= 8; apart -= 6) { // primero bien repartidas; si no alcanza, mas juntas
            for (int[] s : spots) {
                double least = apart;
                if (made.size() < GUNS[size] && made.stream().noneMatch(m -> Math.hypot(m[0] - s[0], m[2] - s[2]) < least) && battery(s)) {
                    made.add(s);
                }
            }
        }
    }

    /** Un borde alto: de frente nada mas que un parapeto, y del otro lado una buena caida. Atras hay lugar para pararse. */
    private boolean commands(int x, int y, int z, int d, int clear) {
        int dx = Blueprint.dx(d);
        int dz = Blueprint.dz(d);
        byte edge = walk.at(x + dx, y, z + dz);
        if (!pass(x - dx, y, z - dz) || walk.at(x + dx, y + 1, z + dz) != Walk.AIR || edge == Walk.DOOR || edge == Walk.LADDER || edge == Walk.STAIR || pass(x + dx, y, z + dz)) {
            return false;
        }
        for (int i = 2; i <= clear; i++) {
            for (int dy = i >= 3 && i < clear - 1 ? 4 - clear : 0; dy <= 1; dy++) {
                if (walk.at(x + dx * i, y + dy, z + dz * i) != Walk.AIR) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean battery(int[] s) {
        int dx = Blueprint.dx(s[3]);
        int dz = Blueprint.dz(s[3]);
        List<Integer> around = new ArrayList<>();
        for (int x = s[0] - 3; x <= s[0] + 3; x++) {
            for (int z = s[2] - 3; z <= s[2] + 3; z++) {
                if (bp.inside(x, z) && pass(x, s[1], z)) {
                    around.add(walk.cell(x, s[1], z));
                }
            }
        }
        if (!attempt(around.stream().mapToInt(i -> i).toArray(), () -> {
            put(s[0], s[1], s[2], "tcorigenes:heavy_crossbow_wood[facing=" + Blueprint.DIRS[s[3]] + "]");
            put(s[0] + dx, s[1], s[2] + dz, Blueprint.AIR); // sin el antepecho apunta mas abajo, y por ahi no se cae nadie: la ballesta tapa el hueco
        })) {
            return false;
        }
        // el que estaba en la tronera pasa a manejarla
        bp.people.removeIf(p -> p.y() == s[1] && (p.x() == s[0] && p.z() == s[2] || p.x() == s[0] - dx && p.z() == s[2] - dz));
        bp.people.add(new Blueprint.Spot(s[0] - dx, s[1], s[2] - dz, Blueprint.Job.GUNNER));
        reserved.add(walk.cell(s[0] - dx, s[1], s[2] - dz));
        return true;
    }

    /** Cuanto menos, mejor escondite: adentro de un macizo o del palacio, cerca del centro, en una sala chica y lejos de la planta baja. */
    private double openness(Room room) {
        int c = room.cells()[0];
        Blueprint.Wing wing = wing(room.cells());
        return Math.hypot(walk.x(c), walk.z(c)) * 140 / bp.radius - (bp.carved.get(c) ? 45 : 0) - (wing == Blueprint.Wing.ROYAL ? 45 : wing == Blueprint.Wing.SACRED ? 30 : wing == null ? 0 : 15)
                - Math.min(24, Math.abs(walk.y(c) - 1) * 1.5) + room.cells().length * 0.15 + (room.kind() == Kind.HOME ? 60 : 0);
    }

    private void sentries(int[] cells, int[] chest) {
        int left = 2;
        for (int tries = 0; tries < 60 && left > 0; tries++) {
            int c = cells[rnd.nextInt(cells.length)];
            if (Math.hypot(walk.x(c) - chest[0], walk.z(c) - chest[1]) < 8 + tries / 10 && walk.at(walk.x(c), walk.y(c), walk.z(c)) != Walk.WATER && pass(walk.x(c), walk.y(c), walk.z(c)) && reserved.add(c)) {
                bp.people.add(new Blueprint.Spot(walk.x(c), walk.y(c), walk.z(c), Blueprint.Job.SENTRY));
                left--;
            }
        }
    }

    /** Donde lo puso, o null si no entra. */
    private int[] coffer(int[] cells, boolean secret) {
        List<Integer> order = new ArrayList<>();
        for (int c : cells) {
            order.add(c);
        }
        Collections.shuffle(order, rnd);
        for (int c : order) {
            int d = back(c);
            int x = walk.x(c);
            int z = walk.z(c);
            if (d >= 0 && usable(c) && pass(x + Blueprint.dx(d + 2 & 3), walk.y(c), z + Blueprint.dz(d + 2 & 3))) {
                put(x, walk.y(c), z, "tcorigenes:private_chest[facing=" + Blueprint.DIRS[d + 2 & 3] + ",secret=" + secret + "]");
                return new int[] {x, z};
            }
        }
        return null;
    }
}
