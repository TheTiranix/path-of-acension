// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

/** Las cuentas de la defensa (pedidos de alejandr0). El orden en que se aplican esta en Defense. */
public final class ArmorFormula {
    /** El blindaje con el que su pico es del 50 %, y de cuanto del pico no baja nunca. */
    private static final float HALF = 100.0F, FLOOR = 0.05F;

    private ArmorFormula() {
    }

    /**
     * La parte del golpe que pasa, de 0 a 1, segun los puntos de proteccion o de dureza. Descuenta siempre el mismo porcentaje, sin importar la fuerza del golpe. De 10 puntos en
     * adelante, puntos x daño recibido (%) = 600: el doble de puntos es la mitad del daño, sin tope. Por debajo de 10, cada punto descuenta un 4,98 % de lo que dejaba el anterior.
     */
    public static float taken(float points) {
        if (points <= 0.0F) {
            return 1.0F;
        }
        return points < 10.0F ? (float) Math.pow(0.6, points / 10.0) : 6.0F / points;
    }

    /** La parte que dejan pasar tantos niveles de Proteccion sumados, con la cuenta de Apothic Attributes: 2,5 % cada uno, hasta 85 %. */
    public static float enchanted(int levels) {
        return 1.0F - Math.min(0.025F * levels, 0.85F);
    }

    /** Lo mas que frena el blindaje, contra el golpe mas debil: 50 % con 100 puntos, 91 % con 1000, cada vez mas cerca de 100 %. */
    public static float peak(float plating) {
        return plating <= 0.0F ? 0.0F : plating / (plating + HALF);
    }

    /** La parte de un golpe que frena el blindaje: cae con el logaritmo del daño, del pico al 5 % del pico. Cuanto mas blindaje, mas fuerte tiene que ser el golpe para que caiga lo mismo. */
    public static float plated(float damage, float plating) {
        if (plating <= 0.0F || damage <= 0.0F) {
            return 0.0F;
        }
        return peak(plating) * (FLOOR + (1.0F - FLOOR) / (1.0F + (float) Math.log1p(damage / plating)));
    }
}
