// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Plano completo de un asentamiento: una grilla de bloques en memoria con el centro en (0, 0, 0).
 * y=0 es la capa del suelo que se pisa. No usa ninguna clase de Minecraft a proposito: el mismo
 * codigo arma la ciudad en el mundo (ver KingdomPiece) y en el visor de tools/kingdom_preview.
 */
public final class Blueprint {
    /** Nada definido: por encima del suelo se limpia el terreno, por debajo se deja como esta. */
    public static final short EMPTY = 0;
    public static final short AIR = 1;
    /** Suelo natural del bioma donde cayo el asentamiento. */
    public static final short NATURAL = 2;

    /** Soporte con una armadura del reino; dir es hacia donde mira. */
    public record Stand(int x, int y, int z, int dir) {
    }

    /** Oficio del que se para ahi. El centinela es un guardia que ronda un cofre secreto, y el ballestero un arquero con una ballesta pesada al lado. */
    public enum Job { CITIZEN, GUARD, ARCHER, HEALER, BUILDER, SENTRY, GUNNER, MAGE, WATCH }

    public record Spot(int x, int y, int z, Job job) {
        public boolean guard() {
            return job == Job.GUARD || job == Job.ARCHER || job == Job.SENTRY || job == Job.GUNNER || job == Job.MAGE || job == Job.WATCH;
        }

        public boolean archer() {
            return job == Job.ARCHER || job == Job.GUNNER;
        }
    }

    /** Para quien es una parte de un edificio: decide que salas lleva (ver Interiors). */
    public enum Wing { ROYAL, SACRED, MILITARY }

    private record Block(Wing wing, int[] box) {
    }

    private final List<Block> wings = new ArrayList<>();
    /** Celdas de las salas excavadas adentro de un macizo (ver Hollow). */
    final java.util.BitSet carved = new java.util.BitSet();

    /** Lugares por los que pregunta un forastero, con donde pararse; el nombre es el de sus textos (pa.habla.lugar). */
    final java.util.Map<String, List<int[]>> places = new java.util.TreeMap<>();

    void place(String name, int x, int y, int z) {
        places.computeIfAbsent(name, n -> new ArrayList<>()).add(new int[] {x, y, z});
    }

    void wing(Wing wing, int x0, int y0, int z0, int x1, int y1, int z1) {
        wings.add(new Block(wing, new int[] {Math.min(x0, x1), y0, Math.min(z0, z1), Math.max(x0, x1), y1, Math.max(z0, z1)}));
    }

    /** El ala donde cae ese lugar, o null. Cerca de los arqueros todo es militar, salvo adentro del palacio. */
    Wing wing(int x, int y, int z) {
        for (Block b : wings) {
            if (x >= b.box[0] && x <= b.box[3] && y >= b.box[1] && y <= b.box[4] && z >= b.box[2] && z <= b.box[5]) {
                return b.wing;
            }
        }
        return people.stream().anyMatch(s -> s.archer() && Math.abs(s.x() - x) <= 7 && Math.abs(s.z() - z) <= 7 && Math.abs(s.y() - y) <= 12) ? Wing.MILITARY : null;
    }

