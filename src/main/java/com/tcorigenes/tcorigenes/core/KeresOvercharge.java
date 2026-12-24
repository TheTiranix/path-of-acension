// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Pedido de alejandr0: con la Keres cargada al maximo hay 5 segundos para soltar la tecla; si no, el super ataque sale igual, pero le saca 10000 al que la usa. */
@EventBusSubscriber(modid = "tcorigenes")
public final class KeresOvercharge {
    private static final int FULL = 200;
    private static final int GRACE = 100;
    /** Sin que lo baje ninguna armadura ni resistencia. */
    private static final float PRICE = 10000.0F;
    /** Lo que tarda en terminar de pegar el ataque: si se muriera antes, no saldria. */
    private static final int AFTER = 30;
    private static final Map<UUID, Integer> OWED = new HashMap<>();

    private KeresOvercharge() {
    }

    /** elapsed: ticks que lleva cargandola. true si se solto sola. De los dos lados, como cuando la suelta el jugador. */
    public static boolean hold(Player player, int elapsed) {
        int left = FULL + GRACE - elapsed;
        if (elapsed < FULL) {
            return false;
        }
        if (left <= 0) {
            player.releaseUsingItem();
            if (!player.level().isClientSide && !player.isCreative()) {
                OWED.put(player.getUUID(), player.tickCount + AFTER);
            }
            return true;
        }
        if (left % 20 == 0 && player instanceof ServerPlayer server) {
            server.connection.send(new ClientboundSetTitlesAnimationPacket(0, 22, 4));
            server.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("pa.keres.soltala", left / 20).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
            server.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide && !OWED.isEmpty()) {
            Integer when = OWED.get(event.player.getUUID());
            if (when != null && event.player.tickCount >= when) {
                OWED.remove(event.player.getUUID());
                event.player.invulnerableTime = 0;
                event.player.hurt(event.player.damageSources().genericKill(), PRICE);
            }
        }
    }
}
