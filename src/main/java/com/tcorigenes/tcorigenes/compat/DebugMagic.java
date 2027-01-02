// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** /debug magic: hechizos gratis y sin espera, hasta que se apague o se salga del mundo. */
@EventBusSubscriber(modid = "tcorigenes")
public final class DebugMagic {
    private static final Set<UUID> ON = new HashSet<>();

    private DebugMagic() {
    }

    public static boolean isOn(Player player) {
        return ON.contains(player.getUUID());
    }

    /** Como quedo. */
    public static boolean toggle(ServerPlayer player) {
        return ON.remove(player.getUUID()) ? false : ON.add(player.getUUID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && isOn(player) && ModList.get().isLoaded("irons_spellbooks")) {
            Irons.refresh(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ON.remove(event.getEntity().getUUID());
    }

    /** Aparte: sin Iron's Spellbooks estas clases no se pueden cargar. */
    private static final class Irons {
        static void refresh(ServerPlayer player) {
            MagicData magic = MagicData.getPlayerMagicData(player);
            if (!magic.getPlayerCooldowns().getSpellCooldowns().isEmpty()) {
                magic.getPlayerCooldowns().clearCooldowns();
                magic.getPlayerCooldowns().syncToPlayer(player);
            }
        }
    }
}
