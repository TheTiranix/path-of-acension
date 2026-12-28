// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Los edificios de marmol del segundo reino de Pater, de a uno y sin la ciudad: son las ruinas de Synthetic Wasteland (ver realm.SyntheticShape). */
public final class PaterRuins {
    /** blocks: por altura, fila y columna; "air" donde no hay nada. El piso es y = 0 y el lado mide 2 * radius + 1. */
    public record Piece(int radius, int height, String[] blocks) {
        public String at(int x, int y, int z) {
            return Math.abs(x) > radius || Math.abs(z) > radius || y < 0 || y >= height ? "air" : blocks[(y * (2 * radius + 1) + z + radius) * (2 * radius + 1) + x + radius];
        }
    }

    private static List<List<Piece>> made;

    private PaterRuins() {
    }

    /** De mas grande a mas chico; de cada uno, sus cuatro giros. */
    public static synchronized List<List<Piece>> all() {
        if (made == null) {
            made = List.of(turns(25, 32, k -> CityPaterSky.temple(k.at(0, 0, 19, 0), 6, 9, 9)), turns(26, 34, k -> CityPaterSky.basilica(k.at(0, 0, 18, 0))), turns(21, 20, k -> CityPaterSky.theatre(k.at(0, 0, 11, 0), 17)),
                    turns(21, 18, k -> CityPaterSky.stoa(k.at(0, 0, 5, 0), 18)), turns(12, 26, CityPaterSky::tholos), turns(14, 22, k -> CityPaterSky.villa(k.at(0, 0, 10, 0))),
                    turns(9, 18, k -> CityPaterSky.house(k.at(0, 0, 5, 0), 5, 11, true)), turns(8, 18, k -> CityPaterSky.house(k.at(0, 0, 4, 0), 4, 9, true)), turns(7, 14, k -> CityPaterSky.house(k.at(0, 0, 3, 0), 3, 7, false)),
                    turns(7, 14, CityPaterSky::fountain));
        }
        return made;
    }

    private static List<Piece> turns(int radius, int height, Consumer<Kit> build) {
        List<Piece> out = new ArrayList<>();
        for (int turn = 0; turn < 4; turn++) {
            Blueprint plan = new Blueprint(radius, -8, height + 8);
            build.accept(new Kit(plan, new Random(turn)).at(0, 0, 0, turn));
            String[] blocks = new String[height * (2 * radius + 1) * (2 * radius + 1)];
            for (int i = 0, y = 0; y < height; y++) {
                for (int z = -radius; z <= radius; z++) {
                    for (int x = -radius; x <= radius; x++) {
                        short id = plan.get(x, y, z);
                        blocks[i++] = id <= Blueprint.NATURAL ? "air" : plan.name(id);
                    }
                }
            }
            out.add(new Piece(radius, height, blocks));
        }
        return out;
    }
}
