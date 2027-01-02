// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import com.tcorigenes.tcorigenes.compat.SanityCompat;
import com.tcorigenes.tcorigenes.core.Smoking;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TirePacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Algo para fumar: manteniendolo se calma la cabeza (cordura) y se pierde aire (estamina). El cigarro se termina; la pipa se vuelve a cargar con hierba seca. */
public final class SmokableItem extends Item {
    private static final int LASTS = 60, PUFF = 20;
    /** Lo que da cada pitada, y cuantos golpes de estamina cuesta. */
    private static final float CALM = 0.03F;
    private static final int TIRED = 3;

    private final boolean pipe;

    public SmokableItem(Properties properties, boolean pipe) {
        super(properties);
        this.pipe = pipe;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (pipe && !player.getAbilities().instabuild && !player.getInventory().contains(new ItemStack(ModItems.DRIED_HERB.get()))) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("pa.pipa.vacia"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            level.playSound(null, player, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.5F, 1.3F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        int used = getUseDuration(stack) - left;
        if (used > 0 && used % PUFF == 0) {
            if (level.isClientSide()) {
                Vec3 look = user.getLookAngle(), mouth = user.getEyePosition().add(look.scale(0.35)).add(0, -0.15, 0);
                for (int i = 0; i < 7; i++) {
                    level.addParticle(i < 5 ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, mouth.x, mouth.y, mouth.z, look.x * 0.05 + user.getRandom().nextGaussian() * 0.012, 0.012 + i * 0.002, look.z * 0.05 + user.getRandom().nextGaussian() * 0.012);
                }
            } else if (user instanceof ServerPlayer player) {
                SanityCompat.add(player, CALM);
                if (pipe) {
                    Smoking.puff(player);
                }
                for (int i = 0; i < TIRED; i++) {
                    Networking.sendToPlayer(player, new TirePacket());
                }
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof Player player) || !player.getAbilities().instabuild) {
            if (!pipe) {
                stack.shrink(1);
            } else if (user instanceof Player player && !level.isClientSide()) {
                player.getInventory().clearOrCountMatchingItems(herb -> herb.is(ModItems.DRIED_HERB.get()), 1, player.inventoryMenu.getCraftSlots());
                stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(player.getUsedItemHand()));
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return LASTS + 1;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("pa.fumar.calma", Math.round(CALM * 100 * (LASTS / PUFF))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("pa.fumar.aire").withStyle(ChatFormatting.GRAY));
        if (pipe) {
            lines.add(Component.translatable("pa.fumar.pipa").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable("pa.fumar.humo").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
