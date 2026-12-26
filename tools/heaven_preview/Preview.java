// Visor del Cielo sin abrir Minecraft: genera los chunks con HeavenShape y los dibuja con los modelos y texturas reales del cliente.
// Los bloques del Aether salen de su jar en libs/. Uso: ver render.sh en esta carpeta. Tambien valida que cada blockstate usado exista en vanilla 1.20.1.
package com.tcorigenes.tcorigenes.heaven;

import com.google.gson.*;
import com.tcorigenes.tcorigenes.hell.HellShape;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.stream.IntStream;
import java.util.zip.*;
import javax.imageio.ImageIO;

public final class Preview {
    record Face(BufferedImage tex, float[] uv, boolean tint) {}
    record Element(float[] from, float[] to, Face[] faces) {}
    record Part(List<Element> elements, int rx, int ry) {}
    static ZipFile jar, aether;
    static final Map<String, JsonObject> jsons = new java.util.concurrent.ConcurrentHashMap<>();
    static final Map<String, BufferedImage> textures = new java.util.concurrent.ConcurrentHashMap<>();
    static final List<String> bad = new ArrayList<>();
    static final File ASSETS = new File(System.getProperty("propios", "src/main/resources/assets/tcorigenes"));
    static final String[] FACES = {"down", "up", "north", "south", "west", "east"};

    static JsonObject json(String path) {
        return jsons.computeIfAbsent(path, p -> {
            if (p.contains("tcorigenes:")) {
                File own = new File(ASSETS, p.replace("tcorigenes:", ""));
                if (!own.exists()) return null;
                try (Reader r = new FileReader(own)) { return JsonParser.parseReader(r).getAsJsonObject(); }
                catch (IOException ex) { throw new UncheckedIOException(ex); }
            }
            ZipFile from = p.contains("aether:") ? aether : jar;
            ZipEntry e = from.getEntry((from == jar ? "assets/minecraft/" : "assets/aether/") + p.replace("aether:", ""));
            if (e == null) return null;
            try (Reader r = new InputStreamReader(from.getInputStream(e))) { return JsonParser.parseReader(r).getAsJsonObject(); }
            catch (IOException ex) { throw new UncheckedIOException(ex); }
        });
    }

    static BufferedImage texture(String name) {
        return textures.computeIfAbsent(name.replace("minecraft:", ""), n -> {
            if (n.contains("tcorigenes:")) {
                try {
                    BufferedImage in = ImageIO.read(new File(ASSETS, "textures/" + n.replace("tcorigenes:", "") + ".png")), out = new BufferedImage(in.getWidth(), in.getWidth(), BufferedImage.TYPE_INT_ARGB);
                    out.getGraphics().drawImage(in, 0, 0, null);
                    return out;
                } catch (IOException ex) { throw new UncheckedIOException(ex); }
            }
            ZipFile from = n.contains("aether:") ? aether : jar;
            ZipEntry e = from.getEntry((from == jar ? "assets/minecraft/" : "assets/aether/") + "textures/" + n.replace("aether:", "") + ".png");
            if (e == null) return null;
            try {
                BufferedImage in = ImageIO.read(from.getInputStream(e));
                BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
                out.getGraphics().drawImage(in, 0, 0, null);
                return out;
            } catch (IOException ex) { throw new UncheckedIOException(ex); }
        });
    }

    static boolean matches(JsonObject when, Map<String, String> props) {
        if (when.has("OR")) { for (JsonElement e : when.getAsJsonArray("OR")) if (matches(e.getAsJsonObject(), props)) return true; return false; }
        if (when.has("AND")) { for (JsonElement e : when.getAsJsonArray("AND")) if (!matches(e.getAsJsonObject(), props)) return false; return true; }
        for (var e : when.entrySet()) {
            if (!Arrays.asList(e.getValue().getAsString().split("\\|")).contains(props.getOrDefault(e.getKey(), "false"))) return false;
        }
        return true;
    }

