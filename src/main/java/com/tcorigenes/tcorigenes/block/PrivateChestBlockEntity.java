// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.faction.social.Crimes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PrivateChestBlockEntity extends ChestBlockEntity {
    /** Reino al que pertenece; vacio si lo puso un jugador. */
    private String kingdom = "";

    public PrivateChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PRIVATE_CHEST_ENTITY.get(), pos, state);
    }

    public String getKingdom() {
        return kingdom;
    }

    public void setKingdom(String kingdom) {
        this.kingdom = kingdom;
        setChanged();
    }

    @Override
    public void startOpen(Player player) {
        super.startOpen(player);
        if (player instanceof ServerPlayer thief) {
            Crimes.theft(thief, this);
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.tcorigenes.private_chest");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!kingdom.isEmpty()) {
            tag.putString("Kingdom", kingdom);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        kingdom = tag.getString("Kingdom");
    }
}
