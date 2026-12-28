// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Cities;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * La revision en las villas y las capitales: al que entra o esta por salir se le acerca un guardia a mirar lo que lleva. Irse sin dejarse revisar es como
 * haber robado. En las aldeas no hay nadie para eso. Si la ciudad es amurallada se revisa en las puertas, siempre, y al que se cuela por otro lado lo buscan,
 * lo revisan y le dan un golpe.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Customs {
    private static final int EVERY = 10;
    private static final int TRAIL = 300;
    private static final double CALL = 40.0;
    private static final double HAIL = 16.0;
    private static final double REACH = 3.4;
    /** A cuantos bloques del borde, del lado de afuera, ya se fue. */
    private static final double OUT = 8.0;
    /** Cuanto se puede mover el que esperan que se quede quieto. */
    private static final double STAY = 7.0;
    /** De a medio segundo: lo que tarda en revisar y cuanto aguanta que se le escapen. */
    private static final int LOOK = 4;
    private static final int PATIENCE = 12;
    /** Si en este rato el guardia no se acerco nada, que vaya otro. */
    private static final int STUCK = 10;
    /** Desde que la revision termina hasta que se puede pedir otra. */
    private static final int VALID = 1200;
    private static final int LINES = 3;
    /** Lo revisan porque sono una alarma. */
    private static final String ALARM = "alarma";
    /** En una ciudad amurallada: hasta donde llega la puerta, y cuanto hay que alejarse de ella para que la proxima vez vuelvan a revisar. */
    private static final double GATE = 11.0;
    private static final double AWAY = 22.0;
    /** Lo que baja la reputacion por colarse. */
    private static final int SNEAK = -12;

    private static final class Visit {
        private final BlockPos center;
        private long checked = -VALID;
        /** Ya anduvo por adentro: si ahora se acerca al borde es que se va. */
        private boolean deep;
        /** "entrada", "salida", "colado", "alarma" o null si nadie lo tiene que revisar. */
        @Nullable
        private String why = "entrada";
        @Nullable
        private UUID guard;
        private boolean hailed;
        /** Donde estaba parado cuando le dieron el alto: irse es alejarse de ahi, no que el guardia tenga que dar un rodeo. */
        private BlockPos spot = BlockPos.ZERO;
        private int patience;
        private int looked;
        private int waited;
        private double closest;
        /** Con muralla: si esta del lado de adentro (null si todavia no se sabe), por donde andaba y si se metio sin pasar por una puerta. */
        @Nullable
        private Boolean in;
        @Nullable
        private BlockPos last;
        /** Por donde anduvo mientras no estaba el plano. */
        private final List<BlockPos> trail = new ArrayList<>();
        private boolean sneaked;
        /** El que ya probo y no pudo llegar. */
        @Nullable
        private UUID failed;

        private Visit(BlockPos center) {
            this.center = center;
        }

        private void ask(@Nullable String reason) {
            why = reason;
            guard = null;
            hailed = false;
            patience = PATIENCE;
            looked = 0;
            waited = 0;
        }
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    /** Que guardia va a revisar a quien. */
    private static final Map<UUID, UUID> DUTY = new HashMap<>();

    private Customs() {
    }

    /** Sono una alarma: lo que le hayan revisado antes ya no cuenta. */
    static void suspect(ServerPlayer player) {
        Visit visit = VISITS.get(player.getUUID());
        if (visit != null) {
            visit.checked = -VALID;
        }
    }

    /** Un guardia que busca al ladron lo encontro: lo revisa el. Devuelve false si no hace falta. */
    public static boolean search(ServerPlayer player, FactionNpcEntity guard) {
        Repairs.Place city = player.isCreative() || player.isSpectator() || !player.isAlive() ? null : Repairs.place(player.serverLevel(), player.blockPosition());
        if (city == null || city.kingdom() != guard.getKingdom() || isEnemy(player, city.kingdom())) {
            return false;
        }
        Visit visit = VISITS.computeIfAbsent(player.getUUID(), id -> new Visit(city.center()));
        if (visit.guard != null || player.level().getGameTime() - visit.checked < VALID) {
            return false;
        }
        visit.ask(ALARM);
        visit.guard = guard.getUUID();
        visit.closest = Double.MAX_VALUE;
        DUTY.put(guard.getUUID(), player.getUUID());
        return true;
    }

    /** A quien tiene que ir a revisar, o null. */
    @Nullable
    public static Player duty(FactionNpcEntity guard) {
        UUID player = DUTY.isEmpty() ? null : DUTY.get(guard.getUUID());
        return player == null ? null : guard.level().getPlayerByUUID(player);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % EVERY == 0) {
            check(player);
        }
    }

    private static void check(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Repairs.Place city = player.isCreative() || player.isSpectator() || !player.isAlive() ? null : Repairs.place(level, player.blockPosition());
        Visit visit = VISITS.get(player.getUUID());
        FactionNpcEntity guard = visit == null || visit.guard == null || !(level.getEntity(visit.guard) instanceof FactionNpcEntity npc) || !npc.isAlive() ? null : npc;
        if (city == null || city.size() < 1 && (visit == null || !ALARM.equals(visit.why)) || city.edge() < -OUT || visit != null && !visit.center.equals(city.center())) {
            if (visit != null) {
                if (guard != null && visit.hailed && player.isAlive() && !player.isCreative()) {
                    refuse(player, guard);
                }
                end(player);
            }
            return;
        }
        boolean walled = Cities.isWalled(city.kingdom().id(), city.size());
        if (visit == null) {
            visit = new Visit(city.center());
            visit.ask(walled ? null : "entrada");
            VISITS.put(player.getUUID(), visit);
        }
        long now = level.getGameTime();
        double edge = city.edge();
        visit.deep |= !walled && edge > 30.0;
        if (walled) {
            atWall(player, visit, city.kingdom());
        } else if (visit.why == null && visit.deep && edge < 20.0 && now - visit.checked > VALID) {
            visit.ask("salida");
        } else if ("salida".equals(visit.why) && !visit.hailed && edge > 34.0) {
            release(visit);
        }
        if (visit.why == null || isEnemy(player, city.kingdom())) {
            release(visit);
            return;
        }
        if (guard == null || guard.getTarget() != null) {
            release(visit, visit.why);
            UUID tired = visit.failed;
            guard = level.getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(CALL, 16.0, CALL),
                            n -> !n.getUUID().equals(tired) && (n.job() == Job.GUARD || n.job() == Job.WATCH) && n.getKingdom() == city.kingdom() && !n.isPassenger() && (n.mind().isFree() || n.mind().alarm() != null) && duty(n) == null)
                    .stream().min(Comparator.comparingDouble(n -> n.distanceTo(player) + (n.hasLineOfSight(player) ? 0.0 : CALL) + (n.job() == Job.WATCH ? 0.0 : CALL / 2))).orElse(null);
            if (guard == null) {
                return; // no hay nadie cerca: lo van a parar mas adelante
            }
            visit.guard = guard.getUUID();
            visit.closest = Double.MAX_VALUE;
            DUTY.put(guard.getUUID(), player.getUUID());
        }
        double far = guard.distanceTo(player);
        boolean sees = guard.hasLineOfSight(player) || far < 2.0;
        if (!visit.hailed) {
            if (far < HAIL && sees) {
                visit.hailed = true;
                visit.spot = player.blockPosition();
                say(guard, visit.why);
                Voices.HAIL.from(guard);
                player.displayClientMessage(Component.translatable("pa.revision.aviso", guard.getName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            } else if (far < visit.closest - 0.5) {
                visit.closest = far;
                visit.waited = 0;
            } else if (++visit.waited > STUCK) {
                visit.failed = guard.getUUID();
                release(visit, visit.why);
            }
        } else if (far < REACH && sees) {
            player.displayClientMessage(Component.translatable("pa.revision.mirando", guard.getName()).withStyle(ChatFormatting.YELLOW), true);
            if (++visit.looked >= LOOK) {
                visit.checked = now;
                visit.deep = false;
                FactionNpcEntity by = guard;
                boolean sneak = "colado".equals(visit.why);
                release(visit);
                if (sneak) {
                    slap(player, by);
                }
                if (Stolen.carrying(player) == city.kingdom()) {
                    say(by, "robo");
                    Crimes.caught(player, by);
                } else {
                    say(by, sneak ? "golpe" : "bien");
                }
            }
        } else {
            visit.looked = 0;
            visit.patience -= far > 5.0 && !visit.spot.closerToCenterThan(player.position(), STAY) ? walled ? 4 : 1 : 0;
            if (visit.patience <= 0) {
                refuse(player, guard);
                visit.checked = now;
                release(visit);
            } else if (far < visit.closest - 0.5) {
                visit.closest = far;
                visit.waited = 0;
            } else if (++visit.waited > STUCK) {
                visit.failed = guard.getUUID(); // el que no pudo llegar fue el guardia: que termine otro
                release(visit, visit.why);
            }
        }
    }

    /** Ciudad amurallada: en las puertas revisan al que entra y al que sale. El que paso para adentro por otro lado (trepando, rompiendo o cavando) se colo. */
    private static void atWall(ServerPlayer player, Visit visit, Kingdom kingdom) {
        ServerLevel level = player.serverLevel();
        BlockPos here = player.blockPosition();
        Repairs.Wall wall = Repairs.wall(level, here);
        if (wall == null) {
            // el plano tarda unos segundos y a caballo se llega antes: se guarda el camino para mirarlo cuando este
            if (visit.trail.size() >= TRAIL) {
                visit.trail.remove(0);
            }
            visit.trail.add(here);
            return;
        }
        visit.trail.forEach(pos -> cross(visit, Repairs.wall(level, pos), pos));
        visit.trail.clear();
        cross(visit, wall, here);
        boolean in = visit.in;
        boolean gate = isGate(wall);
        visit.deep |= wall.gate() > AWAY;
        if (visit.sneaked && !"colado".equals(visit.why) && Math.abs(wall.up()) < 14 && !player.level().getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(HAIL * 2, 16.0, HAIL * 2),
                n -> n.isGuard() && n.getKingdom() == kingdom && Crimes.sees(n, player)).isEmpty()) {
            release(visit, "colado");
        } else if (visit.why == null && gate && visit.deep && !wall.open()) {
            visit.ask(in ? "salida" : "entrada");
        } else if (visit.why != null && !ALARM.equals(visit.why) && !visit.hailed && !visit.sneaked && wall.gate() > AWAY) {
            release(visit); // paso de largo
        }
    }

    private static boolean isGate(Repairs.Wall wall) {
        return wall.gate() < GATE && Math.abs(wall.up()) < 7;
    }

    /** Un paso mas: si con ese quedo adentro sin haber pasado por una puerta, se colo. */
    private static void cross(Visit visit, @Nullable Repairs.Wall wall, BlockPos pos) {
        if (wall == null) {
            return;
        }
        boolean in = wall.depth() > (Boolean.TRUE.equals(visit.in) ? -2.0 : 2.0);
        boolean known = visit.in != null && visit.last != null && visit.last.closerThan(pos, 40.0); // si no, recien llega o se teletransporto
        if (known && in && !visit.in && !isGate(wall) && !wall.open()) {
            visit.sneaked = true;
        } else if (!in && visit.sneaked) {
            visit.sneaked = false;
            if ("colado".equals(visit.why)) {
                release(visit);
            }
        }
        visit.in = in;
        visit.last = pos;
    }

    /** Por colarse: un golpe con lo que tenga en la mano, que no mata, y mala fama. */
    private static void slap(ServerPlayer player, FactionNpcEntity guard) {
        VISITS.get(player.getUUID()).sneaked = false;
        guard.swing(InteractionHand.MAIN_HAND);
        player.hurt(player.damageSources().mobAttack(guard), Math.min(Math.max(4.0F, player.getMaxHealth() * 0.2F), player.getHealth() - 1.0F));
        Reputation.add(player, guard.getKingdom(), SNEAK);
    }

    private static boolean isEnemy(ServerPlayer player, Kingdom kingdom) {
        return kingdom.hates(player) || Reputation.get(player, kingdom) <= Reputation.OUTLAW
                || !player.serverLevel().getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(24.0), n -> n.isGuard() && n.getTarget() == player).isEmpty();
    }

    private static void refuse(ServerPlayer player, FactionNpcEntity guard) {
        say(guard, "niega");
        player.displayClientMessage(Component.translatable("pa.revision.negado").withStyle(ChatFormatting.RED), false);
        Crimes.caught(player, guard);
    }

    private static void say(FactionNpcEntity guard, String what) {
        Speech.say(guard, Component.translatable("pa.revision." + what + "." + guard.getRandom().nextInt(LINES)));
    }

    private static void release(Visit visit) {
        release(visit, null);
    }

    private static void release(Visit visit, @Nullable String why) {
        if (visit.guard != null) {
            DUTY.remove(visit.guard);
        }
        visit.ask(why);
    }

    private static void end(ServerPlayer player) {
        Visit visit = VISITS.remove(player.getUUID());
        if (visit != null) {
            release(visit);
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player);
        }
    }
}
