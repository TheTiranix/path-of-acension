// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.client.BedScene;
import com.tcorigenes.tcorigenes.client.ClientRaceData;
import com.tcorigenes.tcorigenes.client.ClientRacialState;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

/**
 * Entity Model Features, con los paquetes de animaciones del jugador, mueve el modelo despues que nosotros: rezar, encorvarse, tironear y acostarse no se veian. Para esos casos se le pide que no
 * lo toque. Por reflexion: el mod es opcional.
 */
public final class EmfCompat {
    private EmfCompat() {
    }

    public static void register() {
        if (!ModList.get().isLoaded("entity_model_features")) {
            return;
        }
        Function<Object, Boolean> ours = EmfCompat::isOurs;
        try {
            Class<?> api = Class.forName("traben.entity_model_features.EMFAnimationApi");
            api.getMethod("registerPauseCondition", Function.class).invoke(null, ours);
            api.getMethod("registerVanillaModelCondition", Function.class).invoke(null, ours);
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("[tcorigenes] Esta version de Entity Model Features no deja pausar sus animaciones: rezar y la rata encorvada pueden no verse", e);
        }
    }

    private static boolean isOurs(Object entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        int id = player.getId();
        return ClientRaceData.get(player.getUUID()) == Race.RATA || ClientRacialState.isPraying(id) || ClientRacialState.isPulling(id) || ClientRacialState.heldBlock(id) != null || BedScene.isPosing(player);
    }
}
