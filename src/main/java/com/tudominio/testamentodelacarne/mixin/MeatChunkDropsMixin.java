// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.MeatChunks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Los animales sin cuerpo propio sueltan trozos enteros en vez de lo suyo, que sale al filetearlos. Lo que llevaban puesto o cargado cae igual. */
@Mixin(LivingEntity.class)
public abstract class MeatChunkDropsMixin {
    @Inject(method = "m_7625_", at = @At("HEAD"), cancellable = true, remap = false) // dropFromLootTable
    private void tcorigenes$chunks(DamageSource source, boolean byPlayer, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (MeatChunks.leaves(self)) {
            self.spawnAtLocation(MeatChunks.chunks(self.getType()));
            ci.cancel();
        }
    }
}