    static List<Part> parts(String state) {
        String base = base(state);
        Map<String, String> props = props(state);
        List<Part> out = new ArrayList<>();
        JsonObject bs = json("blockstates/" + base + ".json");
        if (bs == null) { bad.add("NO EXISTE: " + state); return out; }
        if (bs.has("variants")) {
            JsonElement chosen = null;
            Set<String> known = new HashSet<>();
            for (var e : bs.getAsJsonObject("variants").entrySet()) {
                boolean ok = true;
                for (String kv : e.getKey().isEmpty() ? new String[0] : e.getKey().split(",")) {
                    String[] p = kv.split("=");
                    known.add(p[0]);
                    if (props.containsKey(p[0]) && !props.get(p[0]).equals(p[1])) ok = false;
                }
                if (ok && chosen == null) chosen = e.getValue();
            }
            if (chosen == null) { bad.add("ESTADO INVALIDO: " + state); return out; }
            for (String k : props.keySet()) if (!known.contains(k) && !Set.of("waterlogged", "persistent", "distance", "part", "rotation", "level", "facing", "hanging", "lit", "axis", "half", "open", "powered", "hinge", "type", "occupied", "age", "signal_fire", "in_wall", "layers", "candles", "berries", "honey_level", "face", "snowy", "attachment").contains(k)) bad.add("propiedad rara " + k + ": " + state);
            add(out, chosen);
        } else {
            for (JsonElement m : bs.getAsJsonArray("multipart")) {
                JsonObject o = m.getAsJsonObject();
                if (!o.has("when") || matches(o.getAsJsonObject("when"), props)) add(out, o.get("apply"));
            }
        }
        return out;
    }

    static void add(List<Part> out, JsonElement apply) {
        JsonObject v = apply.isJsonArray() ? apply.getAsJsonArray().get(0).getAsJsonObject() : apply.getAsJsonObject();
        out.add(new Part(model(v.get("model").getAsString()), v.has("x") ? v.get("x").getAsInt() / 90 : 0, v.has("y") ? v.get("y").getAsInt() / 90 : 0));
    }

    static List<Element> model(String name) {
        boolean own = name.contains("golden_oak") || name.contains("cherry") || name.contains("azalea") || name.contains("petals"); // hojas con color propio
        Map<String, String> tex = new HashMap<>();
        JsonArray elements = null;
        for (String n = name; n != null; ) {
            JsonObject m = json("models/" + n.replace("minecraft:", "") + ".json");
            if (m == null) break;
            if (m.has("textures")) for (var e : m.getAsJsonObject("textures").entrySet()) tex.putIfAbsent(e.getKey(), e.getValue().getAsString());
            if (elements == null && m.has("elements")) elements = m.getAsJsonArray("elements");
            n = m.has("parent") ? m.get("parent").getAsString() : null;
        }
        List<Element> out = new ArrayList<>();
        if (elements == null) return out;
        for (JsonElement el : elements) {
            JsonObject o = el.getAsJsonObject();
            float[] from = vec(o.getAsJsonArray("from")), to = vec(o.getAsJsonArray("to"));
            Face[] faces = new Face[6];
            for (int i = 0; i < 6; i++) {
                JsonObject f = o.getAsJsonObject("faces").getAsJsonObject(FACES[i]);
                if (f == null) continue;
                String t = f.get("texture").getAsString();
                for (int g = 0; t != null && t.startsWith("#") && g < 9; g++) t = tex.get(t.substring(1));
                float[] uv = f.has("uv") ? vec4(f.getAsJsonArray("uv")) : null;
                faces[i] = new Face(t == null ? null : texture(t), uv, f.has("tintindex") && !own);
            }
            out.add(new Element(from, to, faces));
        }
        return out;
    }

