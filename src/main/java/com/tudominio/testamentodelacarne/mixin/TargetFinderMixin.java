// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.HudConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pedido de alejandr0: tecla para apagar el barrido. Better Combat elige aca a quienes alcanza cada golpe: apagado queda solo al que se apunta. */
@Pseudo
@Mixin(targets = "net.bettercombat.client.collision.TargetFinder", remap = false)
public abstract class TargetFinderMixin {

    @Inject(method = "findAttackTargets", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void testamentodelacarne$onlyAimed(CallbackInfoReturnable<List<Entity>> cir) {
        List<Entity> all = cir.getReturnValue();
        Minecraft mc = Minecraft.getInstance();
        if (HudConfig.SWEEP.get() || all == null || all.size() < 2 || mc.player == null) {
            return;
        }
        Entity aimed = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        Entity one = all.contains(aimed) ? aimed
                : all.stream().max(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElseThrow();
        cir.setReturnValue(new ArrayList<>(List.of(one)));
    }
}
