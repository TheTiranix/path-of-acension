// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** El critico de caer sobre el enemigo se paga: 30% menos de velocidad, que se va yendo en dos segundos, y el golpe siguiente tarda un 10% mas en estar listo. */
@EventBusSubscriber(modid = "tcorigenes")
public final class JumpCrit {
    private static final int LASTS = 40, STEP = 4;
    private static final double SLOW = 0.30, WAIT = 0.10;
    private static final UUID SPEED_ID = UUID.fromString("77aa0000-0003-4003-8003-0000000000c1"), ATTACK_ID = UUID.fromString("77aa0000-0003-4003-8003-0000000000c2");
    /** En que tick suyo fue el ultimo. */
    private static final Map<UUID, Integer> LANDED = new HashMap<>();

    private JumpCrit() {
    }

    private static void set(Player player, Attribute attribute, UUID id, double amount) {
        AttributeInstance value = player.getAttribute(attribute);
        if (value != null) {
            value.removeModifier(id);
            if (amount != 0.0) {
                value.addTransientModifier(new AttributeModifier(id, "Critico con salto", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    /** El golpe siguiente ya salio. Va antes del critico: si tambien lo es, vuelve a empezar. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LANDED.containsKey(player.getUUID())) {
            set(player, Attributes.ATTACK_SPEED, ATTACK_ID, 0.0);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCritical(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.isVanillaCritical() && event.getResult() != Event.Result.DENY) {
            LANDED.put(player.getUUID(), player.tickCount);
            set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, -SLOW);
            set(player, Attributes.ATTACK_SPEED, ATTACK_ID, 1.0 / (1.0 + WAIT) - 1.0);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (LANDED.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Integer landed = LANDED.get(player.getUUID());
        if (landed == null) {
            return;
        }
        int since = player.tickCount - landed;
        if (since < 0 || since >= LASTS) {
            LANDED.remove(player.getUUID());
            set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.0);
            set(player, Attributes.ATTACK_SPEED, ATTACK_ID, 0.0);
        } else if (since > 0 && since % STEP == 0) {
            set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, -SLOW * (LASTS - since) / LASTS);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LANDED.remove(event.getEntity().getUUID());
    }
}
