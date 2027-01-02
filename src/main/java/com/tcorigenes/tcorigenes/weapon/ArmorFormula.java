// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

/**
 * Pedido de alejandr0: la armadura descuenta siempre el mismo porcentaje, sin importar la fuerza del golpe. De 10 puntos en adelante, puntos x daño recibido (%) = 600:
 * el doble de armadura es la mitad del daño, sin tope. Por debajo de 10, cada punto descuenta un 4,98 % de lo que dejaba el anterior, y con 10 justo se recibe el 60 %.
 */
public final class ArmorFormula {
    private ArmorFormula() {
    }

    /** La parte del golpe que pasa, de 0 a 1. */
    public static float taken(float armor) {
        if (armor <= 0.0F) {
            return 1.0F;
        }
        return armor < 10.0F ? (float) Math.pow(0.6, armor / 10.0) : 6.0F / armor;
    }

    /** El daño de un golpe que perfora: de armor solo cuenta left. La dureza frena lo que entro de mas por eso, con la misma formula que la armadura; para lo demas no sirve. */
    public static float pierced(float damage, float armor, float left, float toughness) {
        float whole = damage * taken(armor);
        return whole + Math.max(0.0F, damage * taken(left) - whole) * taken(toughness);
    }
}
