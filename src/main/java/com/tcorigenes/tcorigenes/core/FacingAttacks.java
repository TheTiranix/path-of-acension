// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Los enemigos golpean solo a lo que tienen adelante. El objetivo de ataque de vanilla mira la distancia y nada mas, asi que un zombi de espaldas pegaba igual:
 * ahora primero se da vuelta (FaceBeforeHittingMixin). Para los que tienen su propia forma de atacar queda el control del daño, menos los enormes, que si
 * lastiman con la cola o con un giro.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class FacingAttacks {
    /** Grados a cada lado del frente del cuerpo. */
    static final float FRONT = 65.0F;
    private static final float BEHIND = 100.0F;
    private static final float HUGE = 2.0F;

    private FacingAttacks() {
    }

    /** Cuantos grados hay entre el frente del cuerpo y ese blanco. */
    static float off(LivingEntity mob, LivingEntity target) {
        Vec3 to = target.position().subtract(mob.position());
        return to.horizontalDistanceSqr() < 0.09 ? 0.0F : Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - mob.yBodyRot));
    }

    public static boolean faces(LivingEntity mob, LivingEntity target) {
        return off(mob, target) <= FRONT;
    }

    public static void turn(Mob mob, LivingEntity target) {
        Vec3 to = target.position().subtract(mob.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        mob.getLookControl().setLookAt(target, 40.0F, 40.0F);
        mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, 35.0F));
        mob.yBodyRot = Mth.approachDegrees(mob.yBodyRot, yaw, 35.0F);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Mob mob && event.getSource().getDirectEntity() == mob && mob.getBbWidth() < HUGE && !mob.level().isClientSide()
                && mob.distanceToSqr(event.getEntity()) < 36.0 && off(mob, event.getEntity()) > BEHIND) {
            turn(mob, event.getEntity());
            event.setCanceled(true);
        }
    }
}
