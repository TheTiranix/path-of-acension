// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import static com.tcorigenes.tcorigenes.hell.HellShape.clamp;

import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;

/** Los trazos que comparten las cuatro dimensiones: dibujan enteros y el lienzo recorta lo que no es de este chunk. Sin clases de Minecraft. */
final class Brush {
    /** Negativo adentro. */
    interface Solid {
        double at(double x, double y, double z);
    }

    /** Que bloque va en un punto; depth es cuanto falta para la superficie. AIR vacia y -1 deja lo que habia. */
    interface Paint {
        short at(int x, int y, int z, double depth);
    }

    final HeavenCanvas c;
    final int minY;
    final int maxY;

    Brush(int chunkX, int chunkZ, int minY, int maxY) {
        c = new HeavenCanvas(chunkX, chunkZ, minY, maxY);
        this.minY = minY;
        this.maxY = maxY;
    }

    static Paint plain(short block) {
        return (x, y, z, depth) -> block;
    }

    void solid(double x0, double y0, double z0, double x1, double y1, double z1, Solid shape, Paint paint) {
        int ax = (int) Math.max(c.x0, Math.floor(x0)), bx = (int) Math.min(c.x0 + 15, Math.ceil(x1));
        int az = (int) Math.max(c.z0, Math.floor(z0)), bz = (int) Math.min(c.z0 + 15, Math.ceil(z1));
        int ay = (int) Math.max(minY, Math.floor(y0)), by = (int) Math.min(maxY, Math.ceil(y1));
        for (int x = ax; x <= bx; x++) {
            for (int z = az; z <= bz; z++) {
                for (int y = ay; y <= by; y++) {
                    double d = shape.at(x, y, z);
                    if (d <= 0) {
                        short block = paint.at(x, y, z, -d);
                        if (block >= 0) {
                            c.set(x, y, z, block);
                        }
                    }
                }
            }
        }
    }

    void box(double x0, double y0, double z0, double x1, double y1, double z1, Paint paint) {
        solid(x0, y0, z0, x1, y1, z1, (x, y, z) -> -Math.min(Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z)), Math.min(y - y0, y1 - y)), paint);
    }

    void box(double x0, double y0, double z0, double x1, double y1, double z1, short block) {
        box(x0, y0, z0, x1, y1, z1, plain(block));
    }

    void set(double x, double y, double z, short block) {
        c.set((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), block);
    }

    /** Esfera estirada. */
    void ball(double cx, double cy, double cz, double rx, double ry, double rz, Paint paint) {
        double r = Math.min(rx, Math.min(ry, rz));
        solid(cx - rx, cy - ry, cz - rz, cx + rx, cy + ry, cz + rz, (x, y, z) -> (Math.sqrt(sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rz)) - 1) * r, paint);
    }

    /** Un tramo redondo que cambia de grosor entre las puntas. */
    void limb(double ax, double ay, double az, double ra, double bx, double by, double bz, double rb, Paint paint) {
        double r = Math.max(ra, rb), dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.max(1e-6, dx * dx + dy * dy + dz * dz);
        solid(Math.min(ax, bx) - r, Math.min(ay, by) - r, Math.min(az, bz) - r, Math.max(ax, bx) + r, Math.max(ay, by) + r, Math.max(az, bz) + r, (x, y, z) -> {
            double t = clamp(((x - ax) * dx + (y - ay) * dy + (z - az) * dz) / l, 0, 1);
            return Math.sqrt(sq(x - ax - dx * t) + sq(y - ay - dy * t) + sq(z - az - dz * t)) - ra - (rb - ra) * t;
        }, paint);
    }

    /** Cilindro parado; con hollow > 0 es un caño con esa pared. */
    void pipe(double cx, double cz, double r, double y0, double y1, double hollow, Paint paint) {
        solid(cx - r, y0, cz - r, cx + r, y1, cz + r, (x, y, z) -> {
            double d = Math.hypot(x - cx, z - cz);
            return y < y0 || y > y1 ? 1 : hollow > 0 && d < r - hollow ? 1 : d - r;
        }, paint);
    }

    /** Una caja girada y tumbada: turn alrededor del eje vertical, lean hacia el costado. Apoya en (cx, cy, cz), que es el centro de su base. */
    void slab(double cx, double cy, double cz, double halfX, double height, double halfZ, double turn, double lean, Paint paint) {
        double ct = Math.cos(turn), st = Math.sin(turn), cl = Math.cos(lean), sl = Math.sin(lean), r = Math.hypot(Math.hypot(halfX, halfZ), height);
        solid(cx - r, cy - r, cz - r, cx + r, cy + r, cz + r, (x, y, z) -> {
            double u = (x - cx) * ct + (z - cz) * st, w = (z - cz) * ct - (x - cx) * st, v = y - cy;
            double a = u * cl - v * sl, b = u * sl + v * cl;
            return Math.max(Math.max(Math.abs(a) - halfX, Math.abs(w) - halfZ), Math.max(-b, b - height));
        }, paint);
    }

    /** Un cable colgando entre dos puntos. */
    void cable(double ax, double ay, double az, double bx, double by, double bz, double sag, short block) {
        double reach = Math.hypot(bx - ax, bz - az);
        if (Math.max(ax, bx) < c.x0 - 1 || Math.min(ax, bx) > c.x0 + 16 || Math.max(az, bz) < c.z0 - 1 || Math.min(az, bz) > c.z0 + 16) {
            return;
        }
        for (double s = 0; s <= reach; s += 0.4) {
            double t = s / reach;
            set(ax + (bx - ax) * t, ay + (by - ay) * t - sag * 4 * t * (1 - t), az + (bz - az) * t, block);
        }
    }

    static double sq(double v) {
        return v * v;
    }
}
