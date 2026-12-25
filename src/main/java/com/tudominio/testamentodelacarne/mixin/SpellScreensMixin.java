// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.SpellBaseDamage;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** La rueda de hechizos y la mesa de inscripcion: suman el daño base del hechizo. */
@Pseudo
@Mixin(targets = {"io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay", "io.redspace.ironsspellbooks.gui.inscription_table.InscriptionTableScreen"}, remap = false)
public abstract class SpellScreensMixin {
    @Redirect(method = "*", at = @At(value = "INVOKE", remap = false,
            target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getUniqueInfo(ILnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;"), remap = false)
    private List<MutableComponent> tcorigenes$baseDamage(AbstractSpell spell, int level, LivingEntity caster) {
        return SpellBaseDamage.withBase(spell, level, caster);
    }
}
