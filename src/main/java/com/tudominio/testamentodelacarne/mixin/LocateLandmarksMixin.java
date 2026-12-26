// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.datafixers.util.Pair;
import com.tcorigenes.tcorigenes.realm.Landmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** /locate tambien encuentra las obras que no pasan por las estructuras del juego. */
@Mixin(ChunkGenerator.class)
public abstract class LocateLandmarksMixin {
    @Inject(method = "m_223037_", at = @At("HEAD"), cancellable = true, remap = false) // findNearestMapStructure
    private void tcorigenes$landmarks(ServerLevel level, HolderSet<Structure> wanted, BlockPos from, int radius, boolean skipKnown, CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        Pair<BlockPos, Holder<Structure>> found = Landmarks.nearest(level, wanted, from);
        if (found != null) {
            cir.setReturnValue(found);
        }
    }
}
