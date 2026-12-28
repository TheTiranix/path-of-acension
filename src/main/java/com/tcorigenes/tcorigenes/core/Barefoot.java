// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Caminar descalzo por Ashen Realm lastima: rapido sobre la arena al sol o la piedra, de a poco sobre lo demas, y nada sobre lana, musgo o heno. Nunca llega a matar. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Barefoot {
    private static final ResourceKey<DamageType> SORE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "barefoot"));
    private static final String WORN = "pa_barefoot", STEPS = "pa_barefoot_walk";
    /** Cuantos bloques se caminan por cada medio corazon. */
    private static final float ROUGH = 12.0F, PLAIN = 36.0F;

    private Barefoot() {
    }

    private static float wear(Player player) {
        BlockState ground = player.level().getBlockState(player.getOnPos());
        if (ground.isAir() || ground.is(BlockTags.WOOL) || ground.is(BlockTags.WOOL_CARPETS) || ground.is(BlockTags.BEDS) || ground.is(BlockTags.LEAVES) || ground.is(BlockTags.SNOW)
                || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.HAY_BLOCK) || AshenWeather.isOasis(player.level(), player.blockPosition())) {
            return 0.0F;
        }
        boolean burning = player.level().isDay() && player.level().canSeeSky(player.blockPosition()); // la arena al sol
        return burning ? 3.0F / ROUGH : 1.0F / (ground.is(BlockTags.MINEABLE_WITH_PICKAXE) ? ROUGH : PLAIN);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 5 != 0 || player.level().dimension() != AshenWeather.ASHEN) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        float walked = player.walkDist / 0.6F - data.getFloat(STEPS); // walkDist cuenta 0,6 por bloque
        data.putFloat(STEPS, player.walkDist / 0.6F);
        if (walked <= 0.0F || walked > 5.0F || !player.onGround() || player.isPassenger() || player.isInWater() || player.isCreative() || player.isSpectator()
                || !player.getItemBySlot(EquipmentSlot.FEET).isEmpty() || !ClimateImmunity.inCurios(player, EquipmentSlot.FEET).isEmpty()) {
            return;
        }
        float worn = data.getFloat(WORN) + walked * wear(player);
        if (worn >= 1.0F) {
            worn = 0.0F;
            if (player.getHealth() > 3.0F) {
                player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SORE)), 1.0F);
                player.displayClientMessage(Component.translatable("pa.msg.barefoot"), true);
            }
        }
        data.putFloat(WORN, worn);
    }
}
