// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.BedScene;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al acostarse y al levantarse la camara esta donde estan los ojos, no donde el servidor cree que esta parado (ver BedScene). */
@Mixin(Camera.class)
public abstract class BedCameraMixin {
    @Shadow(remap = false)
    protected abstract void m_90581_(Vec3 position); // setPosition

    @Inject(method = "m_90575_", at = @At("TAIL"), remap = false) // setup
    private void tcorigenes$bed(BlockGetter level, Entity viewer, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        Vec3 eye = detached ? null : BedScene.eye(viewer, partialTick);
        if (eye != null) {
            m_90581_(eye);
        }
    }
}
