// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.Mad;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.client.Drowsy;
import com.tcorigenes.tcorigenes.client.SunGlare;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La vista quemada y la de no dormir van encima del mundo y de la mano y debajo de la interfaz, en cada cuadro: Forge no tiene un evento ahi. */
@Mixin(GameRenderer.class)
public abstract class BurntSightMixin {

    @Inject(method = "m_109089_", at = @At("TAIL"), remap = false)
    private void testamentodelacarne$burntSight(float partialTick, long limit, PoseStack pose, CallbackInfo ci) {
        SunGlare.draw(partialTick);
        Drowsy.draw(partialTick);
        Mad.draw(partialTick);
    }
}
