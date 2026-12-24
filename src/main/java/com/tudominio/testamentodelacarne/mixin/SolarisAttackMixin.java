// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Pedido de alejandr0: moverse durante las dos habilidades de clic derecho de Solaris. Preparandolas, el mod frenaba al jugador en cada tick. */
@Mixin(targets = {"com.aqutheseal.celestisynth.common.attack.solaris.SolarisFullRoundAttack",
        "com.aqutheseal.celestisynth.common.attack.solaris.SolarisSoulDashAttack"}, remap = false)
public abstract class SolarisAttackMixin {

    @Redirect(method = "tickAttack", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;m_20334_(DDD)V"))
    private void testamentodelacarne$keepMoving(Player player, double x, double y, double z) {
    }

    @Redirect(method = "tickAttack", remap = false, require = 0, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/entity/player/Player;f_19864_:Z"))
    private void testamentodelacarne$noPush(Player player, boolean marked) {
    }
}
