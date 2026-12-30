// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import java.util.ArrayList;
import java.util.List;
import static com.tcorigenes.tcorigenes.heaven.HeavenCanvas.id;

/**
 * El Infierno es el cuerpo que Deiros dejo atras: un angel gigante boca arriba, atravesado por la lanza de Pater y con la cuenca del ojo vacia.
 * El ojo (el jefe) se arranco solo. La cabeza apunta al norte (z negativo) y la lanza esta en el centro del mundo. Igual en todos los mundos;
 * sin clases de Minecraft, para poder verlo con tools/heaven_preview.
 */
public final class HellShape {
    /** Todo se diseño en una escala y se construye S veces mas grande. En minuscula, medidas del diseño; en mayuscula, bloques reales. */
    static final double S = 1.75;
    public static final int MIN_Y = 0;
    public static final int MAX_Y = 559;
    private static final int GROUND = 64;
    private static final double EDGE = 680;
    /** Altura del eje del cuerpo acostado. */
    private static final double AXIS = 88;
    private static final int CHEST_FLOOR = 63;
    public static final int LANCE_TOP = at(308);
    /** Ultimo bloque de lava de los rios y del lago. */
    public static final int LAKE = 109;
    public static final int FALL_Z = at(508);
    /** La isla de Caronte, en el lago del vientre. */
    public static final int FERRY_Z = at(112);
    public static final int ISLE_X = 45;
    public static final int ISLE_Z = 30;

    /** Las otras arenas: el centro y la altura a la que se pisa. */
    public static final int KENNEL_X = at(152), KENNEL_Z = at(14);
    public static final int CITY_X = at(398), CITY_Z = at(-92), CITY_Y = 185;
    public static final int NEST_CX = at(380), NEST_CZ = at(-352), NEST_Y = 116;
    /** La cuenca, vista desde adentro del craneo. */
    public static final int SOCKET_Z = at(-204), SKULL_Y = 106;

    /** El sello de la garganta. */
    public static final int SEAL_FROM = at(-104), SEAL_TO = at(-100);

    /** Los ojos de la frente, uno por guardian: {x, z}. */
    public static double[] browEye(int guardian) {
        double a = Math.toRadians(-155 + 43 * guardian);
        return new double[] {36 * Math.cos(a) * S, (-204 + 36 * Math.sin(a)) * S};
    }

    private static int at(double design) {
        return (int) Math.round(design * S);
    }

    private static final short[] SKIN = {id("calcite"), id("white_terracotta"), id("diorite"), id("bone_block[axis=y]"), id("light_gray_terracotta")};
    private static final short BONE = id("bone_block[axis=y]");
    private static final short[] FLESH = {id("nether_wart_block"), id("red_terracotta"), id("crimson_hyphae[axis=y]"), id("red_nether_bricks"), id("netherrack")};
    private static final short WART = id("nether_wart_block");
    private static final short BASALT = id("basalt[axis=y]");
    private static final short SMOOTH_BASALT = id("smooth_basalt");
    private static final short BLACKSTONE = id("blackstone");
    private static final short BLACK = id("black_concrete");
    private static final short COAL = id("deepslate_tiles");
    private static final short DARK = id("deepslate");
    private static final short TUFF = id("tuff");
    private static final short SOUL = id("soul_soil");
    private static final short MAGMA = id("magma_block");
    private static final short LAVA = id("lava");
    private static final short LIGHT = id("shroomlight");
    private static final short LANTERN = id("sea_lantern");
    private static final short QUARTZ = id("smooth_quartz");
    private static final short PILLAR = id("quartz_pillar[axis=y]");
    private static final short SLAB = id("smooth_quartz_slab[type=bottom]");
    private static final short GOLD = id("gold_block");
    private static final short RAW_GOLD = id("raw_gold_block");
    private static final short GILDED = id("gilded_blackstone");
    private static final short BRICKS = id("polished_blackstone_bricks");
    private static final short POLISHED = id("polished_blackstone");
    private static final short RED_BRICKS = id("red_nether_bricks");
    private static final short NETHER_BRICKS = id("nether_bricks");
    private static final short CLOTH = id("gray_concrete");
    private static final short CLOTH_LIGHT = id("light_gray_concrete");
    private static final short IRIS = id("orange_concrete");
    private static final short RED = id("red_concrete");
    private static final short CHAIN = id("iron_block");
    private static final short SOUL_LANTERN = id("soul_lantern[hanging=false]");
    private static final short ASH_SLAB = id("blackstone_slab[type=bottom]");
    private static final short BRICK_SLAB = id("polished_blackstone_brick_slab[type=bottom]");
    private static final short RED_SLAB = id("red_nether_brick_slab[type=bottom]");
    private static final short BASALT_SLAB = id("cobbled_deepslate_slab[type=bottom]");
    private static final short HYPHAE = id("crimson_hyphae[axis=y]");
    private static final short TREE = id("polished_basalt[axis=y]");
    private static final short BLUE_ICE = id("blue_ice");
    private static final short PACKED_ICE = id("packed_ice");
    private static final short BEDROCK = id("bedrock");
    private static final int NEST_X = 380; // en medidas del diseño
    private static final int NEST_Z = -352;
    private static final short WOOD = id("crimson_planks");

    /** Tramo redondeado de radio variable (brazo, dedo, tendon). */
    record Limb(double ax, double ay, double az, double ra, double bx, double by, double bz, double rb) {
        double dist(double x, double y, double z) {
            double dx = bx - ax, dy = by - ay, dz = bz - az;
            double t = clamp(((x - ax) * dx + (y - ay) * dy + (z - az) * dz) / (dx * dx + dy * dy + dz * dz), 0, 1);
            return Math.sqrt(sq(x - ax - dx * t) + sq(y - ay - dy * t) + sq(z - az - dz * t)) - ra - (rb - ra) * t;
        }

        boolean near(double x, double z, double pad) {
            double r = Math.max(ra, rb) + pad;
            return x > Math.min(ax, bx) - r && x < Math.max(ax, bx) + r && z > Math.min(az, bz) - r && z < Math.max(az, bz) + r;
        }

        double lo() {
            return Math.min(ay - ra, by - rb);
        }

        double hi() {
            return Math.max(ay + ra, by + rb);
        }
    }

    private record Ball(double cx, double cy, double cz, double rx, double ry, double rz) {
        double dist(double x, double y, double z) {
            double k = Math.sqrt(sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rz));
            return (k - 1) * Math.min(rx, Math.min(ry, rz));
        }

