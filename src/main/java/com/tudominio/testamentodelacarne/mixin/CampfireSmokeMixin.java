// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El humo de una fogata son unas treinta particulas que chocan contra los bloques en cada tick, y en una ciudad hay una fogata por chimenea: sale solo si se
 * puede llegar a ver, cerca si la fogata esta bajo techo.
 */
@Mixin(CampfireBlockEntity.class)
public abstract class CampfireSmokeMixin {
    private static final double INDOORS = 12.0;
    private static final double OUTDOORS = 48.0;

    @Inject(method = "m_155318_", at = @At("HEAD"), cancellable = true, remap = false, require = 0) // particleTick
    private static void testamentodelacarne$smoke(Level level, BlockPos pos, BlockState state, CampfireBlockEntity fire, CallbackInfo ci) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double reach = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1 ? INDOORS : OUTDOORS;
        if (pos.distToCenterSqr(eye) > reach * reach) {
            ci.cancel();
        }
    }
}
