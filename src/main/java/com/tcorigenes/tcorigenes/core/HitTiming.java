// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los golpes de las criaturas lastiman cuando termina el movimiento, no cuando empieza (pedido de alejandr0), y solo si el blanco sigue al alcance y adelante: se pueden esquivar. El ataque comun de
 * Minecraft pega en el mismo tick en que levanta el brazo: ese golpe se frena, y se repite cuando la animacion llega al final (golpes.json, de tools/gen_hit_timing.py). Las criaturas que ya
 * traen su propio momento no pasan por aca, y las que lastiman con tocarlas siguen igual.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class HitTiming {
    /** Lo que dura el movimiento del brazo en las criaturas comunes. */
    private static final int COMMON = 6;
    private static final Map<String, Integer> TICKS = read();
    private static final Set<String> TOUCH = Set.of("minecraft:silverfish", "minecraft:endermite", "minecraft:slime", "minecraft:magma_cube", "minecraft:blaze", "minecraft:bee", "scary_mobs:beholder");
    /** Las pesadas no se acomodan: giran despacio, y con el golpe ya lanzado casi nada. En grados por tick. */
    private static final Set<String> HEAVY = Set.of("born_in_chaos_v1:zombie_bruiser", "born_in_chaos_v1:pumpkin_bruiser");
    private static final float HEAVY_TURN = 5.0F, HEAVY_SWING_TURN = 1.0F, HEAVY_FRONT = 38.0F;
    private static final double HEAVY_NEAR = 7.0;

    private record Swing(Mob mob, LivingEntity target, double reach, int lands) {
    }

    private static final List<Swing> SWINGS = new ArrayList<>();
    /** Hacia donde miraba en el tick anterior cada una de las pesadas que pelea. */
    private static final Map<Mob, Float> FACING = new WeakHashMap<>();
    @Nullable
    private static Mob starting;
    private static LivingEntity aimed;
    private static double reach;
    @Nullable
    private static Mob landing;

    private HitTiming() {
    }

    private static Map<String, Integer> read() {
        Map<String, Integer> out = new HashMap<>();
        try (var in = HitTiming.class.getResourceAsStream("/data/tcorigenes/golpes.json"); var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsInt()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }

    private static String id(Mob mob) {
        return ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()).toString();
    }

    /** Lo llama el ataque comun (SwingGoalMixin y SwingBrainMixin) justo antes de pegar; reach, al cuadrado. */
    public static void begin(Mob mob, LivingEntity target, double reachSquared) {
        if (!mob.level().isClientSide() && !TOUCH.contains(id(mob))) {
            starting = mob;
            aimed = target;
            reach = reachSquared;
        }
    }

    public static void end() {
        starting = null;
        aimed = null;
    }

    /** El golpe que ya habia empezado esta cayendo ahora: la animacion no se repite. */
    public static boolean isLanding(Entity mob) {
        return landing == mob;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (starting == null || event.getEntity() != aimed || event.getSource().getDirectEntity() != starting) {
            return;
        }
        Mob mob = starting;
        event.setCanceled(true);
        if (SWINGS.stream().noneMatch(s -> s.mob == mob)) {
            SWINGS.add(new Swing(mob, aimed, reach, mob.tickCount + TICKS.getOrDefault(id(mob), COMMON) + 1));
        }
    }

    private static boolean reaches(Swing swing) {
        return swing.mob.getPerceivedTargetDistanceSquareForMeleeAttack(swing.target) <= swing.reach && swing.mob.hasLineOfSight(swing.target)
                && FacingAttacks.off(swing.mob, swing.target) <= (FACING.containsKey(swing.mob) ? HEAVY_FRONT : FacingAttacks.FRONT);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        FACING.entrySet().removeIf(e -> !fights(e.getKey()));
        FACING.replaceAll((mob, before) -> {
            float yaw = Mth.approachDegrees(before, mob.getYRot(), SWINGS.stream().anyMatch(s -> s.mob == mob) ? HEAVY_SWING_TURN : HEAVY_TURN);
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.yHeadRot = Mth.approachDegrees(yaw, mob.yHeadRot, 35.0F);
            return yaw;
        });
        for (Swing swing : List.copyOf(SWINGS)) {
            if (!swing.mob.isAlive() || !swing.target.isAlive() || swing.mob.level() != swing.target.level()) {
                SWINGS.remove(swing);
            } else if (swing.mob.tickCount >= swing.lands) {
                SWINGS.remove(swing);
                if (reaches(swing)) {
                    landing = swing.mob;
                    try {
                        swing.mob.doHurtTarget(swing.target);
                    } finally {
                        landing = null;
                    }
                }
            }
        }
    }

    private static boolean fights(Mob mob) {
        return mob.isAlive() && mob.getTarget() != null && mob.distanceToSqr(mob.getTarget()) < HEAVY_NEAR * HEAVY_NEAR;
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide() && mob.getTarget() != null && !FACING.containsKey(mob) && HEAVY.contains(id(mob)) && fights(mob)) {
            FACING.put(mob, mob.getYRot());
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        SWINGS.clear();
        FACING.clear();
    }
}
