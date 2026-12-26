// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ObjIntConsumer;

/**
 * Herramientas para dibujar edificios en un Blueprint con coordenadas locales. El frente de todo
 * edificio mira al sur (+z) y at() devuelve un Kit movido y girado, asi cada edificio se escribe
 * una sola vez y sirve para las cuatro orientaciones.
 */
final class Kit {
    final Blueprint bp;
    final Random rnd;
    private final int ox;
    private final int oy;
    private final int oz;
    private final int r;

    Kit(Blueprint bp, Random rnd) {
        this(bp, rnd, 0, 0, 0, 0);
    }

    private Kit(Blueprint bp, Random rnd, int ox, int oy, int oz, int r) {
        this.bp = bp;
        this.rnd = rnd;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.r = r;
    }

    Kit at(int x, int y, int z, int rot) {
        return new Kit(bp, rnd, wx(x, z), oy + y, wz(x, z), r + rot & 3);
    }

    int wx(int x, int z) {
        return ox + (r == 0 ? x : r == 1 ? -z : r == 2 ? -x : z);
    }

    int wz(int x, int z) {
        return oz + (r == 0 ? z : r == 1 ? x : r == 2 ? -z : -x);
    }

    // ------------------------------------------------------------------ bloques

    void b(int x, int y, int z, String spec) {
        int gx = wx(x, z);
        int gz = wz(x, z);
        bp.set(gx, oy + y, gz, bp.rotate(bp.pick(bp.mix(spec), gx, oy + y, gz), r));
    }

    short get(int x, int y, int z) {
        return bp.get(wx(x, z), oy + y, wz(x, z));
    }

    boolean empty(int x, int y, int z) {
        return get(x, y, z) <= Blueprint.AIR;
    }

