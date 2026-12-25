// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.hell.HellShape;

/**
 * El dibujo de una dimension sin fin, distinta en cada mundo. Sin clases de Minecraft, para verla con tools/heaven_preview sin abrir el juego. La pasa a
 * bloques RealmChunkGenerator.
 */
public abstract class Realm {
    /** Semilla del mundo (ver hell.MapUpdate). */
    public static volatile int seed;

    public final int minY;
    public final int maxY;
    /** Los biomas, en el orden que devuelve biome. */
    public final String[] biomes;

    Realm(int minY, int maxY, String... biomes) {
        this.minY = minY;
        this.maxY = maxY;
        this.biomes = biomes;
    }

    public static Realm of(String name) {
        return switch (name) {
            case "tidal_ossuary" -> TidalShape.REALM;
            case "synthetic_wasteland" -> SyntheticShape.REALM;
            case "luna" -> MoonShape.REALM;
            case "ashen_realm" -> AshenShape.REALM;
            default -> throw new IllegalArgumentException("No hay ninguna dimension " + name);
        };
    }

    public abstract HeavenCanvas draw(int chunkX, int chunkZ);

    /** Altura del suelo, sin lo que tiene encima. */
    public abstract double top(double x, double z);

    public abstract int biome(int x, int y, int z);

    /** Hasta donde llega el agua; minY si no hay. */
    public int sea() {
        return minY;
    }

    /** Lugares que vale la pena mirar cerca del centro, para el visor y las pruebas: "nombre x z". */
    public java.util.List<String> sights() {
        return java.util.List.of();
    }

    static short id(String state) {
        return HeavenCanvas.id(state);
    }

    static short own(String name) {
        return HeavenCanvas.id("tcorigenes:" + name);
    }

    /** Ruido de dos escalas, de -1.45 a 1.45, distinto en cada mundo. */
    static double field(double x, double z, double size, int salt) {
        int s = seed + salt * 7919;
        return HellShape.noise(x / size, z / size, s) + 0.45 * HellShape.noise(x / size * 2.3, z / size * 2.3, s + 1);
    }

    static double ease(double from, double to, double v) {
        return HellShape.smooth(HellShape.clamp((v - from) / (to - from), 0, 1));
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Una obra por celda de size bloques, en un lugar al azar de ella. */
    interface Spot {
        void at(int x, int z, int seed);
    }

    /** Llama a spot por cada celda cuya obra, de hasta reach bloques, puede tocar este chunk. */
    static void spots(HeavenCanvas c, int size, int reach, int salt, Spot spot) {
        int x = c.x0 + 8, z = c.z0 + 8, r = reach + 8;
        for (int i = Math.floorDiv(x - r, size) - 1; i <= Math.floorDiv(x + r, size); i++) {
            for (int j = Math.floorDiv(z - r, size) - 1; j <= Math.floorDiv(z + r, size); j++) {
                int s = HellShape.hash(i, seed + salt, j);
                int px = (int) ((i + 0.15 + 0.7 * HellShape.rand(s, 1)) * size), pz = (int) ((j + 0.15 + 0.7 * HellShape.rand(s, 2)) * size);
                if (Math.abs(px - x) <= r && Math.abs(pz - z) <= r) {
                    spot.at(px, pz, s);
                }
            }
        }
    }
}
