// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import toughasnails.api.thirst.IThirst;
import toughasnails.api.thirst.ThirstHelper;

/** Con la mano vacia se toma del caldero: cada trago baja un nivel del agua y vale lo que una botella comun, con el mismo riesgo de que caiga mal. */
@EventBusSubscriber(modid = "tcorigenes")
public final class CauldronDrink {
    private static final int THIRST = 3;
    private static final float HYDRATION = 0.4F, SICK = 0.25F;
    private static final int SICK_TICKS = 20 * 30;

    private CauldronDrink() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.WATER_CAULDRON) || !player.getMainHandItem().isEmpty() || player.isSpectator() || !ModList.get().isLoaded("toughasnails") || !Water.canDrink(player)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (level.isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Water.drink(player);
        LayeredCauldronBlock.lowerFillLevel(state, level, pos);
        level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6F, 0.9F + 0.2F * level.random.nextFloat());
    }

    /** Aparte: sin Tough As Nails estas clases no se pueden cargar. */
    private static final class Water {
        static boolean canDrink(Player player) {
            return ThirstHelper.isThirstEnabled() && ThirstHelper.canDrink(player, false);
        }

        static void drink(Player player) {
            IThirst thirst = ThirstHelper.getThirst(player);
            thirst.drink(THIRST, HYDRATION);
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("toughasnails", "thirst"));
            if (effect != null && player.getRandom().nextFloat() < SICK) {
                player.addEffect(new MobEffectInstance(effect, SICK_TICKS));
            }
        }
    }
}
