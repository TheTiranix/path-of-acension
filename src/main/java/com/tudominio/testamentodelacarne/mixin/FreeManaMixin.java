// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.ability.ArcaneApotheosis;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** En la Apoteosis se puede lanzar tambien sin mana: el que lo cobra ya lo pone en cero (MagicBalance), pero antes se fija si alcanza. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.AbstractSpell", remap = false)
public abstract class FreeManaMixin {
    @Redirect(method = "canBeCastedBy", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getManaCost(I)I", remap = false))
    private int tcorigenes$free(AbstractSpell spell, int level, int castLevel, CastSource source, MagicData magic, Player player) {
        return ArcaneApotheosis.isFree(player) ? 0 : spell.getManaCost(level);
    }
}
