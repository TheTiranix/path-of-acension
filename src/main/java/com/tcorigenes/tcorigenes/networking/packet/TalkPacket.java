// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.client.gui.TalkScreen;
import com.tcorigenes.tcorigenes.faction.social.Dialogue;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

/**
 * Servidor -> cliente: lo que dice un habitante y lo que se le puede contestar. turn numera cada paso de la charla: una respuesta a un paso viejo no
 * vale. crime es -1 si no le conoce ninguno.
 */
public record TalkPacket(int npc, int turn, int bond, int reputation, int personality, int mood, int crime, int friendAt, Component line, List<Option> options) {
    public record Option(Dialogue.Kind kind, Component text, boolean enabled) {
    }

    public TalkPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readComponent(),
                buf.readList(b -> new Option(b.readEnum(Dialogue.Kind.class), b.readComponent(), b.readBoolean())));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(npc);
        buf.writeVarInt(turn);
        buf.writeVarInt(bond);
        buf.writeVarInt(reputation);
        buf.writeVarInt(personality);
        buf.writeVarInt(mood);
        buf.writeVarInt(crime);
        buf.writeVarInt(friendAt);
        buf.writeComponent(line);
        buf.writeCollection(options, (b, option) -> {
            b.writeEnum(option.kind);
            b.writeComponent(option.text);
            b.writeBoolean(option.enabled);
        });
    }

    public boolean handle(Supplier<Context> supplier) {
        supplier.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TalkScreen.show(this)));
        return true;
    }
}
