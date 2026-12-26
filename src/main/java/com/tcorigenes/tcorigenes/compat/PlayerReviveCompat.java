// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.tcorigenes.tcorigenes.attributes.RaceAttributeManager;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import com.tcorigenes.tcorigenes.playerclass.ClassAttributeManager;
import com.tcorigenes.tcorigenes.playerclass.capability.PlayerClassProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * El mod PlayerRevive cancela la muerte normal del jugador y lo deja "desangrandose" en vez de
 * matarlo (solo muere de verdad si se desangra del todo o se rinde). Eso significa que
 * PlayerRespawnEvent (donde reaplicamos los bonos de raza/clase, ver ModEvents.onPlayerRespawn)
 * nunca se dispara cuando te reviven, y por eso los bonos de raza/clase parecian "perderse" al
 * morir: el jugador seguia vivo con la MISMA entidad pero sin sus AttributeModifier reaplicados.
 * PlayerRevive expone su propio evento (PlayerRevivedEvent) para este caso exacto.
 * Esta clase se registra solo si PlayerRevive esta instalado, para no romper si algun dia se
 * saca del modpack (la clase interna Handler, que sí referencia sus clases, no se carga si el
 * check de abajo da false).
 */
public final class PlayerReviveCompat {
    private PlayerReviveCompat() {
    }

    public static void register() {
        if (ModList.get().isLoaded("playerrevive")) {
            MinecraftForge.EVENT_BUS.register(Handler.class);
        }
    }

    private static final class Handler {
        private Handler() {
        }

        @SubscribeEvent
        public static void onPlayerRevived(team.creative.playerrevive.api.event.PlayerRevivedEvent event) {
            Player player = event.getEntity();
            player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY)
                    .ifPresent(raceInfo -> RaceAttributeManager.updateAttributes(player, raceInfo.getRace()));
            player.getCapability(PlayerClassProvider.PLAYER_CLASS_CAPABILITY)
                    .ifPresent(classInfo -> ClassAttributeManager.updateAttributes(player, classInfo.getPlayerClass()));
            if (player.getPersistentData().getBoolean("malnacido_purificado")) {
            }
            if (player instanceof ServerPlayer serverPlayer) {
                FavorManager.syncToClient(serverPlayer);
            }
        }
    }
}
