// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.tcorigenes.tcorigenes.core.ImpulsedStrike;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.ImpulsedStrikePacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La tecla del golpe impulsado: lo marca (ver core.ImpulsedStrike), aprieta el ataque por el jugador y lo tira hacia adelante. Mantenida, repite. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ImpulseKey {
    private static final double GROUND = 0.62, AIR = 0.38, HOP = 0.10;

    private ImpulseKey() {
    }

    /** Al principio del tick: el ataque se resuelve en este mismo. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.phase != TickEvent.Phase.START || player == null || !AbilityKeyBindings.IMPULSED_STRIKE.isDown() || mc.screen != null || player.isSpectator() || player.isUsingItem()
                || player.isPassenger() || player.getAttackStrengthScale(0.0F) < 1.0F || ImpulsedStrike.isStriking(player)) {
            return;
        }
        ImpulsedStrike.start(player);
        Networking.sendToServer(new ImpulsedStrikePacket());
        KeyMapping.click(mc.options.keyAttack.getKey());
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(player.onGround() ? GROUND : AIR);
        player.push(ahead.x, player.onGround() ? HOP : 0.0, ahead.z);
    }
}
