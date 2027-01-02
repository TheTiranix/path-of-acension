// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.effect.ModEffects;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/** La pipa de mas: desde la quinta pitada en cinco minutos queda humo en los pulmones, y cada una que se suma antes de que se vaya lo empeora un nivel. */
public final class Smoking {
    private static final int WINDOW = 6000, FREE = 5;
    private static final Map<UUID, Deque<Long>> PUFFS = new HashMap<>();
    /** Lo que saca de estamina maxima el primer nivel, cada uno de los otros, y todos juntos. */
    private static final double FIRST = 0.10, EACH = 0.02, MOST = 0.30;

    private Smoking() {
    }

    public static double lost(int amplifier) {
        return Math.min(MOST, FIRST + EACH * amplifier);
    }

    public static void puff(ServerPlayer player) {
        long now = player.level().getGameTime();
        Deque<Long> puffs = PUFFS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        puffs.removeIf(when -> now - when > WINDOW || when > now);
        puffs.add(now);
        MobEffectInstance smoke = player.getEffect(ModEffects.SMOKE.get());
        int level = smoke != null ? smoke.getAmplifier() + 1 : puffs.size() - FREE;
        if (level >= 0) {
            level = Math.min(level, (int) Math.round((MOST - FIRST) / EACH));
            player.removeEffect(ModEffects.SMOKE.get());
            player.addEffect(new MobEffectInstance(ModEffects.SMOKE.get(), WINDOW, level, false, false, true));
        }
    }
}
