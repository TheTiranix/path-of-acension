// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.util;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Los materiales de las armaduras propias y de las piezas que completan sets de otros mods (pedidos de alejandr0). Los valores finales, que pueden tener decimales,
 * los fija WeaponBalance#ARMOR_FIXED; aca estan los enteros que pide el juego, en el orden de ArmorItem.Type: casco, pechera, pantalones y botas.
 */
public enum ModArmorMaterials implements ArmorMaterial {
    /** 100 usos mas por pieza que la de diamante. */
    SAPPHIRE(new int[] {429 + 100, 495 + 100, 528 + 100, 363 + 100}, new int[] {3, 6, 8, 3}, 3.0F, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, "iceandfire:sapphire_gem"),
    /** Cada pieza protege 0.5 menos que la de dark metal, y se hace con cadenas de dark metal. */
    DARK_CHAINMAIL(new int[] {363 * 2, 528 * 2, 495 * 2, 429 * 2}, new int[] {4, 12, 9, 4}, 3.0F, 12, SoundEvents.ARMOR_EQUIP_CHAIN, "born_in_chaos_v1:dark_metal_ingot"),
    /** Al nivel del dark metal de Born in Chaos; la durabilidad es la proporcional de WeaponBalance#scaledDurability. */
    DIASCITE(new int[] {1050, 1154, 1200, 1050}, new int[] {4, 7, 9, 4}, 3.0F, 12, SoundEvents.ARMOR_EQUIP_NETHERITE, "sculkhorde:diascite"),
    /** "Como fiery pero fria": 2.5 veces la proteccion del diamante. */
    WINTRY(all(2500), new int[] {8, 15, 20, 8}, 5.0F, 15, SoundEvents.ARMOR_EQUIP_DIAMOND, "testamentodelacarne:wintry_ingot"),
    /** Protege lo mismo que la wintry. */
    NEON(all(2500), new int[] {8, 15, 20, 8}, 5.0F, 15, SoundEvents.ARMOR_EQUIP_DIAMOND, "testamentodelacarne:neon_ingot"),
    /** Igual que la netherite (ver WeaponBalance); el set completo es de fuego (ver ArmorSetBonus y SetSpellPower). */
    RUBY(new int[] {407, 592, 555, 481}, new int[] {3, 6, 8, 3}, 3.0F, 15, SoundEvents.ARMOR_EQUIP_NETHERITE, "valoria:ruby_gem"),
    /** Lo que completa el kimono inquietante de Alex's Mobs: el 70% de la fiery. */
    UNSETTLING(all(1500), new int[] {6, 11, 14, 6}, 2.0F, 15, SoundEvents.ARMOR_EQUIP_LEATHER, "alexsmobs:elastic_tendon"),
    /** Tunicas sagradas: proteccion exacta del diamante y durabilidad del dark metal; el set completo da poder de hechizos de luz (ver SetSpellPower). */
    HOLY(all(500), new int[] {3, 8, 6, 3}, 3.0F, 20, SoundEvents.ARMOR_EQUIP_LEATHER, "minecraft:gold_ingot"),
    /** Arcane y black steel: 4 veces la proteccion del diamante. */
    ARCANE(all(5000), new int[] {12, 24, 32, 12}, 8.0F, 25, SoundEvents.ARMOR_EQUIP_NETHERITE, "irons_spellbooks:arcane_salvage"),
    BLACK_STEEL(all(5000), new int[] {12, 24, 32, 12}, 8.0F, 25, SoundEvents.ARMOR_EQUIP_NETHERITE, "cataclysm:black_steel_ingot"),
    /** Divine Winter y Divine Primal: todo lo suyo (proteccion, tenacidad, irrompibles) lo ponen WeaponBalance y DivineArmorTweaks. */
    DIVINE(all(5000), new int[] {12, 24, 32, 12}, 8.0F, 25, SoundEvents.ARMOR_EQUIP_NETHERITE, "celestisynth:supernal_netherite_ingot"),
    /** Set completo de Mowzie's: 20 veces el diamante, irrompible. No se repara con nada. */
    WROUGHT(all(1), new int[] {60, 120, 160, 60}, 15.0F, 10, SoundEvents.ARMOR_EQUIP_IRON, null),
    /** Casco y botas de la Naga Scale (Twilight Forest), que solo traia tunica y pantalones: igual que el diamante. */
    NAGA(new int[] {429, 495, 528, 363}, new int[] {3, 6, 8, 3}, 2.0F, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, "twilightforest:naga_scale") {
        @Override
        public Ingredient getRepairIngredient() {
            Ingredient scale = super.getRepairIngredient();
            return scale.isEmpty() ? Ingredient.of(Items.DIAMOND) : scale;
        }
    };

    private final String id = "testamentodelacarne:" + name().toLowerCase(Locale.ROOT);
    private final int[] durability;
    private final int[] defense;
    private final float toughness;
    private final int enchantment;
    private final SoundEvent sound;
    /** Con que se repara: puede ser de un mod que no esta. */
    @Nullable
    private final String repair;

    ModArmorMaterials(int[] durability, int[] defense, float toughness, int enchantment, SoundEvent sound, @Nullable String repair) {
        this.durability = durability;
        this.defense = defense;
        this.toughness = toughness;
        this.enchantment = enchantment;
        this.sound = sound;
        this.repair = repair;
    }

    private static int[] all(int uses) {
        return new int[] {uses, uses, uses, uses};
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return durability[type.ordinal()];
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense[type.ordinal()];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantment;
    }

    @Override
    public SoundEvent getEquipSound() {
        return sound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        Item item = repair == null ? null : ForgeRegistries.ITEMS.getValue(new ResourceLocation(repair));
        return item == null ? Ingredient.EMPTY : Ingredient.of(item);
    }

    @Override
    public String getName() {
        return id;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
