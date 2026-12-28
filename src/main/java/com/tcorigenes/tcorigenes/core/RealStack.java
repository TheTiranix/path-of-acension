// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.lang.reflect.Field;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** De a cuantos se apila un objeto de verdad: con Overstack (esta en el modpack) getMaxStackSize contesta 99 millones para todos y no se distingue el equipo. */
public final class RealStack {
    /** Item#maxStackSize. */
    private static final Field MAX = ObfuscationReflectionHelper.findField(Item.class, "f_41370_");

    private RealStack() {
    }

    public static int max(Item item) {
        try {
            return MAX.getInt(item);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
