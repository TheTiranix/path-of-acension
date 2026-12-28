// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TumblePacket;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Si matan al animal que alguien esta montando, sale despedido, cae tirado en el suelo y se lastima; a los habitantes de los reinos les pasa lo mismo. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Unhorsed {
    private static final float DAMAGE = 4.0F;
    /** Lo que tarda en levantarse. */
    public static final int DOWN = 26;

    private Unhorsed() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity mount = event.getEntity();
        if (mount.level().isClientSide()) {
            return;
        }
        for (Entity passenger : List.copyOf(mount.getPassengers())) {
            if (!(passenger instanceof Player || passenger instanceof FactionNpcEntity) || !passenger.isAlive()) {
                continue;
            }
            LivingEntity rider = (LivingEntity) passenger;
            Vec3 way = Vec3.directionFromRotation(0.0F, mount.getYRot()).scale(0.42).add(mount.getDeltaMovement().multiply(1.2, 0.0, 1.2));
            rider.stopRiding();
            rider.setPos(mount.getX(), mount.getY() + mount.getBbHeight() * 0.7, mount.getZ());
            rider.setDeltaMovement(way.x, 0.34, way.z);
            rider.hurtMarked = true;
            rider.resetFallDistance();
            rider.hurt(rider.damageSources().fall(), DAMAGE);
            rider.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DOWN, 3, false, false, false));
            if (rider instanceof ServerPlayer player && player.isAlive()) {
                Networking.sendToTrackingAndSelf(player, new TumblePacket(player.getId()));
            }
        }
    }
}
