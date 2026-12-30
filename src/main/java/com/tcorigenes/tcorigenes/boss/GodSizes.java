// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import java.util.Map;

/** GENERADO por gen_gods.py: tamaño de cada dios jefe (sin clases del cliente, lo usa el registro de entidades). */
public final class GodSizes {
    private GodSizes() {
    }

    /** {ancho del hitbox, alto del hitbox, escala del modelo} por dios. */
    public static final Map<String, float[]> SIZES = Map.of(
        "pater", new float[] {3.2F, 9.2F, 1.0F}, // modelo GeckoLib: ~9 bloques de alto, 11 con los aros
        "luna", new float[] {2.4F, 9.4F, 1.0F}, // modelo GeckoLib: ~9 de alto, flota
        "deiros", new float[] {3.2F, 9.4F, 1.0F}, // modelo GeckoLib: ~10 de alto; el ojo de la ultima etapa tiene su propio tamaño (GodBossEntity)
        "meidris", new float[] {2.2F, 9.0F, 1.0F}, // modelo GeckoLib: ~9 de alto
        "filis", new float[] {2.6F, 9.2F, 1.0F}, // modelo GeckoLib: ~9 de alto
        "tempo", new float[] {4.5F, 7.4F, 1.60F},
        "nythros", new float[] {3.0F, 8.8F, 1.0F} // modelo GeckoLib: ~9 de alto y ~20 de ancho con las alas
    );
}
