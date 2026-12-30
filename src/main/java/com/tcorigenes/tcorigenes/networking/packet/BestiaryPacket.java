// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.ClientBestiary;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Los mobs que conoce el jugador (knowledge.Bestiary). reset: es la lista entera; si no, lo que se suma. */
public record BestiaryPacket(boolean reset, List<EntityType<?>> known) {
    public BestiaryPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readList(in -> BuiltInRegistries.ENTITY_TYPE.byId(in.readVarInt())));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.reset);
        buf.writeCollection(this.known, (out, type) -> out.writeVarInt(BuiltInRegistries.ENTITY_TYPE.getId(type)));
    }

    public void handle(Supplier<Context> supplier) {
        supplier.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBestiary.receive(this.reset, this.known)));
        supplier.get().setPacketHandled(true);
    }
}
