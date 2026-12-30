// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.compat.MagicRestrictions;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lo que la clase le hace a la magia de Iron's Spellbooks. El Ritualista Arcano, de base: los hechizos vuelven un 75% antes, se lanzan en la mitad del tiempo y
 * tienen el doble de poder. A los demas los bastones les dan una quinta parte de lo que dicen.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class MageTraits {
    /** Sobre una base de 1: la espera se multiplica por 2 menos el total, y el tiempo de lanzamiento tambien. */
    private static final Map<String, Double> RITUALIST = Map.of("cooldown_reduction", 0.75, "cast_time_reduction", 0.50, "spell_power", 1.0);
    private static final double STAFF_SHARE = 0.2;

    private record Key(Attribute attribute, Operation operation) {
        UUID id() {
            return UUID.nameUUIDFromBytes(("tcorigenes:baston_" + ForgeRegistries.ATTRIBUTES.getKey(attribute) + operation).getBytes());
        }
    }

    /** Lo que se le esta descontando a cada uno por el baston que tiene en la mano. */
    private static final Map<UUID, Set<Key>> CUT = new HashMap<>();

    private MageTraits() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 5 != 0) {
            return;
        }
        boolean ritualist = MagicRestrictions.isRitualist(player);
        RITUALIST.forEach((name, amount) -> {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", name));
            if (attribute != null) {
                apply(player.getAttribute(attribute), UUID.nameUUIDFromBytes(("tcorigenes:ritualista_" + name).getBytes()), "Ritualista Arcano", ritualist ? amount : 0.0, Operation.MULTIPLY_BASE);
            }
        });
        Map<Key, Double> cuts = ritualist ? Map.of() : staffCuts(player);
        Set<Key> before = CUT.getOrDefault(player.getUUID(), Set.of());
        for (Key key : before) {
            if (!cuts.containsKey(key)) {
                apply(player.getAttribute(key.attribute), key.id(), "", 0.0, key.operation);
            }
        }
        cuts.forEach((key, amount) -> apply(player.getAttribute(key.attribute), key.id(), "Baston ajeno", amount, key.operation));
        if (cuts.isEmpty()) {
            CUT.remove(player.getUUID());
        } else {
            CUT.put(player.getUUID(), new HashSet<>(cuts.keySet()));
        }
    }

    private static Map<Key, Double> staffCuts(ServerPlayer player) {
        Map<Key, Double> cuts = new HashMap<>();
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!MagicRestrictions.isStaff(stack)) {
                continue;
            }
            stack.getAttributeModifiers(slot).forEach((attribute, modifier) -> {
                ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
                if (id == null || modifier.getAmount() <= 0.0 || !isMagic(id)) {
                    return;
                }
                double amount = modifier.getAmount();
                double cut = modifier.getOperation() == Operation.MULTIPLY_TOTAL ? (1.0 + amount * STAFF_SHARE) / (1.0 + amount) - 1.0 : -amount * (1.0 - STAFF_SHARE);
                cuts.merge(new Key(attribute, modifier.getOperation()), cut, Double::sum);
            });
        }
        return cuts;
    }

    private static boolean isMagic(ResourceLocation id) {
        return id.getNamespace().equals("irons_spellbooks") || id.getNamespace().equals("ars_nouveau") || id.getPath().contains("spell_power");
    }

    private static void apply(AttributeInstance attribute, UUID id, String name, double amount, Operation operation) {
        if (attribute == null) {
            return;
        }
        AttributeModifier old = attribute.getModifier(id);
        if (old != null && old.getAmount() == amount || old == null && amount == 0.0) {
            return;
        }
        if (old != null) {
            attribute.removeModifier(id);
        }
        if (amount != 0.0) {
            attribute.addTransientModifier(new AttributeModifier(id, name, amount, operation));
        }
    }
}
