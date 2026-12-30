// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.ServantLook;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** El cuerpo de un siervo de la Luna, con la textura invertida (ver ServantLook). */
@Mixin(LivingEntityRenderer.class)
public abstract class ServantTextureMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "m_7225_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;m_5478_(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/resources/ResourceLocation;"), remap = false, require = 0)
    private ResourceLocation testamentodelacarne$inverted(LivingEntityRenderer renderer, Entity entity) {
        return ServantLook.skin(entity, renderer.getTextureLocation(entity));
    }
}
