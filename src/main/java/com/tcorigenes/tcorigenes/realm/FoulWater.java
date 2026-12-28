// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El agua de la tierra seca de Synthetic Wasteland esta contaminada: envenena a quien se mete. */
@EventBusSubscriber(modid = "tcorigenes")
public final class FoulWater {
    private static final ResourceKey<Biome> DUSTLAND = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("tcorigenes", "synthetic_dustland"));

    private FoulWater() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        var player = event.player;
        if (event.phase == TickEvent.Phase.END && !player.level().isClientSide() && player.tickCount % 20 == 0 && player.isInWater() && player.level().getBiome(player.blockPosition()).is(DUSTLAND)) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
        }
    }
}
