// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.item.MeatChunkItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** El trozo que cuelga del gancho, y lo que le queda por soltar desde el primer corte. */
public class HookedMeatBlockEntity extends BlockEntity {
    ItemStack chunk = ItemStack.EMPTY;
    final List<ItemStack> left = new ArrayList<>();

    public HookedMeatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.HOOKED_MEAT_ENTITY.get(), pos, state);
    }

    void hang(ItemStack stack) {
        chunk = stack.hasTag() ? stack.copyWithCount(1) : MeatChunkItem.of(MeatChunkItem.mob(stack), 1);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Chunk", chunk.save(new CompoundTag()));
        ListTag list = new ListTag();
        left.forEach(stack -> list.add(stack.save(new CompoundTag())));
        tag.put("Left", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        chunk = ItemStack.of(tag.getCompound("Chunk"));
        left.clear();
        tag.getList("Left", Tag.TAG_COMPOUND).forEach(stack -> left.add(ItemStack.of((CompoundTag) stack)));
    }
}
