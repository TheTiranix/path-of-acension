// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import java.util.Locale;
import java.util.UUID;

/** Caracter de un habitante: sale de su UUID, asi que es siempre el mismo. */
public enum Personality {
    AMABLE(3, 70, 0.35), GRUNON(1, 20, 1.0), TIMIDO(2, 45, 0.0), CODICIOSO(1, 40, 0.35), BROMISTA(2, 90, 0.5), CURIOSO(3, 60, 0.4);

    /** Lo que suma una charla. */
    final int talk;
    /** Chance, sobre cien, de que le guste una broma. */
    final int humor;
    /** Chance de que un civil con este caracter le haga frente a un criminal en vez de salir corriendo. */
    final double courage;

    Personality(int talk, int humor, double courage) {
        this.talk = talk;
        this.humor = humor;
        this.courage = courage;
    }

    public static Personality of(UUID id) {
        return values()[Math.floorMod(id.hashCode() >>> 5, values().length)];
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
