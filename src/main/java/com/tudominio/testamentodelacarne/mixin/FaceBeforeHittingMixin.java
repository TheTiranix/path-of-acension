// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.FacingAttacks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ningun enemigo pega sin mirar: si el blanco no esta adelante, primero se da vuelta. */
@Mixin(MeleeAttackGoal.class)
public abstract class FaceBeforeHittingMixin {
    @Shadow(remap = false)
    @Final
    protected PathfinderMob f_25540_; // mob

    @Inject(method = "m_6739_", at = @At("HEAD"), cancellable = true, remap = false) // checkAndPerformAttack
    private void tcorigenes$face(LivingEntity target, double distance, CallbackInfo ci) {
        if (!FacingAttacks.faces(f_25540_, target)) {
            FacingAttacks.turn(f_25540_, target);
            ci.cancel();
        }
    }
}
