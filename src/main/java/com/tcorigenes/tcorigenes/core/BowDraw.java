// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** A las criaturas con arco se las oye tensarlo antes de tirar. Las que tiraban de golpe, con el arco quieto en la mano, ahora tambien lo tensan (BowGoalMixin). */
@EventBusSubscriber(modid = "tcorigenes")
public final class BowDraw {
    /** Lo que tarda un arco entero. */
    private static final int DRAW = 20;

    private BowDraw() {
    }

    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide() && !event.isCanceled() && event.getItem().getItem() instanceof BowItem) {
            mob.playSound(SoundEvents.CROSSBOW_LOADING_START, 1.0F, 0.75F);
            mob.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.9F);
        }
    }

    /** Cuanto le falta al proximo tiro del que usa la meta comun de disparar. */
    public static void before(Mob mob, int left) {
        if (!(mob.getMainHandItem().getItem() instanceof BowItem)) {
            return;
        }
        boolean drawing = left > 0 && left <= DRAW && mob.getTarget() != null;
        if (drawing && !mob.isUsingItem()) {
            mob.startUsingItem(InteractionHand.MAIN_HAND);
        } else if (!drawing && mob.isUsingItem()) {
            mob.stopUsingItem();
        }
    }
}
