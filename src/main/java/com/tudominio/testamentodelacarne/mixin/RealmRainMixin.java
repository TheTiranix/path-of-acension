// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import com.tcorigenes.tcorigenes.realm.MoonHazards;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El clima del Overworld vale para todas las dimensiones con cielo: en la Luna no llueve nunca y en Ashen Realm, una de cada tres veces. */
@Mixin(Level.class)
public abstract class RealmRainMixin {
    @Inject(method = "m_46722_", remap = false, cancellable = true, at = @At("RETURN")) // getRainLevel
    private void tcorigenes$realms(float partialTick, CallbackInfoReturnable<Float> info) {
        Level level = (Level) (Object) this;
        if (info.getReturnValueF() <= 0.0F) {
            return;
        }
        if (level.dimension() == MoonHazards.MOON) {
            info.setReturnValue(0.0F);
        } else if (level.dimension() == AshenWeather.ASHEN) {
            info.setReturnValue(info.getReturnValueF() * AshenWeather.rain(level));
        }
    }
}
