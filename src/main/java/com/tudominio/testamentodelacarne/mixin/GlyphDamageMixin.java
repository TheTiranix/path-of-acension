// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.SpellFactors;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Los glifos de Ars Nouveau que lastiman dicen cuanto daño base hacen y cuanto les suma cada Amplify. */
@Pseudo
@Mixin(targets = "com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart", remap = false)
public abstract class GlyphDamageMixin {
    @Inject(method = "getBookDescLang", at = @At("RETURN"), cancellable = true, remap = false)
    private void tcorigenes$damage(CallbackInfoReturnable<Component> cir) {
        try {
            if (getClass().getField("DAMAGE").get(this) instanceof ForgeConfigSpec.DoubleValue damage) {
                double amplify = getClass().getField("AMP_VALUE").get(this) instanceof ForgeConfigSpec.DoubleValue amp ? amp.get() : 0.0;
                cir.setReturnValue(Component.empty().append(cir.getReturnValue()).append(" ").append(Component.translatable("pa.glifo.base", damage.get(), amplify)).append(" ").append(Component.translatable("pa.glifo.efectivo", String.format(java.util.Locale.ROOT, "%.1f", damage.get() * SpellFactors.of("")), String.format(java.util.Locale.ROOT, "%.1f", amplify * SpellFactors.of("")))));
            }
        } catch (ReflectiveOperationException e) {
            // las formas y los aumentos no tienen daño propio
        }
    }
}
