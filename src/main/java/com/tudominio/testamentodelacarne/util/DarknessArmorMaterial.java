// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

/** Pantalones y botas de la Oscuridad (Alex's Caves): toman lo que tengan la capa y la capucha (si no estan, valores de cuero). */
public final class DarknessArmorMaterial implements ArmorMaterial {
    public static final DarknessArmorMaterial INSTANCE = new DarknessArmorMaterial();

    private DarknessArmorMaterial() {
    }

    private ArmorMaterial source() {
        var cloak = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("alexscaves", "cloak_of_darkness"));
        return cloak instanceof ArmorItem armor ? armor.getMaterial() : null;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        ArmorMaterial source = source();
        return source != null ? source.getDurabilityForType(type) : 200;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        ArmorMaterial source = source();
        return source != null ? source.getDefenseForType(type) : 2;
    }

    @Override
    public int getEnchantmentValue() {
        ArmorMaterial source = source();
        return source != null ? source.getEnchantmentValue() : 15;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        var silk = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("alexscaves", "shadow_silk"));
        return silk == null ? Ingredient.EMPTY : Ingredient.of(silk);
    }

    @Override
    public String getName() {
        return "testamentodelacarne:darkness";
    }

    @Override
    public float getToughness() {
        ArmorMaterial source = source();
        return source != null ? source.getToughness() : 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        ArmorMaterial source = source();
        return source != null ? source.getKnockbackResistance() : 0.0F;
    }
}
