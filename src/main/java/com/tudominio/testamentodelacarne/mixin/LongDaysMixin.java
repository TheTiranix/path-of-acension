// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** En Ashen Realm el dia y la noche duran el triple. El reloj del mundo es uno solo para todas las dimensiones, asi que se cambia lo que se lee de el. */
@Mixin(DimensionType.class)
public abstract class LongDaysMixin {
    @ModifyVariable(method = "m_63904_", remap = false, at = @At("HEAD"), argsOnly = true) // timeOfDay
    private long tcorigenes$slowSun(long time) {
        return ((DimensionType) (Object) this).effectsLocation().toString().equals("tcorigenes:ashen_realm") ? time / 3L : time;
    }
}
