// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El golpe impulsado: siempre es critico y hace el doble, a cambio de pegar un 35% mas lento e irse hacia adelante sin poder doblar casi (client.ImpulseKey). Con una espada
 * comun ademas tiene su propia animacion. Cansa como cinco golpes (client.Effort), no se puede repetir hasta los 10 segundos, y en los 3 que siguen se camina un 30%
 * mas lento, que se va de a poco en uno mas.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class ImpulsedStrike {
    private static final UUID SLOW_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000091");
    private static final double SLOW = -0.35;
    private static final float CRITICAL = 2.0F;
    private static final UUID TIRED_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000092");
    private static final double TIRED = -0.30;
    private static final int COOLDOWN = 200, HEAVY = 60, RECOVER = 20, STEP = 4;
    /** Cuando dio el ultimo, en el servidor; y el del jugador de este cliente. */
    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static long myLast = Long.MIN_VALUE;
    /** Hasta que tick le dura el golpe a cada uno, en el servidor. */
    private static final Map<UUID, Long> STRIKING = new HashMap<>();
    /** Lo mismo para el jugador de este cliente. */
    private static long mine;

    private static boolean looked;
    private static Method attributes, attack, category, twoHanded, hitbox, multiplier, angle, upswing, swingSound, impactSound, conditions;
    private static Constructor<?> newAttack, newHand;

    private ImpulsedStrike() {
    }

    public static boolean isStriking(Player player) {
        long until = player.level().isClientSide() ? player.isLocalPlayer() ? mine : 0L : STRIKING.getOrDefault(player.getUUID(), 0L);
        return player.level().getGameTime() < until;
    }

    /** Ya descanso del anterior. */
    public static boolean isReady(Player player) {
        long last = player.level().isClientSide() ? myLast : LAST.getOrDefault(player.getUUID(), Long.MIN_VALUE), now = player.level().getGameTime();
        // el servidor perdona unos ticks de demora; un reloj que fue para atras es otro mundo
        return last == Long.MIN_VALUE || now < last || now - last >= COOLDOWN - (player.level().isClientSide() ? 0 : 5);
    }

    /** Lo que le pesa todavia: entero al principio, y despues se va. */
    private static void tire(Player player) {
        Long last = LAST.get(player.getUUID());
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (last == null || speed == null) {
            return;
        }
        long since = player.level().getGameTime() - last;
        if (since >= 0 && since <= HEAVY && speed.getModifier(TIRED_ID) != null || since > HEAVY && since < HEAVY + RECOVER && since % STEP != 0) {
            return;
        }
        speed.removeModifier(TIRED_ID);
        if (since < 0 || since >= HEAVY + RECOVER) {
            LAST.remove(player.getUUID());
            return;
        }
        double left = since <= HEAVY ? 1.0 : 1.0 - (since - HEAVY) / (double) RECOVER;
        speed.addTransientModifier(new AttributeModifier(TIRED_ID, "Golpe impulsado", TIRED * left, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** Desde que aprieta la tecla hasta que puede volver a golpear. */
    public static void start(Player player) {
        slow(player, true);
        long until = player.level().getGameTime() + (long) Math.ceil(player.getCurrentItemAttackStrengthDelay());
        if (player.level().isClientSide()) {
            mine = until;
            myLast = player.level().getGameTime();
        } else {
            LAST.put(player.getUUID(), player.level().getGameTime());
            STRIKING.put(player.getUUID(), until + 3); // lo que tarde en llegar el golpe
            player.level().playSound(null, player, SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.35F, 1.5F);
        }
    }

    private static void slow(Player player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed != null) {
            speed.removeModifier(SLOW_ID);
            if (on) {
                speed.addTransientModifier(new AttributeModifier(SLOW_ID, "Golpe impulsado", SLOW, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase == TickEvent.Phase.END && !player.level().isClientSide()) {
            tire(player);
        }
        if (event.phase != TickEvent.Phase.END || isStriking(player)) {
            return;
        }
        if (player.level().isClientSide() ? player.isLocalPlayer() && mine != 0L : STRIKING.remove(player.getUUID()) != null) {
            mine = player.level().isClientSide() ? 0L : mine;
            slow(player, false);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCritical(CriticalHitEvent event) {
        if (isStriking(event.getEntity())) {
            event.setDamageModifier(Math.max(event.getDamageModifier(), CRITICAL));
            event.setResult(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STRIKING.remove(event.getEntity().getUUID());
        LAST.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- Better Combat

    /** El golpe que Better Combat iba a dar (un AttackHand), con la animacion del impulsado si es una espada de una mano; en lo demas queda igual. */
    public static Object animated(Object hand) {
        try {
            if (!looked) {
                looked = true;
                Class<?> hands = hand.getClass();
                attributes = hands.getMethod("attributes");
                attack = hands.getMethod("attack");
                Class<?> weapon = attributes.getReturnType(), swing = attack.getReturnType();
                category = weapon.getMethod("category");
                twoHanded = weapon.getMethod("isTwoHanded");
                conditions = swing.getMethod("conditions");
                hitbox = swing.getMethod("hitbox");
                multiplier = swing.getMethod("damageMultiplier");
                angle = swing.getMethod("angle");
                upswing = swing.getMethod("upswing");
                swingSound = swing.getMethod("swingSound");
                impactSound = swing.getMethod("impactSound");
                newAttack = swing.getConstructor(conditions.getReturnType(), hitbox.getReturnType(), double.class, double.class, double.class, String.class, swingSound.getReturnType(), impactSound.getReturnType());
                newHand = hands.getConstructor(swing, hands.getMethod("combo").getReturnType(), boolean.class, weapon, hands.getMethod("itemStack").getReturnType());
            }
            if (newHand == null || !"sword".equals(category.invoke(attributes.invoke(hand))) || (boolean) twoHanded.invoke(attributes.invoke(hand)) || (boolean) hand.getClass().getMethod("isOffHand").invoke(hand)) {
                return hand;
            }
            Object was = attack.invoke(hand);
            Object now = newAttack.newInstance(conditions.invoke(was), hitbox.invoke(was), multiplier.invoke(was), angle.invoke(was), upswing.invoke(was), "tcorigenes:golpe_impulsado", swingSound.invoke(was), impactSound.invoke(was));
            return newHand.newInstance(now, hand.getClass().getMethod("combo").invoke(hand), false, attributes.invoke(hand), hand.getClass().getMethod("itemStack").invoke(hand));
        } catch (ReflectiveOperationException | RuntimeException changed) {
            return hand; // otra version de Better Combat: pega igual, con la animacion de siempre
        }
    }
}
