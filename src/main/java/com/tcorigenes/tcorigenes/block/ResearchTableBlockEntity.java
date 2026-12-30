// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que hay apoyado en la mesa de investigacion, quien lo esta estudiando y cuanto le falta. */
public class ResearchTableBlockEntity extends BlockEntity {
    /** Lo que tarda, y hasta donde se puede alejar el que investiga. */
    private static final int TIME = 20 * 20;
    private static final double NEAR = 5.0;
    private ItemStack item = ItemStack.EMPTY;
    private UUID reader;
    private int done;

    public ResearchTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RESEARCH_TABLE_ENTITY.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    void put(ServerPlayer by, ItemStack stack) {
        item = stack;
        reader = by.getUUID();
        done = 0;
        changed();
        level.playSound(null, worldPosition, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    void giveBack(Player to) {
        ItemStack back = item;
        item = ItemStack.EMPTY;
        done = 0;
        changed();
        if (!to.addItem(back)) {
            to.drop(back, false);
        }
        level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.4F);
    }

    static void tick(Level level, BlockPos pos, BlockState state, ResearchTableBlockEntity table) {
        if (table.item.isEmpty() || !(level instanceof ServerLevel server) || !(table.reader != null && server.getPlayerByUUID(table.reader) instanceof ServerPlayer reader)
                || reader.distanceToSqr(pos.getCenter()) > NEAR * NEAR) {
            return; // si se va, queda esperandolo donde lo dejo
        }
        if (++table.done % 20 == 0) {
            int bars = Math.min(20, table.done * 20 / TIME);
            reader.displayClientMessage(Component.translatable("pa.mesa.investigando", table.item.getHoverName()).withStyle(ChatFormatting.AQUA).append(Component.literal(" " + "|".repeat(bars)).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal("|".repeat(20 - bars)).withStyle(ChatFormatting.DARK_GRAY)), true);
            server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.7, pos.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0.4);
            if (table.done % 60 == 0) {
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 0.9F + level.random.nextFloat() * 0.3F);
            }
        }
        if (table.done >= TIME) {
            Knowledge.research(reader, table.item.getItem());
            table.giveBack(reader);
        }
    }

    private void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!item.isEmpty()) {
            tag.put("Item", item.save(new CompoundTag()));
            tag.putInt("Done", done);
            if (reader != null) {
                tag.putUUID("Reader", reader);
            }
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        item = ItemStack.of(tag.getCompound("Item"));
        done = tag.getInt("Done");
        reader = tag.hasUUID("Reader") ? tag.getUUID("Reader") : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
