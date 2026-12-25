// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tudominio.testamentodelacarne.ModItems;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La placa runica: muy rara, solo en los cofres de las mazmorras (de cualquier mod), nunca en aldeas, barcos ni en las ciudades de los reinos. */
@EventBusSubscriber(modid = "tcorigenes")
public final class RunicPlateLoot {
    private static final float CHANCE = 0.015F;
    private static final List<String> NOT_DUNGEONS = List.of("village", "kingdom", "bonus", "shipwreck", "igloo", "camp", "house", "underwater_ruin", "buried_treasure", "outpost", "ruined_portal");

    private RunicPlateLoot() {
    }

    @SubscribeEvent
    public static void onLoad(LootTableLoadEvent event) {
        String path = event.getName().getPath();
        if (path.startsWith("chests/") && NOT_DUNGEONS.stream().noneMatch(path::contains)) {
            event.getTable().addPool(LootPool.lootPool().name("tcorigenes_runic_plate").when(LootItemRandomChanceCondition.randomChance(CHANCE))
                    .add(LootItem.lootTableItem(ModItems.RUNIC_PLATE.get())).build());
        }
    }
}
