// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import net.minecraft.world.item.ItemStack;
import com.tcorigenes.tcorigenes.item.TomeItem;
import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent.Context;

/** Llego a la ultima hoja del tomo que tiene en la mano. */
public record TomeReadPacket(boolean offhand) {
    public TomeReadPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(offhand);
    }

    public void handle(Supplier<Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        ItemStack held = player == null ? ItemStack.EMPTY : player.getItemInHand(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (held.getItem() instanceof TomeItem tome) {
            Knowledge.readTome(player, tome.id(held), held.getHoverName());
        }
        supplier.get().setPacketHandled(true);
    }
}
