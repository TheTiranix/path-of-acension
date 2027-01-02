// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Por donde pasa cada arma de un dios en cada golpe, tick por tick: {izquierda, arriba, adelante} del mango y de la punta, en bloques del modelo. Lo mide Blockbench con las
 * mismas animaciones que se ven (tools/hell_models/filos.js), asi que el servidor sabe donde esta la hoja sin dibujarla.
 */
final class Blades {
    /** Cuantos numeros ocupa cada arma. */
    static final int STRIDE = 6;
    private static final Map<String, Map<String, float[][]>> LOADED = new ConcurrentHashMap<>();

    private Blades() {
    }

    static float[][] path(String weapon, String act) {
        return Objects.requireNonNull(LOADED.computeIfAbsent(weapon, Blades::load).get(act), act);
    }

    private static Map<String, float[][]> load(String weapon) {
        String file = "/data/tcorigenes/god_blades/" + weapon + ".json";
        try (var in = Objects.requireNonNull(Blades.class.getResourceAsStream(file), file); var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, float[][]>>() {
            }.getType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
