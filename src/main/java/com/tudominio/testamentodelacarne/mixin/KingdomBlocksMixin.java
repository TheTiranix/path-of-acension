// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Por aca pasa todo bloque que se rompe, sea por un jugador, una explosion, un dragon o el fuego: no hay un evento que los junte a todos. */
@Mixin(LevelChunk.class)
public abstract class KingdomBlocksMixin {
    @Inject(method = "m_6978_", at = @At("RETURN"), remap = false) // setBlockState
    private void testamentodelacarne$broken(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue() != null) {
            Repairs.changed(((LevelChunk) (Object) this).getLevel(), pos, cir.getReturnValue(), state);
        }
    }
}
