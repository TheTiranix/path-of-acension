// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TirePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Cada golpe cuerpo a cuerpo que acierta cansa (client.Effort); un barrido cuenta como uno. */
@EventBusSubscriber(modid = "tcorigenes")
public final class HitEffort {
    private static final String LAST = "tc_last_effort";
    private static final int SAME = 3;

    private HitEffort() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isCreative() && Math.abs(player.tickCount - player.getPersistentData().getInt(LAST)) >= SAME) {
            player.getPersistentData().putInt(LAST, player.tickCount);
            Networking.sendToPlayer(player, new TirePacket());
        }
    }
}
