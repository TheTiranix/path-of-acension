// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * La herreria: un galpon abierto a la calle con la fragua, el yunque y las mesas, y atras la tienda del herrero. Ocupa el terreno de una casa, asi que las
 * calles y las demas casas de la ciudad no cambian de lugar.
 */
final class Smithy {
    /** Cuantas por tamaño de ciudad. */
    private static final int[] MANY = {1, 1, 2};
    private static final int EAVES = 5;

    private Smithy() {
    }

    static int many(Blueprint bp) {
        return bp.smithy == null ? 0 : MANY[bp.radius <= Cities.RADIUS[0] ? 0 : bp.radius <= Cities.RADIUS[1] ? 1 : 2];
    }

    static boolean fits(Kit.Lot lot) {
        return lot.half() >= 4 && lot.half() <= 7 && lot.depth() >= 8 && lot.depth() <= 15;
    }

    /** Construye la casa que iba ahi (para que lo que se sortea despues salga igual que siempre) y la cambia por la herreria. */
    static void instead(Kit k, Kit.Lot lot) {
        Blueprint bp = k.bp;
        bp.rooms.merge("HERRERIA", 1, Integer::sum);
        int people = bp.people.size();
        int stands = bp.stands.size();
        int fixes = bp.redone.size();
        Map<String, List<int[]>> places = new TreeMap<>();
        bp.places.forEach((name, all) -> places.put(name, new ArrayList<>(all)));
        lot.build().accept(k);
        bp.places.clear();
        bp.places.putAll(places);
        k.place("herreria", 0, 1, 1);
        bp.people.subList(people, bp.people.size()).clear();
        bp.stands.subList(stands, bp.stands.size()).clear();
        bp.redone.subList(fixes, bp.redone.size()).clear();
        int top = 24;
        for (int x = -lot.half() - 1; x <= lot.half() + 1; x++) {
            for (int z = -lot.depth(); z <= 1; z++) {
                top = Math.max(top, bp.top(k.wx(x, z), k.wz(x, z))); // el edificio puede ser una torre: que no quede la punta en el aire
            }
        }
        top = Math.min(bp.maxY, top);
        k.air(-lot.half() - 1, 1, -lot.depth(), lot.half() + 1, top, 1);
        build(k, lot.half(), lot.depth() - 1, bp.smithy);
        k.redone(-lot.half() - 1, 0, -lot.depth(), lot.half() + 1, top, 1);
    }

    /** Frente en z=0; w: medio ancho; back: fondo. */
    private static void build(Kit k, int w, int back, Interiors.Style style) {
        String stone = style.hearth() + "s";
        String log = style.wood() + (style.wood().equals("crimson") ? "_stem" : "_log");
        String planks = style.wood() + "_planks";
        String fence = style.wood() + "_fence";
        int shop = -(back + 1) / 2;                       // donde empieza la tienda
        k.box(-w, 0, -back, w, 0, 0, stone + "*4|cobblestone|andesite");
        // la tienda: zocalo de piedra, postes, y una puerta y un mostrador al galpon
        k.walls(-w, 1, -back, w, 4, shop, style.wall());
        k.walls(-w, 1, -back, w, 1, shop, stone);
        k.posts(-w, -back, w, shop, 1, 4, log + "[axis=y]");
        k.box(-w + 2, 2, shop, -w + 3, 3, shop, "air");
        k.box(-w + 2, 1, shop, -w + 3, 1, shop, planks);
        k.box(-w + 2, 4, shop, -w + 3, 4, shop, style.wood() + "_stairs[facing=north,half=top]");
        k.box(0, 1, shop, 0, 2, shop, "air");
        for (int s : new int[] {-1, 1}) {
            k.box(s * w, 2, (shop - back) / 2, s * w, 3, (shop - back) / 2, "iron_bars");
        }
        // el galpon: postes con tornapuntas y techo a dos aguas
        for (int x : new int[] {-w, w}) {
            k.box(x, 1, 0, x, 4, 0, log + "[axis=y]");
            k.b(x - Integer.signum(x), 4, 0, style.wood() + "_stairs[facing=" + (x < 0 ? "west" : "east") + ",half=top]");
        }
        for (int x = -w; x <= w; x++) {
            k.b(x, EAVES, 0, log + "[axis=x]");
        }
        for (int z = shop + 1; z < 0; z++) {
            k.b(-w, 1, z, fence);
            k.b(-w, 4, z, fence);
        }
        k.gableX(-w, -back, w, 0, EAVES, 1, 1, style.trim().equals("brick") ? "brick" : style.wood(), planks, style.wall());
        // la fragua, contra un costado, con su chimenea por encima de la cumbrera
        int ridge = EAVES + (back + 3) / 2 + 2;
        k.box(w - 2, 1, shop + 1, w, ridge, shop + 3, stone);
        k.air(w - 1, ridge - 1, shop + 2, w - 1, ridge, shop + 2);
        k.b(w - 1, ridge - 2, shop + 2, "campfire[lit=true]");
        k.b(w - 3, 1, shop + 2, "blast_furnace[facing=west,lit=true]");
        k.b(w - 3, 2, shop + 2, style.hearth() + "_slab[type=bottom]");
        k.b(w - 2, 1, shop + 2, "lava_cauldron");
        k.b(w - 2, 2, shop + 2, "iron_bars");
        // herramientas: yunque en el medio, agua para templar, piedra de afilar y la mesa
        k.b(0, 1, shop + 2, "anvil[facing=north]");
        k.b(-w + 1, 1, shop + 1, "smithing_table");
        k.b(-w + 1, 1, shop + 2, "water_cauldron[level=3]");
        k.b(-w + 1, 1, -1, "grindstone[face=floor,facing=east]");
        k.b(w - 1, 1, -1, "coal_block");
        k.b(w, 1, -1, "barrel[facing=up]");
        k.b(w, 2, -1, "coal_block");
        k.b(0, 4, shop + 2, "chain[axis=y]");
        k.b(0, 3, shop + 2, "lantern[hanging=true]");
        k.b(0, EAVES, shop + 2, planks);
        // adentro
        k.b(w - 1, 1, -back + 1, "barrel[facing=up]");
        k.b(w - 1, 2, -back + 1, "barrel[facing=up]");
        k.b(w - 2, 1, -back + 1, "stonecutter[facing=south]");
        k.b(1, 1, -back + 1, style.wood() + "_slab[type=top]");
        k.b(1, 2, -back + 1, "lantern[hanging=false]");
        k.b(-1, 1, -back + 1, "fletching_table");
        k.bed(-w + 1, 1, -back + 2, style.color());
        k.person(1, 1, shop + 1, false);
        k.person(0, 1, -back + 2, false);
    }
}