    static float[] vec(JsonArray a) { return new float[] {a.get(0).getAsFloat() / 16, a.get(1).getAsFloat() / 16, a.get(2).getAsFloat() / 16}; }
    static float[] vec4(JsonArray a) { return new float[] {a.get(0).getAsFloat() / 16, a.get(1).getAsFloat() / 16, a.get(2).getAsFloat() / 16, a.get(3).getAsFloat() / 16}; }

    static String base(String s) { int i = s.indexOf('['); return i < 0 ? s : s.substring(0, i); }
    static Map<String, String> props(String s) {
        Map<String, String> out = new TreeMap<>();
        int i = s.indexOf('[');
        if (i > 0) for (String kv : s.substring(i + 1, s.length() - 1).split(",")) { String[] p = kv.split("="); out.put(p[0], p[1]); }
        return out;
    }

    static int X0, Z0, NX, NZ;
    static final boolean HELL = Boolean.getBoolean("infierno");
    /** Una de las cuatro dimensiones sin fin: -Dreino=luna. Con -Dseco=true se le saca el agua. */
    static final com.tcorigenes.tcorigenes.realm.Realm REALM = System.getProperty("reino") == null ? null : com.tcorigenes.tcorigenes.realm.Realm.of(System.getProperty("reino"));
    static final boolean DRY = Boolean.getBoolean("seco");
    static final int Y0 = REALM != null ? REALM.minY : HELL ? HellShape.MIN_Y : HeavenCanvas.MIN_Y, NY = (REALM != null ? REALM.maxY : HELL ? HellShape.MAX_Y : HeavenCanvas.MAX_Y) - Y0 + 1;
    static byte[][][] world; // por columna de chunk y seccion de 16 (null si es todo aire); entran 255 bloques distintos
    static List<Part>[] shapes;
    static int[] flat;
    static final BitSet glow = new BitSet();

    static int idAt(int x, int y, int z) {
        int dx = x - X0, dz = z - Z0;
        if (dx < 0 || dz < 0 || dx >= NX || dz >= NZ || y < Y0 || y >= Y0 + NY) return 0;
        byte[] section = world[(dz >> 4) * (NX >> 4) + (dx >> 4)][y - Y0 >> 4];
        return section == null ? 0 : section[((y - Y0 & 15) << 8) | ((dz & 15) << 4) | (dx & 15)] & 255;
    }

    static double[] trace(double ox, double oy, double oz, double dx, double dy, double dz, double max) {
        // entra de una a la caja generada
        double in = 0, out = max;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {X0, Y0, Z0}, hi = {X0 + NX, Y0 + NY, Z0 + NZ};
        for (int a = 0; a < 3; a++) {
            double n = (lo[a] - o[a]) / d[a], f = (hi[a] - o[a]) / d[a];
            in = Math.max(in, Math.min(n, f)); out = Math.min(out, Math.max(n, f));
        }
        if (in >= out) return null;
        double t = in > 0 ? in + 1e-6 : 0;
        int x = (int) Math.floor(ox + dx * t), y = (int) Math.floor(oy + dy * t), z = (int) Math.floor(oz + dz * t);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = (x + (sx > 0 ? 1 : 0) - ox) / dx, ty = (y + (sy > 0 ? 1 : 0) - oy) / dy, tz = (z + (sz > 0 ? 1 : 0) - oz) / dz;
        double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
        int face = 1;
        while (t < out) {
            int id = idAt(x, y, z);
            if (id > 0) {
                double[] hit = hit(id, ox - x, oy - y, oz - z, dx, dy, dz, t, face);
                if (hit != null) return hit;
            }
            if (tx < ty && tx < tz) { x += sx; t = tx; tx += ax; face = sx > 0 ? 4 : 5; }
            else if (ty < tz) { y += sy; t = ty; ty += ay; face = sy > 0 ? 0 : 1; }
            else { z += sz; t = tz; tz += az; face = sz > 0 ? 2 : 3; }
        }
        return null;
    }

