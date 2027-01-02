// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * Las cuatro puertas de la muralla. En cada una montan guardia dos arcangeles: al que Pater quiere lo saludan, a los demas les avisan dos veces, y a quien pasa igual
 * (por la puerta o volando por encima) lo persiguen hasta borrarlo o hasta que sale.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class GateGuards {
    /** El favor con Pater que hace falta para entrar. */
    private static final int FAVOR = 1000;
    private static final double GREET = 30.0, STOP = 17.0, FORGET = 75.0;
    /** Una puerta sin guardias porque alguien los vencio: un dia. Y lo que dura una ofensa. */
    private static final int FALLEN = 24000, GRUDGE = 1200;
    private static final Set<Race> KNOWN_RACES = EnumSet.of(Race.ANGEL, Race.DEMONIO, Race.HEREJE, Race.DEVOTO, Race.SIERVO_DE_LA_LUNA, Race.AUTOMATA);

    /** Lo que ya paso entre un jugador y las puertas: cuantos avisos lleva, hasta cuando lo buscan por haberles pegado y por donde va la charla. */
    private static final class Visit {
        private int warned, talk;
        private long grudge = Long.MIN_VALUE;
        /** Cuantos bajaron del cielo por el, y cuando: vencidos esos dos, no baja otro por un dia. */
        private int sent;
        private long sentAt;
        private boolean greeted, hunted;
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    private static final Map<BlockPos, ArchangelEntity> GUARDS = new HashMap<>();
    private static final Map<BlockPos, Long> EMPTY_UNTIL = new HashMap<>();

    private GateGuards() {
    }

    private static Visit of(ServerPlayer player) {
        return VISITS.computeIfAbsent(player.getUUID(), id -> new Visit());
    }

    private static boolean isWelcome(ServerPlayer player) {
        return player.isCreative() || FavorManager.getFavor(player, Deity.PATER) >= FAVOR;
    }

    /** Lo buscan: entro sin permiso y sigue adentro, o les pego. */
    static boolean isHunted(ServerPlayer player, ArchangelEntity guard) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || player.level() != guard.level() || player.isRemoved()) {
            return false;
        }
        return of(player).grudge > player.level().getGameTime() || !isWelcome(player) && HeavenShape.isPerfect(player.getBlockX(), player.getBlockZ());
    }

    static void offend(ServerPlayer player) {
        of(player).grudge = player.level().getGameTime() + GRUDGE;
    }

    /** Pelear con uno es pelear con todos los que lo ven. */
    static void alert(ArchangelEntity struck, ServerPlayer player) {
        for (ArchangelEntity guard : struck.level().getEntitiesOfClass(ArchangelEntity.class, struck.getBoundingBox().inflate(90.0))) {
            if (guard.getTarget() == null) {
                guard.setTarget(player);
            }
        }
    }

    static void fallen(ArchangelEntity guard, ServerLevel level) {
        if (guard.post() != null) {
            EMPTY_UNTIL.put(guard.post(), level.getGameTime() + FALLEN);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        VISITS.clear();
        GUARDS.clear();
        EMPTY_UNTIL.clear();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != DimensionTravelCommand.HEAVEN || level.getGameTime() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isAlive()) {
                visit(level, player);
            }
        }
    }

    private static void visit(ServerLevel level, ServerPlayer player) {
        Direction gate = Direction.getNearest(player.getX(), 0.0, player.getZ());
        Vec3 door = Vec3.atBottomCenterOf(new BlockPos(gate.getStepX() * HeavenShape.GATE_POST_U, HeavenShape.GROUND + 1, gate.getStepZ() * HeavenShape.GATE_POST_U));
        double away = player.position().distanceTo(door);
        if (away < 140.0) {
            station(level, gate, 1);
            station(level, gate, -1);
        }
        Visit visit = of(player);
        boolean inside = HeavenShape.isPerfect(player.getBlockX(), player.getBlockZ());
        if (away > FORGET && !inside) {
            visit.warned = 0;
            visit.greeted = visit.hunted = false;
        }
        if (isWelcome(player)) {
            if (away < GREET && !visit.greeted) {
                visit.greeted = true;
                say(player, speaker(level, player), HeavenEvents.isAwake(level) ? "despierto" : "saludo." + pick(player, 3));
            }
            return;
        }
        if (inside) {
            punish(level, player, visit);
        } else if (away < STOP && visit.warned < 2) {
            visit.warned = 2;
            ArchangelEntity guard = speaker(level, player);
            if (guard != null) {
                guard.halt();
            }
            say(player, guard, "ultima");
            player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 80, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("pa.arcangel.titulo.2", FavorManager.getFavor(player, Deity.PATER), FAVOR).withStyle(ChatFormatting.GOLD)));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("pa.arcangel.titulo").withStyle(ChatFormatting.RED)));
        } else if (away < GREET && visit.warned < 1) {
            visit.warned = 1;
            ArchangelEntity guard = speaker(level, player);
            if (guard != null) {
                guard.halt();
            }
            say(player, guard, "advertencia." + pick(player, 3));
        }
    }

    private static int pick(ServerPlayer player, int count) {
        return 1 + player.getRandom().nextInt(count);
    }

    /** Uno de los dos de esa puerta, si le corresponde y no esta. */
    private static void station(ServerLevel level, Direction gate, int side) {
        Direction across = gate.getClockWise();
        BlockPos post = new BlockPos(gate.getStepX() * HeavenShape.GATE_POST_U + across.getStepX() * side * HeavenShape.GATE_POST_SIDE, HeavenShape.GROUND + 1,
                gate.getStepZ() * HeavenShape.GATE_POST_U + across.getStepZ() * side * HeavenShape.GATE_POST_SIDE);
        ArchangelEntity there = GUARDS.get(post);
        if (there != null && !there.isRemoved() || EMPTY_UNTIL.getOrDefault(post, 0L) > level.getGameTime() || !level.isPositionEntityTicking(post)) {
            return;
        }
        ArchangelEntity guard = create(level, Vec3.atBottomCenterOf(post), Component.translatable("pa.arcangel.nombre." + gate.getName()));
        if (guard != null) {
            guard.station(post, gate.toYRot());
            GUARDS.put(post, guard);
            level.addFreshEntity(guard);
        }
    }

    @Nullable
    private static ArchangelEntity create(ServerLevel level, Vec3 at, Component name) {
        ArchangelEntity guard = ModEntityTypes.ARCANGEL.get().create(level);
        if (guard != null) {
            guard.moveTo(at.x, at.y, at.z);
            guard.setCustomName(name);
            guard.setHealth(guard.getMaxHealth());
        }
        return guard;
    }

    private static void punish(ServerLevel level, ServerPlayer player, Visit visit) {
        int after = 0;
        for (ArchangelEntity guard : level.getEntitiesOfClass(ArchangelEntity.class, player.getBoundingBox().inflate(170.0))) {
            if (guard.getTarget() == null) {
                guard.setTarget(player);
            }
            after += guard.getTarget() == player ? 1 : 0;
        }
        if (!visit.hunted) {
            visit.hunted = true;
            say(player, speaker(level, player), "castigo." + pick(player, 2));
        }
        if (visit.sent > 0 && level.getGameTime() - visit.sentAt > FALLEN) {
            visit.sent = 0;
        }
        for (; after < 2 && visit.sent < 2; after++) { // lejos de las puertas bajan del cielo
            visit.sent++;
            visit.sentAt = level.getGameTime();
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            Vec3 at = player.position().add(16.0 * Math.cos(angle), 10.0, 16.0 * Math.sin(angle));
            ArchangelEntity guard = create(level, at, Component.translatable("entity.tcorigenes.arcangel"));
            if (guard != null) {
                guard.setTarget(player);
                level.addFreshEntity(guard);
                HeavenGate.strike(level, BlockPos.containing(at), true);
            }
        }
    }

    // ------------------------------------------------------------------ lo que dicen

    @Nullable
    private static ArchangelEntity speaker(ServerLevel level, ServerPlayer player) {
        return level.getNearestEntity(level.getEntitiesOfClass(ArchangelEntity.class, new AABB(player.blockPosition()).inflate(60.0)),
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight().range(80.0), player, player.getX(), player.getY(), player.getZ());
    }

    private static void say(ServerPlayer player, @Nullable ArchangelEntity guard, String line, Object... args) {
        Component name = guard == null ? Component.translatable("entity.tcorigenes.arcangel") : guard.getDisplayName();
        player.sendSystemMessage(Component.empty().append(name.copy().withStyle(ChatFormatting.GOLD)).append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                .append(Component.translatable("pa.arcangel." + line, args).withStyle(ChatFormatting.YELLOW)));
        player.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 0.8F, 0.55F);
    }

    /** Clic derecho: al que puede entrar le cuentan algo distinto cada vez (primero, lo que piensan de su raza); al que no, le dicen lo que le falta. */
    static void talk(ServerPlayer player, ArchangelEntity guard) {
        Visit visit = of(player);
        int turn = visit.talk++;
        if (!isWelcome(player)) {
            say(player, guard, "rechazo." + (1 + turn % 3), FAVOR - FavorManager.getFavor(player, Deity.PATER));
            return;
        }
        Race race = FavorManager.getFavorRace(player);
        if (turn == 0 && KNOWN_RACES.contains(race)) {
            say(player, guard, "raza." + race.name().toLowerCase(java.util.Locale.ROOT));
            return;
        }
        say(player, guard, "charla." + (1 + Math.floorMod(turn, 8)));
    }
}
