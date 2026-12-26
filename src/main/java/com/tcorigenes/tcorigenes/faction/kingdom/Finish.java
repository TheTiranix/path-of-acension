// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Repaso final de una ciudad ya dibujada, igual para las nueve: cuelga o apoya lo que quedo flotando y abre camino (escalon, puerta o escalera de
 * mano) a los cuartos a los que no se llega caminando. Lo que se considera "llegar" esta en Walk. tools/kingdom_preview/audit.sh cuenta lo que queda.
 * De paso cuelga faroles en los cuartos oscuros y agrega losas de remate en ventanas, cumbreras y bordes de azotea.
 */
final class Finish {
    private static final Set<String> STAIRS = Set.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped",
            "stone", "cobblestone", "mossy_cobblestone", "stone_brick", "mossy_stone_brick", "granite", "diorite", "andesite", "polished_granite", "polished_diorite",
            "polished_andesite", "cobbled_deepslate", "polished_deepslate", "deepslate_brick", "deepslate_tile", "brick", "mud_brick", "sandstone",
            "smooth_sandstone", "red_sandstone", "smooth_red_sandstone", "prismarine", "prismarine_brick", "dark_prismarine", "nether_brick", "red_nether_brick",
            "blackstone", "polished_blackstone", "polished_blackstone_brick", "end_stone_brick", "purpur", "quartz", "smooth_quartz", "waxed_cut_copper",
            "waxed_oxidized_cut_copper", "waxed_weathered_cut_copper");
    /** Bloques sin escalera propia y la que mas se les parece. */
    private static final Map<String, String> ALIKE = Map.ofEntries(Map.entry("cut_sandstone", "sandstone"), Map.entry("chiseled_sandstone", "sandstone"),
            Map.entry("cut_red_sandstone", "red_sandstone"), Map.entry("chiseled_red_sandstone", "red_sandstone"), Map.entry("calcite", "smooth_quartz"),
            Map.entry("quartz_block", "quartz"), Map.entry("quartz_bricks", "quartz"), Map.entry("quartz_pillar", "quartz"), Map.entry("chiseled_quartz_block", "quartz"),
            Map.entry("white_concrete", "smooth_quartz"), Map.entry("smooth_stone", "stone"), Map.entry("packed_mud", "mud_brick"), Map.entry("smooth_basalt", "polished_blackstone"),
            Map.entry("polished_basalt", "polished_blackstone"), Map.entry("gravel", "cobblestone"), Map.entry("dirt_path", "spruce"), Map.entry("coarse_dirt", "spruce"),
            Map.entry("purpur_block", "purpur"), Map.entry("moss_block", "mossy_cobblestone"), Map.entry("terracotta", "brick"), Map.entry("orange_terracotta", "brick"));
    private static final Set<String> WALLS = Set.of("cobblestone", "mossy_cobblestone", "stone_brick", "mossy_stone_brick", "granite", "diorite", "andesite", "cobbled_deepslate",
            "polished_deepslate", "deepslate_brick", "deepslate_tile", "brick", "mud_brick", "sandstone", "red_sandstone", "prismarine", "nether_brick", "red_nether_brick",
            "blackstone", "polished_blackstone", "polished_blackstone_brick", "end_stone_brick");
    private static final Set<String> WOODS = Set.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped");
    private static final int[] SIDES = {0, 1, 2, 3};
    /** Hasta donde cuelga una cadena y hasta donde baja un poste. */
    private static final int CHAIN = 14, POST = 7;
    /** Lo mas caro que puede salir abrirle camino a un cuarto. */
    private static final int BUDGET = 60;

    private final Blueprint bp;
    private final String wood;
    private final String pane;
    private Walk walk;
    private int[] parent;
    /** Celdas donde se para alguien. */
    private final Set<Integer> people = new HashSet<>();

    private Finish(Blueprint bp, String wood, Interiors.Style style) {
        this.bp = bp;
        this.wood = wood;
        this.pane = style.pane();
        support();
        look();
        Hollow.carve(bp, walk, style.floor());
        // mas de una vez: la salida de un cuarto puede quedar tapada por lo que se agrego para otro
        for (int pass = 0; pass < 4; pass++) {
            look();
            if (!rooms()) {
                break;
            }
        }
        for (int pass = 0; pass < 3; pass++) {
            look();
            if (!terraces()) {
                break;
            }
        }
        Flights.build(this, bp, walk);
        pieces(FACES, this::prune); // lo que se vacio pudo dejar algo tocando solo por una arista
        pieces(FACES, this::bridge);
        look();
        windows();
    }

    private String log() {
        return wood + (wood.equals("crimson") ? "_stem" : "_log");
    }

    String wood() {
        return wood;
    }

    private void look() {
        walk = walk == null ? new Walk(bp) : new Walk(walk);
        people.clear();
        for (Blueprint.Spot s : bp.people) {
            people.add(walk.cell(s.x(), s.y(), s.z()));
        }
        parent = new int[walk.zones + 1];
        Arrays.setAll(parent, i -> i);
    }

    /** wood: madera de las puertas y los postes que haya que agregar; lantern: el farol de la ciudad. */
    static void apply(Blueprint bp, String wood, String lantern, Interiors.Style style, Random rnd, int size) {
        Finish f = new Finish(bp, wood, style);
        Interiors.furnish(bp, f.walk, rnd, style, size);
        f.adorn();
        f.lightRooms(lantern);
        while (f.dropLooseDoor()) {
            // sacar una hoja puede dejar suelta a la de al lado
        }
        f.settle();
    }

    /** Una puerta que de un costado no se apoya en nada queda flotando en medio del paso: se saca y el paso queda abierto. */
    private boolean dropLooseDoor() {
        boolean any = false;
        for (int c = 0; c < walk.kinds.length; c++) {
            if (walk.kinds[c] != Walk.DOOR) {
                continue;
            }
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            String door = bp.name(bp.get(x, y, z));
            if (!door.contains("_door[") || !door.contains("half=lower")) {
                continue;
            }
            int dx = door.contains("facing=north") || door.contains("facing=south") ? 1 : 0;
            if (isGap(x - dx, y, z - 1 + dx) || isGap(x + dx, y, z + 1 - dx)) {
                put(x, y, z, "air");
                put(x, y + 1, z, "air");
                bp.redone.add(new int[] {x, y, z, x, y + 1, z});
                any = true;
            }
        }
        return any;
    }

    private boolean isGap(int x, int y, int z) {
        byte kind = walk.at(x, y, z);
        return Walk.open(kind) && kind != Walk.DOOR;
    }

    /** El que quedo adentro de un adorno, en el aire o sobre una tapa pasa al lugar libre mas cercano; si no hay, no va nadie. */
    private void settle() {
        List<Blueprint.Spot> all = new ArrayList<>(bp.people);
        bp.people.clear();
        Set<Integer> used = new HashSet<>();
        for (Blueprint.Spot s : all) {
            Blueprint.Spot best = null;
            int least = Integer.MAX_VALUE;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        int far = Math.abs(dx) + Math.abs(dz) + Math.abs(dy) * 3;
                        int x = s.x() + dx;
                        int y = s.y() + dy;
                        int z = s.z() + dz;
                        if (far < least && (far == 0 || !s.archer()) && bp.inside(x, z) && walk.feet(x, y, z) == (y - bp.minY) * 2 && Walk.solid(walk.at(x, y - 1, z)) && !used.contains(walk.cell(x, y, z))) {
                            least = far;
                            best = new Blueprint.Spot(x, y, z, s.job());
                        }
                    }
                }
            }
            if (best != null) {
                used.add(walk.cell(best.x(), best.y(), best.z()));
                bp.people.add(best);
            }
        }
    }

    // ------------------------------------------------------------------ losas de remate

    private boolean near(int x, int y, int z, int r, byte kind) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (walk.at(x + dx, y + dy, z + dz) == kind) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean window(String base) {
        return base.endsWith("_pane") || base.equals("iron_bars") || base.endsWith("_fence") || base.endsWith("glass");
    }

    /** Los adornos de afuera; despues saca los que le hayan cortado el paso a alguien. */
    private void adorn() {
        look();
        Walk before = walk;
        Map<Integer, String> under = new HashMap<>();
        short[] old = new short[walk.kinds.length];
        for (int c = 0; c < old.length; c++) {
            old[c] = bp.get(walk.x(c), walk.y(c), walk.z(c));
        }
        trim();
        for (int c = 0; c < old.length; c++) {
            if (old[c] != bp.get(walk.x(c), walk.y(c), walk.z(c))) {
                under.put(c, bp.name(old[c]));
            }
        }
        for (int pass = 0; pass < 4; pass++) {
            look();
            Set<Integer> cut = new HashSet<>();
            for (int c = 0; c < old.length; c++) {
                if (before.zone[c] == before.street && walk.zone[c] != 0 && walk.zone[c] != walk.street) {
                    cut.add(c);
                }
            }
            int reach = 2 + pass;
            under.entrySet().removeIf(e -> {
                int x = walk.x(e.getKey());
                int y = walk.y(e.getKey());
                int z = walk.z(e.getKey());
                for (int i = 0; !cut.isEmpty() && i < (reach * 2 + 1) * (reach * 2 + 1) * 5; i++) {
                    int nx = x + i % (reach * 2 + 1) - reach;
                    int nz = z + i / (reach * 2 + 1) % (reach * 2 + 1) - reach;
                    int ny = y + i / (reach * 2 + 1) / (reach * 2 + 1) - 3;
                    if (bp.inside(nx, nz) && ny >= bp.minY && ny <= bp.maxY && cut.contains(walk.cell(nx, ny, nz))) {
                        put(x, y, z, e.getValue());
                        return true;
                    }
                }
                return false;
            });
            if (cut.isEmpty()) {
                return;
            }
        }
        look();
    }

    /** Alfeizar abajo de cada ventana, tapa sobre las cumbreras y un borde de losa en las azoteas. */
    private void trim() {
        List<int[]> put = new ArrayList<>();
        List<String> what = new ArrayList<>();
        for (int y = 2; y < bp.maxY - 1; y++) {
            for (int x = -bp.radius + 1; x < bp.radius; x++) {
                for (int z = -bp.radius + 1; z < bp.radius; z++) {
                    byte here = walk.at(x, y, z);
                    if (here == Walk.FENCE && window(base(x, y, z)) && walk.at(x, y - 1, z) == Walk.FULL) {
                        for (int d : SIDES) {
                            int ox = x + Blueprint.dx(d);
                            int oz = z + Blueprint.dz(d);
                            boolean inWall = walk.at(x + Blueprint.dx(d + 1 & 3), y, z + Blueprint.dz(d + 1 & 3)) != Walk.AIR
                                    && walk.at(x + Blueprint.dx(d + 3 & 3), y, z + Blueprint.dz(d + 3 & 3)) != Walk.AIR;
                            String sill = stem(base(x, y - 1, z));
                            if (inWall && sill != null && !roof(ox, y - 1, oz) && walk.at(ox, y, oz) == Walk.AIR && walk.at(ox, y - 1, oz) == Walk.AIR
                                    && walk.at(ox, y - 2, oz) == Walk.AIR && walk.at(x - Blueprint.dx(d), y, z - Blueprint.dz(d)) != Walk.FULL) {
                                put.add(new int[] {ox, y - 1, oz});
                                what.add(sill + "_slab[type=top]");
                            }
                        }
                    } else if (here == Walk.FULL && y > 4 && walk.at(x, y + 1, z) == Walk.AIR && walk.at(x, y + 2, z) == Walk.AIR) {
                        String cap = stem(base(x, y, z));
                        if (cap == null) {
                            continue;
                        }
                        boolean ridge = false;
                        int open = 0;
                        for (int d = 0; d < 4; d++) {
                            int ox = x + Blueprint.dx(d);
                            int oz = z + Blueprint.dz(d);
                            ridge |= d < 2 && walk.at(ox, y - 1, oz) == Walk.STAIR && walk.at(x - Blueprint.dx(d), y - 1, z - Blueprint.dz(d)) == Walk.STAIR
                                    && walk.at(ox, y, oz) == Walk.AIR && walk.at(x - Blueprint.dx(d), y, z - Blueprint.dz(d)) == Walk.AIR;
                            boolean drop = true;
                            for (int k = 0; k < 4; k++) {
                                drop &= walk.at(ox, y - k, oz) == Walk.AIR;
                            }
                            open += drop ? 1 : 0;
                        }
                        // azotea: el borde da al vacio, atras hay piso, y no es el paso de una escalera ni de una puerta
                        boolean edge = open > 0 && open < 3 && walk.zone[walk.cell(x, y + 1, z)] != 0 && walk.sizes[walk.zone[walk.cell(x, y + 1, z)]] >= 12
                                && !near(x, y, z, 2, Walk.STAIR) && !near(x, y + 1, z, 2, Walk.DOOR) && !near(x, y, z, 2, Walk.LADDER) && !near(x, y + 1, z, 1, Walk.FENCE)
                                && !near(x, y + 1, z, 1, Walk.FULL);
                        if (ridge || edge) {
                            put.add(new int[] {x, y + 1, z});
                            boolean walked = !ridge && root(walk.zone[walk.cell(x, y + 1, z)]) == root(walk.street);
                            what.add(!walked ? cap + "_slab[type=bottom]" : WALLS.contains(cap) ? cap + "_wall" : WOODS.contains(cap) ? cap + "_fence" : cap + "_slab[type=bottom]");
                        }
                    }
                }
            }
        }
        for (int i = 0; i < put.size(); i++) {
            put(put.get(i)[0], put.get(i)[1], put.get(i)[2], what.get(i));
        }
        put.clear();
        what.clear();
        for (int y = 1; y < bp.maxY - 3; y++) {
            for (int x = -bp.radius + 2; x < bp.radius - 1; x++) {
                for (int z = -bp.radius + 2; z < bp.radius - 1; z++) {
                    byte here = walk.at(x, y, z);
                    if (here == Walk.FENCE && base(x, y, z).equals(pane)) {
                        shutters(x, y, z, put, what);
                    } else if (here == Walk.DOOR && base(x, y, z).endsWith("_door") && bp.name(bp.get(x, y, z)).contains("half=lower")) {
                        awning(x, y, z, put, what);
                    } else if (y > 3 && (here == Walk.FULL || here == Walk.TOP)) {
                        corbel(x, y, z, put, what);
                    }
                }
            }
        }
        for (int i = 0; i < put.size(); i++) {
            if (walk.at(put.get(i)[0], put.get(i)[1], put.get(i)[2]) == Walk.AIR) {
                put(put.get(i)[0], put.get(i)[1], put.get(i)[2], what.get(i));
            }
        }
    }

    /** Ventanas en las paredes largas y ciegas de los cuartos que dan afuera, repartidas desde el medio de cada tramo. */
    private void windows() {
        List<int[]> put = new ArrayList<>();
        for (int c = 0; c < walk.cells; c++) {
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            if (walk.zone[c] != walk.street || y < 1 || walk.kinds[c] != Walk.AIR || !walk.indoors(x, y, z)) {
                continue;
            }
            for (int d : SIDES) {
                if (!blind(x, y, z, d)) {
                    continue;
                }
                int sx = Blueprint.dx(d + 1 & 3);
                int sz = Blueprint.dz(d + 1 & 3);
                int left = 0;
                int right = 0;
                while (left < 16 && blind(x - sx * (left + 1), y, z - sz * (left + 1), d)) {
                    left++;
                }
                while (right < 16 && blind(x + sx * (right + 1), y, z + sz * (right + 1), d)) {
                    right++;
                }
                // de una en los tramos impares y de a dos en los pares: siempre queda una justo en el medio
                int far = Math.abs(left - right);
                boolean here = far % 8 <= (left + right & 1) && Math.min(left, right) >= 1;
                String base = base(x + Blueprint.dx(d), y + 1, z + Blueprint.dz(d));
                if (here && !base.endsWith("_log") && !base.endsWith("_wood") && !base.endsWith("_pillar") && bp.wing(x, y, z) != Blueprint.Wing.MILITARY) {
                    put.add(new int[] {x + Blueprint.dx(d), y + 1, z + Blueprint.dz(d)});
                    if (walk.at(x, y + 3, z) == Walk.AIR && walk.at(x + Blueprint.dx(d), y + 3, z + Blueprint.dz(d)) == Walk.FULL && outside(x + Blueprint.dx(d) * 2, y + 2, z + Blueprint.dz(d) * 2)) {
                        put.add(new int[] {x + Blueprint.dx(d), y + 2, z + Blueprint.dz(d)});
                    }
                }
            }
        }
        for (int[] p : put) {
            put(p[0], p[1], p[2], pane);
        }
    }

    /** Desde ese lugar del piso, hacia d hay una pared de un bloque de grueso y despues el aire libre. */
    private boolean blind(int x, int y, int z, int d) {
        int wx = x + Blueprint.dx(d);
        int wz = z + Blueprint.dz(d);
        if (walk.feet(x, y, z) != (y - bp.minY) * 2 || walk.at(x, y + 1, z) != Walk.AIR || !bp.inside(wx + Blueprint.dx(d), wz + Blueprint.dz(d))) {
            return false;
        }
        for (int k = 0; k < 3; k++) {
            if (walk.at(wx, y + k, wz) != Walk.FULL) {
                return false;
            }
        }
        return outside(wx + Blueprint.dx(d), y + 1, wz + Blueprint.dz(d));
    }

    private boolean outside(int x, int y, int z) {
        return walk.at(x, y, z) == Walk.AIR && !walk.indoors(x, y, z);
    }

    /** Postigos a los dos lados de una ventana de casa y macetas en el alfeizar. */
    private void shutters(int x, int y, int z, List<int[]> put, List<String> what) {
        if (base(x, y - 1, z).equals(pane) || base(x, y + 2, z).equals(pane)) {
            return; // desde la hilera de abajo, y solo en ventanas de hasta dos de alto
        }
        int tall = base(x, y + 1, z).equals(pane) ? 2 : 1;
        for (int d : SIDES) {
            int ax = Blueprint.dx(d + 1 & 3);
            int az = Blueprint.dz(d + 1 & 3);
            if (!outside(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) || walk.at(x - ax, y, z - az) != Walk.FULL) {
                continue; // afuera es hacia d, y esta es la primera de la hilera
            }
            int wide = 1;
            while (wide < 4 && base(x + ax * wide, y, z + az * wide).equals(pane)) {
                wide++;
            }
            if (wide > 3 || walk.at(x + ax * wide, y, z + az * wide) != Walk.FULL) {
                continue;
            }
            boolean free = true;
            for (int i : new int[] {-1, wide}) {
                for (int k = 0; k < tall; k++) {
                    int wx = x + ax * i;
                    int wz = z + az * i;
                    free &= walk.at(wx, y + k, wz) == Walk.FULL && outside(wx + Blueprint.dx(d), y + k, wz + Blueprint.dz(d));
                }
            }
            for (int i : new int[] {-1, wide}) {
                for (int k = 0; free && k < tall; k++) {
                    put.add(new int[] {x + ax * i + Blueprint.dx(d), y + k, z + az * i + Blueprint.dz(d)});
                    what.add(wood + "_trapdoor[facing=" + Blueprint.DIRS[d] + ",half=bottom,open=true]");
                }
            }
            for (int i = 0; i < wide; i++) {
                int px = x + ax * i + Blueprint.dx(d);
                int pz = z + az * i + Blueprint.dz(d);
                if (walk.at(px, y - 1, pz) == Walk.TOP && (i == 0 || i == wide - 1) && Math.floorMod(x * 31 + y * 17 + z * 7, 3) != 0) {
                    put.add(new int[] {px, y, pz});
                    what.add(new String[] {"potted_red_tulip", "potted_dandelion", "potted_cornflower", "potted_azure_bluet"}[Math.floorMod(x + z * 3 + y, 4)]);
                }
            }
        }
    }

    /** Tejadillo con un farol de cada lado sobre las puertas que dan a la calle. */
    private void awning(int x, int y, int z, List<int[]> put, List<String> what) {
        for (int d : SIDES) {
            int ox = x + Blueprint.dx(d);
            int oz = z + Blueprint.dz(d);
            int ax = Blueprint.dx(d + 1 & 3);
            int az = Blueprint.dz(d + 1 & 3);
            boolean free = outside(ox, y, oz) && walk.at(x, y + 2, z) == Walk.FULL;
            for (int i = -1; free && i <= 1; i++) {
                free = walk.at(ox + ax * i, y + 2, oz + az * i) == Walk.AIR && walk.at(ox + ax * i, y + 3, oz + az * i) == Walk.AIR
                        && walk.at(ox + ax * i, y + 1, oz + az * i) == Walk.AIR && walk.at(x + ax * i, y + 2, z + az * i) == Walk.FULL
                        && walk.at(ox + ax * i + Blueprint.dx(d), y + 2, oz + az * i + Blueprint.dz(d)) == Walk.AIR;
            }
            for (int i = -1; free && i <= 1; i++) {
                put.add(new int[] {ox + ax * i, y + 2, oz + az * i});
                what.add(wood + "_stairs[facing=" + Blueprint.DIRS[d + 2 & 3] + ",half=bottom]");
                if (i != 0 && walk.at(x + ax * i, y + 1, z + az * i) == Walk.FULL) {
                    put.add(new int[] {ox + ax * i, y + 1, oz + az * i});
                    what.add("lantern[hanging=true]");
                }
            }
        }
    }

    /** Mensulas: una escalera invertida bajo cada bloque que vuela un paso por afuera de la pared (pisos salientes, coronas de torre). */
    private void corbel(int x, int y, int z, List<int[]> put, List<String> what) {
        if (walk.at(x, y - 1, z) != Walk.AIR || walk.at(x, y - 2, z) != Walk.AIR) {
            return;
        }
        int wall = -1;
        for (int d : SIDES) {
            if (walk.at(x + Blueprint.dx(d), y - 1, z + Blueprint.dz(d)) == Walk.FULL) {
                if (wall >= 0) {
                    return;
                }
                wall = d;
            }
        }
        String kind = wall < 0 ? null : stem(base(x, y, z));
        int bx = wall < 0 ? 0 : x + Blueprint.dx(wall);
        int bz = wall < 0 ? 0 : z + Blueprint.dz(wall);
        if (kind != null && walk.at(bx, y - 2, bz) == Walk.FULL && walk.at(bx, y, bz) == Walk.FULL && walk.at(x - Blueprint.dx(wall), y, z - Blueprint.dz(wall)) == Walk.AIR
                && outside(x, y - 1, z)) {
            put.add(new int[] {x, y - 1, z});
            what.add(kind + "_stairs[facing=" + Blueprint.DIRS[wall] + ",half=top]");
        }
    }

    // ------------------------------------------------------------------ luz

    static int glow(String state) {
        String base = Blueprint.base(state);
        if (state.contains("lit=false")) {
            return 0;
        }
        if (base.startsWith("soul_")) {
            return base.equals("soul_lantern") || base.contains("torch") || base.equals("soul_campfire") || base.equals("soul_fire") ? 10 : 0;
        }
        return base.endsWith("lantern") || base.endsWith("campfire") || base.equals("glowstone") || base.equals("shroomlight") || base.equals("lava") || base.equals("fire")
                || base.endsWith("froglight") ? 15 : base.endsWith("torch") || base.equals("end_rod") ? 14 : base.endsWith("candle") ? state.contains("lit=true") ? 6 : 0
                : base.equals("crying_obsidian") ? 10 : 0;
    }

    /** Luz de bloque de cada celda, como la calcula el juego. */
    static byte[] light(Walk walk) {
        byte[] light = new byte[walk.kinds.length];
        List<Integer> lamps = new ArrayList<>();
        for (int c = 0; c < light.length; c++) {
            short id = walk.bp.get(walk.x(c), walk.y(c), walk.z(c));
            int glow = id <= Blueprint.NATURAL ? 0 : glow(walk.bp.name(id));
            if (glow > 0) {
                light[c] = (byte) glow;
                lamps.add(c);
            }
        }
        spread(walk, light, lamps);
        return light;
    }

    private static void spread(Walk walk, byte[] light, List<Integer> from) {
        List<Integer> now = from;
        while (!now.isEmpty()) {
            List<Integer> next = new ArrayList<>();
            for (int c : now) {
                int x = walk.x(c);
                int y = walk.y(c);
                int z = walk.z(c);
                for (int[] d : FACES) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    int nz = z + d[2];
                    if (walk.bp.inside(nx, nz) && ny > walk.bp.minY && ny <= walk.bp.maxY && walk.at(nx, ny, nz) != Walk.FULL) {
                        int q = walk.cell(nx, ny, nz);
                        if (light[q] < light[c] - 1) {
                            light[q] = (byte) (light[c] - 1);
                            next.add(q);
                        }
                    }
                }
            }
            now = next;
        }
    }

    /** Un farol colgado en cada parte oscura de los cuartos donde se puede entrar. */
    private void lightRooms(String lantern) {
        byte[] light = light(walk);
        int enough = glow(lantern) * 2 / 5; // el farol de almas alumbra menos: con el mismo minimo quedarian pegados
        for (int c = 0; c < light.length; c++) {
            if (light[c] >= enough || walk.zone[c] == 0 || root(walk.zone[c]) != root(walk.street)) {
                continue;
            }
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            if (y < 1 || walk.feet(x, y, z) < 0 || !roof(x, y, z)) {
                continue;
            }
            // el lugar mas despejado de los alrededores, para que no quede en un rincon
            int[] best = null;
            int bestRoom = -1;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (walk.feet(x + dx, y, z + dz) < 0 || light[walk.cell(x + dx, y, z + dz)] >= enough || near(x + dx, y, z + dz, 1, Walk.STAIR)) {
                        continue;
                    }
                    int top = ceiling(x + dx, y, z + dz);
                    int room = 0;
                    for (int d : SIDES) {
                        for (int k = 1; k <= 4 && Walk.open(walk.at(x + dx + Blueprint.dx(d) * k, y + 1, z + dz + Blueprint.dz(d) * k)); k++) {
                            room++;
                        }
                    }
                    if (top >= y + 2 && room > bestRoom) {
                        bestRoom = room;
                        best = new int[] {x + dx, top, z + dz};
                    }
                }
            }
            if (best == null) {
                continue;
            }
            int hang = Math.min(best[1], y + 4);
            for (int i = hang + 1; i <= best[1]; i++) {
                put(best[0], i, best[2], "chain[axis=y]");
            }
            put(best[0], hang, best[2], lantern + "[hanging=true]");
            int lamp = walk.cell(best[0], hang, best[2]);
            light[lamp] = (byte) glow(lantern);
            spread(walk, light, List.of(lamp));
        }
    }

    /** La celda libre mas alta antes del techo, o -1 si el techo no sirve para colgar nada o queda muy arriba. */
    private int ceiling(int x, int y, int z) {
        for (int i = y; i < y + 14; i++) {
            byte above = walk.at(x, i + 1, z);
            if (walk.at(x, i, z) != Walk.AIR) {
                return -1;
            }
            if (above == Walk.FULL || above == Walk.TOP) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ materiales

    static String stem(String base) {
        if (ALIKE.containsKey(base)) {
            return ALIKE.get(base);
        }
        String s = base.replace("stripped_", "").replace("cracked_", "").replace("chiseled_", "").replaceAll("_(planks|log|wood|stem|hyphae|block)$", "");
        for (String name : new String[] {s, s.replaceAll("s$", ""), s + "_brick"}) {
            if (STAIRS.contains(name)) {
                return name;
            }
        }
        return null;
    }

    private String base(int x, int y, int z) {
        short id = bp.get(x, y, z);
        return id <= Blueprint.NATURAL ? "" : Blueprint.base(bp.name(id));
    }

    /** Escalera o losa del material de los bloques de alrededor. */
    private String like(int x, int y, int z) {
        for (int[] p : new int[][] {{0, 0, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1}}) {
            String s = stem(base(x + p[0], y + p[1], z + p[2]));
            if (s != null) {
                return s;
            }
        }
        return wood;
    }

    void put(int x, int y, int z, String state) {
        short id = bp.id(state);
        bp.set(x, y, z, id);
        if (walk != null && bp.inside(x, z) && y >= bp.minY && y <= bp.maxY) {
            walk.kinds[walk.cell(x, y, z)] = Walk.kind(bp, id);
        }
    }

    // ------------------------------------------------------------------ cosas flotando

    private boolean there(int x, int y, int z) {
        short id = bp.get(x, y, z);
        return id > Blueprint.AIR || id == Blueprint.EMPTY && y <= 0 && bp.stair == null;
    }

    private static boolean soft(String base) {
        return base.endsWith("_leaves") || base.equals("vine") || base.equals("water") || base.equals("lava") || base.endsWith("_carpet");
    }

    /** Cuelga o apoya los pedazos sueltos; despues, a los chiquitos que solo se tocan por una arista les agrega el bloque que falta. */
    private void support() {
        pieces(EDGES, this::hold);
        pieces(FACES, this::bridge);
        attachments();
    }

    private int highest() {
        int y = bp.maxY;
        for (boolean empty = true; empty && y > bp.minY; ) {
            for (int x = -bp.radius; empty && x <= bp.radius; x++) {
                for (int z = -bp.radius; empty && z <= bp.radius; z++) {
                    empty = bp.get(x, y, z) <= Blueprint.AIR;
                }
            }
            y -= empty ? 1 : 0;
        }
        return y;
    }

    /** Separa el plano en pedazos que se tocan segun touch y entrega los que no llegan al suelo. */
    private void pieces(int[][] touch, BiConsumer<int[], int[]> job) {
        int n = bp.radius * 2 + 1;
        int area = n * n;
        int[] mark = new int[area * (bp.maxY - bp.minY + 1)];
        int cells = area * Math.min(bp.maxY - bp.minY + 1, highest() - bp.minY + 3);
        int[] queue = new int[cells];
        List<int[]> parts = new ArrayList<>();
        int biggest = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int s = 0; s < cells; s++) {
                int y = s / area + bp.minY;
                if (mark[s] != 0 || pass == 0 && y > 0 || !there(s % n - bp.radius, y, s % area / n - bp.radius)) {
                    continue;
                }
                int id = parts.size() + 1;
                int tail = 0;
                queue[tail++] = s;
                mark[s] = id;
                for (int head = 0; head < tail; head++) {
                    int c = queue[head];
                    int cx = c % n - bp.radius;
                    int cy = c / area + bp.minY;
                    int cz = c % area / n - bp.radius;
                    for (int[] d : touch) {
                        int q = c + d[1] * area + d[2] * n + d[0];
                        if (bp.inside(cx + d[0], cz + d[2]) && cy + d[1] >= bp.minY && cy + d[1] <= bp.maxY && mark[q] == 0 && there(cx + d[0], cy + d[1], cz + d[2])) {
                            mark[q] = id;
                            queue[tail++] = q;
                        }
                    }
                }
                boolean ground = pass == 0 && bp.stair == null;
                parts.add(ground ? null : Arrays.copyOf(queue, tail));
                if (!ground && (biggest == 0 || tail > parts.get(biggest - 1).length)) {
                    biggest = id;
                }
            }
        }
        if (bp.stair != null) {
            parts.set(biggest - 1, null); // la ciudad flotante no tiene suelo: lo firme es el pedazo mas grande
        }
        for (int[] part : parts) {
            if (part != null) {
                job.accept(part, mark);
            }
        }
    }

    private static final int[][] FACES = touching(1);
    private static final int[][] EDGES = touching(2);

    private static int[][] touching(int most) {
        List<int[]> out = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    int far = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    if (far > 0 && far <= most) {
                        out.add(new int[] {x, y, z});
                    }
                }
            }
        }
        return out.toArray(new int[0][]);
    }

    /** Un pedazo suelto: cadenas al techo, si no postes al piso, si no una viga al costado; lo que no tiene de donde agarrarse se va. */
    private void hold(int[] part, int[] mark) {
        int n = bp.radius * 2 + 1;
        int area = n * n;
        int id = mark[part[0]];
        List<int[]> up = new ArrayList<>();
        List<int[]> down = new ArrayList<>();
        for (int c : part) {
            int x = c % n - bp.radius;
            int y = c / area + bp.minY;
            int z = c % area / n - bp.radius;
            if (soft(base(x, y, z))) {
                continue;
            }
            for (int s : new int[] {1, -1}) {
                int k = 1;
                while (k <= (s > 0 ? CHAIN : POST) && !there(x, y + s * k, z)) {
                    k++;
                }
                int to = y + s * k;
                if (k > 1 && k <= (s > 0 ? CHAIN : POST) && to >= bp.minY && to <= bp.maxY && mark[(to - bp.minY) * area + c % area] != id && !soft(base(x, to, z))) {
                    (s > 0 ? up : down).add(new int[] {x, y, z, k - 1});
                }
            }
        }
        int want = part.length < 12 ? 1 : part.length < 60 ? 2 : 4;
        if (!up.isEmpty()) {
            for (int[] p : spread(up, want)) {
                for (int k = 1; k <= p[3]; k++) {
                    put(p[0], p[1] + k, p[2], "chain[axis=y]");
                }
            }
        } else if (!down.isEmpty()) {
            for (int[] p : spread(down, want)) {
                for (int k = 1; k <= p[3]; k++) {
                    put(p[0], p[1] - k, p[2], wood + "_fence");
                }
            }
        } else if (part.length < 40 && !beam(part, n, area, mark, id)) {
            for (int c : part) {
                put(c % n - bp.radius, c / area + bp.minY, c % area / n - bp.radius, "air");
            }
        }
    }

    /** Las hojas sueltas al borde de una copa se sacan, antes de que otro pedazo se apoye en ellas. */
    private void prune(int[] part, int[] mark) {
        int n = bp.radius * 2 + 1;
        int area = n * n;
        if (part.length <= 3 && base(part[0] % n - bp.radius, part[0] / area + bp.minY, part[0] % area / n - bp.radius).endsWith("_leaves")) {
            for (int c : part) {
                put(c % n - bp.radius, c / area + bp.minY, c % area / n - bp.radius, "air");
            }
        }
    }

    /** Un pedazo que solo toca al resto por aristas: se rellena la esquina que falta, en mas de un lugar si es grande. Un faldon de techo se deja. */
    private void bridge(int[] part, int[] mark) {
        int n = bp.radius * 2 + 1;
        int area = n * n;
        List<int[]> spots = new ArrayList<>();
        for (int c : part) {
            int x = c % n - bp.radius;
            int y = c / area + bp.minY;
            int z = c % area / n - bp.radius;
            short id = bp.get(x, y, z);
            String base = base(x, y, z);
            if (leans(x, y, z, mark, mark[c])) {
                return;
            }
            if (id <= Blueprint.NATURAL || !base.endsWith("_leaves") && (soft(base) || !bp.isFull(id) && !base.endsWith("_slab") && !base.endsWith("_fence") && !base.endsWith("_wall"))) {
                continue;
            }
            for (int[] d : EDGES) {
                if (Math.abs(d[0]) + Math.abs(d[1]) + Math.abs(d[2]) == 1 || !there(x + d[0], y + d[1], z + d[2]) || y + d[1] < bp.minY || y + d[1] > bp.maxY
                        || !bp.inside(x + d[0], z + d[2]) || mark[(y + d[1] - bp.minY) * area + (z + d[2] + bp.radius) * n + x + d[0] + bp.radius] == mark[c]) {
                    continue;
                }
                // las dos celdas que comparten: primero la de abajo o la del costado
                int[][] shared = d[1] == 0 ? new int[][] {{d[0], 0, 0}, {0, 0, d[2]}} : d[1] < 0 ? new int[][] {{0, d[1], 0}, {d[0], 0, d[2]}} : new int[][] {{d[0], 0, d[2]}, {0, d[1], 0}};
                boolean open = true;
                for (int[] s : shared) {
                    open &= bp.get(x + s[0], y + s[1], z + s[2]) <= Blueprint.AIR;
                }
                if (open) {
                    int[] s = d[1] == 0 && there(x + shared[1][0], y - 1, z + shared[1][2]) && !there(x + shared[0][0], y - 1, z + shared[0][2]) ? shared[1] : shared[0];
                    spots.add(new int[] {x + s[0], y + s[1], z + s[2], d[1] == 0 ? 0 : 1, id});
                    break;
                }
            }
        }
        for (int[] p : spread(spots, part.length > 60 ? 4 : part.length > 12 ? 2 : 1)) {
            put(p[0], p[1], p[2], bp.name((short) p[4]));
        }
    }

    /** Una escalera de techo que sigue en diagonal a la de otro pedazo. */
    private boolean leans(int x, int y, int z, int[] mark, int id) {
        short here = bp.get(x, y, z);
        String state = here <= Blueprint.NATURAL ? "" : bp.name(here);
        if (!state.contains("_stairs[facing=")) {
            return false;
        }
        int n = bp.radius * 2 + 1;
        int d = Blueprint.dir(state.substring(state.indexOf("facing=") + 7).split("[,\\]]")[0]);
        for (int k : new int[] {1, -1}) {
            int nx = x + Blueprint.dx(d) * k;
            int ny = y + (state.contains("half=top") ? -k : k);
            int nz = z + Blueprint.dz(d) * k;
            if (bp.inside(nx, nz) && ny >= bp.minY && ny <= bp.maxY && there(nx, ny, nz) && mark[(ny - bp.minY) * n * n + (nz + bp.radius) * n + nx + bp.radius] != id
                    && (bp.isFull(bp.get(nx, ny, nz)) || base(nx, ny, nz).endsWith("_stairs"))) {
                return true;
            }
        }
        return false;
    }

    /** Las mas cortas, lejos unas de otras. */
    private static List<int[]> spread(List<int[]> spots, int want) {
        int shortest = spots.stream().mapToInt(p -> p[3]).min().orElse(0);
        List<int[]> out = new ArrayList<>();
        while (out.size() < want) {
            int[] best = null;
            double score = -1;
            for (int[] p : spots) {
                double away = 1000;
                for (int[] q : out) {
                    away = Math.min(away, Math.hypot(p[0] - q[0], p[2] - q[2]));
                }
                double here = away - (p[3] - shortest) * 3;
                if (away > 1.5 && (best == null || here > score)) {
                    best = p;
                    score = here;
                }
            }
            if (best == null) {
                break;
            }
            out.add(best);
        }
        return out;
    }

    private boolean beam(int[] part, int n, int area, int[] mark, int id) {
        int[] best = null;
        for (int c : part) {
            int x = c % n - bp.radius;
            int y = c / area + bp.minY;
            int z = c % area / n - bp.radius;
            if (!bp.isFull(bp.get(x, y, z))) {
                continue;
            }
            for (int d : SIDES) {
                for (int k = 1; k <= 5; k++) {
                    int nx = x + Blueprint.dx(d) * k;
                    int nz = z + Blueprint.dz(d) * k;
                    if (there(nx, y, nz)) {
                        if (k > 1 && mark[(y - bp.minY) * area + (nz + bp.radius) * n + nx + bp.radius] != id && (best == null || k < best[4])) {
                            best = new int[] {x, y, z, d, k};
                        }
                        break;
                    }
                }
            }
        }
        for (int k = 1; best != null && k < best[4]; k++) {
            put(best[0] + Blueprint.dx(best[3]) * k, best[1], best[2] + Blueprint.dz(best[3]) * k, log() + "[axis=" + ((best[3] & 1) == 0 ? "z" : "x") + "]");
        }
        return best != null;
    }

    /** Lo que se sostiene de un vecino: faroles colgados, antorchas de pared y escaleras de mano. */
    private void attachments() {
        for (int y = bp.minY; y <= bp.maxY; y++) {
            for (int x = -bp.radius; x <= bp.radius; x++) {
                for (int z = -bp.radius; z <= bp.radius; z++) {
                    short id = bp.get(x, y, z);
                    if (id <= Blueprint.NATURAL) {
                        continue;
                    }
                    String state = bp.name(id);
                    if ((state.contains("hanging=true") || state.equals("chain[axis=y]")) && !there(x, y + 1, z)) {
                        int k = 1;
                        while (k <= CHAIN && !there(x, y + k, z)) {
                            k++;
                        }
                        boolean roof = k <= CHAIN && !soft(base(x, y + k, z));
                        for (int i = 1; roof && i < k; i++) {
                            put(x, y + i, z, "chain[axis=y]");
                        }
                        if (!roof && state.startsWith("chain")) {
                            for (int i = 0; base(x, y - i, z).equals("chain") || base(x, y - i, z).endsWith("lantern"); i++) {
                                put(x, y - i, z, "air");
                            }
                        } else if (!roof) {
                            put(x, y, z, bp.isFull(bp.get(x, y - 1, z)) || base(x, y - 1, z).matches(".*(_fence|_wall)") ? state.replace("hanging=true", "hanging=false") : "air");
                        }
                    } else if (state.contains("wall_torch[facing=")) {
                        int back = Blueprint.dir(state.substring(state.indexOf('=') + 1, state.length() - 1)) + 2 & 3;
                        if (!bp.isFull(bp.get(x + Blueprint.dx(back), y, z + Blueprint.dz(back)))) {
                            int wall = -1;
                            for (int d : SIDES) {
                                wall = bp.get(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) > Blueprint.NATURAL && bp.isFull(bp.get(x + Blueprint.dx(d), y, z + Blueprint.dz(d))) ? d : wall;
                            }
                            put(x, y, z, wall < 0 ? "air" : state.substring(0, state.indexOf('=') + 1) + Blueprint.DIRS[wall + 2 & 3] + "]");
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ cuartos sin entrada

    private int zone(int cell) {
        int z = walk.zone[cell];
        while (parent[z] != z) {
            z = parent[z] = parent[parent[z]];
        }
        return z;
    }

    private boolean rooms() {
        int[] count = new int[parent.length];
        int[] roofed = new int[parent.length];
        int[] used = new int[parent.length];
        int[] first = new int[parent.length];
        int[] tall = new int[parent.length];
        int[] walled = new int[parent.length];
        for (int c = 0; c < walk.cells; c++) {
            int id = walk.zone[c];
            if (id == 0 || id == walk.street) {
                continue;
            }
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            first[id] = count[id]++ == 0 ? c : first[id];
            tall[id] += Walk.open(walk.at(x, y + 2, z)) && Walk.open(walk.at(x, y + 3, z)) ? 1 : 0;
            roofed[id] += roof(x, y, z) ? 1 : 0;
            walled[id] += walk.indoors(x, y, z) ? 1 : 0;
            used[id] += bp.carved.get(c) ? 1000 : 0;
            for (int d : SIDES) {
                used[id] += furniture(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) ? 1 : 0;
            }
        }
        for (Blueprint.Spot s : bp.people) {
            used[walk.zone[walk.cell(s.x(), s.y(), s.z())]] += 1000;
        }
        List<Integer> todo = new ArrayList<>();
        for (int id = 1; id < parent.length; id++) {
            if (id != walk.street && (used[id] >= 1000 || roofed[id] * 2 > count[id] && walled[id] * 2 > count[id] && (count[id] >= 4 && used[id] > 0 || count[id] >= 14 && tall[id] * 5 > count[id] * 2))) {
                todo.add(id);
            }
        }
        // primero lo de abajo: los pisos de arriba suelen colgar de esos
        todo.sort((a, b) -> walk.y(first[a]) != walk.y(first[b]) ? walk.y(first[a]) - walk.y(first[b]) : count[b] - count[a]);
        int[][] cells = new int[parent.length][];
        for (int id : todo) {
            cells[id] = new int[count[id]];
        }
        for (int c = 0; c < walk.cells; c++) {
            int id = walk.zone[c];
            if (id < cells.length && cells[id] != null) {
                cells[id][--count[id]] = c;
            }
        }
        boolean some = false;
        for (int id : todo) {
            some |= root(id) != root(walk.street) && open(cells[id]);
        }
        return some;
    }

    /** Tarimas, plazoletas y desniveles de un bloque: un escalon al medio de cada lado por donde se llega caminando. */
    private boolean terraces() {
        Map<Long, List<int[]>> contacts = new HashMap<>();
        for (int c = 0; c < walk.cells; c++) {
            int from = walk.zone[c];
            if (from == 0) {
                continue;
            }
            int x = walk.x(c);
            int y = walk.y(c);
            int z = walk.z(c);
            int feet = walk.feet(x, y, z);
            for (int d : SIDES) {
                int nx = x + Blueprint.dx(d);
                int nz = z + Blueprint.dz(d);
                for (int ny = y; ny <= y + 1; ny++) {
                    int to = bp.inside(nx, nz) && ny <= bp.maxY ? walk.zone[walk.cell(nx, ny, nz)] : 0;
                    if (to != 0 && to != from && walk.feet(nx, ny, nz) - feet == 2 && steppable(x, y, z, feet, nx, ny, nz, feet + 2, d) && floor(x, y, z) && floor(nx, ny, nz)) {
                        contacts.computeIfAbsent((long) from << 32 | to, k -> new ArrayList<>()).add(new int[] {x, y, z, nx, ny, nz, d});
                    }
                }
            }
        }
        boolean some = false;
        Set<Integer> known = new HashSet<>(Set.of(walk.street));
        for (boolean more = true; more; ) {
            more = false;
            for (Map.Entry<Long, List<int[]>> e : contacts.entrySet()) {
                int a = (int) (e.getKey() >> 32);
                int b = (int) (long) e.getKey();
                int fresh = known.contains(a) ? b : a;
                if (known.contains(a) == known.contains(b) || walk.sizes[fresh] < 6) {
                    continue;
                }
                known.add(fresh);
                more = true;
                some = true;
                for (int d : SIDES) {
                    List<int[]> side = e.getValue().stream().filter(p -> p[6] == d).toList();
                    if (!side.isEmpty()) {
                        boolean alongX = (d & 1) == 0;
                        double middle = side.stream().mapToInt(p -> alongX ? p[0] : p[2]).average().orElse(0);
                        int[] p = side.stream().min((u, v) -> Double.compare(Math.abs((alongX ? u[0] : u[2]) - middle), Math.abs((alongX ? v[0] : v[2]) - middle))).get();
                        step(p[0], p[1], p[2], p[3], p[4], p[5], p[6], side.size() > 11 ? 3 : 8);
                    }
                }
            }
        }
        return some;
    }

    /** Un piso de verdad, no la copa de un arbol, un cantero ni un mueble. */
    private boolean floor(int x, int y, int z) {
        String base = base(x, y - 1, z);
        return !base.endsWith("_leaves") && !base.equals("farmland") && !base.endsWith("ice") && !base.equals("bee_nest") && !furniture(x, y - 1, z);
    }

    private int root(int zone) {
        while (parent[zone] != zone) {
            zone = parent[zone];
        }
        return zone;
    }

    private boolean roof(int x, int y, int z) {
        for (int i = 2; i < 16; i++) {
            if (!Walk.open(walk.at(x, y + i, z))) {
                return true;
            }
        }
        return false;
    }

    private final Map<Short, Boolean> furniture = new HashMap<>();

    private boolean furniture(int x, int y, int z) {
        return furniture.computeIfAbsent(bp.get(x, y, z), id -> id > Blueprint.NATURAL && Blueprint.base(bp.name(id)).matches("chest|tcorigenes:private_chest|barrel|crafting_table|loom|furnace|smoker|.*_bed|.*bookshelf|lectern|.*anvil|cauldron|smithing_table|brewing_stand|enchanting_table"
                + "|composter|cartography_table|fletching_table|stonecutter|grindstone|decorated_pot|.*wall_torch|.*lantern|.*candle.*|.*campfire"));
    }

    private enum Fix { WALK, STEP, DOOR, LADDER, POST }

    /** Una forma de pasar de una celda a otra, con lo que hay que construir. */
    private record Move(int from, int to, Fix fix, int dir, int length) {
    }

    /** Busca desde el cuarto el camino mas barato hasta la calle y construye lo que falte. */
    private boolean open(int[] room) {
        Map<Integer, Integer> cost = new HashMap<>();
        Map<Integer, Move> came = new HashMap<>();
        PriorityQueue<long[]> queue = new PriorityQueue<>((a, b) -> Long.compare(a[0], b[0]));
        for (int c : room) {
            cost.put(c, 0);
            queue.add(new long[] {0, c});
        }
        int street = root(walk.street);
        List<Move> moves = new ArrayList<>();
        while (!queue.isEmpty()) {
            long[] top = queue.poll();
            int c = (int) top[1];
            if (top[0] > cost.get(c)) {
                continue;
            }
            if (walk.zone[c] != 0 && zone(c) == street) {
                List<Move> path = new ArrayList<>();
                for (int at = c; came.containsKey(at); at = came.get(at).from) {
                    path.add(came.get(at));
                }
                for (Move m : path) {
                    build(m);
                    parent[root(walk.zone[m.from])] = street;
                    parent[root(walk.zone[m.to])] = street;
                }
                return true;
            }
            moves.clear();
            moves(c, moves);
            for (Move m : moves) {
                int next = (int) top[0] + switch (m.fix) {
                    case WALK -> 0;
                    case STEP -> 3;
                    case DOOR -> 8 + m.length * 4;
                    case LADDER -> 10 + m.length;
                    case POST -> 10 + m.length + (m.length > 6 ? 18 : 0); // un palo largo por afuera queda feo
                };
                if (next <= BUDGET && next < cost.getOrDefault(m.to, Integer.MAX_VALUE)) {
                    cost.put(m.to, next);
                    came.put(m.to, m);
                    queue.add(new long[] {next, m.to});
                }
            }
        }
        return false;
    }

    private void moves(int c, List<Move> out) {
        int x = walk.x(c);
        int y = walk.y(c);
        int z = walk.z(c);
        int feet = walk.feet(x, y, z);
        for (int d : SIDES) {
            int nx = x + Blueprint.dx(d);
            int nz = z + Blueprint.dz(d);
            if (!bp.inside(nx, nz)) {
                continue;
            }
            for (int ny = y - 2; ny <= y + 1; ny++) {
                int other = walk.feet(nx, ny, nz);
                if (other < 0) {
                    continue;
                }
                if (walk.joined(x, y, z, d, ny)) {
                    out.add(new Move(c, walk.cell(nx, ny, nz), Fix.WALK, d, 0));
                } else if (Math.abs(other - feet) == 2 && steppable(x, y, z, feet, nx, ny, nz, other, d)) {
                    out.add(new Move(c, walk.cell(nx, ny, nz), Fix.STEP, d, 0));
                }
            }
            // atravesar una pared de hasta tres bloques
            if (feet % 2 == 0) {
                post(c, x, y, z, d, out);
                for (int k = 1; k <= 3 && wall(x + Blueprint.dx(d) * k, y, z + Blueprint.dz(d) * k); k++) {
                    int tx = x + Blueprint.dx(d) * (k + 1);
                    int tz = z + Blueprint.dz(d) * (k + 1);
                    if (walk.feet(tx, y, tz) == feet) {
                        out.add(new Move(c, walk.cell(tx, y, tz), Fix.DOOR, d, k));
                    }
                }
            }
        }
        if (feet % 2 == 0) {
            ladder(c, x, y, z, 1, out);
            ladder(c, x, y, z, -1, out);
        }
    }

    /** Si ahi se puede poner un escalon que no moleste. */
    private boolean steppable(int x, int y, int z, int feet, int nx, int ny, int nz, int other, int d) {
        boolean up = other > feet;
        int lx = up ? x : nx;
        int ly = up ? y : ny;
        int lz = up ? z : nz;
        return Walk.open(walk.at(lx, ly + 2, lz)) && (up ? feet : other) % 2 == 0;
    }

    private boolean wall(int x, int y, int z) {
        for (int i = 0; i < 2; i++) {
            byte kind = walk.at(x, y + i, z);
            if (kind == Walk.THING || kind == Walk.WATER || kind == Walk.LAVA || kind == Walk.LADDER || base(x, y + i, z).endsWith("_leaves")) {
                return false;
            }
        }
        return bp.inside(x, z) && !(Walk.open(walk.at(x, y, z)) && Walk.open(walk.at(x, y + 1, z))) && walk.at(x, y + 2, z) != Walk.WATER && y > bp.minY + 1;
    }

    /** Para no abrirle un pozo abajo de los pies a nadie. */
    private boolean someone(int x, int y, int z) {
        return people.contains(walk.cell(x, y, z)) || people.contains(walk.cell(x, y - 1, z)) || people.contains(walk.cell(x, y + 1, z));
    }

    /** Un pozo vertical con escalera de mano, pegado a una pared que llegue de punta a punta. */
    private void ladder(int c, int x, int y, int z, int s, List<Move> out) {
        int solid = 0;
        for (int k = 1; k <= 34; k++) {
            int ty = y + s * k;
            if (ty <= bp.minY + 1 || ty >= bp.maxY - 1 || someone(x, y, z) || someone(x, ty, z)) {
                return;
            }
            byte kind = walk.at(x, s > 0 ? ty + 1 : ty, z);
            if (!Walk.open(kind)) {
                if (kind == Walk.THING || kind == Walk.LAVA || kind == Walk.WATER || ++solid > 5) {
                    return;
                }
            } else if (kind == Walk.WATER) {
                return;
            }
            if (solid > 0 && walk.feet(x, ty, z) == (ty - bp.minY) * 2) {
                int low = Math.min(y, ty);
                int high = Math.max(y, ty);
                int best = -1;
                int least = 99;
                for (int d : SIDES) {
                    int missing = missing(x + Blueprint.dx(d), low, high - 1, z + Blueprint.dz(d));
                    if (missing < least && exit(x, high, z, d)) {
                        best = d;
                        least = missing;
                    }
                }
                if (best >= 0) {
                    out.add(new Move(c, walk.cell(x, ty, z), Fix.LADDER, best, high - low + least));
                    return;
                }
            }
        }
    }

    /** Cuantos bloques hay que agregar en esa columna para apoyar una escalera de mano; 99 si hay algo que no se puede tapar. */
    private int missing(int x, int y0, int y1, int z) {
        int n = 0;
        for (int y = y0; y <= y1; y++) {
            byte kind = walk.at(x, y, z);
            if (kind == Walk.AIR || base(x, y, z).endsWith("_leaves")) {
                n++;
            } else if (!bp.inside(x, z) || !(kind == Walk.FULL)) {
                return 99;
            }
        }
        return n;
    }

    private void back(int x, int y0, int y1, int z) {
        for (int y = y0; y <= y1; y++) {
            if (walk.at(x, y, z) != Walk.FULL || base(x, y, z).endsWith("_leaves")) {
                put(x, y, z, log() + "[axis=y]");
            }
        }
    }

    /** Desde el borde de una plataforma hasta el suelo por afuera: un poste con su escalera de mano. */
    private void post(int c, int x, int y, int z, int d, List<Move> out) {
        if (walk.at(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) == Walk.FENCE && Walk.solid(walk.at(x + Blueprint.dx(d), y - 1, z + Blueprint.dz(d)))) {
            x += Blueprint.dx(d); // hay baranda: se le hace un hueco
            z += Blueprint.dz(d);
        }
        int nx = x + Blueprint.dx(d);
        int nz = z + Blueprint.dz(d);
        if (!Walk.open(walk.at(x, y + 1, z)) || !Walk.open(walk.at(nx, y, nz)) || !Walk.open(walk.at(nx, y + 1, nz)) || walk.feet(nx, y, nz) >= 0) {
            return;
        }
        for (int ty = y - 1; ty >= y - 32 && ty > bp.minY + 1; ty--) {
            byte kind = walk.at(nx, ty, nz);
            if (!Walk.open(kind) || kind == Walk.WATER) {
                return;
            }
            if (y - ty > 1 && walk.feet(nx, ty, nz) == (ty - bp.minY) * 2) {
                int missing = missing(x, ty, y - 1, z);
                if (missing < 99) {
                    out.add(new Move(c, walk.cell(nx, ty, nz), Fix.POST, d, y - ty));
                }
                return;
            }
        }
    }

    /** Arriba hay que poder bajarse a algun costado. */
    private boolean exit(int x, int y, int z, int wall) {
        for (int d : SIDES) {
            if (walk.feet(x + Blueprint.dx(d), y, z + Blueprint.dz(d)) == (y - bp.minY) * 2) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ obra

    private void build(Move m) {
        int x = walk.x(m.from);
        int y = walk.y(m.from);
        int z = walk.z(m.from);
        int tx = walk.x(m.to);
        int ty = walk.y(m.to);
        int tz = walk.z(m.to);
        switch (m.fix) {
            case STEP -> {
                boolean up = walk.feet(tx, ty, tz) > walk.feet(x, y, z);
                if (up) {
                    step(x, y, z, tx, ty, tz, m.dir, 8);
                } else {
                    step(tx, ty, tz, x, y, z, m.dir + 2 & 3, 8);
                }
            }
            case DOOR -> {
                for (int k = 1; k <= m.length; k++) {
                    int wx = x + Blueprint.dx(m.dir) * k;
                    int wz = z + Blueprint.dz(m.dir) * k;
                    if (!Walk.solid(walk.at(wx, y - 1, wz))) {
                        put(wx, y - 1, wz, wood + "_planks");
                    }
                    put(wx, y, wz, "air");
                    put(wx, y + 1, wz, "air");
                }
                int wx = x + Blueprint.dx(m.dir);
                int wz = z + Blueprint.dz(m.dir);
                String half = wood + "_door[facing=" + Blueprint.DIRS[m.dir] + ",half=%s,hinge=left]";
                if (bp.isFull(bp.get(wx, y - 1, wz))) {
                    put(wx, y, wz, String.format(half, "lower"));
                    put(wx, y + 1, wz, String.format(half, "upper"));
                }
            }
            case POST -> {
                int ex = tx - Blueprint.dx(m.dir);
                int ez = tz - Blueprint.dz(m.dir);
                if (ex != x || ez != z) {
                    put(ex, y, ez, "air");
                }
                back(ex, ty, y - 1, ez);
                for (int i = ty; i < y; i++) {
                    put(tx, i, tz, "ladder[facing=" + Blueprint.DIRS[m.dir] + "]");
                }
            }
            case LADDER -> {
                back(x + Blueprint.dx(m.dir), Math.min(y, ty), Math.max(y, ty) - 1, z + Blueprint.dz(m.dir));
                for (int i = Math.min(y, ty); i < Math.max(y, ty); i++) {
                    put(x, i, z, "ladder[facing=" + Blueprint.DIRS[m.dir + 2 & 3] + "]");
                }
            }
            default -> {
            }
        }
    }

    /** Escalon entre la celda de abajo y la de arriba (d = hacia donde se sube). Si la subida es ancha, hasta wide celdas a cada lado. */
    private void step(int x, int y, int z, int ux, int uy, int uz, int d, int wide) {
        int side = d + 1 & 3;
        for (int s : new int[] {1, -1}) {
            for (int i = s > 0 ? 0 : 1; i <= wide; i++) {
                int ox = Blueprint.dx(side) * i * s;
                int oz = Blueprint.dz(side) * i * s;
                int low = walk.feet(x + ox, y, z + oz);
                int high = walk.feet(ux + ox, uy, uz + oz);
                if (low < 0 || high - low != 2 || !steppable(x + ox, y, z + oz, low, ux + ox, uy, uz + oz, high, d)) {
                    break;
                }
                one(x + ox, y, z + oz, ux + ox, uy, uz + oz, d, low);
            }
        }
    }

    private void one(int x, int y, int z, int ux, int uy, int uz, int d, int low) {
        if (walk.at(x, y - 1, z) == Walk.LADDER) {
            return; // no tapar la salida de una escalera de mano
        }
        String facing = "_stairs[facing=" + Blueprint.DIRS[d] + ",half=bottom]";
        int ry = uy - 1;
        String riser = stem(base(ux, ry, uz));
        // el bloque que hace de escalon pasa a ser una escalera, salvo que algo se apoye en el
        if (riser != null && low % 2 == 0 && ry == y && bp.get(ux, uy, uz) <= Blueprint.AIR && bp.isFull(bp.get(ux, ry, uz))) {
            put(ux, ry, uz, riser + facing);
            return;
        }
        String like = like(ux, ry, uz);
        boolean straight = walk.feet(x - Blueprint.dx(d), y, z - Blueprint.dz(d)) == low;
        put(x, y, z, straight ? like + facing : like + "_slab[type=bottom]");
    }
}
