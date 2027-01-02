// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.AirSlashEntity;
import com.tcorigenes.tcorigenes.core.Deflect;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** El jugador dio un golpe: capaz que desvia algo (core.Deflect) y, si su arma o su raza hacen daño de aire, sale un corte (core.AirSlashEntity). charged: con el arma cargada. */
public record SwingPacket(boolean charged) {
    public SwingPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(charged);
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player != null) {
            Deflect.swing(player);
            if (charged) {
                AirSlashEntity.swing(player);
            }
        }
        supplier.get().setPacketHandled(true);
    }
}
