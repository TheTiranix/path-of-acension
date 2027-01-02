// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.gui.CompendiumPages;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/** Abre el compendio de nombres arcanos con lo que tiene escrito. */
public class CompendiumPacket {
    private final ListTag names;

    public CompendiumPacket(ListTag names) {
        this.names = names;
    }

    public CompendiumPacket(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        this.names = tag == null ? new ListTag() : tag.getList("N", Tag.TAG_COMPOUND);
    }

    public void toBytes(FriendlyByteBuf buf) {
        CompoundTag tag = new CompoundTag();
        tag.put("N", this.names);
        buf.writeNbt(tag);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CompendiumPages.open(this.names)));
        context.setPacketHandled(true);
        return true;
    }
}
