// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.core.BowDraw;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La meta comun de disparar no tensa nada: con un arco en la mano, lo tensa antes de cada tiro (ver BowDraw). */
@Mixin(RangedAttackGoal.class)
public abstract class BowGoalMixin {
    @Shadow(remap = false)
    @Final
    private Mob f_25757_; // mob
    @Shadow(remap = false)
    private int f_25760_; // attackTime

    @Inject(method = "m_8037_", at = @At("TAIL"), remap = false) // tick
    private void tcorigenes$draw(CallbackInfo ci) {
        BowDraw.before(f_25757_, f_25760_);
    }

    @Inject(method = "m_8041_", at = @At("TAIL"), remap = false) // stop
    private void tcorigenes$lower(CallbackInfo ci) {
        BowDraw.before(f_25757_, 0);
    }
}
