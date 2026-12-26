// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** El hacha improvisada: apenas mas rapida que la mano y se deshace despues de unos 18 troncos, que son tres arboles medianos. */
public enum ImprovisedTier implements Tier {
    INSTANCE;

    @Override
    public int getUses() {
        return 18;
    }

    @Override
    public float getSpeed() {
        return 1.1F;
    }

    @Override
    public float getAttackDamageBonus() {
        return 0.0F;
    }

    @Override
    public int getLevel() {
        return 0;
    }

    @Override
    public int getEnchantmentValue() {
        return 0;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.EMPTY;
    }
}
