// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.MeatChunks;
import com.tcorigenes.tcorigenes.item.MeatChunkItem;
import com.tcorigenes.tcorigenes.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** El trozo de carne se ve segun el tamaño de su animal: cinco modelos para todos (models/item/meat_chunk.json). */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MeatChunkModels {
    private MeatChunkModels() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.MEAT_CHUNK.get(), ResourceLocation.fromNamespaceAndPath("tcorigenes", "size"),
                (stack, level, holder, seed) -> MeatChunks.size(MeatChunkItem.mob(stack)) / 4.0F));
    }
}
