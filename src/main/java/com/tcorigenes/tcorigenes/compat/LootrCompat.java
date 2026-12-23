// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import net.minecraftforge.fml.ModList;

/** Aparte de LootrPrivateChest: preguntar si esta Lootr no puede cargar una clase que lo necesita. */
public final class LootrCompat {
    public static final boolean LOADED = ModList.get().isLoaded("lootr");

    private LootrCompat() {
    }
}