    static final Map<String, int[]> SKY = Map.of("tidal_ossuary", new int[] {22, 40, 58, 6, 10, 20}, "synthetic_wasteland", new int[] {92, 58, 96, 24, 26, 44}, "luna", new int[] {4, 4, 6, 4, 4, 6}, "ashen_realm", new int[] {250, 232, 200, 176, 196, 212});
    static final double[] SHADE = {0.5, 1.0, 0.75, 0.82, 0.62, 0.68};

    static double[] hit(int id, double ox, double oy, double oz, double dx, double dy, double dz, double tin, int face) {
        if (flat[id] != 0) return new double[] {flat[id], tin, glow.get(id) ? 1.15 : SHADE[face], glow.get(id) ? 9 : face};
        double best = 1e9; int color = 0, bf = 0;
        for (Part p : shapes[id]) {
            // se lleva el rayo al espacio del modelo sin girar
            double[] o = unrotate(ox - .5, oy - .5, oz - .5, p), d = unrotate(dx, dy, dz, p);
            for (Element e : p.elements) {
                double t0 = -1e9, t1 = 1e9; int f = 0;
                boolean miss = false;
                for (int a = 0; a < 3 && !miss; a++) {
                    double lo = e.from[a] - .5, hi = e.to[a] - .5;
                    if (Math.abs(d[a]) < 1e-9) { miss = o[a] < lo || o[a] > hi; continue; }
                    double n = (lo - o[a]) / d[a], q = (hi - o[a]) / d[a];
                    int nf = a == 0 ? 4 : a == 1 ? 0 : 2;
                    if (n > q) { double s = n; n = q; q = s; nf++; }
                    if (n > t0) { t0 = n; f = nf; }
                    t1 = Math.min(t1, q);
                }
                if (miss || t0 > t1 + 1e-6 || t0 < 0 || t0 >= best || e.faces[f] == null || e.faces[f].tex == null) continue;
                double hx = o[0] + d[0] * t0 + .5, hy = o[1] + d[1] * t0 + .5, hz = o[2] + d[2] * t0 + .5;
                double u = f == 4 ? hz : f == 5 ? 1 - hz : f == 2 ? 1 - hx : hx, v = f < 2 ? hz : 1 - hy;
                Face fc = e.faces[f];
                int w = fc.tex.getWidth();
                int c = fc.tex.getRGB(Math.min(w - 1, Math.max(0, (int) (u * w))), Math.min(w - 1, Math.max(0, (int) (v * w))));
                if ((c >>> 24) < 100) continue;
                if (fc.tint) { int g = fc.tex == texture("block/oak_leaves") ? 0xFFE873 : 0x9FDB9A; c = mul(c, (g >> 16 & 255) / 255.0, (g >> 8 & 255) / 255.0, (g & 255) / 255.0); }
                best = t0; color = c; bf = f;
            }
        }
        return best > 1e8 ? null : new double[] {color & 0xFFFFFF, best, glow.get(id) ? 1.25 : SHADE[bf], glow.get(id) ? 9 : bf};
    }

    static double[] unrotate(double x, double y, double z, Part p) {
        for (int i = 0; i < p.ry; i++) { double t = x; x = z; z = -t; }
        for (int i = 0; i < p.rx; i++) { double t = y; y = -z; z = t; }
        return new double[] {x, y, z};
    }

    static int mul(int c, double r, double g, double b) {
        return c & 0xFF000000 | (int) Math.min(255, (c >> 16 & 255) * r) << 16 | (int) Math.min(255, (c >> 8 & 255) * g) << 8 | (int) Math.min(255, (c & 255) * b);
    }

    static boolean solid(int x, int y, int z) {
        int id = idAt(x, y, z);
        return id > 0 && !HeavenCanvas.name((short) id).matches("water|lava|red_carpet|yellow_carpet|grass|dead_bush|.*tulip|.*daisy|lily.*|azure.*|candle.*");
    }

