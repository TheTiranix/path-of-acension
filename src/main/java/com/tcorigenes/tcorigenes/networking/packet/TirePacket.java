// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.Effort;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Le pego a alguien: cansa. La estamina de ParCool la lleva el cliente. */
public record TirePacket() {
    public TirePacket(FriendlyByteBuf buf) {
        this();
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> Effort::hit);
        supplier.get().setPacketHandled(true);
    }
}
