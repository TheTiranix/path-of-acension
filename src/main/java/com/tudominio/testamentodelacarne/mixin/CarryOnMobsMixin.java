// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.compat.Liftable;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Carry On: solo se levanta lo que dice Liftable. */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.carry.PickupHandler", remap = false)
public abstract class CarryOnMobsMixin {
    @Inject(method = "tryPickupEntity", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void testamentodelacarne$onlyFriendly(ServerPlayer player, Entity entity, Function<Entity, Boolean> check, CallbackInfoReturnable<Boolean> cir) {
        if (!Liftable.allows(player, entity)) {
            cir.setReturnValue(false);
        }
    }
}
