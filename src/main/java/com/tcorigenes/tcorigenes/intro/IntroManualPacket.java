// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.intro;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

/** Cliente -> servidor: raza y clase elegidas a mano desde la introduccion, sin contestar las preguntas. */
public class IntroManualPacket {
    private final Race race;
    private final PlayerClass playerClass;

    public IntroManualPacket(Race race, PlayerClass playerClass) {
        this.race = race;
        this.playerClass = playerClass;
    }

    public IntroManualPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(Race.class), buf.readEnum(PlayerClass.class));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(this.race);
        buf.writeEnum(this.playerClass);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && IntroContent.allowed(this.race, this.playerClass)) {
                IntroManager.finish(player, new IntroContent.Result(this.race, this.playerClass));
            }
        });
        return true;
    }
}
