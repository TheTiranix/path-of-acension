// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

/** Los altares mayores de los templos. El mas chico, el de los oratorios, esta en Interiors. */
final class Altar {
    /**
     * Con que se hace el de cada reino. trim: la familia de las escaleras y losas de las molduras; post: los pilares de los costados; cloth: la alfombra; candle: con su estado; relic: lo que se adora, en el nicho; light: lo que
     * arde sobre los pilares.
     */
    record Look(String stone, String trim, String post, String cloth, String candle, String relic, String light) {
    }

    static final Look PATER = new Look("smooth_quartz", "quartz", "quartz_pillar[axis=y]", "blue_carpet", "candle[candles=3,lit=true]", "gold_block", "lantern");
    static final Look SKY = new Look("smooth_quartz", "quartz", "quartz_pillar[axis=y]", "yellow_carpet", "light_blue_candle[candles=3,lit=true]", "gold_block", "sea_lantern");
    static final Look FILIS = new Look("cherry_planks", "cherry", "stripped_mangrove_log[axis=y]", "pink_carpet", "pink_candle[candles=3,lit=true]", "gold_block", "lantern");
    static final Look MEIDRIS = new Look("end_stone_bricks", "end_stone_brick", "birch_log[axis=y]", "lime_carpet", "lime_candle[candles=3,lit=true]", "flowering_azalea_leaves[persistent=true]", "lantern");

    private Altar() {
    }

    /** De siete de ancho y cinco de fondo, mirando a +z; el origen es la mesa y y=0 la primera capa libre: escalones, tarima, la mesa con sus velas, quien oficia, y atras un retablo que sube hacia el nicho entre dos pilares. */
    static void high(Kit k, Look l) {
        k.box(-3, 0, -2, 3, 0, 1, l.stone());
        for (int x = -3; x <= 3; x++) {
            k.b(x, 0, 2, l.trim() + "_stairs[facing=north,half=bottom]");
        }
        table(k, l, 1);
        k.b(0, 1, 1, l.cloth());
        k.box(0, 1, -2, 0, 4, -2, l.stone());
        k.box(0, 2, -2, 0, 3, -2, l.relic());
        k.b(0, 5, -2, l.trim() + "_slab[type=bottom]");
        for (int s : new int[] {-1, 1}) {
            String in = s < 0 ? "east" : "west";
            k.box(s, 1, -2, s, 3, -2, l.stone());
            k.b(s, 4, -2, l.trim() + "_stairs[facing=" + in + ",half=bottom]");
            k.b(s * 2, 1, -2, l.stone());
            k.b(s * 2, 2, -2, l.trim() + "_stairs[facing=" + in + ",half=bottom]");
            k.box(s * 3, 1, -2, s * 3, 3, -2, l.post());
            k.b(s * 3, 4, -2, l.light());
            k.b(s * 3, 1, 0, "decorated_pot[facing=south]");
            k.b(s * 3, 1, 1, l.candle());
        }
        k.person(0, 1, -1, false);
    }

    /** Solo la mesa, de tres, con las velas y la bandeja de las ofrendas. */
    static void table(Kit k, Look l, int y) {
        k.b(0, y, 0, l.stone());
        k.b(0, y + 1, 0, "light_weighted_pressure_plate");
        for (int s : new int[] {-1, 1}) {
            k.b(s, y, 0, l.trim() + "_stairs[facing=" + (s < 0 ? "east" : "west") + ",half=top]");
            k.b(s, y + 1, 0, l.candle());
        }
    }
}
