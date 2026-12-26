// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.playerclass;

import com.tcorigenes.tcorigenes.core.Tr;

public enum PlayerClass {
    NINGUNA("Ninguna"),
    RITUALISTA_ARCANO("Ritualista Arcano"),
    BERSERKER("Berserker"),
    GUERRERO_ANIMA("Guerrero Ánima"),
    ESCUDERO("Escudero"),
    ARQUERO("Arquero");

    private final String displayName;

    PlayerClass(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return Tr.s(this.displayName);
    }
}
