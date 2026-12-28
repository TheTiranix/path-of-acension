// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Stolen;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.WatchedPacket;
import com.tcorigenes.tcorigenes.realm.RealmCreature;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Cuanto lo estan viendo los que le harian algo: es lo que muestra el ojo del sigilo (client/StealthEye). Usa las mismas cuentas con las que lo detectan de verdad: la distancia a la que ve cada
 * criatura, achicada por agacharse, por el sigilo y por la invisibilidad, y que no haya nada en el medio.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Watchers {
    /** Nadie, alguien esta por verlo, lo perdieron de vista y lo buscan, y lo tienen. */
    public enum State {
        HIDDEN, SEEN, SEARCHED, DETECTED
    }

    /** seen: de 0 a STEPS. who: el que mejor lo ve, o -1. */
    private record Look(State state, int seen, int who) {
    }

    public static final int STEPS = 10;
    private static final Look NOBODY = new Look(State.HIDDEN, 0, -1);
    private static final int EVERY = 5;
    private static final double FAR = 64.0, ALARM = 40.0;
    /** Desde cuantas veces la distancia a la que lo detectan se empieza a abrir el ojo. */
    private static final double EDGE = 1.7;
    /** A cuantos se les mira si hay algo en el medio, de los mas cercanos. */
    private static final int RAYS = 14;

    private static final Map<UUID, Look> LAST = new HashMap<>();

    private Watchers() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % EVERY != 0) {
            return;
        }
        Look look = look(player);
        if (!look.equals(LAST.getOrDefault(player.getUUID(), NOBODY))) {
            LAST.put(player.getUUID(), look);
            Networking.sendToPlayer(player, new WatchedPacket(look.state, look.seen, look.who));
        }
    }

    private static Look look(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            return NOBODY;
        }
        List<Mob> mobs = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FAR), m -> m.isAlive() && (m.getTarget() == player || isThreat(m, player) || isSearching(m, player)));
        mobs.sort(Comparator.comparingDouble(player::distanceToSqr));
        Mob searching = null, watching = null;
        double most = 0.0;
        int rays = 0;
        for (Mob mob : mobs) {
            if (mob.getTarget() == player) {
                if (mob.getSensing().hasLineOfSight(player)) {
                    return new Look(State.DETECTED, STEPS, mob.getId());
                }
                searching = searching == null ? mob : searching;
            } else if (isSearching(mob, player)) {
                searching = searching == null ? mob : searching;
            } else if (most < 1.0 && rays < RAYS) {
                double seen = seen(mob, player);
                if (seen > most) {
                    rays++;
                    if (mob.getSensing().hasLineOfSight(player)) {
                        most = seen;
                        watching = mob;
                    }
                }
            }
        }
        if (searching != null) {
            return new Look(State.SEARCHED, STEPS, searching.getId());
        }
        int steps = Mth.ceil(Math.max(most, Stolen.suspicion(player)) * STEPS);
        return steps == 0 ? NOBODY : new Look(State.SEEN, steps, watching == null ? -1 : watching.getId());
    }

    /** Alguien a quien le conviene no mostrarse. La gente de las ciudades, solo si anda agachado: es cuando importa que lo vean robar. */
    private static boolean isThreat(Mob mob, ServerPlayer player) {
        if (RacialAbilities.isServant(mob)) {
            return false;
        }
        if (mob instanceof FactionNpcEntity npc) {
            return !npc.isSleeping() && (player.isShiftKeyDown() || npc.isGuard() && npc.getKingdom().hates(player));
        }
        return (mob instanceof Enemy && !(mob instanceof NeutralMob) || mob instanceof RealmCreature creature && creature.isHostile()) && mob.canAttack(player);
    }

    /** Un guardia que anda detras de una alarma. */
    private static boolean isSearching(Mob mob, ServerPlayer player) {
        return mob instanceof FactionNpcEntity npc && npc.isGuard() && npc.mind().alarm() != null && npc.distanceToSqr(player) < ALARM * ALARM;
    }

    /** 1 si ya esta donde lo detecta, y de ahi baja hasta 0 al alejarse. Falta mirar si hay algo en el medio. */
    private static double seen(Mob mob, ServerPlayer player) {
        double far = mob.distanceTo(player);
        double sight = mob.getAttributeValue(Attributes.FOLLOW_RANGE) * player.getVisibilityPercent(mob);
        if (far >= sight * EDGE) {
            return 0.0;
        }
        if (mob instanceof FactionNpcEntity && far > 2.5) { // la gente mira para adelante (Crimes.sees); a los monstruos no se les llega por atras
            Vec3 to = player.getEyePosition().subtract(mob.getEyePosition()).normalize();
            if (mob.getViewVector(1.0F).dot(to) <= 0.2) {
                return 0.0;
            }
        }
        return Math.min(1.0, (sight * EDGE - far) / (sight * (EDGE - 1.0)));
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        LAST.clear();
    }
}
