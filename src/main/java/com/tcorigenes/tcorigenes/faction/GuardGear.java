// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import net.minecraft.world.item.enchantment.EnchantmentHelper;
import com.tcorigenes.tcorigenes.core.WeaponWeights;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Riches;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Que llevan puesto los guardias de cada reino: armas y armaduras de verdad, de las que tambien puede usar un jugador. Cuanto mas lejos del spawn, mejores
 * (ver Riches): lo mejor de todo recien aparece a 15000 bloques. Si falta el mod de alguna pieza va la de hierro.
 */
public final class GuardGear {
    /** armor lleva %s donde va el nombre de la pieza. */
    private record Suit(String armor, List<String> weapons) {
    }

    /** Lo comun del reino, lo bueno y lo mejor. */
    private record Armory(Suit plain, Suit good, Suit best) {
    }

    /** De cada doce guardias, cuantos llevan lo comun y cuantos lo bueno, en cada escalon de Riches; el resto, lo mejor que haya en ese lugar. */
    private static final int[] PLAIN = {11, 6, 2, 1, 0};
    private static final int[] GOOD = {0, 5, 8, 6, 2};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    /** El mejor equipado donde todavia no llega lo mejor de todo: hierro cerca del spawn, diamante despues. */
    private static final Suit CHIEF = suit("minecraft:iron_%s", "vtaw_mw:iron_longsword", "vtaw_mw:iron_halberd");
    private static final Suit VETERAN = suit("minecraft:diamond_%s", "minecraft:diamond_sword", "vtaw_mw:diamond_longsword", "vtaw_mw:diamond_halberd");
    private static final Suit BLACK_STEEL = suit("testamentodelacarne:black_steel_%s", "cataclysm:black_steel_sword", "testamentodelacarne:black_steel_halberd",
            "testamentodelacarne:black_steel_battleaxe");
    private static final Suit ARCANE = suit("testamentodelacarne:arcane_%s", "testamentodelacarne:arcane_sword", "testamentodelacarne:arcane_halberd",
            "testamentodelacarne:arcane_longsword");

    private static final Suit FIERY = suit("twilightforest:fiery_%s", "twilightforest:fiery_sword", "testamentodelacarne:fiery_halberd", "testamentodelacarne:fiery_longsword");
    private static final Suit WINTRY = suit("testamentodelacarne:wintry_%s", "testamentodelacarne:wintry_sword", "testamentodelacarne:wintry_halberd",
            "testamentodelacarne:wintry_battleaxe");

    /** Metales que no son de ningun reino en particular: cada tanto un guardia lleva uno de estos en vez del comun o del bueno de su ciudad. */
    private static final List<Suit> COMMON = List.of(suit("iceandfire:armor_copper_metal_%s", "iceandfire:copper_sword", "iceandfire:copper_axe", "vtaw_mw:iron_halberd"),
            suit("iceandfire:armor_silver_metal_%s", "iceandfire:silver_sword", "iceandfire:silver_axe", "basicweapons:iron_spear"));
    private static final List<Suit> FINE = List.of(suit("mekanismtools:osmium_%s", "mekanismtools:osmium_sword", "mekanismtools:osmium_axe", "vtaw_mw:diamond_halberd"),
            suit("mekanismtools:refined_obsidian_%s", "mekanismtools:refined_obsidian_sword", "mekanismtools:refined_obsidian_axe", "basicweapons:diamond_spear"),
            suit("mekanismtools:refined_glowstone_%s", "mekanismtools:refined_glowstone_sword", "mekanismtools:refined_glowstone_axe", "basicweapons:diamond_glaive"));

    private GuardGear() {
    }

