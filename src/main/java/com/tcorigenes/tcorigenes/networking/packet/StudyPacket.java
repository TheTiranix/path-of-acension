// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Empezo o termino de analizar el objeto de esa casilla del menu abierto. */
public record StudyPacket(int slot, boolean done) {
    public StudyPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        buf.writeBoolean(done);
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player != null) {
            Knowledge.study(player, slot, done);
        }
        supplier.get().setPacketHandled(true);
    }
}
