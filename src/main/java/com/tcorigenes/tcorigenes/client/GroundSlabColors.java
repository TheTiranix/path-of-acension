// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.world.SurfaceSlabs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** La losa se pinta como el bloque entero. Se le pregunta a el y no al bioma: otros mods (el pasto mas verde de Quark) le cambian el color solo al bloque. */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GroundSlabColors {
    private GroundSlabColors() {
    }

    @SubscribeEvent
    public static void blocks(RegisterColorHandlersEvent.Block event) {
        SurfaceSlabs.BLOCKS.forEach((base, slab) -> {
            BlockState whole = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(base)).defaultBlockState();
            event.register((state, level, pos, tint) -> event.getBlockColors().getColor(whole, level, pos, tint), slab.get());
        });
    }

    @SubscribeEvent
    public static void items(RegisterColorHandlersEvent.Item event) {
        SurfaceSlabs.BLOCKS.forEach((base, slab) -> {
            ItemStack whole = new ItemStack(ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(base)));
            event.register((stack, tint) -> event.getItemColors().getColor(whole, tint), slab.get());
        });
    }
}
