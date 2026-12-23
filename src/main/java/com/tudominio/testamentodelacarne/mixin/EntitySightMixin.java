// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.Sight;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No dibuja a los que estan enteros atras de una pared (ver Sight). */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntitySightMixin {
    @Inject(method = "m_114397_", at = @At("RETURN"), cancellable = true, remap = false, require = 0) // shouldRender
    private void testamentodelacarne$hidden(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && entity instanceof LivingEntity one && !Sight.isVisible(one, new Vec3(x, y, z))) {
            cir.setReturnValue(false);
        }
    }
}
