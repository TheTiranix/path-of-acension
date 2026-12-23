// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Dialogue;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: que contesto en ese paso de la charla, o choice -1 si la cerro. Dialogue valida la distancia y todo lo demas. */
public record TalkActionPacket(int npc, int turn, int choice) {
    public TalkActionPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(npc);
        buf.writeVarInt(turn);
        buf.writeVarInt(choice);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.level().getEntity(npc) instanceof FactionNpcEntity other) {
                Dialogue.answer(player, other, turn, choice);
            }
        });
        return true;
    }
}
