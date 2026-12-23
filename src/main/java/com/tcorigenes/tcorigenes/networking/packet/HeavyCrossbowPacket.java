// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: el que tiene agarrada una ballesta pesada aprieta el gatillo. */
public record HeavyCrossbowPacket(BlockPos pos) {
    public HeavyCrossbowPacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
    }

    public boolean handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        supplier.get().enqueueWork(() -> {
            if (player != null && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof HeavyCrossbowBlockEntity crossbow) {
                crossbow.fire(player);
            }
        });
        return true;
    }
}
