// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** La embestida de Solaris va para donde mira el jugador en cada momento, no para donde miraba al empezar (ver SolarisAttackMixin). */
@Mixin(targets = "com.aqutheseal.celestisynth.common.attack.solaris.SolarisSoulDashAttack", remap = false)
public abstract class SolarisSoulDashAttackMixin {

    @ModifyArg(method = "tickAttack", index = 1, remap = false, require = 0, at = @At(value = "INVOKE",
            target = "Lcom/aqutheseal/celestisynth/common/attack/solaris/SolarisSoulDashAttack;movePlayerInStraightMotion(Lnet/minecraft/world/entity/player/Player;F)V"))
    private float testamentodelacarne$steer(Player player, float start) {
        return player.getYRot();
    }
}
