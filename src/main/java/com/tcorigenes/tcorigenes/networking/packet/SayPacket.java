// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.faction.client.Bubbles;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: un habitante dice algo en voz alta. */
public record SayPacket(int npc, Component line) {
    public SayPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readComponent());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(npc);
        buf.writeComponent(line);
    }

    public boolean handle(Supplier<Context> supplier) {
        supplier.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Bubbles.show(npc, line)));
        return true;
    }
}