    /** Solo si no hay nada puesto. */
    void soft(int x, int y, int z, String spec) {
        if (empty(x, y, z)) {
            b(x, y, z, spec);
        }
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, String spec) {
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    b(x, y, z, spec);
                }
            }
        }
    }

    void walls(int x0, int y0, int z0, int x1, int y1, int z1, String spec) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                b(x, y, z0, spec);
                b(x, y, z1, spec);
            }
            for (int z = z0; z <= z1; z++) {
                b(x0, y, z, spec);
                b(x1, y, z, spec);
            }
        }
    }

    void air(int x0, int y0, int z0, int x1, int y1, int z1) {
        box(x0, y0, z0, x1, y1, z1, "air");
    }

    /** Las cuatro esquinas. */
    void posts(int x0, int z0, int x1, int z1, int y0, int y1, String spec) {
        for (int y = y0; y <= y1; y++) {
            b(x0, y, z0, spec);
            b(x1, y, z0, spec);
            b(x0, y, z1, spec);
            b(x1, y, z1, spec);
        }
    }

    /** Almenas: un bloque si, uno no, por el perimetro. */
    void battlement(int x0, int z0, int x1, int z1, int y, String spec) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if ((x == x0 || x == x1 || z == z0 || z == z1) && (x - x0 + z - z0) % 2 == 0) {
                    b(x, y, z, spec);
                }
            }
        }
    }

    void cyl(int cx, int cz, double radius, int y0, int y1, String spec) {
        ring(cx, cz, radius, radius + 1, y0, y1, spec);
    }

    /** Anillo vertical: de radius - thick a radius. */
    void ring(int cx, int cz, double radius, double thick, int y0, int y1, String spec) {
        int n = (int) Math.ceil(radius) + 1;
        double out = (radius + 0.4) * (radius + 0.4);
        double in = radius - thick + 0.4;
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                double d = dx * dx + dz * dz;
                if (d <= out && (in < 0 || d > in * in)) {
                    for (int y = y0; y <= y1; y++) {
                        b(cx + dx, y, cz + dz, spec);
                    }
                }
            }
        }
    }

    /** Almenas redondas. */
    void crown(int cx, int cz, double radius, int y, String spec) {
        int n = (int) Math.ceil(radius) + 1;
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= radius + 0.4 && d > radius - 0.6 && (dx + dz & 1) == 0) {
                    b(cx + dx, y, cz + dz, spec);
                }
            }
        }
    }

    /** Cascara de revolucion: radius(t) con t de 0 (base) a 1 (punta). */
    void revolve(int cx, int cz, int y0, int h, DoubleUnaryOperator radius, String spec) {
        for (int i = 0; i < h; i++) {
            double here = radius.applyAsDouble((i + 0.5) / h);
            double next = i + 1 < h ? radius.applyAsDouble((i + 1.5) / h) : 0;
            double prev = i > 0 ? radius.applyAsDouble((i - 0.5) / h) : here;
            double in = Math.min(here, Math.min(next, prev)) - 1.0;
            int n = (int) Math.ceil(here) + 1;
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= here + 0.35 && d > in) {
                        b(cx + dx, y0 + i, cz + dz, spec);
                    }
                }
            }
        }
    }

    void cone(int cx, int cz, double radius, int y, int h, String spec) {
        revolve(cx, cz, y, h, t -> radius * (1 - t), spec);
    }

    void dome(int cx, int cz, double radius, int y, int h, String spec) {
        revolve(cx, cz, y, h, t -> radius * Math.sqrt(1 - t * t), spec);
    }

    /** Cupula bulbo: se ensancha un poco y termina en punta. */
    void onion(int cx, int cz, double radius, int y, int h, String spec) {
        revolve(cx, cz, y, h, t -> t < 0.3 ? radius * (0.88 + 0.12 * Math.sin(t / 0.3 * Math.PI / 2))
                : radius * Math.pow(Math.cos((t - 0.3) / 0.7 * Math.PI / 2), 0.85), spec);
    }

    // ------------------------------------------------------------------ techos

    static String stairs(String name, String facing) {
        return name + "_stairs[facing=" + facing + ",half=bottom]";
    }

    static String under(String name, String facing) {
        return name + "_stairs[facing=" + facing + ",half=top]";
    }

    /** Techo a dos aguas con la cumbrera de norte a sur (el hastial mira al frente). rise = bloques que sube por paso; stair null = paja, sin escaleras. */
    void gable(int x0, int z0, int x1, int z1, int y, int over, int rise, String stair, String block, String fill) {
        int w = x1 - x0 + 1 + over * 2;
        for (int i = 0; i * 2 < w; i++) {
            int a = x0 - over + i;
            int c = x1 + over - i;
            int top = y + i * rise + rise - 1;
            for (int z = z0 - over; z <= z1 + over; z++) {
                for (int yy = top - rise + 1; yy < top; yy++) {
                    b(a, yy, z, block);
                    b(c, yy, z, block);
                }
                b(a, top, z, a == c || stair == null ? block : stairs(stair, "east"));
                b(c, top, z, a == c || stair == null ? block : stairs(stair, "west"));
            }
            for (int x = Math.max(a + 1, x0); x <= Math.min(c - 1, x1); x++) {
                for (int yy = top - rise + 1; yy <= top; yy++) {
                    b(x, yy, z0, fill);
                    b(x, yy, z1, fill);
                }
            }
        }
    }

    /** Lo mismo con la cumbrera de este a oeste. */
    void gableX(int x0, int z0, int x1, int z1, int y, int over, int rise, String stair, String block, String fill) {
        at(0, 0, 0, 1).gable(z0, -x1, z1, -x0, y, over, rise, stair, block, fill);
    }

    /** Techo a cuatro aguas. Devuelve la altura siguiente a la ultima capa. */
    int hip(int x0, int z0, int x1, int z1, int y, int over, int layers, String stair, String block) {
        x0 -= over;
        z0 -= over;
        x1 += over;
        z1 += over;
        for (int i = 0; i < layers && x0 <= x1 && z0 <= z1; i++) {
            for (int x = x0; x <= x1; x++) {
                b(x, y, z0, z0 == z1 ? block : stairs(stair, "south"));
                b(x, y, z1, z0 == z1 ? block : stairs(stair, "north"));
            }
            for (int z = z0 + 1; z < z1; z++) {
                b(x0, y, z, x0 == x1 ? block : stairs(stair, "east"));
                b(x1, y, z, x0 == x1 ? block : stairs(stair, "west"));
            }
            x0++;
            z0++;
            x1--;
            z1--;
            y++;
        }
        return y;
    }

    /** Tejadillo a dos aguas sobre un muro perimetral de un bloque. */
    void hipRing(int x0, int z0, int x1, int z1, int y, String stair, String block) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            b(x, y, z0 - 1, stairs(stair, "south"));
            b(x, y, z1 + 1, stairs(stair, "north"));
        }
        for (int z = z0; z <= z1; z++) {
            b(x0 - 1, y, z, stairs(stair, "east"));
            b(x1 + 1, y, z, stairs(stair, "west"));
        }
        walls(x0, y, z0, x1, y, z1, block);
        for (int x = x0 + 1; x < x1; x++) {
            b(x, y, z0 + 1, stairs(stair, "north"));
            b(x, y, z1 - 1, stairs(stair, "south"));
        }
        for (int z = z0 + 2; z < z1 - 1; z++) {
            b(x0 + 1, y, z, stairs(stair, "west"));
            b(x1 - 1, y, z, stairs(stair, "east"));
        }
        walls(x0, y + 1, z0, x1, y + 1, z1, stair + "_slab[type=bottom]");
    }

    // ------------------------------------------------------------------ detalles

    /** Escalinata que sube hacia el norte: arranca en (z, y0) y sube h escalones. */
    void steps(int x0, int x1, int z, int y0, int h, String stair, String block) {
        for (int i = 0; i < h; i++) {
            for (int x = x0; x <= x1; x++) {
                b(x, y0 + i, z - i, stairs(stair, "north"));
                for (int y = y0; y < y0 + i; y++) {
                    b(x, y, z - i, block);
                }
            }
        }
        int id = bp.climbs.isEmpty() ? 0 : bp.climbs.get(bp.climbs.size() - 1)[6] + 1;
        for (int x = x0; x <= x1; x++) {
            bp.climbs.add(new int[] {wx(x, z + 1), oy + y0, wz(x, z + 1), wx(x, z - h), oy + y0 + h, wz(x, z - h), id});
        }
    }

    void door(int x, int y, int z, String wood) {
        b(x, y, z, wood + "_door[facing=north,half=lower,hinge=left]");
        b(x, y + 1, z, wood + "_door[facing=north,half=upper,hinge=left]");
    }

    /** Dos hojas a los lados de un pilar: los portones miden un numero impar, y sin el quedarian corridas. x: la columna del medio. */
    void doubleDoor(int x, int y, int z, String wood) {
        b(x, y, z, wood + "_planks");
        b(x, y + 1, z, wood + "_planks");
        door(x - 1, y, z, wood);
        b(x + 1, y, z, wood + "_door[facing=north,half=lower,hinge=right]");
        b(x + 1, y + 1, z, wood + "_door[facing=north,half=upper,hinge=right]");
    }

    /**
     * Salas excavadas en un macizo: un pasillo de tres de ancho en x=mid que entra desde el frente (z=front) y cuartos a los dos lados, cada uno con
     * su puerta. Los amuebla Interiors. cell: largo aproximado de cada cuarto.
     */
    void suite(int x0, int x1, int z0, int z1, int y, int h, int mid, int front, int cell, String floor, String wood) {
        box(mid - 1, y - 1, z0, mid + 1, y - 1, front, floor);
        air(mid - 1, y, z0, mid + 1, y + Math.min(h, 4) - 1, front);
        int n = Math.max(1, Math.round((z1 - z0 + 2) / (cell + 1.0F)));
        for (int side : new int[] {-1, 1}) {
            int a = side < 0 ? x0 : mid + 3;
            int b = side < 0 ? mid - 3 : x1;
            if (b - a < 3) {
                continue;
            }
            for (int i = 0; i < n; i++) {
                int from = z0 + i * (z1 - z0 + 2) / n;
                int to = z0 + (i + 1) * (z1 - z0 + 2) / n - 2;
                box(a, y - 1, from, b, y - 1, to, floor);
                air(a, y, from, b, y + h - 1, to);
                at(mid + side * 2, y, (from + to) / 2, 1).door(0, 0, 0, wood);
            }
        }
    }

    /** Hueco de arco apuntado en una pared (z0..z1), centrado en cx, con half de medio ancho. */
    void arch(int cx, int half, int y0, int h, int z0, int z1, String spec) {
        for (int dx = -half; dx <= half; dx++) {
            int top = y0 + h - 1 - (int) Math.round(Math.pow(Math.abs(dx) / (half + 0.6), 2.2) * (half + 1));
            for (int y = y0; y <= top; y++) {
                for (int z = z0; z <= z1; z++) {
                    b(cx + dx, y, z, spec);
                }
            }
        }
    }

    /** Aro vertical de radio r en el plano z, para rosetones y relojes. */
    void ring2(int cx, int cy, int z, double radius, String spec) {
        int n = (int) Math.ceil(radius) + 1;
        for (int dx = -n; dx <= n; dx++) {
            for (int dy = -n; dy <= n; dy++) {
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d <= radius + 0.4 && d > radius - 0.6) {
                    b(cx + dx, cy + dy, z, spec);
                }
            }
        }
    }

    /** Roseton de vidrios de colores. */
    void rose(int cx, int cy, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                int d = dx * dx + dy * dy;
                if (d <= 11) {
                    b(cx + dx, cy + dy, z, d == 0 ? "yellow_stained_glass" : d <= 2 ? "red_stained_glass" : (dx + dy & 1) == 0 ? "blue_stained_glass" : "light_blue_stained_glass");
                    b(cx + dx, cy + dy, z - 1, "air");
                }
            }
        }
    }

    void bed(int x, int y, int z, String color) {
        b(x, y, z, color + "_bed[facing=north,part=foot]");
        b(x, y, z - 1, color + "_bed[facing=north,part=head]");
    }

    void chest(int x, int y, int z) {
        b(x, y, z, "chest[facing=south]");
    }

    /** Lampara colgada de una cadena de largo n; y es la altura del techo. */
    void hang(int x, int y, int z, int n, String lantern) {
        for (int i = 1; i <= n; i++) {
            b(x, y - i, z, "chain[axis=y]");
        }
        b(x, y - n - 1, z, lantern + "[hanging=true]");
    }

    void person(int x, int y, int z, boolean guard) {
        bp.people.add(new Blueprint.Spot(wx(x, z), oy + y, wz(x, z), guard ? Blueprint.Job.GUARD : Blueprint.Job.CITIZEN));
    }

    /** Guardia de una puerta de la muralla: esta siempre, y si muere lo reemplazan (Repairs). */
    void watch(int x, int y, int z) {
        bp.people.add(new Blueprint.Spot(wx(x, z), oy + y, wz(x, z), Blueprint.Job.WATCH));
    }

    void archer(int x, int y, int z) {
        bp.people.add(new Blueprint.Spot(wx(x, z), oy + y, wz(x, z), Blueprint.Job.ARCHER));
    }

    /**
     * Tronera con su arquero, que se para en x,y,z y tira hacia +z por la pared de al lado. Si afuera hay otra construccion o esa celda es la
     * escalera, no hace nada. sill es la media losa de abajo: con un bloque entero, desde arriba no se llega a ver el suelo.
     */
    void loophole(int x, int y, int z, String sill) {
        for (int i = 2; i <= 7; i++) {
            if (!empty(x, y + 1, z + i)) {
                return;
            }
        }
        if (bp.name(get(x, y, z)).startsWith("ladder") || bp.name(get(x, y, z - 1)).startsWith("ladder") || empty(x, y - 1, z)) {
            return;
        }
        box(x, y, z, x, y + 1, z, "air");
        b(x, y + 1, z + 1, "air");
        b(x, y, z + 1, sill + "[type=bottom]");
        bp.people.add(new Blueprint.Spot(wx(x, z), oy + y, wz(x, z), Blueprint.Job.ARCHER));
    }

    /** Puesto de tiro en un piso de torre: una tronera por lado y en los rincones flechas, barriles y un blanco para practicar. in: del centro a la pared. */
    void archers(int x, int y, int z, int in, String sill) {
        String[] things = {"fletching_table", "barrel[facing=up]", "target", "hay_block[axis=y]"};
        for (int d = 0; d < 4; d++) {
            Kit s = at(x, y, z, d);
            s.loophole(0, 0, in, sill);
            for (int c = in; c > 0; c--) {
                if (s.empty(c, 0, c) && !s.empty(c, -1, c)) {
                    s.b(c, 0, c, things[d]);
                    break;
                }
            }
        }
    }

    /** Esta parte del edificio es de la realeza, sagrada o militar. */
    Kit wing(Blueprint.Wing wing, int x0, int y0, int z0, int x1, int y1, int z1) {
        bp.wing(wing, wx(x0, z0), oy + y0, wz(x0, z0), wx(x1, z1), oy + y1, wz(x1, z1));
        return this;
    }

    /** La entrada de un edificio que la gente sabe indicar (ver Dialogue): el nombre es el de pa.habla.lugar. */
    void place(String name, int x, int y, int z) {
        bp.place(name, wx(x, z), oy + y, wz(x, z));
    }

    /** Esta parte se corrigio: en las ciudades ya hechas se pone como va ahora. */
    void redone(int x0, int y0, int z0, int x1, int y1, int z1) {
        bp.redone.add(new int[] {Math.min(wx(x0, z0), wx(x1, z1)), oy + y0, Math.min(wz(x0, z0), wz(x1, z1)), Math.max(wx(x0, z0), wx(x1, z1)), oy + y1, Math.max(wz(x0, z0), wz(x1, z1))});
    }

    // ------------------------------------------------------------------ terreno

    /** Un Kit parado en coordenadas del plano entero, sin heredar el giro de este. */
    private Kit global(int x, int z, int rot) {
        return new Kit(bp, rnd, x, 0, z, rot);
    }

    /**
     * Contorno de la ciudad: puntos x,z,x,z... escalados por scale. wobble mueve al azar las esquinas que no estan sobre
     * los ejes (ahi van las puertas) y cuts redondea las puntas esa cantidad de veces.
     */
    void shape(double scale, double wobble, int cuts, double... xz) {
        double[][] p = new double[xz.length / 2][];
        for (int i = 0; i < p.length; i++) {
            double x = xz[i * 2];
            double z = xz[i * 2 + 1];
            boolean free = Math.abs(x) > 40 && Math.abs(z) > 40;
            x = (x + (free ? (rnd.nextDouble() - 0.5) * 2 * wobble : 0)) * scale;
            z = (z + (free ? (rnd.nextDouble() - 0.5) * 2 * wobble : 0)) * scale;
            p[i] = new double[] {ox + (r == 0 ? x : r == 1 ? -z : r == 2 ? -x : z), oz + (r == 0 ? z : r == 1 ? x : r == 2 ? -z : -x)};
        }
        for (int c = 0; c < cuts; c++) {
            double[][] q = new double[p.length * 2][];
            for (int i = 0; i < p.length; i++) {
                double[] a = p[i];
                double[] b = p[(i + 1) % p.length];
                q[i * 2] = new double[] {a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25};
                q[i * 2 + 1] = new double[] {a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75};
            }
            p = q;
        }
        bp.outline(p);
    }

    double far(int x, int z) {
        return bp.far(wx(x, z), wz(x, z));
    }

    /** Hasta donde llega el plano en coordenadas de este Kit: x desde y hasta, z desde y hasta. */
    int[] span() {
        int n = bp.radius;
        return switch (r) {
            case 0 -> new int[] {-n - ox, n - ox, -n - oz, n - oz};
            case 1 -> new int[] {-n - oz, n - oz, ox - n, ox + n};
            case 2 -> new int[] {ox - n, ox + n, oz - n, oz + n};
            default -> new int[] {oz - n, oz + n, -n - ox, n - ox};
        };
    }

    /** Cambia el suelo de lo que ya es ciudad, sin agregar terreno. */
    void soil(double radius, String spec) {
        for (int x = -bp.radius; x <= bp.radius; x++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                if (bp.isLand(x, z) && bp.far(x, z) <= radius) {
                    bp.set(x, 0, z, bp.pick(bp.mix(spec), x, 0, z));
                }
            }
        }
    }

    void ground(double radius, String spec) {
        band(radius, radius * 4, 0, 0, spec);
    }

    /** Franja que sigue el contorno por adentro, de radius - thick a radius. */
    void band(double radius, double thick, int y0, int y1, String spec) {
        int[] all = span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = far(x, z);
                if (d <= radius + 0.4 && d > radius - thick + 0.4) {
                    box(x, y0, z, x, y1, z, spec);
                }
            }
        }
    }

    /** Lo mismo que band pero sin el lado abierto (el que da al agua), para murallas. */
    void rampart(double radius, double thick, int y0, int y1, String spec, BiPredicate<Integer, Integer> open) {
        int[] all = span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = far(x, z);
                if (d <= radius + 0.4 && d > radius - thick + 0.4 && !open.test(x, z)) {
                    box(x, y0, z, x, y1, z, spec);
                }
            }
        }
    }

    /** Almenas de la muralla. */
    void rampartCrown(double radius, int y, String spec, BiPredicate<Integer, Integer> open) {
        int[] all = span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = far(x, z);
                if (d <= radius + 0.4 && d > radius - 0.6 && (x + z & 1) == 0 && !open.test(x, z)) {
                    b(x, y, z, spec);
                }
            }
        }
    }

    void takeBand(double from, double to, BiPredicate<Integer, Integer> open) {
        int[] all = span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = far(x, z);
                if (d > from && d < to && !open.test(x, z)) {
                    bp.take(wx(x, z), wz(x, z));
                }
            }
        }
    }

    /** Calle que sigue el contorno por adentro. */
    void outlineRoad(double radius, double width, String spec, BiPredicate<Integer, Integer> open) {
        int[] all = span();
        for (int x = all[0]; x <= all[1]; x++) {
            for (int z = all[2]; z <= all[3]; z++) {
                double d = far(x, z);
                if (d <= radius && d > radius - width && !open.test(x, z)) {
                    road(x, z, spec);
                }
            }
        }
    }

    static boolean closed(int x, int z) {
        return false;
    }

    /** Distancia del centro a la muralla yendo derecho hacia el lado d (0 sur, 1 oeste, 2 norte, 3 este). */
    private int gateAt(double radius, int d) {
        Kit s = at(0, 0, 0, d);
        int t = 0;
        while (t < bp.radius * 4 && bp.far((double) s.wx(0, t + 1), (double) s.wz(0, t + 1)) <= radius) {
            t++;
        }
        return t;
    }

    /** Una puerta por cada lado pedido, donde la avenida cruza la muralla. */
    void gates(double radius, Consumer<Kit> build, int... sides) {
        bp.wall = radius;
        for (int d = 0; d < 4; d++) {
            int side = d;
            Kit gate = at(0, 0, 0, d).at(0, 0, gateAt(radius, d), 0);
            bp.gates.add(new int[] {gate.ox, gate.oz, Arrays.stream(sides).anyMatch(s -> s == side) ? 1 : 0});
        }
        for (int d : sides) {
            build.accept(at(0, 0, 0, d).at(0, 0, gateAt(radius, d), 0));
        }
    }

    /** Torres sobre la muralla: primero en las esquinas del contorno y despues cada every bloques, lejos de las puertas. */
    void towers(double radius, int every, int gateGap, BiPredicate<Integer, Integer> open, ObjIntConsumer<Kit> build, int... sides) {
        List<double[]> put = new ArrayList<>();
        for (int d : sides) {
            Kit g = at(0, 0, 0, d).at(0, 0, gateAt(radius, d), 0);
            put.add(new double[] {g.ox, g.oz, gateGap});
        }
        int gates = put.size();
        for (double[][] p : bp.outlines()) {
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < p.length; i++) {
                    double[] a = p[i];
                    double[] b = p[(i + 1) % p.length];
                    double[] c = p[(i + p.length - 1) % p.length];
                    double turn = Math.abs(Math.sin(Math.atan2(b[1] - a[1], b[0] - a[0]) - Math.atan2(a[1] - c[1], a[0] - c[0])));
                    if (pass == 0 && turn < 0.35) {
                        continue;
                    }
                    double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
                    int n = pass == 0 ? 1 : (int) Math.ceil(len / 3);
                    for (int j = 0; j < n; j++) {
                        double x = a[0] + (b[0] - a[0]) * j / n;
                        double z = a[1] + (b[1] - a[1]) * j / n;
                        for (int step = 0; step < 6; step++) {
                            double gx = bp.far(x + 0.5, z) - bp.far(x - 0.5, z);
                            double gz = bp.far(x, z + 0.5) - bp.far(x, z - 0.5);
                            double g = Math.max(0.2, Math.hypot(gx, gz));
                            double off = bp.far(x, z) - radius;
                            x -= gx / g * off;
                            z -= gz / g * off;
                        }
                        double fx = x;
                        double fz = z;
                        double gap = pass == 0 ? every * 0.5 : every;
                        int lx = r == 0 ? (int) x - ox : r == 1 ? (int) z - oz : r == 2 ? ox - (int) x : oz - (int) z;
                        int lz = r == 0 ? (int) z - oz : r == 1 ? ox - (int) x : r == 2 ? oz - (int) z : (int) x - ox;
                        if (!open.test(lx, lz) && put.stream().noneMatch(q -> Math.hypot(q[0] - fx, q[1] - fz) < (q[2] > 0 ? q[2] : gap))) {
                            put.add(new double[] {x, z, 0});
                        }
                    }
                }
            }
        }
        for (int i = gates; i < put.size(); i++) {
            build.accept(global((int) Math.round(put.get(i)[0]), (int) Math.round(put.get(i)[1]), 0), i - gates);
        }
    }

    void path(int x0, int z0, int x1, int z1, double half, String spec) {
        int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) * 2);
        for (int i = 0; i <= n; i++) {
            double px = x0 + (x1 - x0) * (double) i / n;
            double pz = z0 + (z1 - z0) * (double) i / n;
            for (int x = (int) Math.floor(px - half); x <= Math.ceil(px + half); x++) {
                for (int z = (int) Math.floor(pz - half); z <= Math.ceil(pz + half); z++) {
                    if ((x - px) * (x - px) + (z - pz) * (z - pz) <= half * half + 0.3) {
                        road(x, z, spec);
                    }
                }
            }
        }
    }

    void road(int x, int z, String spec) {
        int gx = wx(x, z);
        int gz = wz(x, z);
        if (bp.isLand(gx, gz) && !bp.isTaken(gx, gz)) {
            b(x, 0, z, spec);
            bp.setRoad(gx, gz);
        }
    }

    /** Cordon: el borde de todas las calles en otro material, para que se distingan del pasto. */
    void kerb(String spec) {
        List<int[]> edge = new ArrayList<>();
        for (int x = -bp.radius; x <= bp.radius; x++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                for (int d = 0; bp.isRoad(x, z) && d < 4; d++) {
                    int nx = x + Blueprint.dx(d);
                    int nz = z + Blueprint.dz(d);
                    if (!bp.isRoad(nx, nz) && (bp.get(nx, 0, nz) <= Blueprint.NATURAL || bp.name(bp.get(nx, 0, nz)).startsWith("grass_block"))) {
                        edge.add(new int[] {x, z});
                        break;
                    }
                }
            }
        }
        for (int[] e : edge) {
            bp.set(e[0], 0, e[1], bp.pick(bp.mix(spec), e[0], 0, e[1]));
        }
    }

    void ringRoad(double radius, double width, String spec, int cx, int cz) {
        at(cx, 0, cz, 0).ringRoad(radius, width, spec);
    }

    void ringRoad(double radius, double width, String spec) {
        int n = (int) Math.ceil(radius);
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= radius && d > radius - width) {
                    road(x, z, spec);
                }
            }
        }
    }

    void plaza(int x0, int z0, int x1, int z1, String spec) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                road(x, z, spec);
            }
        }
    }

    /** Reserva el lugar de un edificio. */
    Kit take(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                bp.take(wx(x, z), wz(x, z));
            }
        }
        return this;
    }

    void takeDisc(double radius) {
        int n = (int) Math.ceil(radius);
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                if (x * x + z * z <= radius * radius) {
                    bp.take(wx(x, z), wz(x, z));
                }
            }
        }
    }

    boolean free(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int gx = wx(x, z);
                int gz = wz(x, z);
                if (!bp.isLand(gx, gz) || bp.isTaken(gx, gz) || bp.isRoad(gx, gz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Un tipo de casa: medio ancho, fondo y cuantas como maximo. */
    record Lot(int half, int depth, int max, Consumer<Kit> build) {
    }

    /**
     * Llena los bordes de las calles con casas que miran a la calle; las primeras de la lista tienen prioridad.
     * Entre dos casas quedan al menos gap * 2 bloques y cada una se retira setback bloques, con su senderito. Devuelve las que no entraron.
     */
    Lot[] fillStreets(double maxRadius, int gap, int setback, String pathSpec, Lot... lots) {
        List<int[]> cells = new ArrayList<>();
        int n = bp.radius;
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                if (bp.far(x, z) <= maxRadius && bp.isRoad(x, z)) {
                    for (int d = 0; d < 4; d++) {
                        int hx = x - Blueprint.dx(d);
                        int hz = z - Blueprint.dz(d);
                        if (!bp.isRoad(hx, hz) && !bp.isTaken(hx, hz)) {
                            cells.add(new int[] {hx, hz, d});
                        }
                    }
                }
            }
        }
        List<Lot> missing = new ArrayList<>();
        int smiths = Smithy.many(bp);
        for (Lot lot : lots) {
            Collections.shuffle(cells, rnd);
            int left = lot.max;
            for (int[] c : cells) {
                if (left == 0) {
                    break;
                }
                Kit k = global(c[0], c[1], c[2]).at(0, 0, -setback, 0);
                if (corner(k, lot, maxRadius) && k.fits(lot, gap, setback)) {
                    k.take(-lot.half - gap, 1 - lot.depth - gap, lot.half + gap, setback);
                    k.box(0, 0, 1, 0, 0, setback, pathSpec);
                    if (smiths > 0 && Smithy.fits(lot) && lot.max > 2 && left < lot.max) {
                        Smithy.instead(k, lot);
                        smiths--;
                    } else {
                        lot.build.accept(k);
                    }
                    left--;
                }
            }
            missing.add(new Lot(lot.half, lot.depth, left, lot.build));
        }
        return missing.toArray(Lot[]::new);
    }

    /** El terreno de la casa: gap bloques libres de otros edificios alrededor, y ninguna calle a menos de 2. */
    private boolean fits(Lot lot, int gap, int setback) {
        for (int x = -lot.half - gap; x <= lot.half + gap; x++) {
            for (int z = 1 - lot.depth - gap; z <= setback; z++) {
                int gx = wx(x, z);
                int gz = wz(x, z);
                boolean near = Math.abs(x) <= lot.half + 2 && z >= -lot.depth - 1 && z <= 1;
                if (!bp.isLand(gx, gz) || bp.isTaken(gx, gz) || near && bp.isRoad(gx, gz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean corner(Kit k, Lot lot, double maxRadius) {
        for (int x : new int[] {-lot.half, lot.half}) {
            for (int z : new int[] {0, 1 - lot.depth}) {
                if (k.far(x, z) > maxRadius) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Pone algo en celdas libres al azar (arboles, faroles, piedras). El objeto reserva un disco de radio radius. */
    void scatter(double maxRadius, int radius, int count, Consumer<Kit> build) {
        for (int i = count * 20; i > 0 && count > 0; i--) {
            Kit k = global(rnd.nextInt(bp.radius * 2 + 1) - bp.radius, rnd.nextInt(bp.radius * 2 + 1) - bp.radius, rnd.nextInt(4));
            if (k.far(0, 0) <= maxRadius && k.free(-radius, -radius, radius, radius)) {
                k.take(-radius, -radius, radius, radius);
                build.accept(k);
                count--;
            }
        }
    }

    /** Faroles al borde de las calles, separados al menos every bloques. */
    void streetLights(double maxRadius, int every, Consumer<Kit> lamp) {
        List<int[]> put = new ArrayList<>();
        int n = bp.radius;
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                if (bp.far(x, z) > maxRadius || !free1(x, z) || !(bp.isRoad(x + 1, z) || bp.isRoad(x - 1, z) || bp.isRoad(x, z + 1) || bp.isRoad(x, z - 1))) {
                    continue;
                }
                int fx = x;
                int fz = z;
                if (put.stream().noneMatch(p -> Math.abs(p[0] - fx) + Math.abs(p[1] - fz) < every)) {
                    put.add(new int[] {x, z});
                    bp.take(x, z);
                    lamp.accept(global(x, z, 0));
                }
            }
        }
        // las plazas tambien por el medio, donde no llegan los de los bordes
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                int fx = x;
                int fz = z;
                if (bp.far(x, z) <= maxRadius && square(x, z) && put.stream().noneMatch(p -> Math.abs(p[0] - fx) + Math.abs(p[1] - fz) < every * 2)) {
                    put.add(new int[] {x, z});
                    bp.take(x, z);
                    lamp.accept(global(x, z, 0));
                }
            }
        }
    }

    /** Medio de una plaza: todo calle y nada construido alrededor. */
    private boolean square(int x, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (!bp.isRoad(x + dx, z + dz) || bp.isTaken(x + dx, z + dz) || bp.get(x + dx, 1, z + dz) > Blueprint.AIR) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean free1(int x, int z) {
        return bp.isLand(x, z) && !bp.isTaken(x, z) && !bp.isRoad(x, z) && bp.get(x, 1, z) <= Blueprint.AIR;
    }

    /** Gente en la calle: tres guardias cada dos vecinos, contando a los de oficio. */
    void crowd(double maxRadius, int size) {
        crowd(maxRadius, 10 + 11 * size, Blueprint.Job.CITIZEN);
        crowd(maxRadius, 21 + 23 * size, Blueprint.Job.GUARD);
        crowd(maxRadius, 3 + 4 * size, Blueprint.Job.BUILDER);
        crowd(maxRadius, 1 + size * 2, Blueprint.Job.HEALER);
    }

    private void crowd(double maxRadius, int count, Blueprint.Job job) {
        for (int i = 0; i < 4000 && count > 0; i++) {
            int x = rnd.nextInt(bp.radius * 2 + 1) - bp.radius;
            int z = rnd.nextInt(bp.radius * 2 + 1) - bp.radius;
            if (bp.far(x, z) <= maxRadius && bp.isRoad(x, z) && !bp.name(bp.get(x, 0, z)).matches("(water|air).*") && bp.get(x, 1, z) <= Blueprint.AIR && bp.get(x, 2, z) <= Blueprint.AIR) {
                bp.people.add(new Blueprint.Spot(x, 1, z, job));
                count--;
            }
        }
    }

    // ------------------------------------------------------------------ arboles

    /** Copa irregular alrededor de un punto. */
    void blob(int cx, int cy, int cz, double rx, double ry, String leaves) {
        int n = (int) Math.ceil(rx) + 1;
        int m = (int) Math.ceil(ry) + 1;
        for (int dy = -m; dy <= m; dy++) {
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    double d = (dx * dx + dz * dz) / (rx * rx) + dy * dy / (ry * ry);
                    if (d <= 0.8 + rnd.nextDouble() * 0.35) {
                        soft(cx + dx, cy + dy, cz + dz, leaves);
                    }
                }
            }
        }
    }

    void tree(int h, double crown, String log, String leaves) {
        box(0, 1, 0, 0, h, 0, log);
        blob(0, h, 0, crown, crown * 0.7, leaves + "_leaves[persistent=true]");
    }

    /** Rama o tronco inclinado. */
    void limb(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, String spec) {
        int n = (int) (Math.max(Math.abs(y1 - y0), Math.hypot(x1 - x0, z1 - z0)) * 1.5) + 1;
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double rad = r0 + (r1 - r0) * t;
            double cx = x0 + (x1 - x0) * t;
            double cy = y0 + (y1 - y0) * t;
            double cz = z0 + (z1 - z0) * t;
            int m = (int) Math.ceil(rad);
            for (int dx = -m; dx <= m; dx++) {
                for (int dy = -m; dy <= m; dy++) {
                    for (int dz = -m; dz <= m; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= rad * rad + 0.2) {
                            b((int) Math.round(cx + dx), (int) Math.round(cy + dy), (int) Math.round(cz + dz), spec);
                        }
                    }
                }
            }
        }
    }
}
