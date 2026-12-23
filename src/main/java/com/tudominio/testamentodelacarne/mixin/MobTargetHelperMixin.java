// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A quien alcanza el barrido de un guardia (Better Mob Combat): a otro guardia de los suyos nunca, eso ya lo resuelve ese mod; pero cuando persigue a un jugador
 * no se fija en los vecinos que haya en el medio.
 */
@Pseudo
@Mixin(targets = "me.Thelnfamous1.bettermobcombat.logic.MobTargetHelper", remap = false)
public abstract class MobTargetHelperMixin {
    @Inject(method = "getRelation", at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void testamentodelacarne$bystanders(LivingEntity attacker, Entity target, CallbackInfoReturnable info) throws ClassNotFoundException {
        if (attacker instanceof FactionNpcEntity guard && guard.isGuard() && guard.getTarget() instanceof Player
                && target instanceof FactionNpcEntity other && !other.isGuard() && other.getKingdom() == guard.getKingdom()) {
            info.setReturnValue(Enum.valueOf((Class) Class.forName("net.bettercombat.logic.TargetHelper$Relation"), "HOSTILE"));
        }
    }
}
