// Visor de los reinos sin abrir Minecraft: arma el Blueprint y lo dibuja con los modelos y texturas reales del cliente.
// Uso: ver render.sh en esta carpeta. Tambien valida que cada blockstate usado exista en vanilla 1.20.1.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.google.gson.*;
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
    static ZipFile jar;
    static final Map<String, JsonObject> jsons = new HashMap<>();
    static final Map<String, BufferedImage> textures = new HashMap<>();
    static final List<String> bad = new ArrayList<>();
    static final String[] FACES = {"down", "up", "north", "south", "west", "east"};
    // Bloques que las vetas de minerales y las bolsas de tierra reemplazan despues de generar la estructura.
    static final Set<String> REPLACED = Set.of("stone", "granite", "diorite", "andesite", "tuff", "deepslate", "netherrack", "basalt", "blackstone");

    static JsonObject json(String path) {
        return jsons.computeIfAbsent(path, p -> {
            ZipEntry e = jar.getEntry("assets/minecraft/" + p);
            if (e == null) return null;
            try (Reader r = new InputStreamReader(jar.getInputStream(e))) { return JsonParser.parseReader(r).getAsJsonObject(); }
            catch (IOException ex) { throw new UncheckedIOException(ex); }
        });
    }

    static BufferedImage texture(String name) {
        return textures.computeIfAbsent(name.replace("minecraft:", ""), n -> {
            ZipEntry e = jar.getEntry("assets/minecraft/textures/" + n + ".png");
            if (e == null) return null;
            try {
                BufferedImage in = ImageIO.read(jar.getInputStream(e));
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
        String base = Blueprint.base(state);
        Map<String, String> props = Blueprint.props(state);
        List<Part> out = new ArrayList<>();
        JsonObject bs = json("blockstates/" + base + ".json");
        if (bs == null) { bad.add("NO EXISTE: " + state); return out; }
        if (REPLACED.contains(base)) bad.add("lo pisan los minerales: " + state);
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
            for (String k : props.keySet()) if (!known.contains(k) && !Set.of("waterlogged", "persistent", "distance", "part", "rotation", "level", "facing", "hanging", "lit", "axis", "half", "open", "powered", "hinge", "type", "occupied", "age", "signal_fire", "in_wall", "layers", "candles", "berries", "honey_level", "attachment", "face").contains(k)) bad.add("propiedad rara " + k + ": " + state);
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
        boolean own = name.contains("cherry") || name.contains("azalea") || name.contains("petals"); // hojas con color propio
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

    static Blueprint bp;
    static List<Part>[] shapes;
    static int[] flat;
    static int natural;
    static boolean sky;

    /** Con KP_CORTE=y no dibuja nada por encima de esa altura: se ven los interiores. */
    static final int CUT = Integer.parseInt(System.getenv().getOrDefault("KP_CORTE", "999"));
    static int idAt(int x, int y, int z) { if (y > CUT) return 0;
        if (!sky && y <= 0 && !bp.isLand(x, z)) return Blueprint.NATURAL;
        int id = bp.get(x, y, z);
        return id == Blueprint.EMPTY && y <= 0 && !sky ? Blueprint.NATURAL : id;
    }

    /** Devuelve {color, t} o null. */
    static double[] trace(double ox, double oy, double oz, double dx, double dy, double dz, double max, boolean shadow) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = (x + (sx > 0 ? 1 : 0) - ox) / dx, ty = (y + (sy > 0 ? 1 : 0) - oy) / dy, tz = (z + (sz > 0 ? 1 : 0) - oz) / dz;
        double ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
        double t = 0;
        int face = 1;
        while (t < max) {
            if (y < bp.minY && sy < 0 || y > bp.maxY && sy > 0) return null;
            int id = y > bp.maxY ? 0 : idAt(x, y, z);
            if (id > Blueprint.AIR) {
                double[] hit = hit(id, ox - x, oy - y, oz - z, dx, dy, dz, t, face);
                if (hit != null) return hit;
            }
            if (tx < ty && tx < tz) { x += sx; t = tx; tx += ax; face = sx > 0 ? 4 : 5; }
            else if (ty < tz) { y += sy; t = ty; ty += ay; face = sy > 0 ? 0 : 1; }
            else { z += sz; t = tz; tz += az; face = sz > 0 ? 2 : 3; }
        }
        return null;
    }

    static final double[] SHADE = {0.5, 1.0, 0.75, 0.82, 0.62, 0.68};

    static double[] hit(int id, double ox, double oy, double oz, double dx, double dy, double dz, double tin, int face) {
        if (flat[id] != 0) return new double[] {flat[id], tin, SHADE[face], face};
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
                if (fc.tint) { int g = 0x7DB548; c = mul(c, (g >> 16 & 255) / 255.0, (g >> 8 & 255) / 255.0, (g & 255) / 255.0); }
                best = t0; color = c; bf = f;
            }
        }
        return best > 1e8 ? null : new double[] {color & 0xFFFFFF, best, SHADE[bf], bf};
    }

    static double[] unrotate(double x, double y, double z, Part p) {
        for (int i = 0; i < p.ry; i++) { double t = x; x = z; z = -t; }
        for (int i = 0; i < p.rx; i++) { double t = y; y = -z; z = t; }
        return new double[] {x, y, z};
    }

    static int mul(int c, double r, double g, double b) {
        return c & 0xFF000000 | (int) Math.min(255, (c >> 16 & 255) * r) << 16 | (int) Math.min(255, (c >> 8 & 255) * g) << 8 | (int) Math.min(255, (c & 255) * b);
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        // jar civ tamaño semilla salida [giro inclinacion distancia objetivoX objetivoY objetivoZ]
        jar = new ZipFile(a[0]);
        long t0 = System.nanoTime();
        // "reino@bioma" lo dibuja con los materiales de ese bioma (ver Regional)
        String[] where = a[1].split("@");
        a[1] = where[0];
        String changes = where.length > 1 ? Regional.changes(where[0], where[1]) : null;
        // "reino+3" es su barrio 3
        String[] piece = a[1].split("\\+");
        a[1] = piece[0];
        bp = piece.length == 1 ? Cities.build(a[1], Integer.parseInt(a[2]), Long.parseLong(a[3]))
                : piece[1].equals("5") ? OutpostPlan.build(a[1], Long.parseLong(a[3])) : Cities.buildSuburb(a[1], Integer.parseInt(a[2]), Long.parseLong(a[3]), Integer.parseInt(piece[1]), new Town(a[1], Integer.parseInt(a[2]), Long.parseLong(a[3]), 15));
        long ms = (System.nanoTime() - t0) / 1000000;
        natural = 0x7DA650;
        sky = a[1].equals("pater_2");
        if (a[1].equals("deiros_1")) natural = 0xBE6621;
        if (a[1].equals("deiros_2")) natural = 0xD9CFA0;
        if (a[1].equals("hereje")) natural = 0xF4FBFB;
        shapes = new List[bp.paletteSize()];
        flat = new int[bp.paletteSize()];
        int[] count = new int[bp.paletteSize()];
        int blocks = 0, top = 0;
        for (int x = -bp.radius; x <= bp.radius; x++) for (int z = -bp.radius; z <= bp.radius; z++) for (int y = bp.minY; y <= bp.maxY; y++) {
            int id = bp.get(x, y, z);
            if (id > Blueprint.NATURAL) { count[id]++; blocks++; top = Math.max(top, y); }
        }
        for (short i = 3; i < shapes.length; i++) {
            if (count[i] == 0) continue;
            String name = Regional.apply(bp.name(i).replace("tcorigenes:private_", ""), changes, n -> jar.getEntry("assets/minecraft/blockstates/" + n + ".json") != null);
            String base = Blueprint.base(name);
            shapes[i] = parts(name);
            if (base.equals("water")) flat[i] = 0x3F76E4;
            else if (base.equals("lava")) flat[i] = 0xF07A1A;
            else if (shapes[i].stream().allMatch(p -> p.elements.isEmpty())) flat[i] = base.endsWith("_bed") ? 0xA03030 : base.contains("banner") ? 0xC0A040 : base.contains("skull") || base.contains("head") ? 0xD8D8C8 : base.contains("chest") ? 0x9A6A2A : 0;
        }
        flat[Blueprint.NATURAL] = natural;
        System.out.printf("%s tam=%s: %d ms, %d bloques, %d estados, alto %d de %d, gente %d%n", a[1], a[2], ms, blocks, shapes.length, top, bp.maxY, bp.people.size());
        int chests = 0;
        for (int i = 3; i < shapes.length; i++) if (bp.name((short) i).startsWith("chest")) chests += count[i];
        System.out.println("cofres " + chests + ", encimados " + bp.overlaps + ", fuera del contorno " + bp.outside);
        // gente metida dentro de un bloque o en el aire
        int stuck = 0;
        for (Blueprint.Spot s : bp.people) {
            if (solid(s.x(), s.y(), s.z()) || solid(s.x(), s.y() + 1, s.z()) || !solid(s.x(), s.y() - 1, s.z())) { stuck++; if (stuck < 6) System.out.println("  gente mal parada en " + s + " sobre " + bp.name(bp.get(s.x(), s.y() - 1, s.z()))); }
        }
        if (stuck > 0) bad.add(stuck + " personas mal paradas");
        for (String b : new TreeSet<>(bad)) System.out.println("  MAL " + b);
        if (top >= bp.maxY) System.out.println("  MAL: toca el techo del plano");
        if (a.length < 6) return;
        int W = Integer.parseInt(System.getenv().getOrDefault("KP_ANCHO", "1280")), H = W * 5 / 8;
        for (int shot = 5; shot + 5 < a.length; shot += 6) {
            double yaw = Math.toRadians(Double.parseDouble(a[shot])), pitch = Math.toRadians(Double.parseDouble(a[shot + 1])), dist = Double.parseDouble(a[shot + 2]);
            double gx = Double.parseDouble(a[shot + 3]), gy = Double.parseDouble(a[shot + 4]), gz = Double.parseDouble(a[shot + 5]);
            double[] f = {-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch)};
            double[] rt = {Math.cos(yaw), 0, -Math.sin(yaw)};
            double[] up = {rt[1] * f[2] - rt[2] * f[1], rt[2] * f[0] - rt[0] * f[2], rt[0] * f[1] - rt[1] * f[0]};
            double[] eye = {gx - f[0] * dist, gy - f[1] * dist, gz - f[2] * dist};
            double[] sun = {0.45, 0.8, 0.4};
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            java.util.concurrent.ForkJoinPool pool = new java.util.concurrent.ForkJoinPool(4);
            pool.submit(() -> IntStream.range(0, H).parallel().forEach(py -> {
                for (int px = 0; px < W; px++) {
                    double u = (px + .5 - W / 2.0) / H * 1.1, v = -(py + .5 - H / 2.0) / H * 1.1;
                    double dx = f[0] + rt[0] * u + up[0] * v + 1e-7, dy = f[1] + rt[1] * u + up[1] * v + 1e-7, dz = f[2] + rt[2] * u + up[2] * v + 1e-7;
                    double[] h = trace(eye[0], eye[1], eye[2], dx, dy, dz, 900, false);
                    int c = 0x9CC4F0;
                    if (h != null) {
                        double t = h[1] - 1e-4;
                        double sh = h[2];
                        double hx = eye[0] + dx * t, hy = eye[1] + dy * t, hz = eye[2] + dz * t;
                        if (h[3] == 0 || h[3] == 2 || h[3] == 4 || trace(hx, hy, hz, sun[0], sun[1], sun[2], 120, true) != null) sh *= 0.62;
                        c = mul((int) h[0], sh, sh, sh * 1.02);
                    }
                    img.setRGB(px, py, c & 0xFFFFFF);
                }
            })).get();
            pool.shutdown();
            ImageIO.write(img, "png", new File(a[4].replace(".png", "_" + (shot - 5) / 6 + ".png")));
        }
    }

    static boolean solid(int x, int y, int z) {
        int id = idAt(x, y, z);
        String n = Blueprint.base(bp.name((short) id));
        return id == Blueprint.NATURAL || id > Blueprint.NATURAL && (bp.isFull((short) id) || n.endsWith("_stairs") || n.endsWith("_slab") || n.endsWith("_wall") || n.endsWith("_fence") || n.equals("dirt_path"));
    }
}
