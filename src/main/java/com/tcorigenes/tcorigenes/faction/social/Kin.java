// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Alguien importante en la vida de un habitante. Es otro habitante de verdad de la misma ciudad, y el lazo es de ida y vuelta (ver Mind.kin). */
final class Kin {
    /** PADRES: del chico al grande que lo cria; HIJO, al reves. */
    enum Bond {
        HERMANO, PAREJA, AMIGO, RIVAL, PADRES, HIJO;

        Bond back() {
            return this == PADRES ? HIJO : this == HIJO ? PADRES : this;
        }
    }

    final UUID id;
    final String name;
    final Bond bond;
    /** Cuando se entero de que murio, o -1. */
    long lost = -1;

    Kin(UUID id, String name, Bond bond) {
        this.id = id;
        this.name = name;
        this.bond = bond;
    }

    String key() {
        return "familia." + bond.name().toLowerCase(Locale.ROOT);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putString("Bond", bond.name());
        tag.putLong("Lost", lost);
        return tag;
    }

    static Kin load(CompoundTag tag) {
        Kin kin = new Kin(tag.getUUID("Id"), tag.getString("Name"), Bond.valueOf(tag.getString("Bond")));
        kin.lost = tag.getLong("Lost");
        return kin;
    }
}
