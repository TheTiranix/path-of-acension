// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Dialogue;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El nombre de un habitante como se lee al apuntarle (un numero, si todavia no se lo preguntaron): blanco si es de los dioses creadores, negro si es de los rebeldes y marron si es hereje, con el dios al que le reza al lado. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class NpcNames {
    private static final int CREATOR = 0xFFFFFF, REBEL = 0x000000, HERETIC = 0x8A5A2B;

    /** Los que ya dijeron su nombre, de los que se ven ahora. */
    private static final Set<Integer> KNOWN = new HashSet<>();

    private NpcNames() {
    }

    public static void learn(int npc) {
        KNOWN.add(npc);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        KNOWN.clear();
    }

    public static Component plain(FactionNpcEntity npc) {
        return KNOWN.contains(npc.getId()) ? npc.getName() : Component.translatable("pa.nombre.numero", Dialogue.trade(npc), npc.getNumber());
    }

    public static Component of(FactionNpcEntity npc) {
        Kingdom kingdom = npc.getKingdom();
        int color = kingdom.faction == null ? HERETIC : kingdom.isRebel() ? REBEL : CREATOR;
        MutableComponent name = Component.empty().append(plain(npc)).append(" (").append(kingdom.faction == null ? Component.translatable("pa.nombre.sin_dios") : Component.translatable("pa.nombre.reino", kingdom.getDisplayName(), kingdom.faction.getDisplayName())).append(")");
        return name.withStyle(style -> style.withColor(color));
    }

    /** El negro no se lee sobre el fondo oscuro de siempre: esos van con borde blanco (FactionNpcRenderer). */
    public static boolean isDark(FactionNpcEntity npc) {
        return npc.getKingdom().faction != null && npc.getKingdom().isRebel();
    }
}
