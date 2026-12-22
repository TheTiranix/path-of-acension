// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Bonds;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: boton apretado en la charla con un habitante. Bonds valida la distancia y todo lo demas. */
public record TalkActionPacket(int npc, Bonds.Action action) {
    public TalkActionPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readEnum(Bonds.Action.class));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(npc);
        buf.writeEnum(action);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.level().getEntity(npc) instanceof FactionNpcEntity other) {
                Bonds.act(player, other, action);
            }
        });
        return true;
    }
}
