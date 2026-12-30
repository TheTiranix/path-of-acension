// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import net.minecraft.world.level.storage.loot.functions.SetNbtFunction;
import com.tcorigenes.tcorigenes.item.TomeItem;
import com.tcorigenes.tcorigenes.item.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Donde aparecen los tomos: en los cofres de cualquier estructura, y mas en las ciudades, donde alguien los copia. */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class TomeLoot {
    /** Peso de cada tomo segun su nivel: los de metales raros y magia alta salen poco. */
    private static final int[] WEIGHT = {10, 8, 6, 4};

    private TomeLoot() {
    }

    @SubscribeEvent
    public static void onLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!name.getPath().startsWith("chests/")) {
            return;
        }
        String path = name.getPath();
        boolean library = path.contains("library") || path.contains("nythros");
        boolean city = name.getNamespace().equals("tcorigenes") && path.startsWith("chests/kingdom");
        if (path.contains("additional_") || city && (path.endsWith("kingdom_gem") || path.endsWith("kingdom_relic"))) {
            return; // se suman adentro de otras tablas: saldria dos veces
        }
        LootPool.Builder pool = LootPool.lootPool().name("tcorigenes:tomos").when(LootItemRandomChanceCondition.randomChance(library ? 0.1F : city ? 0.044F : 0.028F));
        for (int i = 0; i < Tomes.IDS.size(); i++) {
            Tomes.Tome tome = Tomes.get(Tomes.IDS.get(i));
            if (tome != null) {
                for (int volume = 1; volume <= Tomes.VOLUMES; volume++) {
                    pool.add(LootItem.lootTableItem(ModItems.TOMES.get(i).get()).setWeight(WEIGHT[tome.nivel()]).apply(SetNbtFunction.setTag(TomeItem.volumeTag(volume))));
                }
            }
        }
        event.getTable().addPool(pool.build());
    }
}
