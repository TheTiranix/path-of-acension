// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core.capability.event;

import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.core.Race;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La rata humana: ni los venenos comunes, ni el wither, ni el hambre de una comida podrida le hacen nada, y se las arregla con un tercio de la comida y el agua. */
@EventBusSubscriber(modid = "tcorigenes")
public final class RatRules {
    /** El sigilo con el que nace (ver core.Stealth). */
    public static final double STEALTH = 10.0;
    /** Lo que se ahorra de hambre y de sed. */
    private static final float SPARES = 0.65F;
    private static final Set<MobEffect> IMMUNE = Set.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.HUNGER);
    /** El cansancio de hambre y de sed que tenia el tick anterior. */
    private static final Map<UUID, float[]> BEFORE = new HashMap<>();

    private RatRules() {
    }

    /** Lo que le subio el cansancio (que es lo que despues baja las barras) se le devuelve casi todo. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!isRat(player)) {
            BEFORE.remove(player.getUUID());
            return;
        }
        boolean thirst = TanCompat.isLoaded();
        float food = player.getFoodData().getExhaustionLevel(), water = thirst ? TanCompat.thirstExhaustion(player) : 0.0F;
        float[] before = BEFORE.computeIfAbsent(player.getUUID(), id -> new float[] {food, water});
        if (food > before[0]) {
            player.getFoodData().addExhaustion((before[0] - food) * SPARES);
        }
        if (water > before[1]) {
            TanCompat.addThirstExhaustion(player, (before[1] - water) * SPARES);
        }
        before[0] = player.getFoodData().getExhaustionLevel();
        before[1] = thirst ? TanCompat.thirstExhaustion(player) : 0.0F;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BEFORE.remove(event.getEntity().getUUID());
    }

    public static boolean isRat(Player player) {
        return EnderWarriorSize.raceOf(player) == Race.RATA;
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player player && IMMUNE.contains(event.getEffectInstance().getEffect()) && isRat(player)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().is(DamageTypes.WITHER) && isRat(player)) {
            event.setCanceled(true);
        }
    }
}
