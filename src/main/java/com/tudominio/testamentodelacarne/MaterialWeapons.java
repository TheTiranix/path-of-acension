// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.tcorigenes.tcorigenes.weapon.WeaponDamageOverrides;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Armas nuevas de Zanite, Gravitite, Black Steel, Knightmetal, Steeleaf, Fiery, Zafiro, Dark Metal y los tres dracgium con los tipos de Variant Tools y
 * Basic Weapons que quedaron sin eliminar (pedido de alejandr0). Su daño es proporcional al tipo de arma
 * (el del diamante de ese tipo, ya rebalanceado) segun lo que el material aporta respecto a una espada de
 * diamante; la velocidad es la del tipo. Los valores se resuelven al primer uso (cuando ya estan registrados
 * los items de los otros mods). Los datos de Better Combat, texturas, modelos y recetas van en resources.
 */
public final class MaterialWeapons {
    public record Material(String id, String displayEn, double multiplier, int uses, String ingredient) {
    }

    /** tipo -> item diamante de referencia. */
    public record Type(String id, String diamondRef, String displayEn) {
    }

    public static final List<Material> MATERIALS = List.of(
            // multiplicador = daño de la espada del material / 7 (espada de diamante)
            new Material("zanite", "Zanite", 6.5 / 7.0, 1024, "aether:zanite_gemstone"), // zanite = osmium
            new Material("gravitite", "Gravitite", 34.0 / 7.0, 1300, "testamentodelacarne:gravitite_gem"),
            // black steel y arcane: el daño lo pone WeaponBalance.forgeSteels (el 90% del dracgium)
            new Material("black_steel", "Black Steel", 225.0 / 7.0, 6062, "cataclysm:black_steel_ingot"),
            // los tres dracgium: lo mismo que su espada (250) y 7274 usos; al pegar hacen lo que hace ella (DragonWeapon)
            new Material("dragonsteel_fire", "Fire Dragonsteel", 250.0 / 7.0, 7274, "iceandfire:dragonsteel_fire_ingot"),
            new Material("dragonsteel_ice", "Ice Dragonsteel", 250.0 / 7.0, 7274, "iceandfire:dragonsteel_ice_ingot"),
            new Material("dragonsteel_lightning", "Lightning Dragonsteel", 250.0 / 7.0, 7274, "iceandfire:dragonsteel_lightning_ingot"),
            new Material("knightmetal", "Knightmetal", 1.0, 1500, "twilightforest:knightmetal_ingot"),
            new Material("steeleaf", "Steeleaf", 1.0, 1100, "twilightforest:steeleaf_ingot"),
            // fiery: espada de 50 (como dragonsteel antes) y 1000 usos mas que las herramientas de netherite (2031 + 1000)
            new Material("fiery", "Fiery", 50.0 / 7.0, 3031, "twilightforest:fiery_ingot"),
            // zafiro: espada de 9 de daño (9/7 del diamante) con 100 usos mas que el diamante (1561 + 100), se craftea con el sapphire_gem de Ice and Fire
            new Material("sapphire", "Sapphire", 9.0 / 7.0, 1661, "iceandfire:sapphire_gem"),
            new Material("arcane", "Arcane", 225.0 / 7.0, 6062, "irons_spellbooks:arcane_salvage"),
            // diascite (Sculk Horde): al nivel del dark metal (espada de 10 de daño, 1800 usos)
            new Material("diascite", "Diascite", 10.0 / 7.0, 1800, "sculkhorde:diascite"),
            // dark metal: su espada (la de Born in Chaos) es de 10; un escalon entre el zafiro y el netherite o la gravitite, que se hacen con estas
            new Material("dark_metal", "Dark Metal", 10.0 / 7.0, 1800, "born_in_chaos_v1:dark_metal_ingot"),
            // wintry: como fiery pero frio (espada de 50, 3031 usos); las armas congelan al golpear (ver WintryEffects)
            new Material("wintry", "Wintry", 50.0 / 7.0, 3031, "testamentodelacarne:wintry_ingot"),
            // rubi y cobalto (Valoria): lo mismo que la netherite; en el rubi, una quinta parte del golpe es de fuego (WeaponBalance.forgeSteels)
            new Material("ruby", "Ruby", 34.0 / 7.0, 2031, "valoria:ruby_gem"),
            new Material("cobalt", "Cobalt", 34.0 / 7.0, 2031, "valoria:cobalt_ingot"));

