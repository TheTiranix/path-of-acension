// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.weapon.AutomataMachineArmor;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El Autómata mina, tala y cava un 25% mas rapido, y un 30% mas todavia con la Meka-Tool (no hay atributo de velocidad de mineria en 1.20.1: se
 *  multiplica directo la velocidad calculada, junto con la herramienta/Prisa/etc). */
@EventBusSubscriber(modid = "tcorigenes")
public final class AutomataDigSpeed {
    private static final float MULTIPLIER = 1.25F, MEKA_TOOL = 1.30F;

    private AutomataDigSpeed() {
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Race race = event.getEntity().getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY)
                .map(info -> info.getRace()).orElse(Race.HUMANO);
        if (race == Race.AUTOMATA) {
            event.setNewSpeed(event.getNewSpeed() * MULTIPLIER * (AutomataMachineArmor.isHolding(event.getEntity(), "mekanism:meka_tool") ? MEKA_TOOL : 1.0F));
        }
    }
}
