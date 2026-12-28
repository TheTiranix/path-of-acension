// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.StealthEye;
import com.tcorigenes.tcorigenes.core.Watchers.State;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cuanto lo estan viendo, para el ojo del sigilo. */
public record WatchedPacket(State state, int seen, int who) {
    public WatchedPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(State.class), buf.readByte(), buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(state);
        buf.writeByte(seen);
        buf.writeVarInt(who);
    }

    public void handle(Supplier<Context> supplier) {
        supplier.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StealthEye.receive(this)));
        supplier.get().setPacketHandled(true);
    }
}
