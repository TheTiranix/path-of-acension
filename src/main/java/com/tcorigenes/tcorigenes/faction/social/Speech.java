// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SayPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Lo que un habitante dice en voz alta: un globo sobre su cabeza para los que estan cerca. */
public final class Speech {
    private static final double HEARD = 20.0;
    /** Todos los grupos de frases tienen esta cantidad (ver tools/gen_npc_lines.py). */
    static final int LINES = 3;

    private Speech() {
    }

    /** Una frase al azar de ese grupo. */
    static Component line(FactionNpcEntity npc, String pool, Object... args) {
        return Component.translatable("pa.habla." + pool + "." + npc.getRandom().nextInt(LINES), args);
    }

    public static void say(FactionNpcEntity npc, Component line) {
        if (npc.level() instanceof ServerLevel level) {
            SayPacket packet = new SayPacket(npc.getId(), line);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(npc) < HEARD * HEARD) {
                    Networking.sendToPlayer(player, packet);
                }
            }
        }
    }
}
