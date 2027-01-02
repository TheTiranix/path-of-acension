// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Mesa de crafteo tier 3: grilla de 5x5. Resuelve primero las recetas de 5x5 (Tier3ShapedRecipe) y despues las de crafteo comun
 * (las de 3x3 caben en la grilla). La de nivel 4 es igual, y la celestial es la misma con 9x9: tambien hace lo de Celestisynth (ver CraftingGate).
 */
public class Tier3CraftingMenu extends AbstractContainerMenu implements CraftingTier {
    public static final int GRID = 5, CELESTIAL_GRID = 9;
    public static final int RESULT_SLOT = 0;
    private static final int GRID_START = 1;

    private final CraftingContainer craftSlots;
    private final ResultContainer resultSlots = new ResultContainer();
    private final ContainerLevelAccess access;
    private final Player player;
    private final Block table;
    private final int tier;
    /** Donde empieza el inventario en la lista de casillas, y donde la barra. */
    private final int invStart, invEnd, hotbarEnd;

    /** El del cliente: solo sabe de que tamaño es la grilla. */
    public Tier3CraftingMenu(int id, Inventory inventory, int tier) {
        this(id, inventory, ContainerLevelAccess.NULL, null, tier);
    }

    public Tier3CraftingMenu(int id, Inventory inventory, ContainerLevelAccess access, Block table, int tier) {
        super((tier == CraftingGate.CELESTIAL ? ModCrafting.CELESTIAL_MENU : tier == 4 ? ModCrafting.TIER4_MENU : ModCrafting.TIER3_MENU).get(), id);
        int grid = tier == CraftingGate.CELESTIAL ? CELESTIAL_GRID : GRID;
        boolean wide = tier == CraftingGate.CELESTIAL; // la de 9x9 lleva el inventario al costado: abajo no entraba en la pantalla
        this.craftSlots = new TransientCraftingContainer(this, grid, grid);
        this.invStart = GRID_START + grid * grid;
        this.invEnd = invStart + 27;
        this.hotbarEnd = invEnd + 9;
        this.access = access;
        this.player = inventory.player;
        this.table = table;
        this.tier = tier;
        this.addSlot(new ResultSlot(inventory.player, this.craftSlots, this.resultSlots, 0, wide ? 254 : 142, wide ? 44 : 56) {
            /** El de vanilla pregunta que se devuelve solo a las recetas comunes: con una de 5x5 no encontraba ninguna y devolvia los ingredientes. */
            @Override
            public void onTake(Player taker, ItemStack taken) {
                this.checkTakeAchievements(taken);
                CraftingRecipe recipe = find(taker.level());
                NonNullList<ItemStack> left = recipe == null ? NonNullList.withSize(craftSlots.getContainerSize(), ItemStack.EMPTY) : recipe.getRemainingItems(craftSlots);
                for (int i = 0; i < left.size(); i++) {
                    craftSlots.removeItem(i, 1);
                    if (left.get(i).isEmpty()) {
                        continue;
                    }
                    if (craftSlots.getItem(i).isEmpty()) {
                        craftSlots.setItem(i, left.get(i));
                    } else if (!taker.getInventory().add(left.get(i))) {
                        taker.drop(left.get(i), false);
                    }
                }
            }
        });
        for (int row = 0; row < grid; row++) {
            for (int col = 0; col < grid; col++) {
                this.addSlot(new Slot(this.craftSlots, col + row * grid, (wide ? 8 : 18) + col * 18, 20 + row * 18));
            }
        }
        int left = wide ? 182 : 8, top = wide ? 104 : 132;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, left + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, left + col * 18, top + 58));
        }
    }

    @Override
    public int craftingTier() {
        return this.tier;
    }

    /** El pedazo de la grilla que tiene algo; null si esta vacia. Con las 81 casillas cada receta se probaba en decenas de lugares y cada clic trababa el servidor. */
    @Nullable
    private CraftingContainer used() {
        int size = this.craftSlots.getWidth(), left = size, top = size, right = -1, bottom = -1;
        for (int i = 0; i < size * size; i++) {
            if (!this.craftSlots.getItem(i).isEmpty()) {
                left = Math.min(left, i % size);
                right = Math.max(right, i % size);
                top = Math.min(top, i / size);
                bottom = Math.max(bottom, i / size);
            }
        }
        if (right < 0) {
            return null;
        }
        int width = right - left + 1, height = bottom - top + 1;
        NonNullList<ItemStack> items = NonNullList.withSize(width * height, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, this.craftSlots.getItem(left + i % width + (top + i / width) * size));
        }
        return new TransientCraftingContainer(this, width, height, items);
    }

    /** La receta que hay puesta en la grilla, de las que esta mesa sabe hacer; null si ninguna. */
    @Nullable
    private CraftingRecipe find(Level level) {
        CraftingContainer used = used();
        if (used == null) {
            return null;
        }
        var manager = level.getRecipeManager();
        var big = manager.getRecipeFor(ModCrafting.TIER3_TYPE.get(), used, level);
        if (big.isPresent() && CraftingGate.requiredTier(big.get(), level.registryAccess()) <= this.tier) {
            return big.get();
        }
        var common = manager.getRecipeFor(RecipeType.CRAFTING, used, level);
        if (common.isPresent() && CraftingGate.requiredTier(common.get(), level.registryAccess()) <= this.tier && CraftingGate.allowedHere(common.get(), this.player)) {
            return common.get();
        }
        return this.tier < CraftingGate.CELESTIAL ? null : CraftingGate.starlit(manager, level.registryAccess()).stream().filter(r -> r.matches(used, level)).findFirst().orElse(null);
    }

    @Override
    public void slotsChanged(Container container) {
        this.access.execute((level, pos) -> updateResult(level));
    }

    private void updateResult(Level level) {
        if (level.isClientSide() || !(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack result = ItemStack.EMPTY;
        CraftingRecipe found = find(level);
        if (found != null && this.resultSlots.setRecipeUsed(level, serverPlayer, found)) {
            ItemStack assembled = found.assemble(this.craftSlots, level.registryAccess());
            if (assembled.isItemEnabled(level.enabledFeatures())) {
                result = assembled;
            }
        }
        this.resultSlots.setItem(0, result);
        this.setRemoteSlot(0, result);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, this.incrementStateId(), 0, result));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.craftSlots));
    }

    @Override
    public boolean stillValid(Player player) {
        return this.table == null || stillValid(this.access, player, this.table);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == RESULT_SLOT) {
                this.access.execute((level, pos) -> stack.getItem().onCraftedBy(stack, level, player));
                if (!this.moveItemStackTo(stack, invStart, hotbarEnd, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index >= invStart && index < hotbarEnd) {
                if (!this.moveItemStackTo(stack, GRID_START, invStart, false)) {
                    if (index < invEnd) {
                        if (!this.moveItemStackTo(stack, invEnd, hotbarEnd, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, invStart, invEnd, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(stack, invStart, hotbarEnd, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
            if (index == RESULT_SLOT) {
                player.drop(stack, false);
            }
        }
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }
}
