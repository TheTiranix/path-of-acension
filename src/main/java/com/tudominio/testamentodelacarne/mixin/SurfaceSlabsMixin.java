// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.world.SurfaceSlabs;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con todo ya puesto en un pedazo de mundo, sea de la dimension que sea, las losas suavizan los escalones. */
@Mixin(ChunkGenerator.class)
public abstract class SurfaceSlabsMixin {
    @Inject(method = "m_213609_", at = @At("TAIL"), remap = false) // applyBiomeDecoration
    private void tcorigenes$slabs(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        SurfaceSlabs.smooth(level, chunk);
    }
}
