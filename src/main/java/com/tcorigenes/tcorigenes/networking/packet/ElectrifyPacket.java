// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.AutomataBattery;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** El Autómata apreto la F mirando agua. */
public record ElectrifyPacket(BlockPos at) {
    public ElectrifyPacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.at);
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player != null && player.level().isLoaded(this.at)) {
            AutomataBattery.touchWater(player, this.at);
        }
        supplier.get().setPacketHandled(true);
    }
}
