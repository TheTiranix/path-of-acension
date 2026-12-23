// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import noobanidus.mods.lootr.api.blockentity.ILootBlockEntity;
import noobanidus.mods.lootr.util.ChestUtil;
import org.jetbrains.annotations.Nullable;

/**
 * El cofre de un reino con Lootr instalado: cada jugador encuentra su propio botin, y la tabla no se gasta. Solo se carga si esta el mod (ver LootrCompat);
 * sin el, el cofre es el comun, para el primero que llega. El robo, la alarma y la moneda no cambian: Lootr abre y cierra el cofre de verdad.
 */
public final class LootrPrivateChest extends PrivateChestBlockEntity implements ILootBlockEntity {
    private final Set<UUID> openers = new HashSet<>();
    private UUID id;

    public LootrPrivateChest(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** Devuelve false si no es un cofre con botin: uno que puso un jugador, o que repuso un constructor. */
    public static boolean open(Block block, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof LootrPrivateChest chest) || chest.lootTable == null) {
            return false;
        }
        ChestUtil.handleLootChest(block, level, pos, player);
        return true;
    }

    /** La tabla es de cada jugador: ni una tolva ni romperlo la gastan. */
    @Override
    public void unpackLootTable(@Nullable Player player) {
    }

    @Override
    public void unpackLootTable(Player player, Container into, ResourceLocation other, long seed) {
        if (level instanceof ServerLevel server && lootTable != null) {
            LootParams.Builder params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition));
            if (player != null) {
                params.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player);
            }
            // sin semilla fija: si no, a todos les tocaria lo mismo
            server.getServer().getLootData().getLootTable(lootTable).fill(into, params.create(LootContextParamSets.CHEST), server.getRandom().nextLong());
        }
    }

    @Override
    public ResourceLocation getTable() {
        return lootTable;
    }

    @Override
    public BlockPos getPosition() {
        return worldPosition;
    }

    @Override
    public long getSeed() {
        return lootTableSeed;
    }

    @Override
    public UUID getTileId() {
        if (id == null) {
            id = UUID.randomUUID();
            setChanged();
        }
        return id;
    }

    @Override
    public Set<UUID> getOpeners() {
        return openers;
    }

    @Override
    public void updatePacketViaState() {
    }

    @Override
    public void setOpened(boolean opened) {
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (id != null) {
            tag.putUUID("LootrId", id);
            ListTag list = new ListTag();
            openers.forEach(opener -> list.add(NbtUtils.createUUID(opener)));
            tag.put("LootrOpeners", list);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        id = tag.hasUUID("LootrId") ? tag.getUUID("LootrId") : null;
        openers.clear();
        tag.getList("LootrOpeners", Tag.TAG_INT_ARRAY).forEach(opener -> openers.add(NbtUtils.loadUUID(opener)));
    }
}
