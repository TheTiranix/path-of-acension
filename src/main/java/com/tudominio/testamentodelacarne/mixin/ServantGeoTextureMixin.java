// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.ServantLook;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lo mismo que ServantTextureMixin, para los modelos de GeckoLib. */
@Mixin(targets = "software.bernie.geckolib.renderer.GeoEntityRenderer", remap = false)
public abstract class ServantGeoTextureMixin {
    @Inject(method = "m_5478_", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$inverted(Entity entity, CallbackInfoReturnable<ResourceLocation> cir) {
        cir.setReturnValue(ServantLook.skin(entity, cir.getReturnValue()));
    }
}
