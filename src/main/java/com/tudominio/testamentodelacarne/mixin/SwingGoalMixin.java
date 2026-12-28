// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.HitTiming;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marca el golpe del ataque comun, para que entre al terminar el movimiento (ver HitTiming). */
@Mixin(MeleeAttackGoal.class)
public abstract class SwingGoalMixin {
    private static final String HIT = "Lnet/minecraft/world/entity/PathfinderMob;m_7327_(Lnet/minecraft/world/entity/Entity;)Z"; // doHurtTarget
    @Shadow(remap = false)
    @Final
    protected PathfinderMob f_25540_; // mob

    @Shadow(remap = false)
    protected abstract double m_6639_(LivingEntity target); // getAttackReachSqr

    @Inject(method = "m_6739_", at = @At(value = "INVOKE", target = HIT, remap = false), remap = false) // checkAndPerformAttack
    private void tcorigenes$before(LivingEntity target, double distance, CallbackInfo ci) {
        HitTiming.begin(f_25540_, target, m_6639_(target));
    }

    @Inject(method = "m_6739_", at = @At(value = "INVOKE", target = HIT, shift = At.Shift.AFTER, remap = false), remap = false)
    private void tcorigenes$after(LivingEntity target, double distance, CallbackInfo ci) {
        HitTiming.end();
    }
}