        boolean near(double x, double z, double pad) {
            return Math.abs(x - cx) < rx + pad && Math.abs(z - cz) < rz + pad;
        }
    }

    // ---------------------------------------------------------------- el cuerpo

    private static final List<Limb> LIMBS = List.of(
            new Limb(0, AXIS + 2, -76, 32, 0, AXIS + 2, -130, 29), // cuello
            // brazo izquierdo, abierto, con la palma hacia arriba
            new Limb(84, 92, -70, 32, 228, 84, -30, 25), new Limb(228, 84, -30, 25, 346, 92, -78, 17),
            // brazo derecho: se levanta y se aferra a la lanza
            new Limb(-84, 94, -66, 32, -138, 176, 34, 25), new Limb(-138, 176, 34, 25, -26, 233, 8, 14),
            // pierna izquierda con la rodilla levantada, derecha estirada
            new Limb(38, 84, 168, 38, 64, 140, 296, 27), new Limb(64, 140, 296, 27, 60, 78, 424, 18),
            new Limb(-40, 84, 168, 38, -72, 84, 310, 28), new Limb(-72, 84, 310, 28, -98, 80, 446, 18),
            new Limb(60, 74, 426, 17, 74, 72, 470, 9), new Limb(-98, 82, 448, 17, -110, 124, 466, 9),
            // dedos de la palma abierta, curvados hacia arriba
            new Limb(420, 94, -118, 10, 456, 106, -146, 8), new Limb(456, 106, -146, 8, 468, 132, -152, 5),
            new Limb(432, 94, -100, 10, 474, 104, -112, 8), new Limb(474, 104, -112, 8, 490, 134, -114, 5),
            new Limb(434, 94, -82, 10, 476, 102, -80, 8), new Limb(476, 102, -80, 8, 494, 128, -78, 5),
            new Limb(426, 94, -64, 9, 460, 100, -48, 7), new Limb(460, 100, -48, 7, 474, 122, -42, 4),
            new Limb(384, 94, -122, 11, 392, 104, -156, 8), new Limb(392, 104, -156, 8, 402, 126, -168, 5),
            // nariz y menton
            new Limb(0, 139, -176, 4, 0, 145, -163, 7), new Limb(-8, 128, -126, 11, 8, 128, -126, 11));
    private static final List<Ball> BALLS = List.of(
            new Ball(0, 92, -190, 48, 50, 66), // cabeza
            new Ball(27, 124, -166, 13, 11, 17), new Ball(-27, 124, -166, 13, 11, 17), // pomulos
            new Ball(398, 90, -92, 38, 15, 36), // palma
            new Ball(-6, 236, 4, 15, 19, 14)); // puño

    private static final double[][] TORSO = { // z, medio ancho, medio alto
            {-104, 40, 28}, {-84, 88, 42}, {-60, 98, 54}, {-10, 92, 58}, {50, 72, 48}, {92, 58, 40}, {130, 66, 42}, {164, 74, 44}, {192, 52, 34}};

    /** Distancia aproximada a la piel: negativa adentro. */
    private static double torso(double x, double y, double z) {
        double end = z < -104 ? -104 - z : z > 192 ? z - 192 : 0;
        double at = clamp(z, -104, 192);
        int i = 0;
        while (i < TORSO.length - 2 && at > TORSO[i + 1][0]) {
            i++;
        }
        double t = smooth((at - TORSO[i][0]) / (TORSO[i + 1][0] - TORSO[i][0]));
        double w = TORSO[i][1] + (TORSO[i + 1][1] - TORSO[i][1]) * t;
        double h = TORSO[i][2] + (TORSO[i + 1][2] - TORSO[i][2]) * t;
        double k = Math.sqrt(sq(x / w) + sq((y - AXIS) / h));
        double d = (k - 1) * Math.min(w, h);
        // pectorales y surco del medio
        if (y > AXIS && z > -70 && z < 20) {
            d += 5 * Math.exp(-sq(x / 9)) * (1 - sq((z + 25) / 45)) - 4 * Math.exp(-sq((Math.abs(x) - 40) / 24) - sq((z + 22) / 26));
        }
        return end > 0 ? Math.sqrt(sq(Math.max(0, d)) + end * end) : d;
    }

    private static double blend(double a, double b, double k) {
        double h = clamp(0.5 + 0.5 * (b - a) / k, 0, 1);
        return b + (a - b) * h - k * h * (1 - h);
    }

    // ---------------------------------------------------------------- las alas

    /** Pluma: lamina con punta, de la raiz al suelo. a es el eje, w el ancho y n el espesor. */
    private record Feather(double x, double y, double z, double ax, double ay, double az, double wx, double wy, double wz,
            double nx, double ny, double nz, double length, double width, double bend, int seed, double quill) {
        boolean near(double px, double pz) {
            double mx = x + ax * length / 2, mz = z + az * length / 2;
            double rx = Math.abs(ax) * length / 2 + width + Math.abs(bend) + 12, rz = Math.abs(az) * length / 2 + width + Math.abs(bend) + 12;
            return Math.abs(px - mx) < rx && Math.abs(pz - mz) < rz;
        }
    }

    /** Hueso del ala: arranca en el omoplato y sube y baja en arco. */
    private record Wing(double x0, double z0, double x1, double z1, double height, double end, double trail) {
        double x(double t) {
            return x0 + (x1 - x0) * t;
        }

        double z(double t) {
            return z0 + (z1 - z0) * t + 34 * Math.sin(Math.PI * t) * Math.signum(z1 - z0);
        }

        double y(double t) {
            return 72 + height * Math.pow(Math.sin(Math.PI * Math.pow(clamp(t, 0, 1), 0.72)), 0.8);
        }

        double r(double t) {
            return 14 - 9 * t;
        }
    }

    // end: hasta donde llega entera (las otras estan partidas); trail: hacia que lado cuelgan las plumas
    private static final List<Wing> WINGS = List.of(
            new Wing(64, -74, 372, -388, 92, 1, 1), new Wing(-64, -74, -384, -372, 84, 1, -1),
            new Wing(70, -10, 566, 150, 82, 1, 1), new Wing(-70, -10, -560, 176, 90, 0.52, -1),
            new Wing(60, 60, 318, 470, 70, 0.8, 1), new Wing(-60, 60, -350, 440, 74, 1, -1));
    private static final List<Limb> WING_BONES = new ArrayList<>();
    private static final List<Feather> FEATHERS = new ArrayList<>();

    static {
        int seed = 1;
        for (Wing wing : WINGS) {
            double step = 0.05;
            for (double t = 0; t < wing.end - 1e-6; t += step) {
                double u = Math.min(wing.end, t + step);
                WING_BONES.add(new Limb(wing.x(t), wing.y(t), wing.z(t), wing.r(t), wing.x(u), wing.y(u), wing.z(u), wing.r(u)));
            }
            double span = Math.hypot(wing.x1 - wing.x0, wing.z1 - wing.z0);
            for (double t = 0.17; t <= 1; t += 13.5 / span) {
                seed++;
                double chance = rand(seed, 1);
                if (chance < 0.12 || t > wing.end && chance < 0.45 || Math.hypot(wing.x(t) - NEST_X, wing.z(t) - NEST_Z) < 105 && wing.trail > 0) {
                    continue; // le faltan plumas
                }
                double tx = wing.x(t + 0.01) - wing.x(t - 0.01), ty = wing.y(t + 0.01) - wing.y(t - 0.01), tz = wing.z(t + 0.01) - wing.z(t - 0.01);
                double n = Math.sqrt(tx * tx + ty * ty + tz * tz);
                tx /= n;
                ty /= n;
                tz /= n;
                double sx = -tz * wing.trail, sz = tx * wing.trail; // perpendicular al hueso, en planta
                double reach = 66 + 40 * Math.sin(Math.PI * t) + 16 * rand(seed, 2);
                double fan = (t - 0.4) * 0.9; // en la punta se abren hacia afuera
                double top = wing.y(t);
                boolean fallen = t > wing.end;
                double fx = sx * reach + tx * fan * reach, fz = sz * reach + tz * fan * reach, fy = fallen ? 3 : GROUND - 6 - top;
                FEATHERS.add(feather(wing.x(t), fallen ? GROUND + 5 : top - 2, wing.z(t), fx, fy, fz, tx, ty, tz, 13 + 4 * rand(seed, 3), 9 * (rand(seed, 4) - 0.2), seed, fallen ? 0.12 : 0));
            }
        }
    }

    private static Feather feather(double x, double y, double z, double fx, double fy, double fz, double tx, double ty, double tz, double width, double bend, int seed, double quill) {
        double length = Math.sqrt(fx * fx + fy * fy + fz * fz);
        double ax = fx / length, ay = fy / length, az = fz / length;
        double dot = tx * ax + ty * ay + tz * az;
        double wx = tx - ax * dot, wy = ty - ay * dot, wz = tz - az * dot;
        double n = Math.sqrt(wx * wx + wy * wy + wz * wz);
        wx /= n;
        wy /= n;
        wz /= n;
        return new Feather(x * S, y * S, z * S, ax, ay, az, wx, wy, wz, ay * wz - az * wy, az * wx - ax * wz, ax * wy - ay * wx, length * S, width * S, bend * S, seed, quill);
    }

    // ---------------------------------------------------------------- el viaje del condenado

    /** Tramo de camino: puntos {x, altura donde se pisa, z}. depth: relleno debajo; pillars: patas hasta lo que haya abajo; head: aire arriba. */
    private record Road(double[][] p, double half, int style, int depth, boolean pillars, int head) {
        /** Del punto mas cercano: {distancia en planta, altura, recorrido}. */
        double[] at(double x, double z) {
            double best = 1e9, y = 0, s = 0, run = 0;
            for (int i = 0; i + 1 < p.length; i++) {
                double dx = p[i + 1][0] - p[i][0], dz = p[i + 1][2] - p[i][2], n = Math.hypot(dx, dz);
                double t = clamp(((x - p[i][0]) * dx + (z - p[i][2]) * dz) / (n * n), 0, 1);
                double d = Math.hypot(x - p[i][0] - dx * t, z - p[i][2] - dz * t);
                if (d < best) {
                    best = d;
                    y = p[i][1] + (p[i + 1][1] - p[i][1]) * t;
                    s = run + n * t;
                }
                run += n;
            }
            return new double[] {best, y, s};
        }

        double length() {
            double run = 0;
            for (int i = 0; i + 1 < p.length; i++) {
                run += Math.hypot(p[i + 1][0] - p[i][0], p[i + 1][2] - p[i][2]);
            }
            return run;
        }

        /** {x, y, z, direccion x, direccion z} */
        double[] point(double s) {
            for (int i = 0; ; i++) {
                double dx = p[i + 1][0] - p[i][0], dz = p[i + 1][2] - p[i][2], n = Math.hypot(dx, dz);
                if (s <= n || i + 2 == p.length) {
                    double t = Math.min(1, s / n);
                    return new double[] {p[i][0] + dx * t, p[i][1] + (p[i + 1][1] - p[i][1]) * t, p[i][2] + dz * t, dx / n, dz / n};
                }
                s -= n;
            }
        }
    }

    // Cada guardian suelta lo que hace falta para llegar al que sigue: la barca (lava), el colmillo (trepar), el mazo (caer) y la pluma (planear).
    private static final double CITY = 185 / S, SHORE = (LAKE + 2) / S, PIER = (LAKE + 3) / S, NEST = 116 / S;
    private static final Road VALLEY = trail(new double[][] {{0, 65, 494}, {-6, 66, 430}, {0, 66, 388}, {-16, 66, 358}, {-42, 66, 341}, {-62, 66, 332}}, 6, 0, 3, false, 10);
    /** Por adentro de la pierna derecha: del tajo de la rodilla a la cadera, y de ahi al lago del vientre. */
    private static final Road LEG = trail(new double[][] {{-62, 66, 332}, {-73, 66, 318}, {-71, 66, 304}, {-62, 66, 264}, {-51, 66, 216}, {-42, 66, 184}, {-28, 65, 169}, {-10, PIER, 162}, {0, PIER, 157}}, 4, 3, 3, false, 11);
    /** El femur, partido a la altura del tajo: {arriba del pasillo}. */
    private static final double[][] FEMUR = {{-40, 91, 176}, {-55, 92, 238}, {-69, 92, 300}};
    private static final Road ARM = trail(new double[][] {{166, 115.5, -47}, {190, 113, -40.6}, {228, 109.5, -30}, {262, 110, -44}, {300, 110, -60}, {346, 110, -78}, {364, CITY, -88}, {380, CITY, -92}},
            5, 0, 8, true, 9);
    /** El Flegetonte: sale del vientre, cruza el pecho, bordea a Cerbero, pasa por debajo de la mano y muere en el nido. */
    private static final Road RIVER = trail(new double[][] {{98, 63, 12}, {106, 63, 34}, {124, 63, 58}, {152, 63, 66}, {194, 63, 62}, {232, 63, 42}, {272, 63, 14}, {320, 63, -8}, {362, 63, -30},
            {384, 63, -62}, {400, 63, -94}, {424, 63, -128}, {436, 63, -168}, {430, 63, -206}, {437, 63, -240}, {416, 63, -272}, {402, 63, -292}, {395, 63, -304}}, 10, 0, 0, false, 19);
    private static final List<Road> RIVERS = List.of(
            trail(new double[][] {{0, 63, 84}, {0, 63, 58}, {16, 63, 40}, {38, 63, 22}, {64, 63, 11}, {98, 63, 12}}, 8, 0, 0, false, 16),
            RIVER,
            // el brazo que vuelve a donde se cae: con la barca ya no hace falta rehacer todo a pie
            trail(new double[][] {{172, 63, 65}, {166, 63, 116}, {140, 63, 190}, {124, 63, 290}, {114, 63, 390}, {102, 63, 474}, {62, 63, 512}, {23, 63, 509}}, 8, 0, 0, false, 17));
    /** Tierra que empujo el antebrazo al caer: cierra el paso por abajo. */
    private static final Limb MOUND = new Limb(284, 0, -52, 0, 398, 0, -92, 0);
    private static final int GALLOWS_X = at(406);
    private static final int GALLOWS_Z = at(-150);
    private static final Road SPRINGBOARD;
    private static final List<Road> ROADS = new ArrayList<>();

    static {
        ROADS.add(VALLEY);
        ROADS.add(LEG);
        ROADS.add(ARM);
        ROADS.add(trail(new double[][] {{399, CITY, -110}, {404, CITY, -122}, {406, CITY, -141}}, 3.2, 1, 2, false, 9)); // el tablon de los condenados
        ROADS.add(trail(new double[][] {{414, SHORE, -150}, {427, SHORE, -152}}, 3.2, 1, 3, false, 9));
        ROADS.add(trail(new double[][] {{394, SHORE, -307}, {391, NEST, -316}, {388, NEST, -330}}, 4, 0, 3, false, 11));
        Wing wing = WINGS.get(0);
        double[] tip = {wing.x(0.93), wing.y(0.93) + wing.r(0.93) + 0.3, wing.z(0.93)};
        List<double[]> climb = new ArrayList<>(List.of(new double[] {388, NEST, -340}, new double[] {396, NEST + 0.5, -334}));
        for (int a = 40; a >= -132; a -= 12) {
            double u = (40 - a) / 172.0, r = 28.5 + 3 * u;
            climb.add(new double[] {NEST_X + r * Math.cos(Math.toRadians(a)), NEST + 2 + (tip[1] - NEST - 5) * u, NEST_Z + r * Math.sin(Math.toRadians(a))});
        }
        climb.add(tip);
        ROADS.add(trail(climb.toArray(new double[0][]), 3.2, 4, 3, true, 8));
        List<double[]> bone = new ArrayList<>(List.of(tip));
        for (double t = 0.9; t > 0.19; t -= 0.05) {
            bone.add(new double[] {wing.x(t), wing.y(t) + wing.r(t) + 0.3, wing.z(t)});
        }
        ROADS.add(trail(bone.toArray(new double[0][]), 3.2, 4, 3, false, 8));
        double[] from = bone.get(bone.size() - 1);
        double[][] arc = new double[6][]; // apunta a la cuenca y se corta a mitad de camino
        for (int i = 0; i < 6; i++) {
            double u = i / 12.0, k = Math.sin(Math.PI * u);
            arc[i] = new double[] {from[0] + (37 - from[0]) * u, from[1] + (131 - from[1]) * u + 3 * k, from[2] + (-178 - from[2]) * u - 12 * k};
        }
        SPRINGBOARD = trail(arc, 4, 2, 2, false, 8);
        ROADS.add(SPRINGBOARD);
        ROADS.add(trail(new double[][] {{0, 60.6, -174}, {0, 68.5, -154}, {0, 68.5, -84}, {0, SHORE, -68}}, 4, 3, 2, false, 8)); // la garganta, para volver
    }

    private static Road trail(double[][] p, double half, int style, int depth, boolean pillars, int head) {
        double[][] out = new double[p.length][];
        for (int i = 0; i < p.length; i++) {
            out[i] = new double[] {p[i][0] * S, p[i][1] * S, p[i][2] * S};
        }
        return new Road(out, half, style, depth, pillars, head);
    }

    /** Lugares por los que pasa el viaje, en orden, para que la prueba lo recorra entero. */
    public static final String[] STOP_NAMES = {"llegada", "la pierna", "Caronte", "costillas", "Cerbero", "brazo", "Minos", "caida al bosque", "Alecto", "ala", "trampolin", "Deiros"};
    public static final int[][] STOPS = {{0, 107, FALL_Z}, {at(-62), at(66), at(264)}, {0, LAKE + 2, FERRY_Z}, {at(96), LAKE + 1, at(12)}, {at(148), LAKE + 2, at(14)}, {at(300), at(110), at(-60)}, {at(392), 185, at(-92)},
            {GALLOWS_X, LAKE + 2, GALLOWS_Z}, {at(NEST_X), 116, at(NEST_Z)}, {(int) ROADS.get(7).p[8][0], (int) ROADS.get(7).p[8][1], (int) ROADS.get(7).p[8][2]},
            {(int) SPRINGBOARD.p[5][0], (int) SPRINGBOARD.p[5][1], (int) SPRINGBOARD.p[5][2]}, {8, 106, at(-184)}};

    /** Donde se trepa con el colmillo: la cicatriz del brazo, encima de Cerbero (bloques). */
    public static boolean scar(double x, double z) {
        return Math.abs(x - 166 * S) < 7 && z > -52 * S && z < -10 * S;
    }

    /** Donde se cae con el mazo (bloques). */
    public static boolean drop(double x, double z) {
        return Math.hypot(x - GALLOWS_X, z - at(-143)) < 9;
    }

    /** El camino entero, para dibujarlo en el mapa. */
    public static List<double[]> route() {
        List<double[]> out = new ArrayList<>();
        for (Road road : RIVERS) {
            out.addAll(List.of(road.p));
            out.add(new double[3]); // corte
        }
        for (Road road : ROADS) {
            out.addAll(List.of(road.p));
            out.add(new double[3]);
        }
        return out;
    }

    /** Sobre el camino, un rio o una arena: la prueba lo recorre sin salirse de ahi. */
    public static boolean onRoute(double x, double z) {
        return road(x, z) < 0.5 || river(x, z) < 3 || scar(x, z) || drop(x, z) || Math.hypot(x, z - FALL_Z) < 30 || Math.abs(x) < 44 && z > at(80) && z < at(166)
                || Math.hypot((x - at(152)) / 80, (z - at(14)) / 70) < 1 || Math.hypot(x - at(398), z - at(-92)) < 34 || Math.hypot(x - GALLOWS_X, z - GALLOWS_Z) < 18
                || Math.hypot(x - at(NEST_X), z - at(NEST_Z)) < 44;
    }

    /** Distancia en planta a la orilla del rio mas cercano. */
    private static double river(double x, double z) {
        double best = 1e9;
        for (Road river : RIVERS) {
            best = Math.min(best, river.at(x, z)[0] - river.half);
        }
        return best;
    }

    /** Distancia en planta al borde del camino mas cercano. */
    private static double road(double x, double z) {
        double best = 1e9;
        for (Road road : ROADS) {
            best = Math.min(best, road.at(x, z)[0] - road.half);
        }
        return best;
    }

    // ---------------------------------------------------------------- dibujo

    final HeavenCanvas c;
    private final List<Limb> limbs = new ArrayList<>();
    private final List<Ball> balls = new ArrayList<>();
    private final boolean torso;
    private final List<Road> near = new ArrayList<>(); // valle y rios que pasan por este chunk

    private HellShape(HeavenCanvas canvas) {
        this.c = canvas;
        double mx = c.x0 + 8, mz = c.z0 + 8, dx = mx / S, dz = mz / S;
        for (Limb limb : LIMBS) {
            if (limb.near(dx, dz, 20)) {
                limbs.add(limb);
            }
        }
        for (Ball ball : BALLS) {
            if (ball.near(dx, dz, 20)) {
                balls.add(ball);
            }
        }
        if (VALLEY.at(mx, mz)[0] < 46) {
            near.add(VALLEY);
        }
        for (Road river : RIVERS) {
            if (river.at(mx, mz)[0] < 52) {
                near.add(river);
            }
        }
        torso = Math.abs(dx) < 120 && dz > -124 && dz < 212;
    }

    /** El lago del vientre, donde pelea Caronte. */
    public static boolean lake(double x, double z) {
        return Math.abs(x) < 74 && z > at(74) && z < at(168);
    }

    /** En el orden de los biomas de HellChunkGenerator. */
    public enum Zone { ASH, FEATHERS, FLESH, FROST, FIRE, SOULS }

    public static Zone zone(int blockX, int blockY, int blockZ) {
        double x = blockX / S, y = blockY / S, z = blockZ / S;
        boolean throat = Math.abs(x) < 14 && Math.abs(y - 80) < 14 && z < -90 && z > -160;
        if (y > 44 && y < 150 && (z < 160 && z > -100 && torso(x, y, z) < -6 || marrow(x, y, z, 0) || skullVoid(x, y, z) || throat)) {
            return Zone.FLESH;
        }
        if (HellWastes.wild(blockX, blockZ) > 0.5) {
            return HellWastes.zone(blockX, blockZ);
        }
        return Math.hypot(x - 420, z + 262) < 130 && z < -165 || Math.hypot(x - NEST_X, z - NEST_Z) < 60 ? Zone.FEATHERS : Zone.ASH;
    }

    private static boolean skullVoid(double x, double y, double z) {
        return sq(x / 41) + sq((y - 90) / 42) + sq((z + 192) / 52) < 1;
    }

    public static HeavenCanvas draw(int chunkX, int chunkZ) {
        HeavenCanvas canvas = new HeavenCanvas(chunkX, chunkZ, MIN_Y, MAX_Y);
        new HellShape(canvas).draw();
        return canvas;
    }

    private double body(double x, double y, double z) {
        double d = torso ? torso(x, y, z) : 99;
        for (Limb limb : limbs) {
            d = blend(d, limb.dist(x, y, z), 9);
        }
        for (Ball ball : balls) {
            d = blend(d, ball.dist(x, y, z), 9);
        }
        return d;
    }

    private void draw() {
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                ground(x, z);
            }
        }
        double mx = c.x0 + 8, mz = c.z0 + 8, dx = mx / S, dz = mz / S;
        HellWastes.decorate(this);
        if (Math.hypot(dx, dz - 40) > EDGE + 100) {
            return; // hasta aca no llega nada del cuerpo
        }
        looseFeathers();
        for (Feather feather : FEATHERS) {
            if (feather.near(mx, mz)) {
                draw(feather);
            }
        }
        for (Limb bone : WING_BONES) {
            if (bone.near(dx, dz, 7)) {
                big(bone, 1);
            }
        }
        halo();
        hair();
        if (torso || !limbs.isEmpty() || !balls.isEmpty()) {
            for (int x = c.x0; x < c.x0 + 16; x++) {
                for (int z = c.z0; z < c.z0 + 16; z++) {
                    bodyColumn(x, z);
                }
            }
        }
        heart();
        leg();
        teeth();
        nerves();
        if (Math.hypot(dx - 398, dz + 92) < 50) {
            city();
        }
        if (dx > -8 && dx < 212 && Math.abs(dz - 8) < 60) {
            kennel();
        }
        if (Math.hypot(dx, dz - 112) < 66) {
            ferry();
        }
        if (Math.hypot(dx - NEST_X, dz - NEST_Z) < 80) {
            nest();
        }
        avenue();
        springboard();
        if (Math.hypot(mx - GALLOWS_X, mz - GALLOWS_Z) < 34) {
            gallows();
        }
        souls(VALLEY, 50, 56, 6);
        souls(ARM, 26, 13, 3);
        for (Road river : RIVERS) {
            if (river.at(mx, mz)[0] < river.half + 16) {
                flow(river);
            }
        }
        for (Road road : ROADS) {
            if (road.at(mx, mz)[0] < road.half + 14) {
                draw(road);
            }
        }
        seal();
        if (Math.hypot(mx, mz) < 60) {
            lance();
        }
        eyes();
    }

    // ---- el suelo: ceniza y basalto, partido por el golpe

    private void ground(int blockX, int blockZ) {
        double x = blockX / S, z = blockZ / S;
        double wild = HellWastes.wild(blockX, blockZ);
        double s = skeleton(x, z);
        double hills = 9 * noise(x / 60.0, z / 60.0, 1) + 3 * noise(x / 19.0, z / 19.0, 2);
        double pile = 15 * Math.exp(-sq((s - 26) / 17)) * (0.75 + 0.5 * noise(x / 24.0, z / 24.0, 5)); // tierra levantada por el golpe
        double rise = GROUND + hills * clamp((s - 10) / 40, 0.15, 1) + pile;
        double fall = Math.hypot(x, z - 508); // donde te estrellas
        if (fall < 24) {
            rise = fall < 15 ? GROUND - 4 * (1 - sq(fall / 15)) : rise + 4 * Math.sin(Math.PI * (fall - 15) / 9);
        }
        double way = 99;
        double mound = MOUND.dist(x, 0, z);
        if (mound < 30) {
            rise = Math.max(rise, 79 - 16 * sq(mound / 24) + 2 * noise(x / 6.0, z / 6.0, 76));
        }
        double top = rise * S;
        for (Road road : near) {
            double[] at = road.at(blockX, blockZ);
            way = Math.min(way, at[0]);
            if (at[0] < road.half + 26) { // camino y orillas parejos; de ahi para afuera vuelve la loma
                double flat = road == VALLEY ? at[1] - 1 : LAKE + 1;
                top = flat + (top - flat) * smooth(clamp((at[0] - road.half - 2.5) / 23, 0, 1));
            }
        }
        if (wild > 0) {
            top += (HellWastes.top(blockX, blockZ) - top) * wild;
        }
        double crack = Math.abs(noise(x / 85.0, z / 85.0, 6) + 0.35 * noise(x / 30.0, z / 30.0, 7));
        int ground = (int) Math.round(top);
        boolean cracked = s > 12 && (wild < 0.5 || ground > LAKE + 2 && ground < 150 && HellWastes.cracks(blockX, blockZ));
        boolean vein = crack < 0.028 && cracked && way > 14 && fall > 20;
        short rock = noise(x / 6.0, z / 6.0, 11) > 0.1 ? BASALT : BLACKSTONE;
        double patch = noise(x / 28.0, z / 28.0, 9) + 0.4 * noise(x / 5.0, z / 5.0, 10) + 0.3 * (rand(hash(blockX, 12, blockZ), 13) - 0.5);
        for (int y = MIN_Y; y <= ground; y++) {
            int deep = ground - y;
            short b = y == MIN_Y ? BEDROCK : deep > 12 ? rock : deep > 2 ? (patch > 0 ? BLACKSTONE : DARK)
                    : patch > 0.45 ? SOUL : patch > 0.05 ? BLACKSTONE : patch > -0.4 ? TUFF : SMOOTH_BASALT;
            short other = wild > 0.5 ? HellWastes.skin(blockX, blockZ, y, deep, patch) : -1;
            c.set(blockX, y, blockZ, other >= 0 ? other : b);
        }
        if (wild > 0) { // los mares y rios del paramo
            box(blockX, ground + 1, blockZ, blockX, LAKE, blockZ, LAVA);
        }
        if (vein) {
            int level = Math.floorDiv(ground - 2, 3) * 3;
            for (int y = level + 1; y <= ground; y++) {
                c.set(blockX, y, blockZ, HeavenCanvas.AIR);
            }
            c.set(blockX, level, blockZ, LAVA);
            c.set(blockX, level - 1, blockZ, MAGMA);
        } else if (crack < 0.045 && cracked) {
            c.set(blockX, ground, blockZ, (hash(blockX, 1, blockZ) & 3) == 0 ? MAGMA : BLACKSTONE);
        }
    }

    /** Distancia en planta al esqueleto del cuerpo, para amontonar la tierra alrededor. */
    private static double skeleton(double x, double z) {
        double best = Math.max(Math.abs(x) - 84, Math.max(-104 - z, z - 185));
        best = Math.min(best, Math.hypot(x, z + 186) - 50);
        best = Math.min(best, Math.hypot(x - 398, z + 92) - 36);
        for (Limb l : LIMBS) {
            if (l.ra > 14 && l.lo() < 90) {
                double dx = l.bx - l.ax, dz = l.bz - l.az;
                double t = clamp(((x - l.ax) * dx + (z - l.az) * dz) / (dx * dx + dz * dz), 0, 1);
                best = Math.min(best, Math.hypot(x - l.ax - dx * t, z - l.az - dz * t) - l.ra);
            }
        }
        return best;
    }

    // ---- la carne

    private void bodyColumn(int blockX, int blockZ) {
        double x = blockX / S, z = blockZ / S;
        double lo = 26, hi = torso ? 152 : 0;
        for (Limb limb : limbs) {
            hi = Math.max(hi, limb.hi() + 3);
            lo = Math.min(lo, limb.lo());
        }
        for (Ball ball : balls) {
            hi = Math.max(hi, ball.cy + ball.ry + 3);
        }
        double wrinkle = 1.6 * noise(x / 11.0, z / 11.0, 20);
        for (int blockY = at(lo); blockY <= hi * S; blockY++) {
            double y = blockY / S, raw = body(x, y, z);
            if (raw > 5) {
                blockY += (int) (raw * S * 0.45); // lejos de la piel se avanza de a varios
                continue;
            }
            double d = raw + wrinkle + 1.1 * noise(x / 7.0 + y / 9.0, z / 7.0, 21);
            cloth(x, y, z, raw, blockX, blockY, blockZ);
            if (d <= 0) {
                c.set(blockX, blockY, blockZ, inside(x, y, z, d, blockX, blockY, blockZ));
            }
        }
    }

    private short inside(double x, double y, double z, double d, int blockX, int blockY, int blockZ) {
        double lance = Math.hypot(x, z);
        double rag = 6 * noise(x / 9.0 + y / 11.0, z / 9.0, 22);
        // el pecho abierto del lado derecho: la piel se fue y quedan las costillas
        double angle = Math.toDegrees(Math.atan2(y - AXIS, x));
        boolean chest = z > -72 && z < 64 && Math.abs(x) < 100 && y > 34;
        boolean torn = chest && x > 14 && angle > -8 - rag && angle < 70 + rag && z > -36 + rag && z < 52 - rag;
        if (chest) {
            double k = (z + 64 - 9 * Math.cos(Math.toRadians(angle))) / 14.5;
            boolean rib = Math.abs(k - Math.round(k)) < 0.19 && k > 0.4 && k < 8.6 && y > 48;
            boolean sternum = Math.abs(x) < 8 && y > AXIS && lance > 17;
            if ((rib || sternum) && d < -3 && d > -11) {
                return BONE;
            }
            if (torn && d > -14) {
                return rib && d < -2 ? BONE : HeavenCanvas.AIR;
            }
        }
        if (lance < 15 + rag * 0.6 && y > AXIS && z < 40) { // la herida de la lanza
            return HeavenCanvas.AIR;
        }
        short hollow = hollow(x, y, z, d, blockY);
        if (hollow >= 0) {
            return hollow;
        }
        double n = noise(x / 23.0, z / 23.0 + y / 23.0, 23), fine = noise(x / 5.0, z / 5.0 + y / 5.0, 24);
        double rot = z < -128 && Math.abs(x) < 60 ? 0 : noise(x / 38.0 + y / 50.0, z / 38.0, 25) + 0.22 * fine + 0.14 * rand(hash(blockX, blockY, blockZ), 33);
        if (d > -4 && scar(blockX, blockZ) && y > 64 && y < 118) { // carne viva con marcas de colmillos
            return Math.floorMod(blockY, 7) < 2 && Math.floorMod(blockX, 5) < 2 ? BLACK : fine > 0.2 ? RED : WART;
        }
        if (d > -4 && rot < 0.62) {
            boolean charred = rot < -0.68;
            if (z > 300 && z < 372 && gash(x, y, z) < 1.4) {
                return fine > 0.35 ? RED : WART;
            }
            if (tears(x, y, z)) {
                return fine > 0.35 ? RED : WART;
            }
            if (rot > 0.5) {
                return SKIN[1]; // alrededor de la carne la piel esta irritada
            }
            return charred ? (fine > 0.4 ? BASALT : BLACKSTONE) : SKIN[(int) clamp((n + 1) * 2 + fine * 0.8, 0, 4)];
        }
        return d < -6 && Math.abs(noise(x / 15.0 + y / 21.0, z / 15.0 - y / 17.0, 34)) < 0.035 ? LIGHT : FLESH[(int) clamp((n + 1) * 2 + fine, 0, 4)];
    }

    /** El pasillo por adentro de la pierna: donde estaba la medula. */
    private static boolean marrow(double x, double y, double z, double wave) {
        if (z < 150 || z > 336 || x > 14 || x < -100 || y < 64 || y > 100) {
            return false;
        }
        double[] at = LEG.at(x * S, z * S);
        double wide = z > 196 ? 15 + 2.5 * Math.sin(z / 7.0) : 10; // anillos, como si todavia tragara
        return sq((at[0] / S + wave * 0.5) / wide) + sq((y - 75) / (z > 196 ? 15 : 11)) < 1;
    }

    /** El tajo de la rodilla: menos de 1 adentro. */
    private static double gash(double x, double y, double z) {
        double along = (z - 336) - (x + 58) * 0.35, rag = 0.22 * noise(y / 4.0, z / 6.0, 80);
        return Math.sqrt(sq(along / 17) + sq((y - 80) / 22) + sq((x + 52) / 24)) + rag;
    }

    /** Sangre seca que bajo de la cuenca por los dos lados de la cara. */
    private static boolean tears(double x, double y, double z) {
        double w = noise(y / 9.0, x / 14.0, 26) * 5;
        return z < -140 && y > 66 && Math.abs(x) > 20 && (Math.abs(z + 198 + w) < 4 || Math.abs(z + 184 - w) < 2.4 || Math.abs(z + 210 - w * 0.6) < 1.8);
    }

    /** Lo que esta hueco: pecho, vientre, garganta, craneo y la cuenca. Devuelve -1 si hay carne. */
    private short hollow(double x, double y, double z, double d, int blockY) {
        double wave = 2.5 * noise(x / 13.0, z / 13.0, 27);
        if (z > -80 && z < 66 && Math.abs(x) < 96 && d < -15 && y > CHEST_FLOOR + wave * 0.6) {
            return HeavenCanvas.AIR;
        }
        if (z > 76 && z < 160 && Math.abs(x) < 70 && d < -9 && y > 50) { // el vientre, con un lago de lava
            return blockY <= LAKE ? LAVA : HeavenCanvas.AIR;
        }
        if (z >= 60 && z <= 80 && Math.hypot(x + wave, y - 72) < 11) {
            return blockY <= LAKE ? LAVA : HeavenCanvas.AIR;
        }
        if (marrow(x, y, z, wave) || gash(x, y, z) < 1) { // la pierna, por donde se entra
            return HeavenCanvas.AIR;
        }
        if (z < -70 && z > -160 && Math.hypot(x, y - 80 + wave * 0.4) < 12.5) { // garganta
            return HeavenCanvas.AIR;
        }
        if (sq(x / 18.0) + sq((z + 146) / 8.0) < 1 && y > 84 && z < -132) { // la boca, abierta en un grito
            return HeavenCanvas.AIR;
        }
        double skull = sq(x / 41.0) + sq((y - 90) / 42.0) + sq((z + 192) / 52.0);
        double socket = Math.hypot(x, z + 204);
        if (skull < 1 && y > 60 || y > 100 && socket < 24 + (y - 100) * 0.12 + 1.5 * noise(x / 6.0, z / 6.0, 28)) {
            return HeavenCanvas.AIR;
        }
        if (skull < 1.14 && z < -138) {
            double r = Math.hypot(x, z + 204), vein = Math.abs(noise(x / 11.0 + y / 13.0, z / 11.0 - y / 15.0, 35));
            if (y <= 60) { // el piso de la pelea: quemado en rayos desde donde se arranco el ojo
                double ray = Math.abs(Math.sin(Math.atan2(z + 204, x) * 4.5 + 0.8 * noise(r / 9.0, 3, 36))) * r;
                return ray < 2.2 ? MAGMA : r < 13 + 4 * wave ? WART : noise(x / 7.0, z / 7.0, 37) + r / 60 < 0.45 ? BLACKSTONE : BONE;
            }
            return vein < 0.05 ? WART : noise(x / 9.0, z / 9.0 + y / 9.0, 38) > 0.3 + (100 - y) / 90.0 ? BLACKSTONE : BONE;
        }
        if (y > 122 && socket < 32) {
            return socket < 28.5 ? WART : BLACKSTONE; // borde quemado de la cuenca
        }
        return -1;
    }

    /** La tunica quemada que queda sobre la cadera. */
    private void cloth(double x, double y, double z, double raw, int blockX, int blockY, int blockZ) {
        double hem = 236 + 26 * noise(x / 9.0, y / 40.0, 29);
        if (z > 128 && z < hem && raw > 0.6 && raw < 3.4 && Math.abs(x) < 120 && noise(x / 8.0, z / 8.0 + y / 8.0, 30) < 0.62) {
            c.set(blockX, blockY, blockZ, noise(x / 3.5, y / 30.0 + z / 50.0, 31) > 0 ? CLOTH : CLOTH_LIGHT);
        }
    }

    /** La pierna por adentro: el femur corre por el techo hasta donde se quebro, con sus tendones, y las astillas asoman por el tajo. */
    private void leg() {
        if (c.x0 / S > 0 || c.x0 / S < -120 || c.z0 / S > 380 || c.z0 / S < 150) {
            return;
        }
        for (int i = 0; i + 1 < FEMUR.length; i++) {
            big(new Limb(FEMUR[i][0], FEMUR[i][1], FEMUR[i][2], 4.4 - 0.5 * i, FEMUR[i + 1][0], FEMUR[i + 1][1], FEMUR[i + 1][2], 3.9 - 0.5 * i), 0);
        }
        double[][] shards = {{-69, 92, 300, -58, 97, 330, 3.4}, {-60, 98, 326, -36, 104, 338, 2.4}, {-64, 62, 356, -40, 84, 356, 2.6}, {-60, 60, 316, -39, 78, 320, 2.4}, {-62, 100, 344, -34, 94, 352, 2}};
        for (double[] b : shards) {
            big(new Limb(b[0], b[1], b[2], b[6], b[3], b[4], b[5], 0.7), 0);
        }
        for (int i = 0; i < 13; i++) { // tendones del hueso a las paredes, y arterias que todavia brillan
            double z = 190 + 9 * i + 4 * rand(i, 81), u = clamp((z - 176) / 124, 0, 1), x = -40 - 29 * u;
            for (int side = -1; side <= 1; side += 2) {
                big(new Limb(x, 91, z, 1.5, x + side * 17, 72 + 12 * rand(i * 2 + side, 82), z + 10 * (rand(i, 83) - 0.5), 1), (i + side) % 4 == 0 ? 8 : 2);
            }
        }
    }

    private void teeth() {
        for (int i = 0; i < 26; i++) {
            double a = Math.PI * 2 * i / 26;
            double x = 17 * Math.cos(a), z = -146 + 7 * Math.sin(a), top = 92 + 50 * Math.sqrt(1 - sq(x / 48) - sq((z + 190) / 66));
            big(new Limb(x, top - 6, z, 1.9, x * 0.88, top + 0.5, -146 + 5.4 * Math.sin(a), 1.1), 0);
        }
    }

    /** Lo que quedo del ojo: el nervio cortado en el piso y jirones colgando del borde de la cuenca. */
    private void nerves() {
        big(new Limb(0, 57, -204, 6.5, 2, 68, -202, 4), 2);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 * i / 5 + 0.4;
            big(new Limb(2, 67, -202, 2.2, 2 + 9 * Math.cos(a), 73 + 4 * rand(i, 63), -202 + 9 * Math.sin(a), 0.9), 2);
        }
        for (int i = 0; i < 22; i++) {
            double a = Math.PI * 2 * i / 22, length = 8 + 24 * rand(i, 64), in = 25 - 5 * rand(i, 65);
            big(new Limb(26 * Math.cos(a), 126, -204 + 26 * Math.sin(a), 1.8, in * Math.cos(a), 122 - length, -204 + in * Math.sin(a), 0.7), 2);
        }
    }

    /** El corazon, ensartado en la lanza; todavia late. */
    private void heart() {
        if (Math.abs(c.x0 + 8) > 90 * S || Math.abs(c.z0 + 8) > 90 * S) {
            return;
        }
        double[][] ties = {{44, 136, -34}, {-20, 138, -46}, {58, 118, 26}, {12, 126, 52}, {-34, 62, -40}, {-26, 62, 38}};
        for (double[] t : ties) {
            big(new Limb(0, 98, 0, 6, t[0], t[1], t[2], 3), 2);
        }
        for (int blockX = Math.max(c.x0, -36); blockX < Math.min(c.x0 + 16, 37); blockX++) {
            for (int blockZ = Math.max(c.z0, -36); blockZ < Math.min(c.z0 + 16, 37); blockZ++) {
                for (int blockY = at(74); blockY <= at(122); blockY++) {
                    double x = blockX / S, y = blockY / S, z = blockZ / S;
                    double lobe = Math.min(sq((x - 6) / 13.0) + sq((y - 104) / 13.0) + sq(z / 13.0), sq((x + 6) / 13.0) + sq((y - 102) / 13.0) + sq(z / 13.0));
                    double tip = sq(x / 13.0) + sq((y - 92) / 17.0) + sq(z / 12.0);
                    if (Math.min(lobe, tip) < 1) {
                        double v = Math.abs(noise(x / 6.0 + y / 13.0, z / 6.0 - y / 11.0, 32));
                        c.set(blockX, blockY, blockZ, v < 0.07 ? LIGHT : v < 0.16 ? RED : WART);
                    }
                }
            }
        }
    }

    // ---- pelo, halo y alas

    private void hair() {
        if (c.z0 / S > -90 || Math.abs(c.x0 / S) > 210) {
            return;
        }
        for (int i = 0; i < 26; i++) {
            double a = Math.toRadians(-118 + 236.0 * i / 25);
            double px = 46 * Math.sin(a), pz = -188 - 58 * Math.cos(a), py = 96 + 14 * rand(i, 61), r = 6.5;
            double turn = a, reach = 13 + 5 * rand(i, 62);
            for (int k = 0; k < 9; k++) {
                turn += 0.34 * Math.sin(k * 0.9 + i * 1.7);
                double nx = px + reach * Math.sin(turn), nz = pz - reach * Math.cos(turn), ny = Math.max(GROUND + 5 + 3 * Math.sin(k + i), py - 13);
                big(new Limb(px, py, pz, r, nx, ny, nz, r - 0.55), 3);
                px = nx;
                py = ny;
                pz = nz;
                r -= 0.55;
            }
        }
    }

    /** Aureola partida, clavada detras de la cabeza. El pedazo que falta esta en el ala. */
    private void halo() {
        ring(0, 116, -272, 92, 0.22, 58, 101);
    }

    private void ring(double cx, double cy, double cz, double radius, double lean, double gap0, double gap1) {
        if (Math.abs((c.x0 + 8) / S - cx) > radius + 20 || Math.abs((c.z0 + 8) / S - cz) > 50) {
            return;
        }
        double n = Math.sqrt(1 + lean * lean), ny = lean / n, nz = 1 / n;
        for (int blockX = c.x0; blockX < c.x0 + 16; blockX++) {
            for (int blockZ = c.z0; blockZ < c.z0 + 16; blockZ++) {
                for (int blockY = at(40); blockY < at(230); blockY++) {
                    double x = blockX / S, y = blockY / S, z = blockZ / S;
                    double dx = x - cx, dy = y - cy, dz = z - cz;
                    double h = dy * ny + dz * nz, up = dy * nz - dz * ny;
                    double flat = Math.hypot(dx, up);
                    double clean = Math.toDegrees(Math.atan2(up, dx)), angle = clean + 4 * noise(flat / 3.0, h / 3.0, 40);
                    boolean spike = Math.abs((clean + 720) % 15 - 7.5) < (118 - flat) / 9.0 && flat > radius && flat < 113 && Math.abs(h) < 2.2;
                    if ((Math.hypot(flat - radius, h) < 6 || spike) && (angle < gap0 || angle > gap1)) {
                        double wear = noise(x / 6.0, z / 6.0 + y / 6.0, 41);
                        c.set(blockX, blockY, blockZ, wear > 0.5 ? BLACKSTONE : wear > 0.25 ? GILDED : wear < -0.35 ? RAW_GOLD : GOLD);
                    }
                }
            }
        }
    }

    private void draw(Feather f) {
        int x0 = c.x0, z0 = c.z0;
        double ex = f.x + f.ax * f.length, ey = f.y + f.ay * f.length;
        double pad = f.width * 0.6 + Math.abs(f.bend) + 3;
        int lo = (int) Math.max(MIN_Y, Math.min(f.y, ey) - pad), hi = (int) Math.min(MAX_Y, Math.max(f.y, ey) + pad);
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                for (int y = lo; y <= hi; y++) {
                    double px = x - f.x, py = y - f.y, pz = z - f.z;
                    double s = (px * f.ax + py * f.ay + pz * f.az) / f.length;
                    if (s < 0 || s > 1) {
                        continue;
                    }
                    double h = px * f.nx + py * f.ny + pz * f.nz - f.bend * Math.sin(Math.PI * s);
                    if (Math.abs(h) > 2) {
                        continue;
                    }
                    double u = px * f.wx + py * f.wy + pz * f.wz;
                    double half = f.width / 2 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.1 + s * 0.93)), 0.55);
                    double barb = noise(s * f.length / 2.2 + Math.abs(u) * 0.55, f.seed * 7.3, 42);
                    boolean bare = s < f.quill;
                    if (Math.abs(u) > (bare ? 1.9 : half - Math.max(0, barb) * half * 0.55)) {
                        continue;
                    }
                    if (Math.abs(u) < 1.6 && s < 0.9) {
                        c.set(x, y, z, f.quill > 0 && s < 0.6 ? BONE : SMOOTH_BASALT); // el cañon de la pluma
                    } else if (Math.abs(h) < 1.5) {
                        double ember = noise(x / 5.0, z / 5.0 + y / 5.0, 43);
                        c.set(x, y, z, s > 0.55 && ember > 0.62 ? MAGMA : ember > 0.1 ? BLACK : ember > -0.45 ? COAL : BLACKSTONE);
                    }
                }
            }
        }
    }

    /** Plumas sueltas clavadas en la ceniza: el bosque. Entre ellas, pedazos del Cielo que cayeron con el. */
    private void looseFeathers() {
        int cell = 30;
        for (int i = (int) Math.floor((c.x0 / S - 40) / cell); i <= (int) Math.floor((c.x0 / S + 50) / cell); i++) {
            for (int j = (int) Math.floor((c.z0 / S - 40) / cell); j <= (int) Math.floor((c.z0 / S + 50) / cell); j++) {
                int seed = hash(i, 77, j);
                double x = (i + 0.15 + 0.7 * rand(seed, 1)) * cell, z = (j + 0.15 + 0.7 * rand(seed, 2)) * cell;
                double r = Math.hypot(x, z - 40), wood = noise(x / 110, z / 110, 44);
                if (r > EDGE - 90 || skeleton(x, z) < 34 || Math.hypot(x - NEST_X, z - NEST_Z) < 58 || Math.hypot(x - 152, z - 14) < 56 || road(x * S, z * S) < 14 || river(x * S, z * S) < 14) {
                    continue;
                }
                int base = (int) (GROUND + 9 * noise(x / 60, z / 60, 1) + 3 * noise(x / 19, z / 19, 2));
                double pick = rand(seed, 3);
                double a = rand(seed, 4) * Math.PI * 2;
                if (pick < 0.5 + wood * 0.5) {
                    double length = 26 + 30 * rand(seed, 5), tilt = 0.1 + 0.4 * rand(seed, 6);
                    double b = a + 1.3 + rand(seed, 7);
                    Feather f = feather(x, base - 3, z, Math.cos(a) * tilt * length, length, Math.sin(a) * tilt * length,
                            Math.cos(b), 0, Math.sin(b), length * (0.34 + 0.12 * rand(seed, 8)), 7 + 5 * rand(seed, 9), seed & 1023, 0.16);
                    if (f.near(c.x0 + 8, c.z0 + 8)) {
                        draw(f);
                    }
                } else if (pick > 0.93) {
                    column(at(x), at(base), at(z), seed);
                }
            }
        }
    }

    /** Columna del palacio de Pater, partida: el pie sigue parado y el resto quedo en pedazos al lado. */
    void column(int x, int base, int z, int seed) {
        box(x - 4, base - 4, z - 4, x + 4, base + 1, z + 4, QUARTZ);
        box(x - 3, base + 2, z - 3, x + 3, base + 2, z + 3, SKIN[2]);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz < 9) {
                    int h = 7 + (int) (9 * rand(seed, 5) + 3 * rand(hash(x + dx, 5, z + dz), 6)); // corte astillado
                    box(x + dx, base + 3, z + dz, x + dx, base + 2 + h, z + dz, PILLAR);
                }
            }
        }
        double a = rand(seed, 7) * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            double d = 9 + 8 * i, px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d, b = a + 1.2 * (rand(seed, 8 + i) - 0.5);
            limb(new Limb(px, base + 2, pz, 2.8, px + 4 * Math.cos(b), base + 2, pz + 4 * Math.sin(b), 2.8), 4);
        }
    }

    // ---- la lanza: lo unico limpio y recto que hay aca

    private void lance() {
        for (int x = Math.max(c.x0, -42); x < Math.min(c.x0 + 16, 43); x++) {
            for (int z = Math.max(c.z0, -42); z < Math.min(c.z0 + 16, 43); z++) {
                double r = Math.hypot(x, z);
                for (int y = 24; y <= LANCE_TOP; y++) {
                    double wide = y < 60 ? (y - 24) * 0.27 : 9.6;
                    boolean band = Math.floorMod(y, 42) < 3;
                    if (r < (band ? wide + 1.4 : wide)) {
                        boolean stripe = Math.abs(x) < 2 || Math.abs(z) < 2 || Math.abs(Math.abs(x) - Math.abs(z)) < 2;
                        c.set(x, y, z, band ? GOLD : r < 3.5 ? LANTERN : stripe && r > wide - 1.4 ? GOLD : PILLAR);
                    }
                }
                if (r >= 9.6 && r < 15) { // escalera en espiral: medio bloque por paso
                    double turn = (Math.toDegrees(Math.atan2(z, x)) + 360) % 360 / 360;
                    for (double h = (turn + 2) * 38; h < LANCE_TOP; h += 38) {
                        int y = (int) Math.floor(h);
                        if (y < LAKE) {
                            continue;
                        }
                        for (int i = 1; i <= 5; i++) {
                            if (Math.floorMod(y + i, 42) > 2 || r >= 11) {
                                c.set(x, y + i, z, HeavenCanvas.AIR);
                            }
                        }
                        c.set(x, y, z, h - y < 0.5 ? SLAB : r > 13.8 ? GOLD : QUARTZ);
                    }
                }
                if (r < 22 && r > 9) { // plataforma de salida
                    c.set(x, LANCE_TOP, z, r > 20 ? GOLD : QUARTZ);
                }
                if (Math.abs(z) < 5 && Math.abs(x) < 42 && Math.abs(x) > 16) { // guarda en cruz, como la empuñadura de una espada
                    int y = LANCE_TOP - 40 + Math.abs(x) / 2;
                    box(x, y, z, x, y + 4, z, Math.abs(z) == 4 ? GOLD : QUARTZ);
                }
            }
        }
        for (int k = 0; k < 4; k++) { // dedos de la mano que la agarra
            double y = 223 + 8.5 * k;
            for (int a = -170; a < 95; a += 12) {
                double p = Math.toRadians(a), q = Math.toRadians(a + 12);
                big(new Limb(12.5 * Math.cos(p), y, 12.5 * Math.sin(p), 4.3, 12.5 * Math.cos(q), y, 12.5 * Math.sin(q), 4.3), 6);
            }
        }
    }

    // ---- las arenas

    /** Minos: la ciudad en la palma, con su tribunal en el medio. */
    private void city() {
        int f = 184, cx = at(398), cz = at(-92);
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double r = Math.hypot((x - cx) / 61.0, (z - cz) / 58.0), plaza = Math.hypot(x - cx, z - cz);
                if (r < 1) {
                    box(x, f - 9, z, x, f - 1, z, BRICKS);
                    int tile = Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1;
                    c.set(x, f, z, plaza < 36 ? (plaza > 34 ? GILDED : tile == 0 ? POLISHED : RED_BRICKS) : r > 0.96 ? RED_BRICKS : BRICKS);
                }
            }
        }
        for (int i = 0; i < 46; i++) { // dos anillos de torres; el oeste queda libre para el brazo y el norte para el tablon
            boolean inner = i < 20;
            double deg = inner ? i * 18 : (i - 20) * 360 / 26.0 + 5;
            if (Math.abs(deg - 180) < 13 || Math.abs(deg - 281) < 13) {
                continue;
            }
            double a = Math.toRadians(deg), ring = inner ? 41 : 52;
            tower((int) Math.round(cx + ring * 1.04 * Math.cos(a)), f + 1, (int) Math.round(cz + ring * Math.sin(a)), 3 + (hash(i, 5, 9) & 1), (inner ? 16 : 24) + Math.floorMod(hash(i, 6, 9), 26), i);
        }
        int gx = cx - 57, gz = at(-88);
        box(gx, f, gz - 12, gx + 4, f + 20, gz - 9, BRICKS);
        box(gx, f, gz + 9, gx + 4, f + 20, gz + 12, BRICKS);
        box(gx, f + 21, gz - 14, gx + 4, f + 23, gz + 14, RED_BRICKS);
        box(gx, f + 24, gz - 6, gx + 4, f + 25, gz + 6, GILDED);
        // el sitial del juez, mirando a la muñeca
        int sx = cx + 22;
        box(sx, f + 1, cz - 9, sx + 10, f + 6, cz + 9, POLISHED);
        box(sx - 3, f + 1, cz - 5, sx - 1, f + 3, cz + 5, POLISHED);
        box(sx + 6, f + 7, cz - 8, sx + 10, f + 30, cz + 8, BRICKS);
        box(sx + 5, f + 7, cz - 5, sx + 5, f + 11, cz + 5, RED_BRICKS);
        box(sx + 7, f + 31, cz - 5, sx + 9, f + 36, cz + 5, GILDED);
        box(sx, f + 7, cz - 9, sx + 6, f + 11, cz - 8, GILDED);
        box(sx, f + 7, cz + 8, sx + 6, f + 11, cz + 9, GILDED);
    }

    private void tower(int x, int y, int z, int w, int h, int i) {
        for (int dy = 0; dy <= h; dy++) {
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    boolean corner = Math.abs(dx) == w && Math.abs(dz) == w;
                    boolean wall = Math.abs(dx) == w || Math.abs(dz) == w;
                    boolean window = wall && !corner && (dx == 0 || dz == 0) && dy % 5 == 3;
                    boolean door = wall && dy < 2 && dx == 0 && dz == w;
                    if (wall || dy % 5 == 0) {
                        c.set(x + dx, y + dy, z + dz, door ? HeavenCanvas.AIR : window ? LIGHT : corner ? NETHER_BRICKS : i % 3 == 0 ? RED_BRICKS : BRICKS);
                    }
                }
            }
        }
        for (int dy = 1; dy <= w * 3 + 2; dy++) { // techo en aguja
            double r = (w + 1) * (1 - dy / (w * 3.0 + 3));
            box(x - (int) r, y + h + dy, z - (int) r, x + (int) r, y + h + dy, z + (int) r, dy == 1 ? NETHER_BRICKS : RED_BRICKS);
        }
    }

    /** Cerbero: un claro delante de las costillas. Las cadenas que lo atan salen del corazon: por eso no puede irse ni dejar salir a nadie. */
    private void kennel() {
        int cx = at(152), cz = at(14), f = LAKE + 1;
        Limb arm = LIMBS.get(1);
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double r = Math.hypot((x - cx) / 80.0, (z - cz) / 65.0) + 0.04 * noise(x / 8.0, z / 8.0, 50);
                if (r < 1.12 && torso(x / S, (f + 7) / S, z / S) > 0) {
                    for (int y = f + 1; y < f + 45; y++) {
                        if ((r < 1 || y > f + 1 + (r - 1) * 100) && arm.dist(x / S, y / S, z / S) > 2) {
                            c.set(x, y, z, HeavenCanvas.AIR);
                        }
                    }
                    if (r < 1) {
                        double n = noise(x / 8.0, z / 8.0, 51);
                        c.set(x, f, z, n > 0.5 ? WART : n > 0 ? SOUL : n > -0.55 ? BLACKSTONE : BONE);
                        c.set(x, f - 1, z, BLACKSTONE);
                    }
                }
            }
        }
        for (int i = 0; i < 15; i++) { // colmillos alrededor, con el hueco por donde se sube al brazo
            double deg = 112 - 16 * i;
            if (Math.abs(deg + 70) < 22) {
                continue;
            }
            double a = Math.toRadians(deg), x = cx + 79 * Math.cos(a), z = cz + 64 * Math.sin(a), h = 26 + 16 * rand(i, 52);
            limb(new Limb(x, f - 3, z, 6, x - 9 * Math.cos(a), f + h * 0.6, z - 9 * Math.sin(a), 4.2), 0);
            limb(new Limb(x - 9 * Math.cos(a), f + h * 0.6, z - 9 * Math.sin(a), 4.2, x - 22 * Math.cos(a), f + h, z - 22 * Math.sin(a), 1), 0);
        }
        double px = at(142), py = f + 2;
        chain(at(8), at(104), at(4), at(92), at(98), at(8));
        chain(at(92), at(98), at(8), px, py, cz);
        chain(at(94), at(106), at(-20), px, py, cz - 12);
        chain(at(88), at(100), at(34), px, py, cz + 12);
    }

    private void chain(double x0, double y0, double z0, double x1, double y1, double z1) {
        double length = Math.sqrt(sq(x1 - x0) + sq(y1 - y0) + sq(z1 - z0));
        for (int i = 0; i * 7 < length; i++) {
            double t = i * 7 / length, u = Math.min(1, (i * 7 + 4.6) / length), r = i % 2 == 0 ? 2.5 : 1.3;
            double sag = 15 * Math.sin(Math.PI * t), sag2 = 15 * Math.sin(Math.PI * u);
            limb(new Limb(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - sag, z0 + (z1 - z0) * t, r, x0 + (x1 - x0) * u, y0 + (y1 - y0) * u - sag2, z0 + (z1 - z0) * u, r), 7);
        }
    }

    /** Caronte: el muelle llega hasta la isla y el navega alrededor. Del otro lado solo hay lava: sin su barca no se sigue. */
    private void ferry() {
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double isle = Math.hypot(x / (double) ISLE_X, (z - FERRY_Z) / (double) ISLE_Z);
                if (isle + 0.07 * noise(x / 6.0, z / 6.0, 53) < 1) {
                    box(x, LAKE - 24, z, x, LAKE + 1, z, BLACKSTONE);
                    c.set(x, LAKE + 1, z, noise(x / 6.0, z / 6.0, 54) > 0.3 ? BONE : SOUL);
                }
                if (Math.abs(x) <= 4 && z >= FERRY_Z + ISLE_Z - 3 && z <= at(164)) { // el muelle
                    c.set(x, LAKE + 2, z, Math.abs(x) == 4 ? NETHER_BRICKS : WOOD);
                    if (Math.abs(x) == 4 && z % 8 == 0) {
                        box(x, LAKE - 24, z, x, LAKE + 5, z, NETHER_BRICKS);
                        c.set(x, LAKE + 6, z, LIGHT);
                    }
                }
            }
        }
        for (int i = 0; i < 6; i++) { // costillas rotas donde cubrirse de las almas
            double a = Math.PI * 2 * i / 6 + 0.35, x = 27 * Math.cos(a), z = FERRY_Z + 17 * Math.sin(a), h = 7 + 5 * rand(i, 58);
            limb(new Limb(x, LAKE - 1, z, 2.8, x + 2 * Math.cos(a), LAKE + h, z + 2 * Math.sin(a), 1.8), 0);
        }
    }

    /** Alecto: el nido al pie del ala, hecho con las plumas que le arranco. Por el borde sube la espiral que lleva al hueso. */
    private void nest() {
        int cx = at(NEST_X), cz = at(NEST_Z), base = 115;
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double r = Math.hypot(x - cx, z - cz), rough = r + 3 * noise(x / 6.0, z / 6.0, 55);
                if (r < 60) {
                    int y = base + (int) (rough > 45 ? Math.min(8, (rough - 45) * 0.8) : 0);
                    box(x, base - 10, z, x, y, z, BLACKSTONE);
                    box(x, y + 1, z, x, y + 62, z, HeavenCanvas.AIR);
                    c.set(x, y, z, rough > 45 ? (hash(x, 3, z) & 3) == 0 ? BONE : COAL : (hash(x, 4, z) & 15) == 0 ? BONE : SOUL);
                }
            }
        }
        for (int i = 6; i < 23; i++) { // abierto por donde llega el rio
            double a = Math.PI * 2 * i / 20 + 0.16 * rand(i, 56), h = 32 + 18 * rand(i, 57);
            Feather f = feather(NEST_X + 54 * Math.cos(a), 62 + h, NEST_Z + 54 * Math.sin(a), -16 * Math.cos(a), -h, -16 * Math.sin(a), -Math.sin(a), 0, Math.cos(a), 16, 6, 300 + i, 0);
            if (f.near(c.x0 + 8, c.z0 + 8)) {
                draw(f);
            }
        }
    }

    // ---- el camino entre las arenas

    private void draw(Road road) {
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double[] at = road.at(x, z);
                if (at[0] > road.half + 1) {
                    continue;
                }
                double walk = Math.round(at[1] * 2) / 2.0; // de a medio bloque: se camina sin saltar
                int top = (int) Math.floor(walk);
                if (at[0] > road.half) {
                    if (road.style < 2 && at[2] % 18 < 1 && at[2] > 6) { // faroles de almas
                        box(x, top - 3, z, x, top + 2, z, POLISHED);
                        c.set(x, top + 3, z, SOUL_LANTERN);
                    }
                    continue;
                }
                box(x, top, z, x, top + road.head, z, HeavenCanvas.AIR);
                boolean edge = at[0] > road.half - 1;
                int h = hash(x, 21, z) & 7;
                short main = switch (road.style) {
                    case 0 -> edge ? (h < 3 ? BONE : BLACKSTONE) : h < 5 ? SOUL : BLACKSTONE;
                    case 1 -> edge ? RED_BRICKS : BRICKS;
                    case 2 -> edge ? (h < 2 ? GILDED : GOLD) : QUARTZ;
                    case 3 -> edge ? BONE : h < 4 ? WART : RED_BRICKS;
                    default -> edge ? (h < 5 ? BONE : BASALT) : SMOOTH_BASALT;
                };
                c.set(x, top - 1, z, main);
                if (walk > top) {
                    c.set(x, top, z, road.style == 0 ? ASH_SLAB : road.style == 1 ? BRICK_SLAB : road.style == 3 ? RED_SLAB : road.style == 2 ? SLAB : BASALT_SLAB);
                }
                boolean pillar = road.pillars && at[2] % 14 < 3 && at[0] < 1.7;
                for (int y = top - 2; y >= (pillar ? 40 : top - road.depth); y--) {
                    if (c.get(x, y, z) != HeavenCanvas.AIR) {
                        break;
                    }
                    c.set(x, y, z, road.style == 1 ? BRICKS : road.style == 2 ? GOLD : road.style == 3 ? WART : BLACKSTONE);
                }
            }
        }
    }

    /** Las almas que esperan que Minos las juzgue: una fila a cada lado, encorvadas hacia el trono. */
    private void souls(Road road, double from, double step, double aside) {
        for (double s = from; s < road.length() - 6; s += step) {
            double[] p = road.point(s);
            for (int side = -1; side <= 1; side += 2) {
                double x = p[0] - p[4] * side * (road.half + aside), z = p[2] + p[3] * side * (road.half + aside), y = p[1];
                if (Math.abs(x - c.x0 - 8) < 24 && Math.abs(z - c.z0 - 8) < 24) {
                    double lean = 1.6 + 1.6 * rand((int) (s * 7) + side, 71);
                    limb(new Limb(x, y - 3, z, 2.8, x + p[3] * lean, y + 5.4, z + p[4] * lean, 1.9), 9);
                    limb(new Limb(x + p[3] * (lean + 1.5), y + 7.8, z + p[4] * (lean + 1.5), 2.1, x + p[3] * (lean + 1.8), y + 8, z + p[4] * (lean + 1.8), 2.1), 0);
                }
            }
        }
    }

    /** El bosque se cierra sobre el rio mientras Alecto te persigue. */
    private void avenue() {
        int i = 0;
        for (double s = RIVER.length() - 168 * S; s < RIVER.length() - 26; s += 19) {
            double[] p = RIVER.point(s);
            for (int side = -1; side <= 1; side += 2) {
                i++;
                double off = 14 + 7 * rand(i, 72), h = 34 + 18 * rand(i, 73), nx = -p[4] * side, nz = p[3] * side;
                Feather f = feather(p[0] / S + nx * off, 60, p[2] / S + nz * off, -nx * h * 0.08, h, -nz * h * 0.08, p[3], 0, p[4], h * 0.38, 6 * side, 400 + i, 0.14);
                if (f.near(c.x0 + 8, c.z0 + 8) && Math.hypot(p[0] + nx * off * S - GALLOWS_X, p[2] + nz * off * S - GALLOWS_Z) > 34) {
                    draw(f);
                }
            }
        }
    }

    private void flow(Road river) {
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double d = river.at(x, z)[0] - river.half - 1.3 * noise(x / 8.0, z / 8.0, 74);
                if (d <= 0) {
                    box(x, LAKE + 1, z, x, LAKE + river.head, z, HeavenCanvas.AIR);
                    box(x, LAKE - 1, z, x, LAKE, z, LAVA);
                    c.set(x, LAKE - 2, z, MAGMA);
                    c.set(x, LAKE - 3, z, BLACKSTONE);
                } else if (d <= 2) { // que no se escape por los costados
                    for (int y = LAKE - 3; y <= LAKE; y++) {
                        if (c.get(x, y, z) == HeavenCanvas.AIR) {
                            c.set(x, y, z, BLACKSTONE);
                        }
                    }
                }
            }
        }
    }

    /** Donde se estrellan los condenados que Minos tira desde la palma. */
    private void gallows() {
        for (int x = c.x0; x < c.x0 + 16; x++) {
            for (int z = c.z0; z < c.z0 + 16; z++) {
                double r = Math.hypot(x - GALLOWS_X, z - GALLOWS_Z), ray = Math.abs(Math.sin(Math.atan2(z - GALLOWS_Z, x - GALLOWS_X) * 3.5 + noise(r / 3, 5, 75))) * r;
                if (r < 19) {
                    box(x, LAKE - 4, z, x, LAKE + 1, z, BLACKSTONE);
                    box(x, LAKE + 2, z, x, 172, z, HeavenCanvas.AIR);
                    c.set(x, LAKE + 1, z, r > 17 ? RED_BRICKS : ray < 1.3 ? MAGMA : (hash(x, 8, z) & 3) == 0 ? BONE : BRICKS);
                }
            }
        }
    }

    /** El pedazo que le falta a la aureola quedo clavado en el ala, apuntando a la cuenca: de ahi se salta. */
    private void springboard() {
        double[][] p = SPRINGBOARD.p;
        for (int i = 0; i + 1 < p.length; i++) {
            limb(new Limb(p[i][0], p[i][1] - 7.5, p[i][2], 7, p[i + 1][0], p[i + 1][1] - 7.5, p[i + 1][2], 7), 10);
            if (i % 2 == 1) {
                double dx = p[i + 1][0] - p[i][0], dz = p[i + 1][2] - p[i][2], n = Math.hypot(dx, dz);
                for (int side = -1; side <= 1; side += 2) {
                    limb(new Limb(p[i][0], p[i][1] - 7.5, p[i][2], 4.6, p[i][0] - dz / n * 25 * side, p[i][1] - 1, p[i][2] + dx / n * 25 * side, 0.8), 10);
                }
            }
        }
    }

    // ---- los ojos que te miran

    private void eyes() {
        if (!torso && limbs.isEmpty() && balls.isEmpty()) {
            return;
        }
        int cell = 40;
        for (int i = (int) Math.floor((c.x0 / S - 10) / cell); i <= (int) Math.floor((c.x0 / S + 20) / cell); i++) {
            for (int j = (int) Math.floor((c.z0 / S - 10) / cell); j <= (int) Math.floor((c.z0 / S + 20) / cell); j++) {
                int seed = hash(i, 91, j);
                double x = (i + 0.2 + 0.6 * rand(seed, 1)) * cell, z = (j + 0.2 + 0.6 * rand(seed, 2)) * cell;
                if (rand(seed, 3) < 0.45 || road(x * S, z * S) < 15 || Math.abs(x - 166) < 14 && z < -10 && z > -56 || Math.hypot(x, z) < 26 || Math.hypot(x, z + 190) < 62 || Math.hypot(x - 398, z + 92) < 40) {
                    continue;
                }
                eyeOn(x, z, 3.2 + 3.4 * rand(seed, 4));
            }
        }
        for (int i = 0; i < 4; i++) { // los cierra HellEvents
            eyeOn(browEye(i)[0] / S, browEye(i)[1] / S, 5);
        }
    }

    /** Se abre en la piel, en lo mas alto de ese punto. */
    private void eyeOn(double x, double z, double r) {
        if (Math.abs(x * S - c.x0 - 8) > 24 || Math.abs(z * S - c.z0 - 8) > 24) {
            return;
        }
        for (int y = 250; y > 70; y--) {
            if (full(x, y, z) < 0) {
                double e = 1.5, nx = full(x + e, y, z) - full(x - e, y, z), ny = full(x, y + e, z) - full(x, y - e, z), nz = full(x, y, z + e) - full(x, y, z - e);
                double n = Math.sqrt(nx * nx + ny * ny + nz * nz);
                eye((x - nx / n) * S, (y - ny / n) * S, (z - nz / n) * S, r * S, nx / n, ny / n, nz / n);
                return;
            }
        }
    }

    /** La garganta queda cerrada hasta que muere Deiros: es el atajo de vuelta al pecho y a la lanza. */
    private void seal() {
        for (int x = Math.max(c.x0, -26); x <= Math.min(c.x0 + 15, 26); x++) {
            for (int z = Math.max(c.z0, SEAL_FROM); z <= Math.min(c.z0 + 15, SEAL_TO); z++) {
                for (int y = 114; y <= 166; y++) {
                    if (Math.hypot(x, y - 140) < 26) {
                        c.set(x, y, z, Math.abs(y - 140 - 5 * Math.cos(x / 9.0)) < 1.6 ? RED : WART);
                    }
                }
            }
        }
    }

    private static double full(double x, double y, double z) {
        double d = torso(x, y, z);
        for (Limb limb : LIMBS) {
            d = Math.min(d, limb.dist(x, y, z));
        }
        for (Ball ball : BALLS) {
            d = Math.min(d, ball.dist(x, y, z));
        }
        return d;
    }

    void eye(double cx, double cy, double cz, double r, double nx, double ny, double nz) {
        for (int x = Math.max(c.x0, (int) (cx - r - 3)); x <= Math.min(c.x0 + 15, cx + r + 3); x++) {
            for (int z = Math.max(c.z0, (int) (cz - r - 3)); z <= Math.min(c.z0 + 15, cz + r + 3); z++) {
                for (int y = (int) (cy - r - 3); y <= cy + r + 3; y++) {
                    double dx = x - cx, dy = y - cy, dz = z - cz, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    double angle = Math.toDegrees(Math.acos(clamp((dx * nx + dy * ny + dz * nz) / Math.max(d, 0.01), -1, 1)));
                    if (d <= r) {
                        c.set(x, y, z, angle < 17 ? BLACK : angle < 42 ? IRIS : QUARTZ);
                    } else if (d <= r + 2.3 && angle > 58 && angle < 100) {
                        c.set(x, y, z, WART);
                    }
                }
            }
        }
    }

    // ================================================================== herramientas

    /** style: 0 hueso, 1 hueso quemado, 2 arteria, 3 pelo, 4 marmol, 5 oro, 6 piel, 7 cadena, 8 luz, 9 alma, 10 aureola, 11 arbol, 12 hielo, 13 piel helada */
    void limb(Limb l, int style) {
        double r = Math.max(l.ra, l.rb) + 1;
        int x0 = (int) Math.max(c.x0, Math.floor(Math.min(l.ax, l.bx) - r)), x1 = (int) Math.min(c.x0 + 15, Math.ceil(Math.max(l.ax, l.bx) + r));
        int z0 = (int) Math.max(c.z0, Math.floor(Math.min(l.az, l.bz) - r)), z1 = (int) Math.min(c.z0 + 15, Math.ceil(Math.max(l.az, l.bz) + r));
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = (int) Math.max(MIN_Y, l.lo() - 1); y <= Math.min(MAX_Y, l.hi() + 1); y++) {
                    if (l.dist(x, y, z) > 0) {
                        continue;
                    }
                    double n = noise(x / 5.0, z / 5.0 + y / 5.0, 60);
                    c.set(x, y, z, switch (style) {
                        case 0 -> BONE;
                        case 1 -> n > 0.35 ? SMOOTH_BASALT : n < -0.55 ? BLACKSTONE : BONE;
                        case 2 -> n > 0.5 ? LIGHT : WART;
                        case 3 -> n > 0.55 ? GILDED : n > 0 ? BASALT : SMOOTH_BASALT;
                        case 4 -> n > 0.5 ? SKIN[2] : PILLAR;
                        case 5 -> GOLD;
                        case 6 -> SKIN[(int) clamp((n + 1) * 2, 0, 4)];
                        case 7 -> CHAIN;
                        case 9 -> n > 0.2 ? TUFF : SOUL;
                        case 11 -> n > 0.45 ? HYPHAE : TREE;
                        case 12 -> n > 0.2 ? BLUE_ICE : PACKED_ICE;
                        case 13 -> n > 0.35 ? PACKED_ICE : n < -0.4 ? BLUE_ICE : SKIN[(int) clamp((n + 1) * 2, 0, 4)];
                        case 10 -> n > 0.55 ? BLACKSTONE : n > 0.3 ? GILDED : n < -0.35 ? RAW_GOLD : GOLD;
                        default -> LIGHT;
                    });
                }
            }
        }
    }

    /** Lo mismo, con el tramo en medidas del diseño. */
    private void big(Limb l, int style) {
        limb(new Limb(l.ax * S, l.ay * S, l.az * S, l.ra * S, l.bx * S, l.by * S, l.bz * S, l.rb * S), style);
    }

    void disk(int cx, int cz, double r, int y0, int y1, short block) {
        for (int x = Math.max(c.x0, (int) (cx - r)); x <= Math.min(c.x0 + 15, cx + r); x++) {
            for (int z = Math.max(c.z0, (int) (cz - r)); z <= Math.min(c.z0 + 15, cz + r); z++) {
                if (Math.hypot(x - cx, z - cz) <= r) {
                    box(x, y0, z, x, y1, z, block);
                }
            }
        }
    }

    /** Una pluma quemada: de donde sale, hacia donde cuelga y a lo largo de que hueso. */
    void quill(double x, double y, double z, double fx, double fy, double fz, double tx, double tz, double width, int seed) {
        Feather f = feather(x / S, y / S, z / S, fx / S, fy / S, fz / S, tx, 0, tz, width / S, 2 / S, seed & 1023, 0);
        if (f.near(c.x0 + 8, c.z0 + 8)) {
            draw(f);
        }
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, short block) {
        for (int x = Math.max(x0, c.x0); x <= Math.min(x1, c.x0 + 15); x++) {
            for (int z = Math.max(z0, c.z0); z <= Math.min(z1, c.z0 + 15); z++) {
                for (int y = y0; y <= y1; y++) {
                    c.set(x, y, z, block);
                }
            }
        }
    }

    static double sq(double v) {
        return v * v;
    }

    public static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    public static int hash(int x, int y, int z) {
        int h = x * 0x1F1F1F1F ^ y * 0x27D4EB2D ^ z * 0x165667B1;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return h ^ h >>> 15;
    }

    public static double rand(int seed, int salt) {
        return (hash(seed, salt, 1234) >>> 1) / (double) Integer.MAX_VALUE;
    }

    /** Ruido suave entre -1 y 1. */
    public static double noise(double x, double z, int seed) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double u = smooth(x - x0), v = smooth(z - z0);
        double a = corner(x0, z0, seed), b = corner(x0 + 1, z0, seed), e = corner(x0, z0 + 1, seed), f = corner(x0 + 1, z0 + 1, seed);
        return a + (b - a) * u + (e - a) * v + (a - b - e + f) * u * v;
    }

    private static double corner(int x, int z, int seed) {
        return hash(x, seed, z) / 2147483648.0;
    }
}
