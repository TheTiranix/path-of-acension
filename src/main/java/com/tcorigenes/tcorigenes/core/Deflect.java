// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.boss.GodProp;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Golpear justo cuando llega un proyectil lo devuelve para donde se esta mirando, y pasa a ser del que lo devolvio. Vale durante unos pocos ticks desde que se aprieta el
 * ataque; apretar sin parar no sirve, porque entre un intento y otro hay que esperar.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Deflect {
    private static final int WINDOW = 5, PAUSE = 13;
    private static final double REACH = 3.6, FACING = 0.45;
    private static final Map<UUID, Integer> SWUNG = new HashMap<>();

    private Deflect() {
    }

    /** Apreto el ataque (SwingPacket). */
    public static void swing(ServerPlayer player) {
        if (player.isAlive() && !player.isSpectator() && player.tickCount - SWUNG.getOrDefault(player.getUUID(), -PAUSE) >= PAUSE) {
            SWUNG.put(player.getUUID(), player.tickCount);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (SWUNG.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        int since = player.tickCount - SWUNG.getOrDefault(player.getUUID(), -PAUSE);
        if (since < 0 || since > WINDOW) {
            return;
        }
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(REACH), one -> one.isAlive() && one.getOwner() != player && !(one instanceof GodProp))) {
            Vec3 way = shot.getDeltaMovement(), to = shot.getBoundingBox().getCenter().subtract(eye);
            // viene para aca, y esta adelante: en el proximo tick puede haber recorrido varios bloques
            if (way.lengthSqr() > 0.01 && way.dot(to) < 0.0 && to.normalize().dot(look) > FACING) {
                send(player, shot, look.scale(Math.max(0.8, way.length())));
            }
        }
    }

    private static void send(ServerPlayer player, Projectile shot, Vec3 way) {
        shot.setOwner(player);
        shot.setDeltaMovement(way);
        if (shot instanceof AbstractHurtingProjectile ball) { // estas aceleran solas para donde iban
            ball.xPower = way.x * 0.1;
            ball.yPower = way.y * 0.1;
            ball.zPower = way.z * 0.1;
        }
        if (shot instanceof AbstractArrow arrow) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CRIT, shot.getX(), shot.getY(), shot.getZ(), 12, 0.15, 0.15, 0.15, 0.4);
        level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SWUNG.remove(event.getEntity().getUUID());
    }
}
