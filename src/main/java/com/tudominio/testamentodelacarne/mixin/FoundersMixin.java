// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.kingdom.Founders;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las cuatro ciudades que rodean el comienzo del mundo no salen de ninguna grilla: se agregan aca (ver Founders). */
@Mixin(ChunkGenerator.class)
public abstract class FoundersMixin {
    @Inject(method = "m_255037_", at = @At("TAIL"), remap = false) // createStructures
    private void testamentodelacarne$found(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates, CallbackInfo ci) {
        Founders.place((ChunkGenerator) (Object) this, access, structures, chunk);
    }
}
