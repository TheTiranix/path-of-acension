// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.core.WeaponWeights;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Que llevan puesto los guardias de cada reino: armas y armaduras de verdad, de las que tambien puede usar un jugador, de nivel medio.
 * Si falta el mod de alguna pieza va la de hierro.
 */
public final class GuardGear {
    /** armor lleva %s donde va el nombre de la pieza. */
    private record Suit(int weight, String armor, List<String> weapons) {
    }

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    /** Uno de cada doce, en cualquier reino, es un veterano. */
    private static final Suit VETERAN = suit(0, "minecraft:diamond_%s", "minecraft:diamond_sword", "vtaw_mw:diamond_longsword", "vtaw_mw:diamond_halberd");

    private GuardGear() {
    }

    private static Suit suit(int weight, String armor, String... weapons) {
        return new Suit(weight, armor, List.of(weapons));
    }

    private static List<Suit> suits(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1 -> List.of(
                    suit(6, "minecraft:iron_%s", "minecraft:iron_sword", "vtaw_mw:iron_longsword", "vtaw_mw:iron_halberd"),
                    suit(4, "testamentodelacarne:sapphire_%s", "testamentodelacarne:sapphire_sword", "testamentodelacarne:sapphire_longsword", "testamentodelacarne:sapphire_halberd"));
            case PATER_2 -> List.of(
                    suit(5, "aether:zanite_%s", "aether:zanite_sword", "basicweapons:iron_spear"),
                    suit(5, "minecraft:golden_%s", "basicweapons:golden_glaive", "aether:zanite_sword"));
            case FILIS -> List.of(
                    suit(7, "valoria:samurai_%s", "valoria:iron_katana", "vtaw_mw:iron_glaive", "valoria:samurai_katana"),
                    suit(3, "minecraft:iron_%s", "valoria:iron_katana", "basicweapons:iron_spear"));
            case DEIROS_1 -> List.of(
                    suit(6, "more_useful_copper:copper_%s", "basicweapons:stone_spear", "more_useful_copper:copper_axe", "more_useful_copper:copper_sword"),
                    suit(4, "mekanismtools:bronze_%s", "mekanismtools:bronze_sword", "mekanismtools:bronze_axe", "basicweapons:stone_spear"));
            case DEIROS_2 -> List.of(
                    suit(6, "testamentodelacarne:black_steel_%s", "cataclysm:black_steel_sword", "testamentodelacarne:black_steel_halberd", "testamentodelacarne:black_steel_battleaxe"),
                    suit(4, "born_in_chaos_v1:dark_metal_armor_%s", "born_in_chaos_v1:sharpened_dark_metal_sword", "cataclysm:black_steel_axe"));
            case LUNA -> List.of(
                    suit(6, "iceandfire:armor_silver_metal_%s", "iceandfire:silver_sword", "iceandfire:silver_axe", "testamentodelacarne:sapphire_spear"),
                    suit(4, "testamentodelacarne:sapphire_%s", "testamentodelacarne:sapphire_glaive", "iceandfire:silver_sword"));
            case MEIDRIS_1 -> List.of(
                    suit(6, "twilightforest:ironwood_%s", "twilightforest:ironwood_sword", "twilightforest:ironwood_axe", "basicweapons:iron_spear"),
                    suit(4, "minecraft:chainmail_%s", "minecraft:iron_axe", "basicweapons:iron_spear"));
            case MEIDRIS_2 -> List.of(
                    suit(7, "twilightforest:steeleaf_%s", "twilightforest:steeleaf_sword", "testamentodelacarne:steeleaf_katana"),
                    suit(3, "twilightforest:ironwood_%s", "twilightforest:steeleaf_sword", "basicweapons:iron_spear"));
            case HEREJE -> List.of(
                    suit(4, "testamentodelacarne:dark_chainmail_%s", "vtaw_mw:iron_battleaxe", "minecraft:iron_axe"),
                    suit(3, "mekanismtools:steel_%s", "mekanismtools:steel_axe", "basicweapons:iron_hammer"),
                    suit(3, "minecraft:chainmail_%s", "minecraft:iron_axe", "vtaw_mw:iron_battleaxe"));
            case TEMPO -> List.of(
                    suit(5, "mekanismtools:bronze_%s", "mekanismtools:bronze_sword"),
                    suit(5, "minecraft:iron_%s", "minecraft:iron_sword"));
        };
    }

    /** Viste a un guardia. Siempre lo mismo para el mismo guardia, y nada de esto cae al morir. */
    public static void equip(FactionNpcEntity guard) {
        dress(guard, guard.getKingdom(), RandomSource.create(guard.getUUID().getLeastSignificantBits()));
        giveOffhand(guard);
    }

    /** El mago no lleva armadura: con 50 de fuerza, como un ritualista, una de metal no lo dejaria moverse. */
    public static void giveStaff(FactionNpcEntity mage) {
        put(mage, EquipmentSlot.MAINHAND, switch (mage.getKingdom()) {
            case HEREJE, PATER_2 -> "irons_spellbooks:ice_staff";
            case DEIROS_2, LUNA -> "irons_spellbooks:blood_staff";
            default -> "irons_spellbooks:graybeard_staff";
        }, "minecraft:blaze_rod");
    }

    /**
     * Escudo o una segunda arma en la otra mano, si entre las dos no pasan de los 100 de fuerza que tambien es el limite de un jugador: con un arma de dos
     * manos no va nada mas.
     */
    public static void giveOffhand(FactionNpcEntity guard) {
        int roll = Math.floorMod(guard.getUUID().hashCode() >>> 11, 100);
        String shield = guard.getKingdom() == Kingdom.DEIROS_2 ? "cataclysm:black_steel_targe" : "minecraft:shield";
        if (roll < (guard.isArcher() ? 35 : 50)) {
            put(guard, EquipmentSlot.OFFHAND, shield, "minecraft:shield");
        } else if (roll < 75 && !guard.isArcher()) {
            guard.setItemSlot(EquipmentSlot.OFFHAND, guard.getMainHandItem().copy());
        }
        if (WeaponWeights.totalWeight(guard) > 100 || WeaponWeights.isTwoHanded(guard.getMainHandItem())) {
            guard.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        guard.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    /** Un traje completo del reino con su arma, para un guardia o para un soporte de armadura. */
    public static void dress(LivingEntity guard, Kingdom kingdom, RandomSource random) {
        List<Suit> suits = suits(kingdom);
        Suit suit = VETERAN;
        if (random.nextInt(12) != 0) {
            int roll = random.nextInt(suits.stream().mapToInt(Suit::weight).sum());
            int i = 0;
            while (roll >= suits.get(i).weight) {
                roll -= suits.get(i++).weight;
            }
            suit = suits.get(i);
        }
        for (int i = 0; i < SLOTS.length; i++) {
            String piece = i == 0 && suit.armor.startsWith("valoria:samurai") ? "kabuto" : PIECES[i];
            put(guard, SLOTS[i], String.format(suit.armor, piece), "minecraft:iron_" + PIECES[i]);
        }
        put(guard, EquipmentSlot.MAINHAND, suit.weapons.get(random.nextInt(suit.weapons.size())), "minecraft:iron_sword");
    }

    public static void giveBow(FactionNpcEntity guard) {
        put(guard, EquipmentSlot.MAINHAND, "minecraft:bow", "minecraft:bow");
        guard.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        giveOffhand(guard);
    }

    private static void put(LivingEntity guard, EquipmentSlot slot, String id, String fallback) {
        ResourceLocation key = new ResourceLocation(id);
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(ForgeRegistries.ITEMS.containsKey(key) ? key : new ResourceLocation(fallback)));
        guard.setItemSlot(slot, stack.isEmpty() ? new ItemStack(Items.IRON_SWORD) : stack);
        if (guard instanceof Mob mob) {
            mob.setDropChance(slot, 0.0F);
        }
    }
}
