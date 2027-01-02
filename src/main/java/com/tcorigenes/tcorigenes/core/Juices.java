// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** Los jugos de Tough As Nails, ademas de la sed, llenan un muslito. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Juices {
    private Juices() {
    }

    public static boolean isJuice(ItemStack stack) {
        ResourceLocation id = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("toughasnails") && id.getPath().endsWith("_juice");
    }

    @SubscribeEvent
    public static void onDrunk(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && isJuice(event.getItem())) {
            player.getFoodData().eat(2, 0.3F);
        }
    }
}
