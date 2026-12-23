// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;

/** Unico lugar que toca la API de Curios (asi el resto del mod no la carga si no esta). */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    /** Suma lo que lleva puesto en los slots de Curios: una mochila en la espalda, por ejemplo. */
    public static void collect(LivingEntity entity, java.util.List<ItemStack> into) {
        if (ModList.get().isLoaded("curios")) {
            CuriosApi.getCuriosInventory(entity).ifPresent(handler -> {
                for (int i = 0; i < handler.getEquippedCurios().getSlots(); i++) {
                    into.add(handler.getEquippedCurios().getStackInSlot(i));
                }
            });
        }
    }

    public static boolean isEquipped(LivingEntity entity, Item item) {
        return ModList.get().isLoaded("curios")
                && CuriosApi.getCuriosInventory(entity).map(handler -> handler.isEquipped(item)).orElse(false);
    }

    /** Hay algun brazalete (de cualquier material) puesto. */
    public static boolean hasBracelet(LivingEntity entity) {
        return ModList.get().isLoaded("curios")
                && CuriosApi.getCuriosInventory(entity)
                        .map(handler -> handler.isEquipped(stack -> stack.getItem() instanceof com.tcorigenes.tcorigenes.item.BrazaleteItem))
                        .orElse(false);
    }

    /** Todos los lugares del slot con ese id estan ocupados (ej. guante izquierdo Y derecho en "hands"). */
    public static boolean allSlotsOccupied(LivingEntity entity, String slotId) {
        return ModList.get().isLoaded("curios")
                && CuriosApi.getCuriosInventory(entity).map(handler -> handler.getStacksHandler(slotId)
                        .map(stacks -> {
                            int slots = stacks.getStacks().getSlots();
                            if (slots == 0) {
                                return false;
                            }
                            for (int i = 0; i < slots; i++) {
                                if (stacks.getStacks().getStackInSlot(i).isEmpty()) {
                                    return false;
                                }
                            }
                            return true;
                        }).orElse(false)).orElse(false);
    }

    /** Gasta 1 de durabilidad a cada pieza con durabilidad puesta en el slot de Curios con ese id (se rompe sola al llegar a cero). */
    public static void damageItemsInSlot(net.minecraft.world.entity.player.Player player, String slotId) {
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> handler.getStacksHandler(slotId).ifPresent(stacks -> {
            for (int i = 0; i < stacks.getStacks().getSlots(); i++) {
                ItemStack stack = stacks.getStacks().getStackInSlot(i);
                if (!stack.isEmpty() && stack.isDamageableItem()) {
                    stack.hurtAndBreak(1, player, broken -> { });
                    if (stack.isEmpty() || stack.getDamageValue() >= stack.getMaxDamage()) {
                        stacks.getStacks().setStackInSlot(i, ItemStack.EMPTY);
                    }
                }
            }
        }));
    }

    /** Hay algo (cualquier item) puesto en el slot de Curios con ese id. */
    public static boolean hasAnyInSlot(LivingEntity entity, String slotId) {
        return ModList.get().isLoaded("curios")
                && CuriosApi.getCuriosInventory(entity).map(handler -> handler.getStacksHandler(slotId)
                        .map(stacks -> {
                            for (int i = 0; i < stacks.getStacks().getSlots(); i++) {
                                ItemStack stack = stacks.getStacks().getStackInSlot(i);
                                if (!stack.isEmpty()) {
                                    return true;
                                }
                            }
                            return false;
                        }).orElse(false)).orElse(false);
    }
}
