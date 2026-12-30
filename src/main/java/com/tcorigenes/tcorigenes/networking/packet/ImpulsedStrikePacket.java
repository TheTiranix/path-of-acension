// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.ImpulsedStrike;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** El jugador apreto la tecla del golpe impulsado. */
public record ImpulsedStrikePacket() {
    public ImpulsedStrikePacket(FriendlyByteBuf buf) {
        this();
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player != null && player.isAlive() && !player.isSpectator() && !ImpulsedStrike.isStriking(player) && ImpulsedStrike.isReady(player)) {
            ImpulsedStrike.start(player);
        }
        supplier.get().setPacketHandled(true);
    }
}
