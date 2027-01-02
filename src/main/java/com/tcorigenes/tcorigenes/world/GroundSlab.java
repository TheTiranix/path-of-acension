// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.world;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraftforge.registries.ForgeRegistries;

/** Media losa de un suelo: se llama como el bloque del que sale. */
public class GroundSlab extends SlabBlock {
    private final ResourceLocation whole;

    public GroundSlab(ResourceLocation whole, Properties properties) {
        super(properties);
        this.whole = whole;
    }

    @Override
    public MutableComponent getName() {
        return Component.translatable("block.tcorigenes.ground_slab", ForgeRegistries.BLOCKS.getValue(this.whole).getName());
    }
}
