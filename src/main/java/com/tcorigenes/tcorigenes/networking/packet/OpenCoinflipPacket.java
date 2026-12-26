// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.gui.CoinflipScreen;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Servidor -> cliente: abre la pantalla de cara o cruz al abrir un cofre de botin. */
public class OpenCoinflipPacket {
    /** No es por un cofre sino por un soporte de armadura. */
    private final boolean stand;

    public OpenCoinflipPacket(boolean stand) {
        this.stand = stand;
    }

    public OpenCoinflipPacket(FriendlyByteBuf buf) {
        this.stand = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.stand);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                Minecraft.getInstance().setScreen(new CoinflipScreen(this.stand))));
        return true;
    }
}
