// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** El nombre de un habitante como se lee al apuntarle: blanco si es de los dioses creadores, negro si es de los rebeldes y marron si es hereje, con el dios al que le reza al lado. */
public final class NpcNames {
    private static final int CREATOR = 0xFFFFFF, REBEL = 0x000000, HERETIC = 0x8A5A2B;

    private NpcNames() {
    }

    public static Component of(FactionNpcEntity npc) {
        Kingdom kingdom = npc.getKingdom();
        int color = kingdom.faction == null ? HERETIC : kingdom.isRebel() ? REBEL : CREATOR;
        MutableComponent name = Component.empty().append(npc.getName()).append(" (").append(kingdom.faction == null ? Component.translatable("pa.nombre.sin_dios") : Component.literal(kingdom.faction.getDisplayName())).append(")");
        return name.withStyle(style -> style.withColor(color));
    }

    /** El negro no se lee sobre el fondo oscuro de siempre: esos van con borde blanco (FactionNpcRenderer). */
    public static boolean isDark(FactionNpcEntity npc) {
        return npc.getKingdom().faction != null && npc.getKingdom().isRebel();
    }
}