    public final int radius;
    public final int minY;
    public final int maxY;
    private final int size;
    private final short[] blocks;
    /** Columnas que pertenecen a la ciudad (el resto del terreno no se toca). */
    private final boolean[] land;
    /** Columnas ya ocupadas por un edificio, para que las casas no se pisen entre si. */
    private final boolean[] taken;
    /** Columnas reservadas dos veces; solo lo mira el visor para avisar de edificios encimados. */
    int overlaps;
    /** Cuantas salas hay de cada uso; solo lo mira la auditoria. */
    final java.util.Map<String, Integer> rooms = new java.util.TreeMap<>();
    /** Columnas reservadas fuera del contorno; tambien es solo para el visor. */
    int outside;
    private final boolean[] road;
    /** Contornos de la ciudad (se suman si hay varios); sin ninguno es un circulo. */
    private final List<double[][]> outlines = new ArrayList<>();
    private final double[] far;
    public final List<Spot> people = new ArrayList<>();
    /** La cabecera de cada cama; los catres de las salas de curaciones van aparte. */
    final List<int[]> beds = new ArrayList<>();
    final List<int[]> cots = new ArrayList<>();
    /** A cuanto del centro esta la muralla (medido como far), o 0 si no hay; y donde cae la puerta de cada lado: x, z, y 1 si esta hecha o 0 si ese lado quedo abierto. */
    double wall;
    /** Si tiene que tener sus dos salas de armas aunque no haya muralla. */
    boolean armed;
    final List<int[]> gates = new ArrayList<>();
    /** Con que se construyen las herrerias, o null si aca no van. */
    Interiors.Style smithy;
    /** Cuantos barriles hay: la comida se reparte entre todos (ver Pantry). */
    int barrels;
    public final List<Stand> stands = new ArrayList<>();
    /** Partes que se corrigieron cuando ya habia ciudades hechas: ver Repairs.renew. */
    final List<int[]> redone = new ArrayList<>();
    /** Cada columna de cada escalinata: el pie, adonde llega y a cual pertenece. Lo usa la auditoria para subirlas de a una. */
    final List<int[]> climbs = new ArrayList<>();
    /** Centro de la escalera de la ciudad flotante, que en el mundo sigue hasta el suelo (se repite cada 16 bloques). */
    public int[] stair;
    /** El centro de la ciudad: en un barrio de afuera cae lejos del medio del plano. */
    int hubX;
    int hubZ;

    private final List<String> names = new ArrayList<>();
    private final Map<String, Short> ids = new HashMap<>();
    private final Map<String, Mix> mixes = new HashMap<>();
    private final Map<Integer, Short> rotated = new HashMap<>();

