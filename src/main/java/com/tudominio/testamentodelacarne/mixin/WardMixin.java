// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.kingdom.Ward;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.util.ITeleporter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Las formas de teletransportar a un jugador: adentro de una ciudad no anda ninguna (ver Ward). */
@Mixin(ServerPlayer.class)
public abstract class WardMixin {
    @Inject(method = "m_6021_", at = @At("HEAD"), cancellable = true, remap = false) // teleportTo(x, y, z)
    private void testamentodelacarne$near(double x, double y, double z, CallbackInfo ci) {
        if (Ward.holds((ServerPlayer) (Object) this, x, y, z, false)) {
            ci.cancel();
        }
    }

    @Inject(method = "m_8999_", at = @At("HEAD"), cancellable = true, remap = false) // teleportTo(level, x, y, z, yaw, pitch)
    private void testamentodelacarne$far(ServerLevel level, double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (Ward.holds(player, x, y, z, level != player.level())) {
            ci.cancel();
        }
    }

    @Inject(method = "m_264318_", at = @At("HEAD"), cancellable = true, remap = false) // teleportTo(level, x, y, z, relative, yaw, pitch)
    private void testamentodelacarne$relative(ServerLevel level, double x, double y, double z, Set<?> relative, float yaw, float pitch, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (Ward.holds(player, x, y, z, level != player.level())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/common/util/ITeleporter;)Lnet/minecraft/world/entity/Entity;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void testamentodelacarne$dimension(ServerLevel level, ITeleporter teleporter, CallbackInfoReturnable<Entity> cir) {
        if (Ward.holdsDimension((ServerPlayer) (Object) this)) {
            cir.setReturnValue((ServerPlayer) (Object) this);
        }
    }
}
