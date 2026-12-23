// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.compat.SharedRandom;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Contra el crash "Accessing LegacyRandomSource from multiple threads" (ver SharedRandom). */
@Mixin(Level.class)
public abstract class LevelRandomMixin {
    @Redirect(method = "<init>", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;m_216327_()Lnet/minecraft/util/RandomSource;")) // create
    private RandomSource testamentodelacarne$shared() {
        return new SharedRandom();
    }
}
