// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Que se alcanza a ver: en una ciudad casi todos los habitantes, animales, soportes de armadura y estandartes estan atras de una pared, y dibujar a cada uno
 * cuesta lo mismo que si estuviera adelante (ver EntitySightMixin y BannerSightMixin).
 */
public final class Sight {
    /** Cada cuantos ticks se vuelve a mirar, y cuanto se lo sigue dibujando despues de perderlo de vista. */
    private static final int EVERY = 4;
    private static final int LINGER = 8;
    /** Mas ancho o mas alto que esto se dibuja siempre: el modelo de un jefe o de un dragon se sale mucho de su caja. */
    private static final double WIDEST = 1.5;
    private static final double TALLEST = 2.8;

    private static final class Seen {
        private long next;
        private long until;
    }

    private static final Map<Object, Seen> SEEN = new WeakHashMap<>();

    private Sight() {
    }

    public static boolean isVisible(LivingEntity one, Vec3 eye) {
        return one instanceof Player || one.noCulling || one.getBbWidth() > WIDEST || one.getBbHeight() > TALLEST || one.isCurrentlyGlowing()
                || isVisible(one, one.level(), one.getBoundingBox(), eye);
    }

    /** El de pared cuelga hacia abajo de su bloque y el de pie sube. */
    public static boolean isVisible(BannerBlockEntity banner, Vec3 eye) {
        return banner.getLevel() == null || isVisible(banner, banner.getLevel(), new AABB(banner.getBlockPos()).expandTowards(0.0, 1.0, 0.0).expandTowards(0.0, -1.0, 0.0), eye);
    }

    private static boolean isVisible(Object what, Level level, AABB box, Vec3 eye) {
        long now = level.getGameTime();
        Seen seen = SEEN.get(what);
        if (seen == null || now >= seen.next || seen.next > now + EVERY * 2) {
            if (seen == null) {
                SEEN.put(what, seen = new Seen());
                seen.next = now + (what.hashCode() & 3); // que no miren todos en el mismo tick
            }
            seen.next = Math.max(seen.next, now) + EVERY;
            if (looks(level, box, eye)) {
                seen.until = now + EVERY + LINGER;
            }
        }
        return now <= seen.until;
    }

    /** Doce puntos repartidos en lo alto y lo ancho, vistos desde la camara: con uno solo que asome alcanza. */
    private static boolean looks(Level level, AABB box, Vec3 eye) {
        Vec3 middle = box.getCenter();
        if (middle.distanceToSqr(eye) < 9.0) {
            return true;
        }
        Vec3 side = new Vec3(eye.z - middle.z, 0.0, middle.x - eye.x).normalize().scale(box.getXsize() * 0.5);
        for (int i = 0; i < 12; i++) {
            double across = i % 3 == 0 ? 0.0 : i % 3 * 2 - 3; // primero el medio, despues cada costado
            if (clear(level, eye, middle.add(side.x * across, box.getYsize() * (0.45 - i / 3 * 0.3), side.z * across))) {
                return true;
            }
        }
        return false;
    }

    /** Tapan solo los bloques enteros y opacos: por un vidrio, una reja o una escalera se ve. El de llegada no cuenta: algunos estan metidos en una pared. */
    private static boolean clear(Level level, Vec3 eye, Vec3 to) {
        return BlockGetter.traverseBlocks(eye, to, level, (blocks, pos) -> blocks.getBlockState(pos).isSolidRender(blocks, pos) && !new AABB(pos).contains(to) ? false : null, blocks -> true);
    }

    public static Vec3 eye() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }
}
