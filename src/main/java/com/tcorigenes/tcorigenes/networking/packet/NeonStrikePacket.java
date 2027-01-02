// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.realm.NeonMining;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent.Context;

/** Un clic en el neon cargado, y en que lugar del bloque. */
public record NeonStrikePacket(BlockPos pos, Vec3 at) {
    public NeonStrikePacket(FriendlyByteBuf buf) {
        this(buf.readBlockPos(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos).writeDouble(at.x).writeDouble(at.y).writeDouble(at.z);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                NeonMining.strike(context.getSender(), pos, at);
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
