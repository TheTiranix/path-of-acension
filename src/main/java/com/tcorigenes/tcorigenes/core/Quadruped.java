// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.core.capability.event.EnderWarriorSize;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.QuadrupedPacket;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La rata humana en cuatro patas (el boton del inventario): cambia como se la ve y cuanto ocupa, nunca lo rapido que va. Como se mueve lo arma client.RatPose. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Quadruped {
    private static final String KEY = "pa_cuadrupedo";
    public static final EntityDimensions SIZE = EntityDimensions.scalable(0.5F, 0.56F);
    public static final float EYES = 0.46F;
    /** En el cliente: los que andan asi, segun el servidor. */
    private static final Set<UUID> SEEN = new HashSet<>();

    private Quadruped() {
    }

    private static boolean isOn(Player player) {
        return player.level().isClientSide() ? SEEN.contains(player.getUUID()) : player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }

    /** Lo eligio y es una rata. */
    public static boolean is(Player player) {
        return isOn(player) && EnderWarriorSize.raceOf(player) == Race.RATA;
    }

    /** Esta apoyada en las cuatro: nadando, trepada a algo o planeando va como siempre. */
    public static boolean walks(Player player, Pose pose) {
        return (pose == Pose.STANDING || pose == Pose.CROUCHING) && is(player);
    }

    /** En el cliente, lo que mando el servidor. */
    public static void see(Player player, UUID id, boolean on) {
        if (on ? SEEN.add(id) : SEEN.remove(id)) {
            Player other = player.level().getPlayerByUUID(id);
            if (other != null) {
                other.refreshDimensions();
            }
        }
    }

    public static void toggle(ServerPlayer player) {
        if (EnderWarriorSize.raceOf(player) != Race.RATA) {
            return;
        }
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putBoolean(KEY, !isOn(player));
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        player.refreshDimensions();
        tell(player);
    }

    private static void tell(ServerPlayer about) {
        about.server.getPlayerList().getPlayers().forEach(to -> Networking.sendToPlayer(to, new QuadrupedPacket(about.getUUID(), isOn(about))));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player);
            player.server.getPlayerList().getPlayers().forEach(other -> Networking.sendToPlayer(player, new QuadrupedPacket(other.getUUID(), isOn(other))));
        }
    }
}
