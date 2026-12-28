// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * La mascara de gas de Burnt va en la ranura "head" de Curios y no en la del casco (pedido del usuario), asi se usa junto con uno. Burnt la busca en la del casco: GasMaskWornMixin y
 * GasMaskItemMixin le muestran la de Curios. La cara la dibuja client/ClothRenderers y la ranura sale de data/curios/tags/items/head.
 */
public final class GasMask {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("burnt", "gas_mask_armor_helmet");

    private GasMask() {
    }

    /** La mascara, o null si no estan Burnt y Curios. */
    public static Item item() {
        return ModList.get().isLoaded("curios") && ForgeRegistries.ITEMS.containsKey(ID) ? ForgeRegistries.ITEMS.getValue(ID) : null;
    }

    /** Con click derecho se pone en su ranura. */
    public static void setup() {
        Item mask = item();
        if (mask != null) {
            CuriosApi.registerCurio(mask, new ICurioItem() {
                @Override
                public boolean canEquipFromUse(SlotContext context, ItemStack stack) {
                    return true;
                }
            });
        }
    }

    /** La que lleva en Curios, o vacio. */
    public static ItemStack worn(LivingEntity entity) {
        Item mask = item();
        return mask == null ? ItemStack.EMPTY : CuriosApi.getCuriosInventory(entity).resolve().flatMap(handler -> handler.findFirstCurio(mask)).map(found -> found.stack()).orElse(ItemStack.EMPTY);
    }

    /** Lo que Burnt tiene que creer que lleva puesto ahi. */
    public static ItemStack seen(LivingEntity entity, EquipmentSlot slot) {
        ItemStack worn = slot == EquipmentSlot.HEAD ? worn(entity) : ItemStack.EMPTY;
        return worn.isEmpty() ? entity.getItemBySlot(slot) : worn;
    }
}
