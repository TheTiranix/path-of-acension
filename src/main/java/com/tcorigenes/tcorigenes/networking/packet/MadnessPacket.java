// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.Mad;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cuan perdido esta un jugador (core.Madness): lo sienten el y los que lo ven. */
public class MadnessPacket {
    private final int player, stage;

    public MadnessPacket(int player, int stage) {
        this.player = player;
        this.stage = stage;
    }

    public MadnessPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.player);
        buf.writeVarInt(this.stage);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Mad.set(this.player, this.stage)));
        context.setPacketHandled(true);
        return true;
    }
}
