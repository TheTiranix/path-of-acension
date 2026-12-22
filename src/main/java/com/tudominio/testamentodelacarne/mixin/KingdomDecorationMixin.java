// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.faction.kingdom.LateDecorator;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las ciudades de los reinos se arman cuando el chunk ya tiene todo su decorado, para que nada las pise. */
@Mixin(ChunkGenerator.class)
public abstract class KingdomDecorationMixin implements LateDecorator {
    @Inject(method = "m_213609_", at = @At("TAIL"), remap = false) // applyBiomeDecoration
    private void testamentodelacarne$kingdoms(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        KingdomPiece.decorated(level, chunk.getPos(), structures);
    }
}
