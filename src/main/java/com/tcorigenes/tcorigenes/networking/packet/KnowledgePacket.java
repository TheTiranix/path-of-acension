// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.ClientKnowledge;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Lo que el jugador sabe hacer y lo que ya tuvo en la mano. reset: es la lista entera; si no, lo que se suma. */
public record KnowledgePacket(boolean reset, List<Item> learned, List<Item> seen) {
    public KnowledgePacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), read(buf), read(buf));
    }

    private static List<Item> read(FriendlyByteBuf buf) {
        return buf.readList(in -> Item.byId(in.readVarInt()));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(reset);
        buf.writeCollection(learned, (out, item) -> out.writeVarInt(Item.getId(item)));
        buf.writeCollection(seen, (out, item) -> out.writeVarInt(Item.getId(item)));
    }

    public void handle(Supplier<Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientKnowledge.receive(reset, learned, seen));
        supplier.get().setPacketHandled(true);
    }
}
