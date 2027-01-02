// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item.drink;

import java.util.function.Supplier;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Una petaca o una copa: se toma y queda el recipiente. Lo que hace el alcohol esta en core.Drunkenness, igual para todas. */
public final class DrinkItem extends Item {
    private final Drink drink;
    private final Supplier<? extends Item> empty;

    public DrinkItem(Drink drink, Supplier<? extends Item> empty) {
        super(new Properties().stacksTo(16));
        this.drink = drink;
        this.empty = empty;
    }

    Drink drink() {
        return drink;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        return drain(stack, user, empty.get());
    }

    static ItemStack drain(ItemStack stack, LivingEntity user, Item empty) {
        if (user instanceof ServerPlayer player) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        }
        return user instanceof Player player ? ItemUtils.createFilledResult(stack, player, new ItemStack(empty)) : stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
