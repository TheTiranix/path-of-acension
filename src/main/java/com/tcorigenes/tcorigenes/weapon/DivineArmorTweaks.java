// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tudominio.elementaldamage.ModAttributes;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Las cuatro armaduras divinas comparten numeros y cada una sube una magia: fuego, lunar, hielo (Divine Winter) y tierra (Divine Primal).
 * Divine Solar Armor (Solar Crystal) y Divine Lunar Armor (Lunar Stone), de Celestisynth (pedidos de alejandr0):
 * 750 de tenacidad de armadura por pieza; ninguna tiene spell resistance ni resistencia magica al fuego; la solar suma
 * 2.5% de poder de hechizos de fuego por pieza y la lunar 2.5% de poder de hechizos lunares por pieza (atributo propio);
 * la lunar no da resistencia al retroceso. Las dos dan 12, 32, 24 y 12 de vida (casco, pechera, pantalones y botas) y ninguna reduce el daño de las armas
 * celestiales. Tambien los de arcane (magia de luz) y black steel (magia lunar): por pieza, 5% de poder y 5% de resistencia de esa escuela.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class DivineArmorTweaks {
    private static final double TOUGHNESS = 750.0;
    private static final double SPELL_POWER = 0.025;
    private static final double[] HEALTH = {12.0, 32.0, 24.0, 12.0};
    private static final double SCHOOL = 0.05;
    private static final UUID[] TOUGHNESS_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000001"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000002"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000003"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000004")};
    private static final UUID[] POWER_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000011"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000012"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000013"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000014")};

    private static final UUID[] HEALTH_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000041"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000042"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000043"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000044")};

    private static final UUID[] YETI_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000021"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000022"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000023"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000024")};

    /** 10% de resistencia al retroceso por pieza (pedido de alejandr0) en las armaduras de gravitite, rubi, cobalto, fiery, wintry, neon y dragonsteel. */
    private static final UUID[] KNOCKBACK_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000031"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000032"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000033"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000034")};
    private static final String[] KNOCKBACK_SETS = {"aether:gravitite_", "twilightforest:fiery_", "testamentodelacarne:wintry_", "testamentodelacarne:neon_",
            "iceandfire:dragonsteel_", "testamentodelacarne:ruby_", "valoria:cobalt_"};
    /** La obsidiana refinada de Mekanism: el set entero no se mueve con ningun golpe, pero camina, pega y tensa el arco un 10% mas lento. */
    private static final double[] OBSIDIAN_STANDS = {0.15, 0.40, 0.30, 0.15};
    private static final double OBSIDIAN_WEIGHT = -0.025, OBSIDIAN_PLATING = 5.0;
    private static final UUID[] OBSIDIAN_IDS = {
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a000000c1"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a000000c2"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a000000c3"),
            UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a000000c4")};
    /** La reduccion de daño aparte que Valoria le pone a sus armaduras: el cobalto protege solo como la netherite. */
    private static final ResourceLocation PERCENT_ARMOR = ResourceLocation.fromNamespaceAndPath("tridot", "percent_armor");

    /** Que magia sube cada una. */
    private static final Map<String, String> POWERS = Map.of(
            "celestisynth:solar_crystal_", "irons_spellbooks:fire_spell_power",
            "celestisynth:lunar_stone_", ModAttributes.LUNAR_SPELL_POWER.getId().toString(),
            "testamentodelacarne:divine_winter_", "irons_spellbooks:ice_spell_power",
            "testamentodelacarne:divine_primal_", "irons_spellbooks:nature_spell_power");

    private DivineArmorTweaks() {
    }

    private static int index(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            default -> 3;
        };
    }

    /** Poder y resistencia de una escuela de magia. */
    private static void school(ItemAttributeModifierEvent event, String name, String... attributes) {
        for (String id : attributes) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(id));
            if (attribute != null) {
                event.addModifier(attribute, new AttributeModifier(POWER_IDS[index(event.getSlotType())], name, SCHOOL, AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType().getType() != EquipmentSlot.Type.ARMOR) {
            return;
        }
        // el tooltip pide los atributos de TODAS las ranuras: solo se tocan los de la ranura propia de la pieza
        if (!(event.getItemStack().getItem() instanceof ArmorItem armorItem) || armorItem.getEquipmentSlot() != event.getSlotType()) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (id != null && id.getNamespace().equals("twilightforest") && id.getPath().startsWith("yeti_")) {
            // Yeti: 10% de resistencia al retroceso por pieza (la proteccion y la tenacidad estan en WeaponBalance).
            event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
            event.addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(
                    YETI_IDS[index(event.getSlotType())], "Armadura de yeti", 0.10, AttributeModifier.Operation.ADDITION));
            return;
        }
        if (id != null && id.toString().startsWith("mekanismtools:refined_obsidian_")) {
            int piece = index(event.getSlotType());
            event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
            event.addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(KNOCKBACK_IDS[piece], "Resistencia al retroceso", OBSIDIAN_STANDS[piece], AttributeModifier.Operation.ADDITION));
            event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(OBSIDIAN_IDS[piece], "Peso de la obsidiana", OBSIDIAN_WEIGHT, AttributeModifier.Operation.MULTIPLY_BASE));
            event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(OBSIDIAN_IDS[piece], "Peso de la obsidiana", OBSIDIAN_WEIGHT, AttributeModifier.Operation.MULTIPLY_BASE));
            event.addModifier(ModAttributes.DRAW_SPEED.get(), new AttributeModifier(OBSIDIAN_IDS[piece], "Peso de la obsidiana", OBSIDIAN_WEIGHT, AttributeModifier.Operation.ADDITION));
            event.addModifier(ModAttributes.PLATING.get(), new AttributeModifier(OBSIDIAN_IDS[piece], "Blindaje de obsidiana", OBSIDIAN_PLATING, AttributeModifier.Operation.ADDITION));
            return;
        }
        if (id != null && id.toString().startsWith("valoria:cobalt_")) {
            Attribute percent = ForgeRegistries.ATTRIBUTES.getValue(PERCENT_ARMOR);
            if (percent != null) {
                event.removeAttribute(percent);
            }
        }
        if (id != null) {
            for (String prefix : KNOCKBACK_SETS) {
                if (id.toString().startsWith(prefix)) {
                    event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
                    event.addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(
                            KNOCKBACK_IDS[index(event.getSlotType())], "Resistencia al retroceso", 0.10, AttributeModifier.Operation.ADDITION));
                    return;
                }
            }
        }
        if (id != null && id.getNamespace().equals("testamentodelacarne")) {
            if (id.getPath().startsWith("arcane_")) {
                school(event, "Magia de luz", "irons_spellbooks:holy_spell_power", "irons_spellbooks:holy_magic_resist");
            } else if (id.getPath().startsWith("black_steel_")) {
                school(event, "Magia lunar", "irons_spellbooks:eldritch_spell_power", "irons_spellbooks:eldritch_magic_resist");
            }
        }
        String power = id == null ? null : POWERS.entrySet().stream().filter(e -> id.toString().startsWith(e.getKey())).map(Map.Entry::getValue).findFirst().orElse(null);
        if (power == null) {
            return;
        }
        int slot = index(event.getSlotType());
        for (String name : new String[] {"spell_resist", "fire_magic_resist"}) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", name));
            if (attribute != null) {
                event.removeAttribute(attribute);
            }
        }
        Attribute reduction = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("celestisynth", "celestial_damage_reduction"));
        if (reduction != null) {
            event.removeAttribute(reduction);
        }
        event.addModifier(Attributes.MAX_HEALTH, new AttributeModifier(HEALTH_IDS[slot], "Armadura divina", HEALTH[slot], AttributeModifier.Operation.ADDITION));
        event.removeAttribute(Attributes.ARMOR_TOUGHNESS);
        event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(
                TOUGHNESS_IDS[slot], "Armadura divina", TOUGHNESS, AttributeModifier.Operation.ADDITION));
        if (id.getPath().startsWith("lunar_stone_")) {
            event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
        }
        Attribute school = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(power));
        if (school != null) {
            event.addModifier(school, new AttributeModifier(POWER_IDS[slot], "Armadura divina", SPELL_POWER, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }
}
