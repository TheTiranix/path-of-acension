// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core.capability.event;

import com.tcorigenes.tcorigenes.client.ClientRaceData;
import com.tcorigenes.tcorigenes.core.Quadruped;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El Ender Warrior es 0.5 bloques mas alto de verdad (hitbox y altura de ojos), no solo el modelo.
 * En el servidor la raza sale de la capability; en el cliente, de la copia sincronizada
 * (ClientRaceData). Hay que llamar a refreshDimensions() cuando la raza cambia para que se aplique.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class EnderWarriorSize {
    private static final float EXTRA_HEIGHT = 0.5F;
    private static final float STONE_GIANT_SCALE = 1.25F;
    private static final float AUTOMATA_SCALE = 1.22F;
    /** Un bloque de alto. */
    public static final float RAT_SCALE = 0.54F;
    private static final float RAT_WIDTH = 0.525F;

    private EnderWarriorSize() {
    }

    public static Race raceOf(Player player) {
        if (player.level().isClientSide()) {
            return ClientRaceData.get(player.getUUID());
        }
        return player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).map(info -> info.getRace()).orElse(Race.HUMANO);
    }

    public static boolean isEnderWarrior(Player player) {
        return raceOf(player) == Race.ENDER_WARRIOR;
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Race race = raceOf(player);
        EntityDimensions old = event.getNewSize();
        if (race == Race.STONE_GIANT) {
            // 25% mas alto y ancho en cualquier pose.
            event.setNewSize(EntityDimensions.scalable(old.width * STONE_GIANT_SCALE, old.height * STONE_GIANT_SCALE));
            event.setNewEyeHeight(event.getNewEyeHeight() * STONE_GIANT_SCALE);
            return;
        }
        if (race == Race.RATA && Quadruped.walks(player, event.getPose())) {
            event.setNewSize(Quadruped.SIZE);
            event.setNewEyeHeight(Quadruped.EYES);
            return;
        }
        if (race == Race.RATA) {
            event.setNewSize(EntityDimensions.scalable(old.width * RAT_WIDTH, old.height * RAT_SCALE));
            event.setNewEyeHeight(event.getNewEyeHeight() * RAT_SCALE);
            return;
        }
        if (race == Race.AUTOMATA) {
            // Alto y grande, en la misma linea que el Malnacido/Gigante Rocoso.
            event.setNewSize(EntityDimensions.scalable(old.width * AUTOMATA_SCALE, old.height * AUTOMATA_SCALE));
            event.setNewEyeHeight(event.getNewEyeHeight() * AUTOMATA_SCALE);
            return;
        }
        if (race != Race.ENDER_WARRIOR) {
            return;
        }
        float extra = 0.0F;
        if (event.getPose() == Pose.STANDING) {
            extra = EXTRA_HEIGHT;
        } else if (event.getPose() == Pose.CROUCHING) {
            extra = EXTRA_HEIGHT * 0.8F;
        }
        if (extra <= 0.0F) {
            return;
        }
        event.setNewSize(EntityDimensions.scalable(old.width, old.height + extra));
        event.setNewEyeHeight(event.getNewEyeHeight() + extra * 0.9F);
    }
}
