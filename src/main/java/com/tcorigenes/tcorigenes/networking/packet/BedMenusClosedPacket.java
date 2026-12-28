// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.Bedtime;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: ya cerro el guardado y las habilidades, que siga la noche. */
public record BedMenusClosedPacket() {
    public BedMenusClosedPacket(FriendlyByteBuf buf) {
        this();
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<Context> supplier) {
        Bedtime.menusClosed(supplier.get().getSender());
        supplier.get().setPacketHandled(true);
    }
}
