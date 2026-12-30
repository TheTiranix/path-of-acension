// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tudominio.elementaldamage.ModAttributes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import com.tcorigenes.tcorigenes.core.AutomataBattery;
import com.tcorigenes.tcorigenes.attributes.OriginBonuses;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Pedido de alejandr0: las maquinas de Mekanism en manos del Autómata, su raza "hermana". Cada pieza de MekaSuit le protege un 50% mas de lo que protege, y el arco electrico y el desensamblador
 * atomico le pegan, tensan y golpean un 25% mas. El mismo item es igual para TODOS, asi que no va en ItemAttributeModifierEvent: se mira cada tick que tiene puesto y se suma
 * como atributo del JUGADOR (igual que el resto de bonos de raza, ver RaceAttributeManager/OriginBonuses).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class AutomataMachineArmor {
    private static final String SUIT = "mekanism:mekasuit_";
    private static final double SUIT_BONUS = 0.50;
    /** Las armas que le rinden mas, y cuanto. */
    private static final String BOW = "mekanism:electric_bow", DISASSEMBLER = "mekanism:atomic_disassembler";
    private static final double WEAPON_BONUS = 0.25;
    private static final UUID DRAW_ID = UUID.nameUUIDFromBytes("tcorigenes:automata_machine_draw".getBytes(StandardCharsets.UTF_8));
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private AutomataMachineArmor() {
    }

    public static boolean isHolding(Player player, String item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
        return id != null && id.toString().equals(item);
    }

    /** Lo que le pega de mas la flecha que sale del arco electrico. */
    public static float shotBonus(Player player) {
        return isHolding(player, BOW) ? 1.0F + (float) WEAPON_BONUS : 1.0F;
    }

    private static UUID id(String what, EquipmentSlot slot) {
        return UUID.nameUUIDFromBytes(("tcorigenes:automata_machine_" + what + ":" + slot.getName()).getBytes(StandardCharsets.UTF_8));
    }

    /** La mitad de lo que da esa pieza de MekaSuit; 0 si lo que lleva es otra cosa. */
    private static double extra(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        ResourceLocation id = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.toString().startsWith(SUIT)) {
            return 0.0;
        }
        double own = 0.0;
        for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(attribute)) {
            own += modifier.getOperation() == AttributeModifier.Operation.ADDITION ? modifier.getAmount() : 0.0;
        }
        return own * SUIT_BONUS;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        boolean automata = AutomataBattery.isAutomata(player);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack worn = player.getItemBySlot(slot);
            put(player.getAttribute(Attributes.ARMOR), id("armor", slot), automata ? extra(worn, slot, Attributes.ARMOR) : 0.0);
            put(player.getAttribute(Attributes.ARMOR_TOUGHNESS), id("toughness", slot), automata ? extra(worn, slot, Attributes.ARMOR_TOUGHNESS) : 0.0);
            put(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), id("knockback", slot), automata ? extra(worn, slot, Attributes.KNOCKBACK_RESISTANCE) : 0.0);
        }
        boolean bow = automata && isHolding(player, BOW), blade = automata && isHolding(player, DISASSEMBLER);
        put(player.getAttribute(ModAttributes.DRAW_SPEED.get()), DRAW_ID, bow || blade ? WEAPON_BONUS : 0.0);
        OriginBonuses.set(player, "machine", Attributes.ATTACK_SPEED, bow || blade ? WEAPON_BONUS : 0.0);
        OriginBonuses.set(player, "machine", Attributes.ATTACK_DAMAGE, bow || blade ? WEAPON_BONUS : 0.0);
    }

    private static void put(AttributeInstance instance, UUID id, double amount) {
        AttributeModifier now = instance == null ? null : instance.getModifier(id);
        if (instance == null || Math.abs((now == null ? 0.0 : now.getAmount()) - amount) < 1.0E-6) {
            return;
        }
        instance.removeModifier(id);
        if (amount > 0.0) {
            instance.addTransientModifier(new AttributeModifier(id, "Autómata: máquinas", amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
