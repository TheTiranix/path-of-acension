// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import java.util.Locale;

/** Animo del dia de un habitante (ver Mind.mood): corre un poco lo que gana o pierde una charla. */
public enum Mood {
    CONTENTO(1), TRANQUILO(0), CANSADO(0), PREOCUPADO(0), TRISTE(-1), ENOJADO(-1);

    final int bonus;

    Mood(int bonus) {
        this.bonus = bonus;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
