// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.faction.social.Taming;
import com.tcorigenes.tcorigenes.client.gui.SkillCheckScreen;
import com.tcorigenes.tcorigenes.faction.social.Alarm;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent.Context;

/** La alarma por sonar. Hacia el cliente: que tan firme tiene el pulso y cuantas veces hay que acertar (abre SkillCheckScreen). Hacia el servidor: 1 si la freno, 0 si no. */
public class SkillCheckPacket {
    private final float value;
    private final int rounds;
    /** Es un animal, y no una alarma. */
    private final boolean animal;

    public SkillCheckPacket(float value, int rounds, boolean animal) {
        this.value = value;
        this.rounds = rounds;
        this.animal = animal;
    }

    public SkillCheckPacket(FriendlyByteBuf buf) {
        value = buf.readFloat();
        rounds = buf.readVarInt();
        animal = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(value);
        buf.writeVarInt(rounds);
        buf.writeBoolean(animal);
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
            context.enqueueWork(() -> {
                if (context.getSender() != null && !Taming.answer(context.getSender(), value > 0.0F)) {
                    Alarm.answer(context.getSender(), value > 0.0F);
                }
            });
        } else {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SkillCheckScreen.open(value, rounds, animal)));
        }
        return true;
    }
}
