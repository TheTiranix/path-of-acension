// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.HitTiming;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lo mismo que SwingGoalMixin para las criaturas con cerebro: piglins, hoglins, ajolotes... */
@Mixin(MeleeAttack.class)
public abstract class SwingBrainMixin {
    @Redirect(method = "m_257216_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;m_7327_(Lnet/minecraft/world/entity/Entity;)Z", remap = false), remap = false)
    private static boolean tcorigenes$hit(Mob mob, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            return mob.doHurtTarget(target);
        }
        HitTiming.begin(mob, living, mob.getMeleeAttackRangeSqr(living));
        try {
            return mob.doHurtTarget(target);
        } finally {
            HitTiming.end();
        }
    }
}
