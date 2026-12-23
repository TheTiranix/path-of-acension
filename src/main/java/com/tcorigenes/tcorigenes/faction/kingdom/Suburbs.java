// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

/**
 * Los barrios de afuera de una ciudad, con las casas, los campos y la muralla de su reino. Las cuatro partes dibujan las mismas avenidas, rondas y murallas
 * de la ciudad entera y cada una se queda con lo que cae de su lado; las casas y los campos si son propios de cada una.
 */
final class Suburbs {
    /** Cuanto se dibuja de mas hacia el barrio de al lado: una puerta sobre la avenida que los separa sale entera, mitad de cada uno. */
    private static final int MARGIN = 14;
    /** Entre una ronda y la siguiente entra una fila de casas de cada lado. */
    private static final int BLOCK = 36;
    private static final int[] FIELDS = {5, 7, 3};
    /** De a cuantos grados salen las calles radiales; tiene que dividir justo los 90 que hay entre dos avenidas. */
    private static final double[] SPOKES = {45, 30, 22.5};

    /** Lo grande que va en el medio de un barrio, y la mitad del lado que ocupa. */
    record Landmark(int half, Consumer<Kit> build) {
    }

    /**
     * Lo propio de cada reino. soil: con que se cubre el suelo, o null si queda el del lugar. grid: calles derechas en vez de radiales. wall: a cuantos
     * bloques del borde va la muralla, 0 si no tiene. fields: campos, corrales o lo que siembren; trim: arboles, faroles y adornos.
     */
    record Style(String street, String soil, boolean grid, int setback, int wall, ObjIntConsumer<Kit> walls, List<Landmark> landmarks, Kit.Lot[] lots,
                 ObjIntConsumer<Kit> fields, Consumer<Kit> trim) {
    }

    private Suburbs() {
    }

    /** Centro del plano de un barrio respecto del de la ciudad. */
    static int centerX(int part, int size) {
        return part == 0 ? 0 : Town.sideX(part) * Cities.RADIUS[size];
    }

    static int centerZ(int part, int size) {
        return part == 0 ? 0 : Town.sideZ(part) * Cities.RADIUS[size];
    }

