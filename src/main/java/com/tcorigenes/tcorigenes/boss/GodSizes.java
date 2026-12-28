// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import java.util.Map;

/** GENERADO por gen_gods.py: tamaño de cada dios jefe (sin clases del cliente, lo usa el registro de entidades). */
public final class GodSizes {
    private GodSizes() {
    }

    /** {ancho del hitbox, alto del hitbox, escala del modelo} por dios. */
    public static final Map<String, float[]> SIZES = Map.of(
        "pater", new float[] {4.0F, 14.0F, 1.0F}, // modelo GeckoLib: ~17 bloques de alto con el eclipse
        "luna", new float[] {3.6F, 7.6F, 1.55F},
        "deiros", new float[] {6.0F, 20.0F, 1.0F}, // modelo GeckoLib: ~18 de ancho y ~22 de alto
        "meidris", new float[] {6.0F, 7.0F, 1.00F},
        "filis", new float[] {3.4F, 7.4F, 1.55F},
        "tempo", new float[] {4.5F, 7.4F, 1.60F},
        "nythros", new float[] {4.0F, 13.0F, 1.0F} // modelo GeckoLib: ~20 de ancho con las alas y ~16 de alto
    );
}
