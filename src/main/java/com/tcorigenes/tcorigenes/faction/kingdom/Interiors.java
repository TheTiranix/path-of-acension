// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Llena los interiores grandes y vacios de una ciudad ya armada: los parte con paredes y puertas, y hace de cada parte una sala de reuniones, una de
 * oratoria, una armeria, un cuarto de guardias o un dormitorio. Tambien reparte los cofres privados. Trabaja sobre celdas caminables, asi que sirve
 * para cualquier forma de edificio, y nunca tapa el paso: solo ocupa una celda si las de alrededor siguen conectadas sin ella.
 */
final class Interiors {
    /** Materiales y color de un reino. */
    record Style(String wood, String wall, String color) {
    }

    private enum Kind { BEDROOM, ARMORY, MEETING, ORATORY, GUARD }

    private record Room(int[] cells, Kind kind) {
    }

    private static final int[] MOST_COFFERS = {2, 5, 9};
    private static final int[] LEAST_COFFERS = {1, 3, 5};
    private static final int MOST_STANDS = 26;
    /** Un interior mas alto que esto es un salon de ceremonias: no se divide. */
    private static final int TALLEST = 7;

    private final Blueprint bp;
    private final Walk walk;
    private final Random rnd;
    private final Style style;
    private final Set<Integer> reserved = new HashSet<>();
    private int big;
    private int small;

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
        big = rnd.nextInt(5);
        small = rnd.nextInt(5);
    }

    static void furnish(Blueprint bp, Walk walk, Random rnd, Style style, int size) {
        Interiors in = new Interiors(bp, walk, rnd, style);
        List<Room> rooms = new ArrayList<>();
        List<int[]> spare = new ArrayList<>();
        for (int[] region : in.regions()) {
            for (int[] part : in.split(region)) {
                Kind kind = in.dress(part);
                if (kind != null) {
                    rooms.add(new Room(part, kind));
                } else if (part.length >= 9) {
                    spare.add(part);
                }
            }
        }
        in.coffers(rooms, spare, size);
    }

    // ------------------------------------------------------------------ que hay

    /** Piso liso, bajo techo y entre paredes. */
    private boolean inside(int x, int y, int z) {
        byte kind = walk.at(x, y, z);
        if (kind != Walk.AIR && kind != Walk.PASS || walk.feet(x, y, z) != (y - bp.minY) * 2 || walk.zone[walk.cell(x, y, z)] != walk.street) {
            return false;
        }
        return height(x, y, z) < 16 && walk.indoors(x, y, z);
    }

    private int height(int x, int y, int z) {
        int h = 0;
        while (h < 16 && Walk.open(walk.at(x, y + h, z))) {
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

    private void put(int x, int y, int z, String state) {
        short id = bp.pick(bp.mix(state), x, y, z);
        bp.set(x, y, z, id);
        walk.kinds[walk.cell(x, y, z)] = Walk.kind(bp, id);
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
            if (on.length < 3 || before < 30 || cells.length - before - on.length < 30 || Arrays.stream(on).anyMatch(c -> busy(c) || height(walk.x(c), y, walk.z(c)) > TALLEST * 2)) {
                continue;
            }
            wall(on, y, cutX);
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

    // ------------------------------------------------------------------ amueblar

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
        return walk.at(x, y - 1, z) == Walk.LADDER;
    }

    /** Se camina derecho por ahi. Una silla no cuenta: a una escalera no se entra por atras. */
    private boolean pass(int x, int y, int z) {
        return walk.feet(x, y, z) == (y - bp.minY) * 2;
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

    private Kind dress(int[] cells) {
        int y = walk.y(cells[0]);
        Set<Integer> room = new HashSet<>();
        for (int c : cells) {
            room.add(c);
        }
        int deep = 0;
        int things = 0;
        for (int c : cells) {
            int r = 1;
            while (r < 5 && clear(room, c, r)) {
                r++;
            }
            deep = Math.max(deep, r);
            for (int d = 0; d < 4; d++) {
                byte kind = walk.at(walk.x(c) + Blueprint.dx(d), y, walk.z(c) + Blueprint.dz(d));
                things += kind == Walk.THING || kind == Walk.STAIR || kind == Walk.LOW || kind == Walk.TOP ? 1 : 0;
            }
        }
        boolean corridor = deep <= 2 && cells.length > 28;
        if (cells.length < 18 || corridor || things * 4 > cells.length && cells.length < 80) {
            return null;
        }
        boolean large = cells.length >= 56 && deep >= 3;
        Kind kind = large ? new Kind[] {Kind.MEETING, Kind.ORATORY, Kind.ARMORY, Kind.GUARD, Kind.BEDROOM}[big++ % 5]
                : new Kind[] {Kind.BEDROOM, Kind.GUARD, Kind.ARMORY, Kind.BEDROOM, Kind.MEETING}[small++ % 5];
        if (kind == Kind.ORATORY && !oratory(cells, room, y)) {
            kind = Kind.MEETING;
        }
        if (kind == Kind.MEETING && !meeting(cells, room, y)) {
            kind = Kind.GUARD;
        }
        switch (kind) {
            case ARMORY -> rack(cells, room, y);
            case GUARD -> table(cells, room, y);
            case BEDROOM -> carpet(cells, room, y);
            default -> {
            }
        }
        if (things * 4 <= cells.length) {
            walls(cells, y, kind);
        }
        people(cells, y, kind);
        return kind;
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

    /** El rectangulo libre mas grande con lugar para caminar alrededor: x, z, largo, ancho y 1 si el largo va en z. */
    private int[] middle(int[] cells, Set<Integer> room, int mostL, int mostW, int leastL, int leastW) {
        for (int margin = 2; margin >= 1; margin--) {
            Set<Integer> ok = new HashSet<>();
            for (int c : cells) {
                if (clear(room, c, margin) && !busy(c)) {
                    ok.add(c);
                }
            }
            for (int size = mostL * mostW; size >= leastL * leastW; size--) {
                for (int l = mostL; l >= leastL; l--) {
                    int w = size / l;
                    if (w * l != size || w < leastW || w > mostW) {
                        continue;
                    }
                    for (int turn = 0; turn < 2; turn++) {
                        for (int c : cells) {
                            if (fits(ok, c, turn == 0 ? l : w, turn == 0 ? w : l)) {
                                return new int[] {walk.x(c), walk.z(c), l, w, turn};
                            }
                        }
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
        short id = bp.rotate(bp.pick(bp.mix(state), x, y, z), m[4]);
        bp.set(x, y, z, id);
        walk.kinds[walk.cell(x, y, z)] = Walk.kind(bp, id);
    }

    private void person(int[] m, int a, int y, int b, boolean guard) {
        bp.people.add(new Blueprint.Spot(m[0] + (m[4] == 0 ? a : m[3] - 1 - b), y, m[1] + (m[4] == 0 ? b : a), guard, false));
    }

    private boolean meeting(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 9, 4, 3, 3);
        if (m == null) {
            return false;
        }
        String chair = style.wood() + "_stairs[facing=%s,half=bottom]";
        for (int a = 0; a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                boolean head = a == 0 || a == m[2] - 1;
                boolean side = b == 0 || b == m[3] - 1;
                if (head && side) {
                    continue;
                }
                if (head) {
                    set(m, a, y, b, String.format(chair, a == 0 ? "west" : "east"));
                } else if (side) {
                    set(m, a, y, b, String.format(chair, b == 0 ? "north" : "south"));
                } else {
                    set(m, a, y, b, style.wood() + "_slab[type=top]");
                    set(m, a, y + 1, b, (a + b) % 3 == 1 ? style.color() + "_candle[candles=3,lit=true]" : "air");
                }
            }
        }
        return true;
    }

    private boolean oratory(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 10, 7, 6, 4);
        if (m == null) {
            return false;
        }
        int half = m[3] / 2;
        for (int b = 0; b < m[3]; b++) {
            set(m, 0, y, b, style.wood() + "_planks");
            set(m, 1, y, b, style.wood() + "_planks");
            set(m, 2, y, b, style.wood() + "_stairs[facing=west,half=bottom]");
            for (int a = 4; a < m[2]; a += 2) {
                boolean aisle = b == half || m[3] % 2 == 0 && b == half - 1;
                set(m, a, y, b, aisle ? style.color() + "_carpet" : style.wood() + "_stairs[facing=east,half=bottom]");
            }
        }
        set(m, 1, y + 1, half, "lectern[facing=west]");
        set(m, 0, y + 1, 0, style.color() + "_banner[rotation=12]");
        set(m, 0, y + 1, m[3] - 1, style.color() + "_banner[rotation=12]");
        person(m, 0, y + 1, half, false);
        return true;
    }

    /** Fila de herramientas de armero en el medio. */
    private void rack(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 6, 1, 2, 1);
        if (m == null) {
            return;
        }
        String[] tools = {"anvil[facing=north]", "smithing_table", "grindstone[face=floor,facing=north]", "blast_furnace[facing=south]", "stonecutter[facing=south]", "smithing_table"};
        for (int a = 0; a < m[2]; a++) {
            set(m, a, y, 0, tools[a]);
        }
    }

    /** Mesa chica con bancos y un farol. */
    private void table(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 4, 3, 2, 3);
        if (m == null) {
            return;
        }
        for (int a = 0; a < m[2]; a++) {
            set(m, a, y, 0, style.wood() + "_stairs[facing=north,half=bottom]");
            set(m, a, y, 1, style.wood() + "_slab[type=top]");
            set(m, a, y, 2, style.wood() + "_stairs[facing=south,half=bottom]");
        }
        set(m, 0, y + 1, 1, "lantern[hanging=false]");
    }

    private void carpet(int[] cells, Set<Integer> room, int y) {
        int[] m = middle(cells, room, 6, 4, 3, 2);
        for (int a = 0; m != null && a < m[2]; a++) {
            for (int b = 0; b < m[3]; b++) {
                set(m, a, y, b, style.color() + "_carpet");
            }
        }
    }

    /** La pared de atras de una celda (para apoyar algo), o -1. */
    private int back(int c) {
        int from = rnd.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int d = from + i & 3;
            int x = walk.x(c) + Blueprint.dx(d);
            int z = walk.z(c) + Blueprint.dz(d);
            if (walk.at(x, walk.y(c), z) == Walk.FULL && walk.at(x, walk.y(c) + 1, z) == Walk.FULL && !bp.name(bp.get(x, walk.y(c), z)).equals("barrel[facing=up]")) {
                return d;
            }
        }
        return -1;
    }

    private boolean usable(int c) {
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        return bp.get(x, y, z) <= Blueprint.AIR && bp.get(x, y + 1, z) <= Blueprint.AIR && !busy(c) && spareable(x, y, z);
    }

    private void walls(int[] cells, int y, Kind kind) {
        List<Integer> free = new ArrayList<>();
        for (int c : cells) {
            if (back(c) >= 0) {
                free.add(c);
            }
        }
        Collections.shuffle(free, rnd);
        int beds = kind == Kind.BEDROOM ? Math.max(1, Math.min(6, cells.length / 22)) : kind == Kind.GUARD ? Math.max(1, Math.min(6, cells.length / 18)) : 0;
        int stands = kind == Kind.ARMORY ? Math.max(2, Math.min(6, cells.length / 12)) : kind == Kind.GUARD ? 1 : 0;
        int room = free.size() * 6 / 10;
        String[] things = switch (kind) {
            case BEDROOM -> new String[] {"shelf", "barrel[facing=up]", "decorated_pot[facing=@]", "potted_fern", "shelf"};
            case GUARD -> new String[] {"barrel[facing=up]", "fletching_table", "stack", "cauldron", "smoker[facing=@]", "crafting_table"};
            case ARMORY -> new String[] {"target", "stack", "barrel[facing=up]", "fletching_table", "chiseled", "stack"};
            case MEETING -> new String[] {"shelf", "cartography_table", "shelf", "decorated_pot[facing=@]", "lectern[facing=@]", "banner"};
            case ORATORY -> new String[] {"shelf", "candles", "decorated_pot[facing=@]", "banner", "candles"};
        };
        int n = rnd.nextInt(things.length);
        for (int c : free) {
            int d = back(c);
            if (room <= 0 || d < 0 || !usable(c)) {
                continue;
            }
            int x = walk.x(c);
            int z = walk.z(c);
            String wallward = Blueprint.DIRS[d];
            String inward = Blueprint.DIRS[d + 2 & 3];
            int fx = x + Blueprint.dx(d + 2 & 3);
            int fz = z + Blueprint.dz(d + 2 & 3);
            if (beds > 0) {
                // la cabecera contra la pared
                put(x, y, z, style.color() + "_bed[facing=" + wallward + ",part=head]");
                if (bp.inside(fx, fz) && pass(fx, y, fz) && usable(walk.cell(fx, y, fz))) {
                    put(fx, y, fz, style.color() + "_bed[facing=" + wallward + ",part=foot]");
                    beds--;
                    room--;
                } else {
                    put(x, y, z, "air");
                }
                continue;
            }
            room--;
            if (stands > 0 && bp.stands.size() < MOST_STANDS) {
                bp.stands.add(new Blueprint.Stand(x, y, z, d + 2 & 3));
                reserved.add(c);
                walk.kinds[c] = Walk.THING;
                stands--;
                continue;
            }
            switch (things[n++ % things.length]) {
                case "shelf" -> {
                    put(x, y, z, "bookshelf");
                    put(x, y + 1, z, "bookshelf");
                }
                case "stack" -> {
                    put(x, y, z, "barrel[facing=" + inward + "]");
                    put(x, y + 1, z, "barrel[facing=up]");
                }
                case "chiseled" -> {
                    put(x, y, z, "chiseled_bookshelf[facing=" + inward + "]");
                    put(x, y + 1, z, "lantern[hanging=false]");
                }
                case "banner" -> put(x, y, z, style.color() + "_banner[rotation=" + (d + 2 & 3) * 4 + "]");
                case "candles" -> {
                    put(x, y, z, style.wood() + "_planks");
                    put(x, y + 1, z, style.color() + "_candle[candles=4,lit=true]");
                }
                default -> put(x, y, z, things[(n - 1) % things.length].replace("@", inward));
            }
        }
    }

    private void people(int[] cells, int y, Kind kind) {
        int guards = kind == Kind.GUARD ? 2 : kind == Kind.ARMORY || kind == Kind.MEETING ? 1 : 0;
        int others = kind == Kind.MEETING || kind == Kind.ORATORY ? 2 : kind == Kind.BEDROOM ? rnd.nextInt(2) : 0;
        for (int tries = 0; tries < 60 && guards + others > 0; tries++) {
            int c = cells[rnd.nextInt(cells.length)];
            if (walk.feet(walk.x(c), y, walk.z(c)) == (y - bp.minY) * 2 && reserved.add(c)) {
                bp.people.add(new Blueprint.Spot(walk.x(c), y, walk.z(c), guards > 0, false));
                if (guards > 0) {
                    guards--;
                } else {
                    others--;
                }
            }
        }
    }

    // ------------------------------------------------------------------ cofres privados

    /** Uno por sala, primero en los dormitorios; si no hay salas, en las casas. */
    private void coffers(List<Room> rooms, List<int[]> spare, int size) {
        Collections.shuffle(rooms, rnd);
        rooms.sort((a, b) -> a.kind().compareTo(b.kind()));
        int left = MOST_COFFERS[size];
        for (Room room : rooms) {
            left -= left > 0 && coffer(room.cells()) ? 1 : 0;
        }
        int missing = LEAST_COFFERS[size] - (MOST_COFFERS[size] - left);
        Collections.shuffle(spare, rnd);
        for (int[] cells : spare) {
            missing -= missing > 0 && coffer(cells) ? 1 : 0;
        }
    }

    private boolean coffer(int[] cells) {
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
                put(x, walk.y(c), z, "tcorigenes:private_chest[facing=" + Blueprint.DIRS[d + 2 & 3] + "]");
                return true;
            }
        }
        return false;
    }
}
