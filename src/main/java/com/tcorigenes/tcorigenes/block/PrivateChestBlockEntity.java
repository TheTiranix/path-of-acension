// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.faction.social.Crimes;
import java.util.HashSet;
import java.util.Set;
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
    private final Set<ServerPlayer> viewers = new HashSet<>();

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

    public boolean isSecret() {
        return getBlockState().getValue(PrivateChestBlock.SECRET);
    }

    @Override
    public void startOpen(Player player) {
        super.startOpen(player);
        if (player instanceof ServerPlayer thief) {
            viewers.add(thief);
            Crimes.theft(thief, this);
        }
    }

    @Override
    public void stopOpen(Player player) {
        super.stopOpen(player);
        viewers.remove(player);
    }

    /** Con Lootr lo que se ve es el botin de cada uno y no el cofre: el conteo de vanilla da cero y cerraria la tapa. */
    @Override
    public void recheckOpen() {
        viewers.removeIf(viewer -> viewer.isRemoved() || viewer.containerMenu == viewer.inventoryMenu);
        if (viewers.isEmpty()) {
            super.recheckOpen();
        } else {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 5);
        }
    }

    public boolean isOpenFor(ServerPlayer player) {
        return viewers.contains(player);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(isSecret() ? "pa.cofre.secreto" : "block.tcorigenes.private_chest");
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
