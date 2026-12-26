// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking.packet;

import com.tcorigenes.tcorigenes.core.KeresShadowControl;
import com.tcorigenes.tcorigenes.core.Tr;
import com.tudominio.elementaldamage.event.ElementalDamageEvents;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.registries.ForgeRegistries;

/** Cliente -> servidor: activar o desactivar las lanzas negras aereas de la Keres (ver KeresShadowControl). */
public class ToggleKeresShadowsPacket {
    private final boolean enabled;

    public ToggleKeresShadowsPacket(boolean enabled) {
        this.enabled = enabled;
    }

    public ToggleKeresShadowsPacket(FriendlyByteBuf buf) {
        this.enabled = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.enabled);
    }

    /** Solo se puede usar con la Keres en alguna de las manos. */
    public static boolean holdsKeres(Player player) {
        var keres = ResourceLocation.fromNamespaceAndPath("celestisynth", "keres");
        return keres.equals(ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem()))
                || keres.equals(ForgeRegistries.ITEMS.getKey(player.getOffhandItem().getItem()));
    }

    public boolean handle(Supplier<Context> supplier) {
        Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && !holdsKeres(player)) {
                // sin la Keres en la mano, la misma tecla prende o apaga el rayo que cae al golpear (proc de Aire)
                boolean on = ElementalDamageEvents.toggleLightning(player);
                player.displayClientMessage(Component.literal(Tr.s(
                        on ? "Rayo al golpear: activado" : "Rayo al golpear: desactivado")), true);
            } else if (player != null) {
                // el servidor alterna su propio estado (asi nunca quedan desfasados cliente y servidor) y avisa cual quedo
                boolean now = !KeresShadowControl.enabled(player);
                KeresShadowControl.set(player, now);
                player.displayClientMessage(Component.translatable(now ? "pa.m.keres_on" : "pa.m.keres_off"), true);
            }
        });
        return true;
    }
}
