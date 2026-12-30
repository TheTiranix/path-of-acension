// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.Bedtime;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: abrio el arbol acostado y la noche lo espera, o ya cerro todo y que siga. */
public record BedMenusPacket(boolean open) {
    public BedMenusPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.open);
    }

    public void handle(Supplier<Context> supplier) {
        Bedtime.menus(supplier.get().getSender(), this.open);
        supplier.get().setPacketHandled(true);
    }
}
