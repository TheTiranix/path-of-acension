// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.google.common.collect.ImmutableList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las bebidas de Valoria ya no dan su borrachera: la reemplaza core.Drunkenness. Se saca de la lista del objeto, que es tambien lo que muestra su descripcion. */
@Pseudo
@Mixin(targets = "com.idark.valoria.registries.item.types.consumables.PlaceableDrinkItem", remap = false)
public abstract class ValoriaDrinkMixin {
    @Shadow
    @Final
    @Mutable
    private ImmutableList<MobEffectInstance> effects;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false, require = 0)
    private void tcorigenes$sober(Block block, int stack, Item empty, MobEffectInstance[] all, CallbackInfo ci) {
        effects = effects.stream().filter(one -> !new ResourceLocation("valoria", "tipsy").equals(ForgeRegistries.MOB_EFFECTS.getKey(one.getEffect()))).collect(ImmutableList.toImmutableList());
    }
}
