// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: abre la charla con un habitante o, si ya esta abierta, muestra lo que contesto. crime es -1 si no le conoce ninguno. */
public record TalkPacket(int npc, int bond, int reputation, int personality, int crime, boolean follows, boolean waiting, int friendAt, Component line) {
    public TalkPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readComponent());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(npc);
        buf.writeVarInt(bond);
        buf.writeVarInt(reputation);
        buf.writeVarInt(personality);
        buf.writeVarInt(crime);
        buf.writeBoolean(follows);
        buf.writeBoolean(waiting);
        buf.writeVarInt(friendAt);
        buf.writeComponent(line);
    }

    public boolean handle(Supplier<Context> supplier) {
        supplier.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.tcorigenes.tcorigenes.client.gui.TalkScreen.show(this)));
        return true;
    }
}
