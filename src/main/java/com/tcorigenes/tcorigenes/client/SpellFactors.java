// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.SpellMath;

/** Lo que mando el servidor sobre el daño de los hechizos (ver SpellMath). Aparte de SpellBaseDamage, que no se puede cargar sin Iron's Spellbooks. */
public final class SpellFactors {
    private static float[] factors = {1.0F};

    private SpellFactors() {
    }

    public static void set(float[] now) {
        factors = now;
    }

    /** school: el nombre de la escuela de Iron's Spellbooks; cualquier otro es magia sin elemento. */
    public static float of(String school) {
        int i = SpellMath.SCHOOLS.indexOf(school);
        return factors[i < 0 || i >= factors.length ? factors.length - 1 : i];
    }
}
