// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** "Guardia Total" del Escudero: mientras dura recibe 99,8% menos de daño. El vacio y /kill siguen matando. */
@EventBusSubscriber(modid = "tcorigenes")
public final class TotalGuard {
    private static final float LEFT = 0.002F;
    private static final String UNTIL = "tc_total_guard";

    private TotalGuard() {
    }

    static void start(ServerPlayer player, int ticks) {
        player.getPersistentData().putLong(UNTIL, player.level().getGameTime() + ticks);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().getGameTime() < player.getPersistentData().getLong(UNTIL)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * LEFT);
        }
    }
}
