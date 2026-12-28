// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.google.common.collect.Multimap;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.compat.jei.StatEntry;
import com.tcorigenes.tcorigenes.core.WeaponElemental;
import com.tcorigenes.tcorigenes.weapon.RemovedItems;
import com.tcorigenes.tcorigenes.weapon.WeaponBalance;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Escanea TODOS los items del pack por daño/armadura y los ordena de menor a mayor, una sola
 * vez (se cachea). Esto NO depende de JEI: lo usan tanto ModJeiPlugin (para las categorias de
 * JEI) como el comando /rankings (para poder verlo en el juego sin abrir JEI).
 */
public final class ItemStatRanking {
    private static List<StatEntry> damageCache;
    private static List<StatEntry> projectileCache;
    private static List<StatEntry> armorCache;
    private static final EnumMap<ArmorCategory, List<StatEntry>> CATEGORY_CACHE = new EnumMap<>(ArmorCategory.class);

    /** Categorias en que se separa la lista de armadura (el orden es el de las pestañas de JEI). */
    public enum ArmorCategory {
        HELMET("Cascos"), CHESTPLATE("Pecheras"), LEGGINGS("Pantalones"), BOOTS("Botas"), OTHER("Otros");

        private final String label;

        ArmorCategory(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private ItemStatRanking() {
    }

    public static synchronized List<StatEntry> damageRanking() {
        ensureComputed();
        return damageCache;
    }

    /** Armas que disparan o se tiran, por el daño de cada impacto. El de las que no tienen uno puesto por el pack esta medido en el juego (assets/tcorigenes/ranged_damage.json). */
    public static synchronized List<StatEntry> projectileRanking() {
        if (projectileCache == null) {
            Map<Item, Float> found = new HashMap<>();
            try (var in = ItemStatRanking.class.getResourceAsStream("/assets/tcorigenes/ranged_damage.json"); var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
                    Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(entry.getKey()));
                    if (item != null && item != Items.AIR) {
                        found.put(item, entry.getValue().getAsFloat());
                    }
                });
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().warn("[tcorigenes] No se pudo leer el daño de las armas de proyectiles", e);
            }
            for (Item item : ForgeRegistries.ITEMS.getValues()) {
                WeaponBalance.Spec spec = WeaponBalance.spec(ForgeRegistries.ITEMS.getKey(item));
                if (spec != null && spec.ranged && spec.damage != null) {
                    found.put(item, spec.damage.floatValue() + spec.extrasTotal());
                }
            }
            List<StatEntry> all = new ArrayList<>();
            found.forEach((item, damage) -> {
                ItemStack stack = new ItemStack(item);
                if (!RemovedItems.isRemoved(stack)) {
                    all.add(new StatEntry(stack, damage));
                }
            });
            all.sort(Comparator.comparingDouble(StatEntry::value));
            projectileCache = Collections.unmodifiableList(all);
        }
        return projectileCache;
    }

    public static synchronized List<StatEntry> armorRanking() {
        ensureComputed();
        return armorCache;
    }

    public static synchronized List<StatEntry> armorRanking(ArmorCategory category) {
        ensureComputed();
        return CATEGORY_CACHE.get(category);
    }

    private static void ensureComputed() {
        if (damageCache != null) {
            return;
        }
        List<StatEntry> damage = new ArrayList<>();
        List<StatEntry> armor = new ArrayList<>();
        EnumMap<ArmorCategory, List<StatEntry>> byCategory = new EnumMap<>(ArmorCategory.class);
        for (ArmorCategory category : ArmorCategory.values()) {
            byCategory.put(category, new ArrayList<>());
        }
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            // Con miles de items de ~180 mods, alguno raro puede tirar excepcion al calcular sus
            // modifiers; se aisla item por item para que uno roto no tire abajo toda la lista.
            try {
                ItemStack stack = new ItemStack(item);
                if (stack.isEmpty() || RemovedItems.isRemoved(stack)) {
                    continue;
                }
                float dmg = sumModifiers(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
                var itemId = ForgeRegistries.ITEMS.getKey(item);
                if (dmg > 0.0F && itemId != null) {
                    // Ranking por daño TOTAL: normal + el elemental fijo que le suma el pack al arma.
                    dmg += WeaponElemental.flatExtraTotal(itemId);
                }
                if (dmg > 0.0F) {
                    damage.add(new StatEntry(stack, dmg));
                }
                float arm = sumModifiers(stack, EquipmentSlot.HEAD, Attributes.ARMOR)
                        + sumModifiers(stack, EquipmentSlot.CHEST, Attributes.ARMOR)
                        + sumModifiers(stack, EquipmentSlot.LEGS, Attributes.ARMOR)
                        + sumModifiers(stack, EquipmentSlot.FEET, Attributes.ARMOR);
                if (arm > 0.0F) {
                    armor.add(new StatEntry(stack, arm));
                }
                addToCategory(byCategory, ArmorCategory.HELMET, stack, sumModifiers(stack, EquipmentSlot.HEAD, Attributes.ARMOR));
                addToCategory(byCategory, ArmorCategory.CHESTPLATE, stack, sumModifiers(stack, EquipmentSlot.CHEST, Attributes.ARMOR));
                addToCategory(byCategory, ArmorCategory.LEGGINGS, stack, sumModifiers(stack, EquipmentSlot.LEGS, Attributes.ARMOR));
                addToCategory(byCategory, ArmorCategory.BOOTS, stack, sumModifiers(stack, EquipmentSlot.FEET, Attributes.ARMOR));
                // Otros: lo que da armadura pero en la mano (escudos de mods, etc.), fuera de las 4 piezas.
                addToCategory(byCategory, ArmorCategory.OTHER, stack,
                        sumModifiers(stack, EquipmentSlot.MAINHAND, Attributes.ARMOR) + sumModifiers(stack, EquipmentSlot.OFFHAND, Attributes.ARMOR));
            } catch (Exception ignored) {
            }
        }
        damage.sort(Comparator.comparingDouble(StatEntry::value));
        armor.sort(Comparator.comparingDouble(StatEntry::value));
        damageCache = Collections.unmodifiableList(damage);
        armorCache = Collections.unmodifiableList(armor);
        for (var entry : byCategory.entrySet()) {
            entry.getValue().sort(Comparator.comparingDouble(StatEntry::value));
            CATEGORY_CACHE.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        }
    }

    private static void addToCategory(EnumMap<ArmorCategory, List<StatEntry>> byCategory, ArmorCategory category, ItemStack stack, float value) {
        if (value > 0.0F) {
            byCategory.get(category).add(new StatEntry(stack, value));
        }
    }

    /** Suma solo los modifiers de tipo ADDITION (el "+X" que ya se ve en el tooltip vanilla). */
    public static float sumModifiers(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        Multimap<Attribute, AttributeModifier> modifiers = stack.getAttributeModifiers(slot);
        float total = 0.0F;
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                total += (float) modifier.getAmount();
            }
        }
        return total;
    }
}
