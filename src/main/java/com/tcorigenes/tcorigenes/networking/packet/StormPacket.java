// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

/** La tormenta de arena que pidio alguien con /weather sandstorm. */
public record StormPacket(long time, int length, float power) {
    public StormPacket(FriendlyByteBuf buf) {
        this(buf.readVarLong(), buf.readVarInt(), buf.readFloat());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarLong(time);
        buf.writeVarInt(length);
        buf.writeFloat(power);
    }

    public void handle(Supplier<Context> supplier) {
        AshenWeather.order(time, length, power);
        supplier.get().setPacketHandled(true);
    }
}