    /** Lo otro que hay a la par de lo mejor: segun el reino, de fuego o de hielo. */
    private static Suit rare(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1, FILIS, DEIROS_1, DEIROS_2, TEMPO -> FIERY;
            case PATER_2, LUNA, MEIDRIS_1, MEIDRIS_2, HEREJE, NYTHROS_1, NYTHROS_2 -> WINTRY;
        };
    }

    private static Suit suit(String armor, String... weapons) {
        return new Suit(armor, List.of(weapons));
    }

    private static Armory armory(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1 -> new Armory(suit("minecraft:iron_%s", "minecraft:iron_sword", "vtaw_mw:iron_longsword", "vtaw_mw:iron_halberd"),
                    suit("testamentodelacarne:sapphire_%s", "testamentodelacarne:sapphire_sword", "testamentodelacarne:sapphire_longsword", "testamentodelacarne:sapphire_halberd"),
                    ARCANE);
            case PATER_2 -> new Armory(suit("minecraft:golden_%s", "basicweapons:golden_glaive", "basicweapons:iron_spear"),
                    suit("aether:zanite_%s", "aether:zanite_sword", "testamentodelacarne:zanite_spear"), ARCANE);
            case FILIS -> new Armory(suit("minecraft:iron_%s", "vtaw_mw:iron_katana", "basicweapons:iron_glaive", "basicweapons:iron_spear"),
                    suit("valoria:samurai_%s", "valoria:samurai_katana", "vtaw_mw:diamond_katana"),
                    suit("testamentodelacarne:black_steel_%s", "testamentodelacarne:black_steel_katana", "testamentodelacarne:black_steel_glaive"));
            case DEIROS_1 -> new Armory(suit("more_useful_copper:copper_%s", "basicweapons:stone_spear", "more_useful_copper:copper_axe", "more_useful_copper:copper_sword"),
                    suit("iceandfire:armor_copper_metal_%s", "iceandfire:copper_sword", "iceandfire:copper_axe", "basicweapons:diamond_spear"), BLACK_STEEL);
            case DEIROS_2 -> new Armory(suit("minecraft:chainmail_%s", "vtaw_mw:iron_battleaxe", "minecraft:iron_sword"),
                    suit("born_in_chaos_v1:dark_metal_armor_%s", "born_in_chaos_v1:sharpened_dark_metal_sword", "vtaw_mw:diamond_battleaxe"), BLACK_STEEL);
            case LUNA -> new Armory(suit("iceandfire:armor_silver_metal_%s", "iceandfire:silver_sword", "iceandfire:silver_axe", "basicweapons:iron_spear"),
                    suit("testamentodelacarne:sapphire_%s", "testamentodelacarne:sapphire_glaive", "testamentodelacarne:sapphire_spear"), ARCANE);
            case MEIDRIS_1 -> new Armory(suit("minecraft:chainmail_%s", "minecraft:iron_axe", "basicweapons:iron_spear"),
                    suit("twilightforest:ironwood_%s", "twilightforest:ironwood_sword", "twilightforest:ironwood_axe", "basicweapons:diamond_spear"), BLACK_STEEL);
            case MEIDRIS_2 -> new Armory(suit("twilightforest:ironwood_%s", "twilightforest:ironwood_sword", "basicweapons:iron_spear"),
                    suit("twilightforest:steeleaf_%s", "twilightforest:steeleaf_sword", "testamentodelacarne:steeleaf_katana"), ARCANE);
            case HEREJE -> new Armory(suit("minecraft:chainmail_%s", "minecraft:iron_axe", "vtaw_mw:iron_battleaxe", "basicweapons:iron_hammer"),
                    suit("testamentodelacarne:dark_chainmail_%s", "vtaw_mw:diamond_battleaxe", "mekanismtools:steel_axe"), BLACK_STEEL);
            case NYTHROS_1 -> new Armory(suit("minecraft:iron_%s", "vtaw_mw:iron_halberd", "minecraft:iron_sword", "basicweapons:iron_spear"),
                    suit("testamentodelacarne:sapphire_%s", "testamentodelacarne:sapphire_halberd", "testamentodelacarne:sapphire_spear"), ARCANE);
            case NYTHROS_2 -> new Armory(suit("minecraft:chainmail_%s", "basicweapons:iron_glaive", "minecraft:iron_sword"),
                    suit("born_in_chaos_v1:dark_metal_armor_%s", "born_in_chaos_v1:sharpened_dark_metal_sword", "basicweapons:diamond_spear"), ARCANE);
            case TEMPO -> new Armory(suit("minecraft:iron_%s", "minecraft:iron_sword"), suit("iceandfire:armor_copper_metal_%s", "iceandfire:copper_sword"), ARCANE);
        };
    }

    private static int riches(FactionNpcEntity guard) {
        return guard.level() instanceof ServerLevel level ? Riches.at(level, guard.getX(), guard.getZ()) : 0;
    }

    /** Viste a un guardia, que ya tiene que estar en su lugar. Siempre lo mismo para el mismo guardia. Lo que cae al morir lo decide drop. */
    public static void equip(FactionNpcEntity guard) {
        dress(guard, guard.getKingdom(), riches(guard), RandomSource.create(guard.getUUID().getLeastSignificantBits()));
        giveOffhand(guard);
    }

    /** El mago no lleva armadura: con 50 de fuerza, como un ritualista, una de metal no lo dejaria moverse. */
    public static void giveStaff(FactionNpcEntity mage) {
        put(mage, EquipmentSlot.MAINHAND, switch (mage.getKingdom()) {
            case HEREJE, PATER_2, NYTHROS_1, NYTHROS_2 -> "irons_spellbooks:ice_staff";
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
        String shield = guard.getKingdom() == Kingdom.DEIROS_2 && riches(guard) >= Riches.TOP ? "cataclysm:black_steel_targe" : "minecraft:shield";
        if (roll < 50) {
            put(guard, EquipmentSlot.OFFHAND, shield, "minecraft:shield");
        } else if (guard.isArcher()) {
            if (roll < 90) {
                guard.setItemSlot(EquipmentSlot.OFFHAND, shortBlade(guard));
            }
        } else if (roll < 75) {
            guard.setItemSlot(EquipmentSlot.OFFHAND, guard.getMainHandItem().copy());
        }
        if (WeaponWeights.totalWeight(guard) > 100 || WeaponWeights.isTwoHanded(guard.getMainHandItem())) {
            guard.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        guard.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    /** Una daga, o si no hay una espada, del mismo metal que lleva puesto el arquero. */
    private static ItemStack shortBlade(FactionNpcEntity guard) {
        ResourceLocation chest = ForgeRegistries.ITEMS.getKey(guard.getItemBySlot(EquipmentSlot.CHEST).getItem());
        String metal = chest == null ? "iron" : chest.getPath().replace("_chestplate", "").replace("armor_", "").replace("_metal", "");
        for (String id : new String[] {"testamentodelacarne:" + metal + "_dagger", "basicweapons:" + metal + "_dagger", "iceandfire:" + metal + "_sword", "twilightforest:" + metal + "_sword", "mekanismtools:" + metal + "_sword",
                "basicweapons:iron_dagger", "minecraft:iron_sword"}) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key != null && ForgeRegistries.ITEMS.containsKey(key)) {
                return new ItemStack(ForgeRegistries.ITEMS.getValue(key));
            }
        }
        return new ItemStack(Items.IRON_SWORD);
    }

    /** Un traje completo del reino con su arma, para un guardia o para un soporte de armadura. */
    public static void dress(LivingEntity guard, Kingdom kingdom, int riches, RandomSource random) {
        Armory armory = armory(kingdom);
        int roll = random.nextInt(12);
        Suit suit = roll < PLAIN[riches] ? armory.plain : roll < PLAIN[riches] + GOOD[riches] ? armory.good
                : riches >= Riches.TOP ? (random.nextBoolean() ? armory.best : rare(kingdom)) : riches == 0 ? CHIEF : VETERAN;
        List<Suit> others = suit == armory.plain ? COMMON : suit == armory.good ? FINE : List.of();
        if (!others.isEmpty() && random.nextInt(3) == 0) {
            suit = others.get(random.nextInt(others.size()));
        }
        for (int i = 0; i < SLOTS.length; i++) {
            String piece = i == 0 && suit.armor.startsWith("valoria:samurai") ? "kabuto" : PIECES[i];
            put(guard, SLOTS[i], String.format(suit.armor, piece), "minecraft:iron_" + PIECES[i]);
        }
        put(guard, EquipmentSlot.MAINHAND, suit.weapons.get(random.nextInt(suit.weapons.size())), "minecraft:iron_sword");
        if (riches == Riches.END) {
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                guard.setItemSlot(slot, EnchantmentHelper.enchantItem(random, guard.getItemBySlot(slot), 24 + random.nextInt(16), false));
            }
        }
    }

    /** Al morir a manos de un jugador: 20% de soltar una pieza de lo que llevaba, 10% de dos y 2% de tres, todo bastante gastado. En el End, el doble y menos gastado. */
    public static void drop(FactionNpcEntity guard) {
        RandomSource random = guard.getRandom();
        boolean end = riches(guard) == Riches.END;
        float roll = random.nextFloat() * (end ? 0.5F : 1.0F), wear = end ? 0.45F : 0.70F;
        int count = roll < 0.02F ? 3 : roll < 0.12F ? 2 : roll < 0.32F ? 1 : 0;
        List<ItemStack> worn = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!guard.getItemBySlot(slot).isEmpty()) {
                worn.add(guard.getItemBySlot(slot));
            }
        }
        for (int i = 0; i < count && !worn.isEmpty(); i++) {
            ItemStack piece = worn.remove(random.nextInt(worn.size())).copy();
            if (piece.isDamageableItem()) {
                piece.setDamageValue((int) (piece.getMaxDamage() * (wear + 0.22F * random.nextFloat())));
            }
            guard.spawnAtLocation(piece);
        }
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
