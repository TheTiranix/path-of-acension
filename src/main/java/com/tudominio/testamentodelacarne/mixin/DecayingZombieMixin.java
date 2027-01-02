// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.client.ZombieSlam;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;

/** El golpe del Decaying Zombie se ve venir (ver ZombieSlam). */
@Pseudo
@Mixin(targets = {"net.mcreator.borninchaosv.entity.model.DecayingZombieModel", "net.mcreator.borninchaosv.entity.model.DecayingZombieNotDespawnModel"}, remap = false)
public abstract class DecayingZombieMixin {
    @Inject(method = {"setCustomAnimations(Lnet/mcreator/borninchaosv/entity/DecayingZombieEntity;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V",
            "setCustomAnimations(Lnet/mcreator/borninchaosv/entity/DecayingZombieNotDespawnEntity;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V"}, at = @At("TAIL"), remap = false, require = 0)
    private void tcorigenes$slam(@Coerce Mob mob, long id, AnimationState<?> state, CallbackInfo ci) {
        ZombieSlam.pose(mob, (CoreGeoModel<?>) (Object) this, state.getPartialTick());
    }
}
