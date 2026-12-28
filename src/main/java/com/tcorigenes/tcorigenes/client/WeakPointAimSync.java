// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.core.WeakPointAnchor;
import com.tcorigenes.tcorigenes.core.WeakPointEntity;
import com.tcorigenes.tcorigenes.core.WeakPointManager;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.WeakPointAimPacket;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Le avisa al servidor donde esta el punto debil sobre el MODELO de cada mob marcado por este jugador (ver
 * WeakPointModelAnchor) y si lo tiene en la mira, porque el servidor no tiene modelos y ve al mob unos ticks mas adelante que el. Solo manda cuando el punto se
 * corrio sobre el mob, cambio el radio o entro o salio de la mira, y si no cada segundo, para no saturar la red.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class WeakPointAimSync {
    private record Sent(Vec3 point, double radius, boolean aimed, long time) {
    }

    private static final Map<Integer, Sent> LAST_SENT = new HashMap<>();

    private WeakPointAimSync() {
    }

    /** La linea de la mira pasa por adentro del circulo. */
    private static boolean isAimed(Player player, Vec3 point, double radius) {
        Vec3 eye = player.getEyePosition(), look = player.getViewVector(1.0F);
        double along = point.subtract(eye).dot(look);
        return along > 0.0 && point.distanceTo(eye.add(look.scale(along))) <= radius;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            LAST_SENT.clear();
            return;
        }
        long now = mc.level.getGameTime();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof WeakPointEntity marker) || !mc.player.getUUID().equals(marker.getOwnerId())) {
                continue;
            }
            if (!(mc.level.getEntity(marker.getTargetId()) instanceof LivingEntity target)) {
                continue;
            }
            WeakPointModelAnchor.Result result = WeakPointModelAnchor.compute(target, marker.position(), 1.0F,
                    mc.getEntityRenderDispatcher(), marker.isPriorityHeight());
            Vec3 at = result == null ? WeakPointAnchor.of(target, marker.isPriorityHeight()) : marker.position().add(result.offset());
            double radius = result == null ? WeakPointManager.fallbackAimRadius(target) : result.radius();
            boolean aimed = isAimed(mc.player, at, radius);
            Vec3 point = WeakPointAnchor.detach(at, target.position(), target.yBodyRot);
            Sent last = LAST_SENT.get(marker.getId());
            boolean stale = last == null || aimed != last.aimed() || now - last.time() >= 3 && last.point().distanceToSqr(point) > 0.0064
                    || Math.abs(last.radius() - radius) > 0.03 || now - last.time() >= 20;
            if (stale) {
                Networking.sendToServer(new WeakPointAimPacket(marker.getId(), point, radius, aimed));
                LAST_SENT.put(marker.getId(), new Sent(point, radius, aimed, now));
            }
        }
    }
}