    public Blueprint(int radius, int minY, int maxY) {
        this.radius = radius;
        this.minY = minY;
        this.maxY = maxY;
        this.size = radius * 2 + 1;
        this.blocks = new short[size * size * (maxY - minY + 1)];
        this.land = new boolean[size * size];
        this.taken = new boolean[size * size];
        this.road = new boolean[size * size];
        this.far = new double[size * size];
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                far[column(x, z)] = Math.hypot(x, z);
            }
        }
        id("empty");
        id("air");
        id("natural");
    }

    // ------------------------------------------------------------------ paleta

    /** Mezcla de bloques por peso: "stone_bricks*6|cracked_stone_bricks|mossy_stone_bricks". */
    static final class Mix {
        final short[] ids;
        final int[] weights;
        final int total;

        Mix(short[] ids, int[] weights) {
            this.ids = ids;
            this.weights = weights;
            this.total = Arrays.stream(weights).sum();
        }
    }

    short id(String state) {
        Short known = ids.get(state);
        if (known != null) {
            return known;
        }
        short id = (short) names.size();
        names.add(state);
        ids.put(state, id);
        return id;
    }

    public String name(short id) {
        return names.get(id);
    }

    public int paletteSize() {
        return names.size();
    }

    Mix mix(String spec) {
        return mixes.computeIfAbsent(spec, s -> {
            String[] parts = s.split("\\|");
            short[] out = new short[parts.length];
            int[] weights = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                int star = parts[i].indexOf('*');
                weights[i] = star < 0 ? 1 : Integer.parseInt(parts[i].substring(star + 1));
                out[i] = id(star < 0 ? parts[i] : parts[i].substring(0, star));
            }
            return new Mix(out, weights);
        });
    }

    short pick(Mix mix, int x, int y, int z) {
        if (mix.ids.length == 1) {
            return mix.ids[0];
        }
        long h = x * 3129871L ^ z * 116129781L ^ y * 42317861L;
        h = h * h * 42317861L + h * 11L;
        int roll = (int) Math.floorMod(h >> 16, (long) mix.total);
        for (int i = 0; i < mix.ids.length; i++) {
            roll -= mix.weights[i];
            if (roll < 0) {
                return mix.ids[i];
            }
        }
        return mix.ids[0];
    }

    // ------------------------------------------------------------------ giros de blockstate

    static final String[] DIRS = {"south", "west", "north", "east"};

    static int dir(String name) {
        for (int i = 0; i < 4; i++) {
            if (DIRS[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** El mismo bloque girado r cuartos de vuelta en sentido horario visto desde arriba. */
    short rotate(short id, int r) {
        if (r == 0 || id <= NATURAL) {
            return id;
        }
        return rotated.computeIfAbsent(id * 4 + r, k -> {
            String state = names.get(id);
            int open = state.indexOf('[');
            if (open < 0) {
                return id;
            }
            Map<String, String> in = props(state);
            Map<String, String> out = new TreeMap<>();
            in.forEach((key, value) -> {
                int d = dir(value);
                if (d >= 0) {
                    out.put(key, DIRS[(d + r) & 3]);
                } else if (dir(key) >= 0) {
                    out.put(DIRS[(dir(key) + r) & 3], value);
                } else if (key.equals("axis") && (r & 1) == 1) {
                    out.put(key, value.equals("x") ? "z" : value.equals("z") ? "x" : value);
                } else if (key.equals("rotation")) {
                    out.put(key, String.valueOf((Integer.parseInt(value) + r * 4) & 15));
                } else {
                    out.put(key, value);
                }
            });
            return id(join(state.substring(0, open), out));
        });
    }

    static Map<String, String> props(String state) {
        Map<String, String> out = new TreeMap<>();
        int open = state.indexOf('[');
        if (open >= 0) {
            for (String pair : state.substring(open + 1, state.length() - 1).split(",")) {
                int eq = pair.indexOf('=');
                out.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return out;
    }

    static String base(String state) {
        int open = state.indexOf('[');
        return open < 0 ? state : state.substring(0, open);
    }

    private static String join(String base, Map<String, String> props) {
        if (props.isEmpty()) {
            return base;
        }
        StringBuilder sb = new StringBuilder(base).append('[');
        props.forEach((k, v) -> sb.append(k).append('=').append(v).append(','));
        sb.setCharAt(sb.length() - 1, ']');
        return sb.toString();
    }

    // ------------------------------------------------------------------ grilla

    private int column(int x, int z) {
        return (z + radius) * size + x + radius;
    }

    public boolean inside(int x, int z) {
        return x >= -radius && x <= radius && z >= -radius && z <= radius;
    }

    public short get(int x, int y, int z) {
        return inside(x, z) && y >= minY && y <= maxY ? blocks[(y - minY) * size * size + column(x, z)] : EMPTY;
    }

    void set(int x, int y, int z, short id) {
        if (inside(x, z) && y >= minY && y <= maxY) {
            blocks[(y - minY) * size * size + column(x, z)] = id;
            land[column(x, z)] = true;
        }
    }

    public boolean isLand(int x, int z) {
        return inside(x, z) && land[column(x, z)];
    }

    void setLand(int x, int z) {
        if (inside(x, z)) {
            land[column(x, z)] = true;
        }
    }

    // ------------------------------------------------------------------ contorno

    /** Suma un poligono al contorno de la ciudad. */
    void outline(double[][] points) {
        boolean first = outlines.isEmpty();
        outlines.add(points);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double here = far(points, x, z);
                far[column(x, z)] = first ? here : Math.min(far[column(x, z)], here);
            }
        }
    }

    /**
     * Que tan cerca del borde esta una columna, medido como si fuera un radio: vale radius justo en el contorno
     * y baja un bloque por cada bloque hacia adentro. Asi las ciudades de cualquier forma se escriben igual que una redonda.
     */
    double far(int x, int z) {
        return inside(x, z) ? far[column(x, z)] : radius + 1000;
    }

    /** Acerca una columna al borde: para lo que recorta la ciudad y no es su contorno. */
    void raise(int x, int z, double least) {
        if (inside(x, z)) {
            far[column(x, z)] = Math.max(far[column(x, z)], least);
        }
    }

    double far(double x, double z) {
        double best = Double.MAX_VALUE;
        for (double[][] p : outlines) {
            best = Math.min(best, far(p, x, z));
        }
        return outlines.isEmpty() ? Math.hypot(x, z) : best;
    }

    private double far(double[][] p, double x, double z) {
        double min = Double.MAX_VALUE;
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            double ex = p[j][0] - p[i][0];
            double ez = p[j][1] - p[i][1];
            double t = Math.max(0, Math.min(1, ((x - p[i][0]) * ex + (z - p[i][1]) * ez) / (ex * ex + ez * ez)));
            double dx = x - p[i][0] - ex * t;
            double dz = z - p[i][1] - ez * t;
            min = Math.min(min, dx * dx + dz * dz);
            if (p[i][1] > z != p[j][1] > z && x < ex * (z - p[i][1]) / ez + p[i][0]) {
                in = !in;
            }
        }
        return in ? radius - Math.sqrt(min) : radius + Math.sqrt(min);
    }

    List<double[][]> outlines() {
        return outlines;
    }

    boolean isTaken(int x, int z) {
        return !inside(x, z) || taken[column(x, z)];
    }

    void take(int x, int z) {
        if (inside(x, z)) {
            overlaps += taken[column(x, z)] ? 1 : 0;
            outside += far[column(x, z)] > radius ? 1 : 0;
            taken[column(x, z)] = true;
        }
    }

    boolean isRoad(int x, int z) {
        return inside(x, z) && road[column(x, z)];
    }

    void setRoad(int x, int z) {
        if (inside(x, z)) {
            road[column(x, z)] = true;
        }
    }

    /** Ultima capa con algun bloque en la columna (minY - 1 si no hay ninguno). */
    public int top(int x, int z) {
        for (int y = maxY; y >= minY; y--) {
            if (get(x, y, z) > AIR) {
                return y;
            }
        }
        return minY - 1;
    }

    // ------------------------------------------------------------------ conexiones

    private static final String[] NOT_FULL = {"stairs", "slab", "fence", "_wall", "pane", "iron_bars", "door", "torch", "lantern",
            "carpet", "button", "lever", "leaves", "chain", "ladder", "vine", "rail", "sign", "banner", "bed", "candle", "campfire",
            "skull", "head", "pot", "flower", "grass", "fern", "bush", "sapling", "bell", "chest", "anvil", "rod", "cluster", "bud",
            "water", "lava", "snow", "wheat", "carrots", "potatoes", "beetroots", "bamboo", "lichen", "cauldron", "lectern",
            "grindstone", "stonecutter", "enchanting_table", "brewing_stand", "farmland", "dirt_path", "cobweb", "scaffolding",
            "dripstone", "azalea", "lily", "tulip", "poppy", "dandelion", "cornflower", "allium", "orchid", "daisy", "bluet", "rose",
            "peony", "lilac", "roots", "fungus", "sprouts", "cake", "conduit", "hopper", "decorated", "petals", "mushroom", "wart",
            "fire", "sunflower", "tripwire", "pressure", "coral", "cactus", "cane", "kelp", "pickle", "egg", "propagule", "air", "empty"};
    private static final String[] FULL_ANYWAY = {"snow_block", "grass_block", "powder_snow", "nether_wart_block", "warped_wart_block",
            "mushroom_block", "mushroom_stem", "bamboo_block", "bamboo_planks", "bamboo_mosaic",
            "chiseled_bookshelf", "bookshelf", "sea_lantern", "jack_o_lantern", "packed_mud", "dripstone_block", "coral_block", "stripped_bamboo_block"};
    private final Map<Short, Boolean> fullCache = new HashMap<>();

    /** true si es un cubo completo (sirve de apoyo para rejas, muros y paneles). */
    public boolean isFull(short id) {
        return fullCache.computeIfAbsent(id, k -> {
            String base = base(names.get(k));
            for (String s : FULL_ANYWAY) {
                if (base.endsWith(s)) {
                    return true;
                }
            }
            for (String s : NOT_FULL) {
                if (base.contains(s)) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Calcula las uniones de cercas, muros, paneles y esquinas de escalera, que en el mundo real salen de avisar a los vecinos. */
    void connect() {
        short[] result = blocks.clone();
        int area = size * size;
        for (int i = 0; i < blocks.length; i++) {
            short id = blocks[i];
            if (id <= NATURAL) {
                continue;
            }
            String base = base(names.get(id));
            boolean fence = base.endsWith("_fence");
            boolean wall = base.endsWith("_wall");
            boolean pane = base.endsWith("_pane") || base.equals("iron_bars");
            boolean stairs = base.endsWith("_stairs");
            if (!fence && !wall && !pane && !stairs) {
                continue;
            }
            int y = i / area + minY;
            int z = i % area / size - radius;
            int x = i % size - radius;
            Map<String, String> props = props(names.get(id));
            if (stairs) {
                props.put("shape", stairShape(x, y, z, props));
            } else {
                boolean[] on = new boolean[4];
                int count = 0;
                for (int d = 0; d < 4; d++) {
                    on[d] = joins(base, fence, wall, get(x + dx(d), y, z + dz(d)), d);
                    count += on[d] ? 1 : 0;
                }
                if (wall) {
                    short above = get(x, y + 1, z);
                    boolean covered = above > NATURAL && isFull(above);
                    boolean straight = count == 2 && (on[0] && on[2] || on[1] && on[3]);
                    boolean post = !straight || above > NATURAL && !covered && !base(names.get(above)).endsWith("_wall");
                    for (int d = 0; d < 4; d++) {
                        boolean tall = covered || base(names.get(above)).endsWith("_wall")
                                && joins(base, false, true, get(x + dx(d), y + 1, z + dz(d)), d);
                        props.put(DIRS[d], on[d] ? tall ? "tall" : "low" : "none");
                    }
                    props.put("up", String.valueOf(post));
                } else {
                    for (int d = 0; d < 4; d++) {
                        props.put(DIRS[d], String.valueOf(on[d]));
                    }
                }
            }
            result[i] = id(join(base, props));
        }
        System.arraycopy(result, 0, blocks, 0, blocks.length);
    }

    static int dx(int d) {
        return d == 1 ? -1 : d == 3 ? 1 : 0;
    }

    static int dz(int d) {
        return d == 0 ? 1 : d == 2 ? -1 : 0;
    }

    private boolean joins(String self, boolean fence, boolean wall, short other, int d) {
        if (other <= NATURAL) {
            return other == NATURAL;
        }
        String base = base(names.get(other));
        if (base.endsWith("_fence_gate")) {
            int facing = dir(props(names.get(other)).getOrDefault("facing", "north"));
            return (fence || wall) && ((facing ^ d) & 1) == 1;
        }
        if (fence) {
            return base.endsWith("_fence") && base.startsWith("nether_brick") == self.startsWith("nether_brick") || isFull(other);
        }
        boolean thin = base.endsWith("_pane") || base.equals("iron_bars");
        return thin || base.endsWith("_wall") || isFull(other);
    }

    private String stairShape(int x, int y, int z, Map<String, String> props) {
        int facing = dir(props.getOrDefault("facing", "north"));
        String half = props.getOrDefault("half", "bottom");
        int front = stairFacing(x + dx(facing), y, z + dz(facing), half);
        if (front >= 0 && ((front ^ facing) & 1) == 1 && canTake(x, y, z, facing, half, front + 2 & 3)) {
            return front == (facing + 3 & 3) ? "outer_left" : "outer_right";
        }
        int back = stairFacing(x - dx(facing), y, z - dz(facing), half);
        if (back >= 0 && ((back ^ facing) & 1) == 1 && canTake(x, y, z, facing, half, back)) {
            return back == (facing + 3 & 3) ? "inner_left" : "inner_right";
        }
        return "straight";
    }

    private boolean canTake(int x, int y, int z, int facing, String half, int side) {
        return stairFacing(x + dx(side), y, z + dz(side), half) != facing;
    }

    private int stairFacing(int x, int y, int z, String half) {
        short id = get(x, y, z);
        if (id <= NATURAL || !base(names.get(id)).endsWith("_stairs")) {
            return -1;
        }
        Map<String, String> props = props(names.get(id));
        return props.getOrDefault("half", "bottom").equals(half) ? dir(props.getOrDefault("facing", "north")) : -1;
    }
}
