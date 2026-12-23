// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Lo que se dicen dos vecinos entre ellos (ver ChatterGoal). */
public final class Chatter {
    private Chatter() {
    }

    /** Tres frases: empieza npc, contesta el otro y cierra npc. */
    public static List<Component> pick(FactionNpcEntity npc, FactionNpcEntity other) {
        Player known = npc.getRandom().nextInt(3) == 0 ? npc.mind().gossip() : null;
        String key;
        if (known != null) {
            key = Reputation.get(known, npc.getKingdom()) > 0 ? "entre_bien" : "entre_mal";
        } else {
            List<String> all = Talks.BOOK.entre();
            List<Integer> fitting = IntStream.range(0, all.size()).filter(i -> Talks.suits(all.get(i), npc) && (all.get(i).equals("todos") || Talks.suits(all.get(i), other))).boxed().toList();
            key = "entre." + fitting.get(npc.getRandom().nextInt(fitting.size()));
        }
        Object[] args = known == null ? new Object[0] : new Object[] {known.getName()};
        return IntStream.range(0, Speech.LINES).<Component>mapToObj(i -> Component.translatable("pa.habla." + key + "." + i, args)).toList();
    }

    public static void say(FactionNpcEntity npc, Component line) {
        Speech.say(npc, line);
    }
}
