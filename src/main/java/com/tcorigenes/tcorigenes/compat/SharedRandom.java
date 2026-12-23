// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.mojang.logging.LogUtils;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.ThreadSafeLegacyRandomSource;
import org.slf4j.Logger;

/**
 * El sorteo compartido de un mundo. El de Minecraft cierra el juego si dos hilos lo usan a la vez, y con tantos mods alguno lo hace; este lo aguanta, y anota
 * una vez por mundo desde donde fue.
 */
public final class SharedRandom extends ThreadSafeLegacyRandomSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final Thread owner = Thread.currentThread();
    private boolean told;

    public SharedRandom() {
        super(RandomSupport.generateUniqueSeed());
    }

    @Override
    public int next(int bits) {
        if (!told && Thread.currentThread() != owner) {
            told = true;
            LOGGER.warn("El sorteo del mundo se uso desde otro hilo: {}", Thread.currentThread().getName(), new Throwable());
        }
        return super.next(bits);
    }
}
