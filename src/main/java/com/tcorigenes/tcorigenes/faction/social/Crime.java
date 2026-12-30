// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

/** De menor a mayor. Cuanto baja el vinculo con quien se entera y la reputacion en el reino cuando se enteran tres o mas (Reputation.learned). */
public enum Crime {
    THEFT(-30, -15), ASSAULT(-20, -8), MURDER(-70, -35);

    final int bond;
    final int reputation;

    Crime(int bond, int reputation) {
        this.bond = bond;
        this.reputation = reputation;
    }
}
