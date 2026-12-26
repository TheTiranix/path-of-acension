// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.Drowsy;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: en que etapa de la falta de sueño esta el jugador (ver core.SleepDebt). */
public class SleepDebtPacket {
    private final int stage;

    public SleepDebtPacket(int stage) {
        this.stage = stage;
    }

    public SleepDebtPacket(FriendlyByteBuf buf) {
        this.stage = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stage);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Drowsy.setStage(this.stage)));
        context.setPacketHandled(true);
        return true;
    }
}
