// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.BedScene;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: ese jugador se acuesta o se levanta (ver core/Bedtime y client/BedScene). thought: lo que dice en voz alta al despertar, o -1. */
public record BedPacket(int player, Act act, BlockPos bed, Direction head, int thought) {
    public enum Act {
        LIE_DOWN, WAKE_UP, GET_UP, CANCEL,
        /** Solo para el que duerme: ya puede mirar sus habilidades. */
        SKILLS
    }

    public BedPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readEnum(Act.class), buf.readBlockPos(), buf.readEnum(Direction.class), buf.readVarInt() - 1);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(player);
        buf.writeEnum(act);
        buf.writeBlockPos(bed);
        buf.writeEnum(head);
        buf.writeVarInt(thought + 1);
    }

    public void handle(Supplier<Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BedScene.receive(this));
        supplier.get().setPacketHandled(true);
    }
}
