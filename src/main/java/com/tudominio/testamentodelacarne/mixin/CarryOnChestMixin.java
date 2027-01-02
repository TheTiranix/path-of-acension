// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.social.Hauling;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Con Carry On: avisa cuando alguien levanta un cofre privado de un reino (ver Hauling). */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.carry.PickupHandler", remap = false)
public abstract class CarryOnChestMixin {
    @Unique
    private static PrivateChestBlockEntity tcorigenes$chest;

    @Inject(method = "tryPickUpBlock", at = @At("HEAD"), remap = false, require = 0)
    private static void tcorigenes$before(ServerPlayer player, BlockPos pos, Level level, BiFunction<?, ?, ?> check, CallbackInfoReturnable<Boolean> cir) {
        tcorigenes$chest = level.getBlockEntity(pos) instanceof PrivateChestBlockEntity chest ? chest : null;
    }

    @Inject(method = "tryPickUpBlock", at = @At("RETURN"), remap = false, require = 0)
    private static void tcorigenes$lifted(ServerPlayer player, BlockPos pos, Level level, BiFunction<?, ?, ?> check, CallbackInfoReturnable<Boolean> cir) {
        if (tcorigenes$chest != null && cir.getReturnValue()) {
            Hauling.lifted(player, pos, tcorigenes$chest);
        }
        tcorigenes$chest = null;
    }
}