    public static final List<Type> TYPES = List.of(
            new Type("dagger", "vtaw_mw:diamond_dagger", "Dagger"),
            new Type("longsword", "vtaw_mw:diamond_longsword", "Saber"),
            new Type("katana", "vtaw_mw:diamond_katana", "Katana"),
            new Type("greatsword", "vtaw_mw:diamond_greatsword", "Greatsword"),
            new Type("battleaxe", "vtaw_mw:diamond_battleaxe", "Battleaxe"),
            new Type("halberd", "vtaw_mw:diamond_halberd", "Halberd"),
            new Type("glaive", "basicweapons:diamond_glaive", "Glaive"),
            new Type("hammer", "basicweapons:diamond_hammer", "Hammer"),
            new Type("quarterstaff", "basicweapons:diamond_quarterstaff", "Quarterstaff"),
            new Type("spear", "basicweapons:diamond_spear", "Spear"));

    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    private static final UUID DAMAGE_UUID = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    private static final UUID SPEED_UUID = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    private MaterialWeapons() {
    }

    public static void registerAll(DeferredRegister<Item> items) {
        for (Material material : MATERIALS) {
            ForgeTier tier = new ForgeTier(4, material.uses(), 8.0F, 0.0F, 15, BlockTags.NEEDS_DIAMOND_TOOL,
                    () -> Ingredient.of(ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(material.ingredient()))));
            for (Type type : TYPES) {
                ALL.add(items.register(material.id() + "_" + type.id(),
                        () -> material.id().startsWith("dragonsteel") ? new DragonWeapon(tier, material, type) : new WeaponItem(tier, material, type, new Item.Properties())));
            }
        }
    }

    public static class WeaponItem extends SwordItem {
        private final Material material;
        private final Type type;
        private Multimap<Attribute, AttributeModifier> attributes;

        public WeaponItem(ForgeTier tier, Material material, Type type, Properties properties) {
            super(tier, 3, -2.4F, properties);
            this.material = material;
            this.type = type;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            if (slot != EquipmentSlot.MAINHAND) {
                return super.getDefaultAttributeModifiers(slot);
            }
            if (this.attributes == null) {
                ResourceLocation ref = ResourceLocation.tryParse(this.type.diamondRef());
                double damage = WeaponDamageOverrides.roundHalf(WeaponDamageOverrides.finalDamage(ref) * this.material.multiplier());
                double speed = WeaponDamageOverrides.finalSpeed(ref);
                ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
                builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_UUID, "Weapon modifier", damage - 1.0,
                        AttributeModifier.Operation.ADDITION));
                builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_UUID, "Weapon modifier", speed - 4.0,
                        AttributeModifier.Operation.ADDITION));
                this.attributes = builder.build();
            }
            return this.attributes;
        }
    }

    /** Las de dracgium: al pegar queman, congelan o llaman al rayo igual que la espada de su metal, que tambien las gasta y las describe. */
    public static class DragonWeapon extends WeaponItem {
        private final ResourceLocation sword;

        public DragonWeapon(ForgeTier tier, Material material, Type type) {
            super(tier, material, type, new Item.Properties());
            this.sword = ResourceLocation.fromNamespaceAndPath("iceandfire", material.id() + "_sword");
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            return ForgeRegistries.ITEMS.getValue(this.sword).hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            ForgeRegistries.ITEMS.getValue(this.sword).appendHoverText(stack, level, lines, flag);
        }
    }
}
