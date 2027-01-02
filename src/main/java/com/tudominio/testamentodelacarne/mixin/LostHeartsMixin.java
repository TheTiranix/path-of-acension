// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Con la opcion apagada, los corazones (los del juego o los de otro mod) que salen del cuerpo del jugador al perder vida no se dibujan. */
@Mixin(ParticleEngine.class)
public abstract class LostHeartsMixin {
    private static final double BODY = 2.5;

    @Inject(method = "m_107370_", at = @At("HEAD"), cancellable = true, remap = false)
    private void tcorigenes$hide(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable<Particle> cir) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.hurtTime <= 0 || HudConfig.LOST_HEARTS.get() || player.getBoundingBox().getCenter().distanceToSqr(x, y, z) > BODY * BODY) {
            return;
        }
        if (options.getType() == ParticleTypes.DAMAGE_INDICATOR || ForgeRegistries.PARTICLE_TYPES.getKey(options.getType()).getPath().contains("heart")) {
            cir.setReturnValue(null);
        }
    }
}
