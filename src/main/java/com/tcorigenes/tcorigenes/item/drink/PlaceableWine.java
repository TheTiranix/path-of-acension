// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item.drink;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/** La botella de vino blanco: como las de Valoria, se toma o se apoya en cualquier lado. */
public final class PlaceableWine extends BlockItem {
    static final Drink DRINK = new Drink(Drink.Vessel.BOTTLE, false);

    public PlaceableWine(Block block) {
        super(block, new Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        return DrinkItem.drain(stack, user, bottle());
    }

    /** La botella vacia de Valoria; sin el mod, una de vidrio. */
    static Item bottle() {
        Item own = ForgeRegistries.ITEMS.getValue(new ResourceLocation("valoria", "bottle"));
        return own == null || own == Items.AIR ? Items.GLASS_BOTTLE : own;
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
