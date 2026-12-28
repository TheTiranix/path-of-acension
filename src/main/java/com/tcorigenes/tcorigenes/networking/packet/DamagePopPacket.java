// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.DamagePops;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: a esa entidad le entro ese daño. kind: que dibujo lleva (el orden de client.DamagePops.Kind). */
public record DamagePopPacket(int entity, int kind, float amount, boolean critical) {
    public DamagePopPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readByte(), buf.readFloat(), buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(entity);
        buf.writeByte(kind);
        buf.writeFloat(amount);
        buf.writeBoolean(critical);
    }

    public void handle(Supplier<Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DamagePops.add(entity, kind, amount, critical));
        supplier.get().setPacketHandled(true);
    }
}
