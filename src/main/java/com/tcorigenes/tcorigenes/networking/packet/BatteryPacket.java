// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.AutomataBattery;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: cuanta bateria le queda al Autómata, de 0 a 100. */
public record BatteryPacket(int charge) {
    public BatteryPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.charge);
    }

    public void handle(Supplier<Context> supplier) {
        AutomataBattery.show(this.charge);
        supplier.get().setPacketHandled(true);
    }
}
