// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.NpcNamePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El nombre de un habitante no se sabe hasta preguntarselo: mientras tanto es un numero, el suyo en su reino. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Introductions {
    /** Cuantos lleva numerados cada reino. */
    private static final class Count extends SavedData {
        private CompoundTag last = new CompoundTag();

        private static Count of(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(tag -> {
                Count out = new Count();
                out.last = tag.copy();
                return out;
            }, Count::new, "tcorigenes_habitantes");
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.merge(last);
            return tag;
        }
    }

    private Introductions() {
    }

    public static int nextNumber(ServerLevel level, FactionNpcEntity npc) {
        Count count = Count.of(level);
        int number = count.last.getInt(npc.getKingdom().id()) + 1;
        count.last.putInt(npc.getKingdom().id(), number);
        count.setDirty();
        return number;
    }

    /** Se lo pregunto: a partir de ahora lo conoce por el nombre. */
    static void tell(ServerPlayer player, FactionNpcEntity npc) {
        Mind.Memory memory = npc.mind().of(player.getUUID());
        if (!memory.named) {
            memory.named = true;
            Networking.sendToPlayer(player, new NpcNamePacket(npc.getId()));
        }
    }

    /** Como lo llama ese jugador. */
    static Component nameFor(ServerPlayer player, FactionNpcEntity npc) {
        return npc.mind().of(player.getUUID()).named ? npc.getName() : Component.translatable("pa.nombre.numero", Dialogue.trade(npc), npc.getNumber());
    }

    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof FactionNpcEntity npc && npc.mind().hasTold(player)) {
            Networking.sendToPlayer(player, new NpcNamePacket(npc.getId()));
        }
    }
}
