// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.item.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** En la mano, cualquier pared o techo se trepa como una escalera (ver ColmilloClimbMixin y ClimbControl). Usado contra una bestia enorme, el jugador queda colgado de ella. */
@EventBusSubscriber(modid = "tcorigenes")
public class ColmilloItem extends LegendarioItem {
    private static final double REACH = 7.0;

    public ColmilloItem() {
        super(3);
    }

    /** Toca una pared o un techo con el colmillo en la mano. */
    public static boolean clings(Player player) {
        if (player.onGround() && !player.horizontalCollision || !player.isHolding(ModItems.COLMILLO_DE_CERBERO.get()) || player.isSpectator() || player.isPassenger() || player.isInWater()
                || player.isFallFlying() || player.getAbilities().flying) {
            return false;
        }
        AABB box = player.getBoundingBox();
        return touches(player, new AABB(box.minX - 0.07, box.minY + 0.1, box.minZ - 0.07, box.maxX + 0.07, box.maxY - 0.1, box.maxZ + 0.07)) || roof(player);
    }

    public static boolean roof(Player player) {
        AABB box = player.getBoundingBox();
        return touches(player, new AABB(box.minX, box.maxY - 0.1, box.minZ, box.maxX, box.maxY + 0.2, box.maxZ));
    }

    private static boolean touches(Player player, AABB box) {
        return player.level().getBlockCollisions(player, box).iterator().hasNext();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.isHolding(ModItems.COLMILLO_DE_CERBERO.get()) || !clings(event.player)) {
            return;
        }
        event.player.resetFallDistance();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        LivingEntity beast = aimed(player, REACH, 0.6);
        if (beast == null || beast.getBbWidth() < 1.9F && beast.getBbHeight() < 3.5F || player.isPassenger()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            AgarreEntity.hang(player, beast);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.5F, 0.6F);
            player.getCooldowns().addCooldown(this, 240);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