    static Blueprint draw(String id, int size, long seed, int part, Town town) {
        int cx = centerX(part, size);
        int cz = centerZ(part, size);
        Blueprint bp = new Blueprint(Cities.RADIUS[size] + MARGIN, -14, 64);
        bp.hubX = -cx;
        bp.hubZ = -cz;
        for (double[][] p : town.outlines(part)) {
            bp.outline(Arrays.stream(p).map(q -> new double[] {q[0] - cx, q[1] - cz}).toArray(double[][]::new));
        }
        Random rnd = new Random(seed * 1009 + part);
        Kit here = new Kit(bp, rnd);
        Kit city = here.at(-cx, 0, -cz, (int) (seed >>> 33) & 3);
        Style style = Cities.suburb(id, size);
        boolean lonelyX = !town.has((part - 1 ^ 1) + 1);
        boolean lonelyZ = !town.has((part - 1 ^ 2) + 1);
        for (int x = -bp.radius; x <= bp.radius; x++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                int gx = x + cx;
                int gz = z + cz;
                // sin barrio al lado la ciudad termina ahi: el borde, y con el la muralla, siguen la avenida
                if (town.floating) {
                    bp.raise(x, z, bp.radius + Town.GAP - town.apart(gx, gz));
                } else {
                    bp.raise(x, z, lonelyX ? bp.radius - gx * Town.sideX(part) : 0);
                    bp.raise(x, z, lonelyZ ? bp.radius - gz * Town.sideZ(part) : 0);
                }
                int owner = town.isLand(gx, gz) ? town.owner(gx, gz) : -1;
                if (owner == part || owner > 0 && !town.floating) {
                    bp.set(x, 0, z, Blueprint.NATURAL);
                }
            }
        }
        double inner = bp.radius - (style.wall == 0 ? 6 : style.wall + 8);
        if (town.floating) {
            CityPaterSky.outerIsle(here);
        }
        if (style.soil != null) {
            here.soil(bp.radius - 9, style.soil);
        }
        int[] spot = middle(bp, town, part, cx, cz, inner);
        Landmark landmark = null;
        for (int i = 0; i < style.landmarks.size() && landmark == null; i++) {
            Landmark one = style.landmarks.get(Math.floorMod(part + (int) seed + i, style.landmarks.size()));
            landmark = one.half + 5 <= spot[2] ? one : null;
        }
        Kit square = here.at(spot[0], 0, spot[1], facing(-cx - spot[0], -cz - spot[1]));
        if (landmark != null) {
            square.take(-landmark.half, -landmark.half, landmark.half, landmark.half);
        }
        streets(here, city, style, town, part, size, cx, cz, inner);
        if (landmark != null) {
            int h = landmark.half + 2;
            for (int s : new int[] {-1, 1}) {
                square.path(-h, s * h, h, s * h, 1.4, style.street);
                square.path(s * h, -h, s * h, h, 1.4, style.street);
            }
        }
        // desde la ciudad hasta la plaza del barrio, y de ahi para afuera
        here.path(spot[0], spot[1], town.floating ? spot[0] : -cx, town.floating ? spot[1] : -cz, 1.6, style.street);
        int[] bridge = town.bridgeOf(part);
        if (bridge != null) {
            int bx = (bridge[0] == 0 ? bridge[2] : bridge[3]) - cx;
            int bz = (bridge[0] == 0 ? bridge[3] : bridge[2]) - cz;
            here.path(bx, bz, spot[0], spot[1], 2.0, style.street);
        }
        if (style.wall > 0) {
            style.walls.accept(city, bp.radius - style.wall);
        }
        for (int x = -bp.radius; x <= bp.radius; x++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                if (!town.isLand(x + cx, z + cz) || town.owner(x + cx, z + cz) != part) {
                    bp.take(x, z);
                }
            }
        }
        if (landmark != null) {
            landmark.build.accept(square);
        }
        if (bridge != null) {
            CityPaterSky.span(here.at(-cx, 0, -cz, 0), bridge);
        }
        Kit.Lot[] left = style.lots;
        for (int back = 0; back <= 6; back += 3) { // sobre una calle en diagonal una casa entra solo si se retira mas
            left = here.fillStreets(bp.radius - (style.wall == 0 ? 4 : style.wall + 6), 3, style.setback + back, style.street, left);
        }
        style.fields.accept(here, FIELDS[size]);
        style.trim.accept(here);
        here.crowd(inner, size);
        return bp;
    }

    /** Lo que quedo dibujado del lado de otro no es de este barrio. */
    static void clip(Blueprint bp, int size, int part, Town town) {
        int cx = centerX(part, size);
        int cz = centerZ(part, size);
        bp.people.removeIf(s -> town.owner(s.x() + cx, s.z() + cz) != part || !town.isLand(s.x() + cx, s.z() + cz));
        bp.stands.removeIf(s -> town.owner(s.x() + cx, s.z() + cz) != part || !town.isLand(s.x() + cx, s.z() + cz));
    }

    private static void streets(Kit here, Kit city, Style style, Town town, int part, int size, int cx, int cz, double inner) {
        Blueprint bp = here.bp;
        int reach = town.radius + MARGIN;
        here.outlineRoad(inner, 3, style.street, (x, z) -> town.apart(x + cx, z + cz) < 10);
        if (town.floating) {
            here.outlineRoad(inner - BLOCK, 3, style.street, Kit::closed);
            return;
        }
        for (int d = 0; d < 4; d++) {
            city.at(0, 0, 0, d).path(0, 0, 0, reach, 2.6, style.street);
        }
        // la ronda pegada al casco: une las avenidas con las puertas
        for (int x = -bp.radius; x <= bp.radius; x++) {
            for (int z = -bp.radius; z <= bp.radius; z++) {
                int apart = town.apart(x + cx, z + cz);
                if (apart >= 3 && apart <= 6) {
                    here.road(x, z, style.street);
                }
            }
        }
        if (style.grid) {
            for (int at = BLOCK; at < reach; at += BLOCK) {
                for (int d = 0; d < 4; d++) {
                    city.at(0, 0, 0, d).path(at, -reach, at, reach, 1.6, style.street);
                }
            }
            return;
        }
        for (double r = inner - BLOCK; r > bp.radius - town.core; r -= BLOCK) {
            here.outlineRoad(r, 3, style.street, (x, z) -> town.apart(x + cx, z + cz) < 24);
        }
        for (double a = 0; a < 360; a += SPOKES[size]) {
            if (a % 90 != 0) {
                city.path(0, 0, (int) (Math.sin(Math.toRadians(a)) * reach * 1.42), (int) (Math.cos(Math.toRadians(a)) * reach * 1.42), 1.6, style.street);
            }
        }
    }

    /** El lugar mas alejado de todos los bordes del barrio, y a cuanto le queda el mas cercano. */
    private static int[] middle(Blueprint bp, Town town, int part, int cx, int cz, double inner) {
        int[] best = {0, 0, 0};
        for (int x = -bp.radius; x <= bp.radius; x += 2) {
            for (int z = -bp.radius; z <= bp.radius; z += 2) {
                if (!town.isLand(x + cx, z + cz) || town.owner(x + cx, z + cz) != part) {
                    continue;
                }
                int free = (int) Math.min(inner - bp.far(x, z), Math.min(town.apart(x + cx, z + cz) - 6, Math.min(Math.abs(x + cx), Math.abs(z + cz)) - 3));
                if (free > best[2]) {
                    best = new int[] {x, z, free};
                }
            }
        }
        return best;
    }

    private static int facing(int dx, int dz) {
        return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 3 : 1 : dz > 0 ? 0 : 2;
    }
}
