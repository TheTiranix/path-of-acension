// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Ningun mob aparece solo a menos de 30 bloques de un jugador (el juego deja 24). */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @ModifyConstant(method = "m_47024_", constant = @Constant(doubleValue = 576.0), remap = false, require = 0)
    private static double testamentodelacarne$notInYourFace(double nearest) {
        return 900.0;
    }
}