    static boolean lava(int x, int y, int z) { int id = idAt(x, y, z); return id > 0 && HeavenCanvas.name((short) id).equals("lava"); }

    static boolean stands(int x, int y, int z) { return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z); }

    /** Lo perfecto es simetrico bloque a bloque y se llega caminando (saltando de a un bloque) de la entrada a todo lo que importa. */
    static void check() {
        int uneven = 0;
        for (int x = 0; x < 488; x++) for (int z = 0; z <= x; z++) if (Math.hypot(x, z) < 487) for (int y = Y0; y < Y0 + NY; y++) {
            String n = base(HeavenCanvas.name((short) idAt(x, y, z)));
            if (x <= 46 && y > HeavenShape.PALACE) { // el trono solo es igual a los costados
                for (int[] i : new int[][] {{x, z}, {z, x}, {x, -z}, {z, -x}})
                    if (Math.abs(i[0]) <= 24 && idAt(i[0], y, i[1]) != idAt(-i[0], y, i[1]) && uneven++ < 5) System.out.println("  trono distinto en " + i[0] + " " + y + " " + i[1]);
                if (z <= 24) continue;
            }
            int[][] images = {{-x, z}, {x, -z}, {-x, -z}, {z, x}, {-z, x}, {z, -x}, {-z, -x}};
            for (int[] i : images) if (!n.equals(base(HeavenCanvas.name((short) idAt(i[0], y, i[1]))))) { if (uneven++ < 5) System.out.println("  distinto en " + x + " " + y + " " + z + ": " + n); break; }
        }
        System.out.println("asimetrias: " + uneven);
        BitSet seen = new BitSet();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        int[] start = {0, HeavenShape.GROUND, 950};
        while (!stands(start[0], start[1], start[2])) if (++start[1] > 230) { System.out.println("MAL: no hay donde aparecer"); return; }
        System.out.println("se aparece en y=" + start[1]);
        queue.add(start);
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[2] + d[1];
                if (x < X0 || z < Z0 || x >= X0 + NX || z >= Z0 + NZ) continue;
                for (int y = p[1] + 1; y >= p[1] - 3; y--) {
                    if (!stands(x, y, z) || y > p[1] && solid(p[0], p[1] + 2, p[2])) continue;
                    int key = ((z - Z0) * NX + x - X0) * NY + y - Y0;
                    if (!seen.get(key)) { seen.set(key); queue.add(new int[] {x, y, z}); }
                    break;
                }
            }
        }
        System.out.println("lugares alcanzables a pie: " + seen.cardinality());
        for (int cx = X0; cx < X0 + NX; cx++) for (int cz = Z0; cz < Z0 + NZ; cz++) for (int y = Y0; y < Y0 + NY; y++) {
            String n = base(HeavenCanvas.name((short) idAt(cx, y, cz)));
            if (!n.equals("bell") && !n.equals("chest") && !n.equals("beacon")) continue;
            int near = n.equals("beacon") ? 40 : 3;
            boolean ok = false;
            for (int dx = -4; dx <= 4 && !ok; dx++) for (int dz = -4; dz <= 4 && !ok; dz++) for (int dy = -near; dy <= 2 && !ok; dy++)
                if (Math.hypot(dx, dz) < 4.1 && cx + dx >= X0 && cz + dz >= Z0 && cx + dx < X0 + NX && cz + dz < Z0 + NZ) ok = seen.get(((cz + dz - Z0) * NX + cx + dx - X0) * NY + y + dy - Y0);
            if (!ok || !n.equals("chest")) System.out.println("  " + (ok ? "se llega: " : "NO se llega: ") + n + " " + cx + " " + y + " " + cz);
        }
    }

    /** Recorre el Infierno desde donde se cae hasta Deiros: a pie, o (strict) con lo que sueltan los jefes y sin salirse del camino. */
    static void walk(boolean strict) {
        BitSet seen = new BitSet();
        List<int[]> now = new ArrayList<>(), next = new ArrayList<>();
        int[] start = HellShape.STOPS[0].clone();
        while (!stands(start[0], start[1], start[2])) if (++start[1] > 140) { System.out.println("MAL: no hay donde aparecer"); return; }
        now.add(start);
        int[] steps = new int[HellShape.STOPS.length];
        Arrays.fill(steps, -1);
        for (int level = 0; !now.isEmpty(); level++) {
            for (int[] p : now) {
                for (int i = 0; i < steps.length; i++) {
                    int[] s = HellShape.STOPS[i];
                    if (steps[i] < 0 && Math.abs(p[0] - s[0]) <= 3 && Math.abs(p[1] - s[1]) <= 3 && Math.abs(p[2] - s[2]) <= 3) { steps[i] = level; if (strict && i == steps.length - 2) next.add(HellShape.STOPS[i + 1].clone()); } // de ahi se planea
                }
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = p[0] + d[0], z = p[2] + d[1];
                    if (x < X0 || z < Z0 || x >= X0 + NX || z >= Z0 + NZ || strict && !HellShape.onRoute(x, z)) continue;
                    int up = strict && HellShape.scar(x, z) ? 90 : 1, down = strict && HellShape.drop(x, z) ? 90 : 3;
                    for (int y = p[1] + up; y >= p[1] - down; y--) {
                        if (!(stands(x, y, z) || strict && lava(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z)) || y == p[1] + 1 && solid(p[0], p[1] + 2, p[2])) continue;
                        int key = ((z - Z0) * NX + x - X0) * NY + y - Y0;
                        if (!seen.get(key)) { seen.set(key); next.add(new int[] {x, y, z}); }
                        break;
                    }
                }
            }
            List<int[]> t = now; now = next; next = t; next.clear();
        }
        for (int i = 0; i < steps.length; i++) System.out.println("  " + (steps[i] < 0 ? "NO SE LLEGA: " : "se llega: ") + HellShape.STOP_NAMES[i] + (steps[i] < 0 ? "" : ", " + steps[i] + " pasos desde la llegada"));
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        // jar jarDelAether salida xMin zMin xMax zMax [giro inclinacion distancia objetivoX objetivoY objetivoZ]...
        String[] a = args.clone();
        jar = new ZipFile(a[0]); aether = new ZipFile(a[1]); a = Arrays.copyOfRange(a, 1, a.length);
        String out = a[1];
        if (REALM != null) {
            com.tcorigenes.tcorigenes.realm.Realm.seed = Integer.getInteger("semilla", 0); // la que saca MapUpdate de la del mundo
            for (var sight : REALM.sights(0, 0, 3000)) System.out.println(sight.name() + " " + sight.x() + " " + Math.round(REALM.top(sight.x(), sight.z())) + " " + sight.z());
            for (int k = 0; k < REALM.biomes.length; k++) search: for (int r = 0; r < 60; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j += Math.abs(i) == r ? 1 : Math.max(1, 2 * r)) { // donde hay de cada bioma
                boolean all = true;
                for (int q = 0; q < 9; q++) all &= REALM.biome(i * 64 + (q % 3 - 1) * 60, 64, j * 64 + (q / 3 - 1) * 60) == k;
                if (all) { System.out.println("bioma " + REALM.biomes[k] + " " + i * 64 + " " + j * 64); break search; }
            }
        }
        X0 = Math.floorDiv(Integer.parseInt(a[2]), 16) * 16; Z0 = Math.floorDiv(Integer.parseInt(a[3]), 16) * 16;
        NX = Math.floorDiv(Integer.parseInt(a[4]) - X0 + 15, 16) * 16; NZ = Math.floorDiv(Integer.parseInt(a[5]) - Z0 + 15, 16) * 16;
        int cx = NX >> 4, cz = NZ >> 4;
        world = new byte[cx * cz][][];
        java.util.concurrent.ForkJoinPool pool = new java.util.concurrent.ForkJoinPool(3);
        long t0 = System.nanoTime();
        pool.submit(() -> IntStream.range(0, cx * cz).parallel().forEach(i -> {
            HeavenCanvas c = REALM != null ? REALM.draw((X0 >> 4) + i % cx, (Z0 >> 4) + i / cx) : HELL ? HellShape.draw((X0 >> 4) + i % cx, (Z0 >> 4) + i / cx) : HeavenShape.draw((X0 >> 4) + i % cx, (Z0 >> 4) + i / cx);
            byte[][] cells = new byte[NY + 15 >> 4][];
            for (int y = 0; y < NY; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                short id = c.get(c.x0 + x, Y0 + y, c.z0 + z);
                if (id == 0 || DRY && HeavenCanvas.name(id).equals("water")) continue;
                if (id > 255) throw new IllegalStateException("mas de 255 bloques");
                if (cells[y >> 4] == null) cells[y >> 4] = new byte[4096];
                cells[y >> 4][(y & 15) << 8 | z << 4 | x] = (byte) id;
            }
            world[i] = cells;
        })).get();
        long ms = (System.nanoTime() - t0) / 1000000;
        long[] count = new long[4096];
        int top = 0;
        for (byte[][] w : world) for (int q = 0; q < w.length; q++) if (w[q] != null) for (int i = 0; i < 4096; i++) if (w[q][i] != 0) { count[w[q][i] & 255]++; top = Math.max(top, Y0 + q * 16 + (i >> 8)); }
        int n = 1;
        for (int i = 1; i < 4096; i++) if (count[i] > 0) n = i + 1;
        shapes = new List[n]; flat = new int[n];
        for (short i = 1; i < n; i++) {
            if (count[i] == 0) continue;
            String name = HeavenCanvas.name(i), base = base(name);
            if (base.contains("aercloud")) { flat[i] = 0xF4F8FF; continue; }
            shapes[i] = parts(name);
            if (base.matches("lava|magma_block|shroomlight|sea_lantern|tcorigenes:(neon_.*|.*_coral|cyclopean_glyph|tesla_core|.*_crystal.*|lumen_fan|lure_stalk|ashen_sun_carving)")) glow.set(i);
            if (base.equals("lava")) flat[i] = 0xFF7A1C;
            else if (base.equals("water")) flat[i] = 0x3F9BE4;
            else if (shapes[i].stream().allMatch(p -> p.elements.isEmpty())) flat[i] = base.contains("chest") ? 0x9A6A2A : 0xFF00FF;
        }
        System.out.printf("%d chunks en %d ms (%.2f ms por chunk), alto maximo y=%d%n", cx * cz, ms, ms * 4.0 / (cx * cz), top);
        for (short i = 1; i < n; i++) if (base(HeavenCanvas.name(i)).matches("chest|bell|beacon|.*_ore")) System.out.println("  " + HeavenCanvas.name(i) + " x" + count[i]);
        for (String b : new TreeSet<>(bad)) System.out.println("  MAL " + b);
        if (a.length == 7 && a[6].equals("prueba")) { if (HELL) { walk(false); System.out.println("con barca, colmillo, mazo y pluma, sin salirse del camino:"); walk(true); for (double[] p : HellShape.route()) System.out.printf(Locale.ROOT, "RUTA %.1f %.1f %.1f%n", p[0], p[1], p[2]); } else check(); pool.shutdown(); return; }
        if (!HELL && REALM == null) for (int i = Math.floorDiv(X0, HeavenShape.CELL); i * HeavenShape.CELL < X0 + NX; i++) for (int j = Math.floorDiv(Z0, HeavenShape.CELL); j * HeavenShape.CELL < Z0 + NZ; j++) {
            HeavenShape.Ruin r = HeavenShape.ruinAt(i, j);
            if (r != null && a.length < 7) System.out.printf("  ruina tipo %d en %.0f %d %.0f, radio %.0f%n", r.kind(), r.x(), r.y(), r.z(), r.radius());
        }
        int W = 1280, H = 720, S = 2;
        for (int shot = 6; shot + 5 < a.length; shot += 6) {
            double yaw = Math.toRadians(Double.parseDouble(a[shot])), pitch = Math.toRadians(Double.parseDouble(a[shot + 1])), dist = Double.parseDouble(a[shot + 2]);
            double gx = Double.parseDouble(a[shot + 3]), gy = Double.parseDouble(a[shot + 4]), gz = Double.parseDouble(a[shot + 5]);
            double[] f = {-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch)};
            double[] rt = {Math.cos(yaw), 0, -Math.sin(yaw)};
            double[] up = {rt[1] * f[2] - rt[2] * f[1], rt[2] * f[0] - rt[0] * f[2], rt[0] * f[1] - rt[1] * f[0]};
            double[] eye = {gx - f[0] * dist, gy - f[1] * dist, gz - f[2] * dist};
            double[] sun = {0.45, 0.8, 0.4};
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            pool.submit(() -> IntStream.range(0, H).parallel().forEach(py -> {
                for (int px = 0; px < W; px++) {
                    double r = 0, g = 0, b = 0;
                    for (int s = 0; s < S * S; s++) {
                        double u = (px + (s % S + .5) / S - W / 2.0) / H * 1.4, v = -(py + (s / S + .5) / S - H / 2.0) / H * 1.4;
                        double dx = f[0] + rt[0] * u + up[0] * v + 1e-7, dy = f[1] + rt[1] * u + up[1] * v + 1e-7, dz = f[2] + rt[2] * u + up[2] * v + 1e-7;
                        double[] h = trace(eye[0], eye[1], eye[2], dx, dy, dz, 2500);
                        double k = Math.min(1, Math.max(0, dy * 1.2 + 0.35));
                        double sr = 236 - 116 * k, sg = 238 - 70 * k, sb = 246 - 6 * k;
                        if (REALM != null) { int[] q = SKY.get(System.getProperty("reino")); sr = q[0] + (q[3] - q[0]) * k; sg = q[1] + (q[4] - q[1]) * k; sb = q[2] + (q[5] - q[2]) * k; }
                        if (HELL) { sr = 96 - 78 * k; sg = 30 - 24 * k; sb = 22 - 14 * k; }
                        if (h != null) {
                            double t = h[1] - 1e-4, sh = h[2];
                            double hx = eye[0] + dx * t, hy = eye[1] + dy * t, hz = eye[2] + dz * t;
                            if (h[3] == 9) { } else if (h[3] == 0 || h[3] == 2 || h[3] == 4 || trace(hx, hy, hz, sun[0], sun[1], sun[2], 160) != null) sh *= 0.62;
                            double fog = HELL ? Math.min(0.8, Math.max(0, t - 200) / 2600) : Math.min(0.85, t / 1800);
                            int c = (int) h[0];
                            sr = (c >> 16 & 255) * sh * (1 - fog) + sr * fog; sg = (c >> 8 & 255) * sh * (1 - fog) + sg * fog; sb = Math.min(255, (c & 255) * sh * 1.02) * (1 - fog) + sb * fog;
                        }
                        r += Math.min(255, sr); g += Math.min(255, sg); b += Math.min(255, sb);
                    }
                    int q = S * S;
                    img.setRGB(px, py, (int) (r / q) << 16 | (int) (g / q) << 8 | (int) (b / q));
                }
            })).get();
            ImageIO.write(img, "png", new File(out.replace(".png", "_" + (shot - 6) / 6 + ".png")));
        }
        pool.shutdown();
    }
}
