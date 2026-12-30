// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.Deflect;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** El jugador apreto el ataque: capaz que desvia algo (core.Deflect). */
public record SwingPacket() {
    public SwingPacket(FriendlyByteBuf buf) {
        this();
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player != null) {
            Deflect.swing(player);
        }
        supplier.get().setPacketHandled(true);
    }
}
