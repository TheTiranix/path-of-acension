// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.SpellFactors;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Por cuanto se multiplica un hechizo de cada escuela (ver core.SpellMath). */
public record SpellMathPacket(float[] factors) {
    public SpellMathPacket(FriendlyByteBuf buf) {
        this(new float[buf.readVarInt()]);
        for (int i = 0; i < factors.length; i++) {
            factors[i] = buf.readFloat();
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(factors.length);
        for (float factor : factors) {
            buf.writeFloat(factor);
        }
    }

    public void handle(Supplier<Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpellFactors.set(factors));
        supplier.get().setPacketHandled(true);
    }
}
