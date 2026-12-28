// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tcorigenes.tcorigenes.core.RealStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** Pedido de alejandr0: las armas, armaduras y el libro de Celestisynth, tirados en el piso, no se pierden por fuego, lava ni explosiones. */
@EventBusSubscriber(modid = "tcorigenes")
public final class CelestisynthDrops {
    private CelestisynthDrops() {
    }

    /** Lo que se equipa: lo que no se apila y no es un bloque. */
    static boolean isGear(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        return id != null && (id.getNamespace().equals("celestisynth") || id.toString().startsWith("testamentodelacarne:divine_")) && RealStack.max(item) == 1 && !(item instanceof BlockItem);
    }

    @SubscribeEvent
    public static void onDrop(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity drop && isGear(drop.getItem().getItem())) {
            drop.setInvulnerable(true); // el vacio igual se lo lleva
        }
    }
}
