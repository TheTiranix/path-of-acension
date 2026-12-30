// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.tcorigenes.tcorigenes.weapon.WeaponBalance;
import com.tudominio.testamentodelacarne.util.DarknessArmorMaterial;
import com.tudominio.testamentodelacarne.util.ModArmorMaterials;
import com.tudominio.testamentodelacarne.util.ModTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, TestamentoDeLaCarne.MODID);

    /** Ropa de hielo (pedido de alejandr0): va en los 4 slots de ropa de Curios y enfria muchisimo (ver ClimateTuning). */
    private static RegistryObject<Item> iceCloth(String suffix) {
        return ITEMS.register("ice_cloth_" + suffix, () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)) {
            @Override
            public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable("tooltip.testamentodelacarne.ice_cloth").withStyle(ChatFormatting.AQUA));
            }
        });
    }

    public static final RegistryObject<Item> ICE_CLOTH_HOOD = iceCloth("hood");
    public static final RegistryObject<Item> ICE_CLOTH_TUNIC = iceCloth("tunic");
    public static final RegistryObject<Item> ICE_CLOTH_LEGGINGS = iceCloth("leggings");
    public static final RegistryObject<Item> ICE_CLOTH_BOOTS = iceCloth("boots");

    /** Guantes individuales (pedido de alejandr0): reemplazan a los del Aether, de a uno, en los slots "hands" de Curios. Ver GloveBonuses. */
    private static RegistryObject<Item> glove(String material) {
        return glove(material, 0);
    }

    /** durability 0 = irrompible; los de gravitite y netherite se gastan (ver GloveDurability) con la durabilidad de la armadura de gravitite. */
    private static RegistryObject<Item> glove(String material, int durability) {
        return ITEMS.register(material + "_glove", () -> durability > 0 ? new Item(new Item.Properties().durability(durability))
                : new Item(new Item.Properties().stacksTo(1)));
    }

    public static final RegistryObject<Item> LEATHER_GLOVE = glove("leather");
    public static final RegistryObject<Item> CHAINMAIL_GLOVE = glove("chainmail");
    public static final RegistryObject<Item> IRON_GLOVE = glove("iron");
    public static final RegistryObject<Item> GOLDEN_GLOVE = glove("golden");
    public static final RegistryObject<Item> DIAMOND_GLOVE = glove("diamond");
    public static final RegistryObject<Item> NETHERITE_GLOVE = glove("netherite", WeaponBalance.GRAVITITE_DURABILITY);
    public static final RegistryObject<Item> ZANITE_GLOVE = glove("zanite");
    public static final RegistryObject<Item> GRAVITITE_GLOVE = glove("gravitite", WeaponBalance.GRAVITITE_DURABILITY);
    public static final RegistryObject<Item> VALKYRIE_GLOVE = glove("valkyrie");
    public static final RegistryObject<Item> NEPTUNE_GLOVE = glove("neptune");
    public static final RegistryObject<Item> OBSIDIAN_GLOVE = glove("obsidian");
    public static final RegistryObject<Item> PHOENIX_GLOVE = glove("phoenix");

    /** Un objeto comun con un renglon de descripcion. */
    private static RegistryObject<Item> described(String id, Rarity rarity, String line, ChatFormatting color) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().rarity(rarity)) {
            @Override
            public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable(line).withStyle(color));
            }
        });
    }

    /** Una de las tres fases de la espada anima: las estadisticas son las mismas en todas las variantes. */
    private static RegistryObject<Item> anima(String id, int phase) {
        return ITEMS.register(id + phase, () -> switch (phase) {
            case 1 -> new AnimaSwordItem(5.0F, -2.4F, 2.6F, new Item.Properties().fireResistant());
            case 2 -> new AnimaSwordItem(8.0F, -2.2F, 2.8F, new Item.Properties().fireResistant());
            default -> new AnimaSwordItem(10.0F, -2.0F, 3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC), true);
        });
    }

    public static final RegistryObject<Item> FRAGMENTO_DE_MEMORIA = described("fragmento_de_memoria", Rarity.UNCOMMON, "tooltip.testamentodelacarne.fragmento_de_memoria", ChatFormatting.GRAY);
    public static final RegistryObject<Item> CORAZON_DE_PIEDRA_INERTE = described("corazon_de_piedra_inerte", Rarity.COMMON, "tooltip.testamentodelacarne.corazon_de_piedra_inerte", ChatFormatting.GRAY);
    public static final RegistryObject<Item> ENGRANAJE_ARCANO = described("engranaje_arcano", Rarity.RARE, "tooltip.testamentodelacarne.engranaje_arcano", ChatFormatting.GRAY);
    public static final RegistryObject<Item> LENTE_DE_LA_VERDAD_OCULTA = described("lente_de_la_verdad_oculta", Rarity.RARE, "tooltip.testamentodelacarne.lente_de_la_verdad_oculta", ChatFormatting.DARK_PURPLE);

    public static final RegistryObject<Item> LAGRIMA_CONSAGRADA = ITEMS.register(
            "lagrima_consagrada", () -> new Item(new Item.Properties().rarity(Rarity.RARE)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("tooltip.testamentodelacarne.lagrima_consagrada").withStyle(ChatFormatting.AQUA));
                }
            });

    public static final RegistryObject<Item> BUSCADOR_DE_ECOS = ITEMS.register(
            "buscador_de_ecos", () -> new BuscadorDeEcosItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> CHASIS_ENGRANAJE = ITEMS.register(
            "chasis_engranaje", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> GEMA_SANGRE_IMBUIDA = ITEMS.register(
            "gema_sangre_imbuida", () -> new Item(new Item.Properties().rarity(Rarity.RARE)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }
            });

    public static final RegistryObject<Item> RELIQUIA_DEL_APOSTATA = ITEMS.register(
            "reliquia_del_apostata", () -> new ReliquiaDelApostataItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> NUCLEO_DE_AUTOMATA = described("nucleo_de_automata", Rarity.RARE, "pa.msg.d8687668ee", ChatFormatting.DARK_AQUA);
    public static final RegistryObject<Item> ALMA_CORRUPTA = described("alma_corrupta", Rarity.COMMON, "tooltip.testamentodelacarne.alma_corrupta", ChatFormatting.GRAY);

    public static final RegistryObject<Item> ESPADA_ANIMA_1 = anima("espada_anima_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_2 = anima("espada_anima_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_3 = anima("espada_anima_", 3);

    /** Variante exclusiva de Demonio + Guerrero Ánima (ver ClassSelection): mismas estadisticas por
     *  fase que la Espada Ánima normal, solo cambia el aspecto (alma corrompida por sangre demoniaca). */
    public static final RegistryObject<Item> ESPADA_ANIMA_DEMONIO_1 = anima("espada_anima_demonio_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_DEMONIO_2 = anima("espada_anima_demonio_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_DEMONIO_3 = anima("espada_anima_demonio_", 3);

    /** Variante exclusiva de Hereje + Guerrero Ánima (ver ClassSelection): mismas estadisticas por
     *  fase que la Espada Ánima normal, solo cambia el aspecto (hoja facetada con sangre). */
    public static final RegistryObject<Item> ESPADA_ANIMA_HEREJE_1 = anima("espada_anima_hereje_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_HEREJE_2 = anima("espada_anima_hereje_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_HEREJE_3 = anima("espada_anima_hereje_", 3);

    /** Variante exclusiva de Angel + Guerrero Ánima (ver ClassSelection): mismas estadisticas por
     *  fase que la Espada Ánima normal, solo cambia el aspecto (estilete plateado -> espada alada); la fase 3 pega 100000
     *  por golpe (pedido de alejandr0). */
    public static final RegistryObject<Item> ESPADA_ANIMA_ANGEL_1 = anima("espada_anima_angel_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_ANGEL_2 = anima("espada_anima_angel_", 2);

    public static final RegistryObject<Item> ESPADA_ANIMA_ANGEL_3 = ITEMS.register(
            "espada_anima_angel_3", () -> new AnimaSwordItem(99999.0F, -2.0F, 3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC), true));

    /** Variante exclusiva de Siervo de la Luna + Guerrero Ánima (ver ClassSelection): guadaña ligada al alma.
     *  La fase 3 se empuña de a dos (ver DualScythe). */
    public static final RegistryObject<Item> ESPADA_ANIMA_SIERVO_1 = anima("espada_anima_siervo_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_SIERVO_2 = anima("espada_anima_siervo_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_SIERVO_3 = anima("espada_anima_siervo_", 3);

    /** T3 del Malnacido (espadon a dos manos en Better Combat): maldita mientras no se purifique y con
     *  esmeraldas al purificarse. Se intercambian solas segun el estado del jugador (ver MalnacidoSwordSwap). */
    public static final RegistryObject<Item> ESPADA_ANIMA_MALNACIDO_1 = anima("espada_anima_malnacido_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_MALNACIDO_2 = anima("espada_anima_malnacido_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_MALNACIDO_3 = anima("espada_anima_malnacido_", 3);
    public static final RegistryObject<Item> ESPADA_ANIMA_PURIFICADO_3 = anima("espada_anima_purificado_", 3);

    /** Martillos Anima del Autómata (categoria martillo en Better Combat, ver weapon_attributes). Se entregan
     *  y se intercambian solos segun la raza (ver MalnacidoSwordSwap). */
    public static final RegistryObject<Item> ESPADA_ANIMA_AUTOMATA_1 = anima("espada_anima_automata_", 1);
    public static final RegistryObject<Item> ESPADA_ANIMA_AUTOMATA_2 = anima("espada_anima_automata_", 2);
    public static final RegistryObject<Item> ESPADA_ANIMA_AUTOMATA_3 = anima("espada_anima_automata_", 3);

    /** Las tres piezas sin pulir de cada arma de Celestisynth: de la empuñadura a la punta (tools/gen_celestial_parts.py). */
    public static final List<RegistryObject<Item>> CELESTIAL_PARTS = Stream.of("aquaflora", "breezebreaker", "crescentia", "frostbound", "keres", "poltergeist", "rainfall_serenity", "solaris")
            .flatMap(weapon -> Stream.of("lower", "middle", "upper").map(part -> ITEMS.<Item>register(weapon + "_" + part, () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))))).toList();

    public static final RegistryObject<Item> RUBY_HELMET = armor("ruby_helmet", ModArmorMaterials.RUBY, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> RUBY_CHESTPLATE = armor("ruby_chestplate", ModArmorMaterials.RUBY, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> RUBY_LEGGINGS = armor("ruby_leggings", ModArmorMaterials.RUBY, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> RUBY_BOOTS = armor("ruby_boots", ModArmorMaterials.RUBY, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> RUBY_SWORD = ITEMS.register("ruby_sword", () -> new SwordItem(ModTiers.RUBY_TIER, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> RUBY_PICKAXE = ITEMS.register("ruby_pickaxe", () -> new PickaxeItem(ModTiers.RUBY_TIER, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> RUBY_AXE = ITEMS.register("ruby_axe", () -> new AxeItem(ModTiers.RUBY_TIER, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> RUBY_SHOVEL = ITEMS.register("ruby_shovel", () -> new ShovelItem(ModTiers.RUBY_TIER, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> RUBY_HOE = ITEMS.register("ruby_hoe", () -> new HoeItem(ModTiers.RUBY_TIER, -3, 0.0F, new Item.Properties()));

    public static final RegistryObject<Item> SAPPHIRE_HELMET = armor("sapphire_helmet", ModArmorMaterials.SAPPHIRE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SAPPHIRE_CHESTPLATE = armor("sapphire_chestplate", ModArmorMaterials.SAPPHIRE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SAPPHIRE_LEGGINGS = armor("sapphire_leggings", ModArmorMaterials.SAPPHIRE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SAPPHIRE_BOOTS = armor("sapphire_boots", ModArmorMaterials.SAPPHIRE, ArmorItem.Type.BOOTS);

    /** Cadena de dark metal (pedido de alejandr0): 1 lingote + 2 pepitas de dark metal dan 2; sirve para la cota de malla de dark metal. */
    public static final RegistryObject<Item> DARK_METAL_CHAIN = ITEMS.register(
            "dark_metal_chain", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> DARK_CHAINMAIL_HELMET = armor("dark_chainmail_helmet", ModArmorMaterials.DARK_CHAINMAIL, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> DARK_CHAINMAIL_CHESTPLATE = armor("dark_chainmail_chestplate", ModArmorMaterials.DARK_CHAINMAIL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> DARK_CHAINMAIL_LEGGINGS = armor("dark_chainmail_leggings", ModArmorMaterials.DARK_CHAINMAIL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> DARK_CHAINMAIL_BOOTS = armor("dark_chainmail_boots", ModArmorMaterials.DARK_CHAINMAIL, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> HOLY_HOOD = ITEMS.register(
            "holy_hood", () -> new HolyArmorItem(ArmorItem.Type.HELMET));

    public static final RegistryObject<Item> HOLY_ROBES = ITEMS.register(
            "holy_robes", () -> new HolyArmorItem(ArmorItem.Type.CHESTPLATE));

    public static final RegistryObject<Item> HOLY_TROUSERS = ITEMS.register(
            "holy_trousers", () -> new HolyArmorItem(ArmorItem.Type.LEGGINGS));

    public static final RegistryObject<Item> HOLY_FOOTPADS = ITEMS.register(
            "holy_footpads", () -> new HolyArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> DIASCITE_SWORD = ITEMS.register(
            "diascite_sword", () -> new SwordItem(
                    ModTiers.DIASCITE_TIER, 3, -2.4F, new Item.Properties()));

    public static final RegistryObject<Item> DIASCITE_HELMET = armor("diascite_helmet", ModArmorMaterials.DIASCITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> DIASCITE_CHESTPLATE = armor("diascite_chestplate", ModArmorMaterials.DIASCITE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> DIASCITE_LEGGINGS = armor("diascite_leggings", ModArmorMaterials.DIASCITE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> DIASCITE_BOOTS = armor("diascite_boots", ModArmorMaterials.DIASCITE, ArmorItem.Type.BOOTS);

    /** Gema de gravitite (pedido de alejandr0): sale de fundir el mineral de gravitite y es el material de todo lo de gravitite. */
    public static final RegistryObject<Item> GRAVITITE_GEM = ITEMS.register(
            "gravitite_gem", () -> new Item(new Item.Properties()));

    /** Lingote de gravitite (pedido de alejandr0): 4 gemas de gravitite + 4 de osmium; mejora items de dark metal a gravitite. */
    public static final RegistryObject<Item> GRAVITITE_INGOT = ITEMS.register(
            "gravitite_ingot", () -> new Item(new Item.Properties()));

    /** Lingotes de Phoenix y Valkyrie (pedido de alejandr0): salen del Gold Dungeon de Aether y, con la mesa de herreria,
     *  convierten piezas de netherite / gravitite en la armadura de Phoenix / Valkyrie. */
    public static final RegistryObject<Item> PHOENIX_INGOT = ITEMS.register(
            "phoenix_ingot", () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> VALKYRIE_INGOT = ITEMS.register(
            "valkyrie_ingot", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    /** Esencia de invierno (drop de la Snow Queen) y lingote invernal (gravitite + esencia): material de todo el set wintry. */
    public static final RegistryObject<Item> WINTRY_ESSENCE = ITEMS.register(
            "wintry_essence", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> WINTRY_INGOT = ITEMS.register(
            "wintry_ingot", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    private static RegistryObject<Item> armor(String id, ArmorMaterial material, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties()));
    }

    /** Arcane y black steel, con el modelo de la ignitium. */
    private static RegistryObject<Item> plated(String set, ArmorMaterial material, ArmorItem.Type type) {
        return ITEMS.register(set + "_" + type.getName(), () -> new IgnitiumStyleArmorItem(set, material, type, new Item.Properties().fireResistant()));
    }

    private static RegistryObject<Item> wintryArmor(String piece, ArmorItem.Type type) {
        return ITEMS.register("wintry_" + piece, () -> new WintryArmorItem(ModArmorMaterials.WINTRY, type));
    }

    public static final RegistryObject<Item> WINTRY_HELMET = wintryArmor("helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> WINTRY_CHESTPLATE = wintryArmor("chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> WINTRY_LEGGINGS = wintryArmor("leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> WINTRY_BOOTS = wintryArmor("boots", ArmorItem.Type.BOOTS);

    /** La Neon Armor: el dibujo que tenia la wintry, y la misma proteccion. */
    public static final RegistryObject<Item> NEON_INGOT = ITEMS.register("neon_ingot", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    private static RegistryObject<Item> neonArmor(String piece, ArmorItem.Type type) {
        return ITEMS.register("neon_" + piece, () -> new WintryArmorItem(ModArmorMaterials.NEON, type));
    }

    public static final RegistryObject<Item> NEON_HELMET = neonArmor("helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> NEON_CHESTPLATE = neonArmor("chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> NEON_LEGGINGS = neonArmor("leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> NEON_BOOTS = neonArmor("boots", ArmorItem.Type.BOOTS);

    /** Divine Winter y Divine Primal, hermanas de la solar y la lunar de Celestisynth: de hielo y de tierra. */
    public static final List<RegistryObject<Item>> DIVINE = new ArrayList<>();

    static {
        for (var type : ArmorItem.Type.values()) {
            DIVINE.add(ITEMS.register("divine_winter_" + type.getName(), () -> new DivineWinterArmorItem(type)));
        }
        for (var type : ArmorItem.Type.values()) {
            DIVINE.add(ITEMS.register("divine_primal_" + type.getName(), () -> new DivinePrimalArmorItem(type)));
        }
    }

    public static final RegistryObject<Item> WINTRY_SWORD = ITEMS.register(
            "wintry_sword", () -> new SwordItem(
                    ModTiers.WINTRY_TIER, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> WINTRY_PICKAXE = ITEMS.register(
            "wintry_pickaxe", () -> new PickaxeItem(
                    ModTiers.WINTRY_TIER, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> WINTRY_AXE = ITEMS.register(
            "wintry_axe", () -> new AxeItem(
                    ModTiers.WINTRY_TIER, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> WINTRY_SHOVEL = ITEMS.register(
            "wintry_shovel", () -> new ShovelItem(
                    ModTiers.WINTRY_TIER, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> WINTRY_HOE = ITEMS.register(
            "wintry_hoe", () -> new HoeItem(
                    ModTiers.WINTRY_TIER, -3, 0.0F, new Item.Properties()));

    /** Encendedor de metal azul (pedido de alejandr0): se craftea con depth ingot, dark metal ingot y pedernal en la mesa tier 2. */
    public static final RegistryObject<Item> BLUE_FLINT_AND_STEEL = ITEMS.register(
            "blue_flint_and_steel", () -> new FlintAndSteelItem(new Item.Properties().durability(256)));

    public static final RegistryObject<Item> ARCANE_HELMET = plated("arcane", ModArmorMaterials.ARCANE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> BLACK_STEEL_HELMET = plated("black_steel", ModArmorMaterials.BLACK_STEEL, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ARCANE_CHESTPLATE = plated("arcane", ModArmorMaterials.ARCANE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> BLACK_STEEL_CHESTPLATE = plated("black_steel", ModArmorMaterials.BLACK_STEEL, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ARCANE_LEGGINGS = plated("arcane", ModArmorMaterials.ARCANE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BLACK_STEEL_LEGGINGS = plated("black_steel", ModArmorMaterials.BLACK_STEEL, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ARCANE_BOOTS = plated("arcane", ModArmorMaterials.ARCANE, ArmorItem.Type.BOOTS);
    public static final RegistryObject<Item> BLACK_STEEL_BOOTS = plated("black_steel", ModArmorMaterials.BLACK_STEEL, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> ARCANE_SWORD = ITEMS.register(
            "arcane_sword", () -> new SwordItem(
                    ModTiers.ARCANE_TIER, 3, -2.4F, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> ARCANE_PICKAXE = ITEMS.register(
            "arcane_pickaxe", () -> new PickaxeItem(
                    ModTiers.ARCANE_TIER, 1, -2.8F, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> ARCANE_AXE = ITEMS.register(
            "arcane_axe", () -> new AxeItem(
                    ModTiers.ARCANE_TIER, 5.0F, -3.0F, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> ARCANE_SHOVEL = ITEMS.register(
            "arcane_shovel", () -> new ShovelItem(
                    ModTiers.ARCANE_TIER, 1.5F, -3.0F, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> ARCANE_HOE = ITEMS.register(
            "arcane_hoe", () -> new HoeItem(
                    ModTiers.ARCANE_TIER, -3, 0.0F, new Item.Properties().fireResistant()));

    /** Cuchillo de carnicero de piedra (pedido de alejandr0): para descuartizar animales desde el principio, sin el cleaver de hierro. */
    public static final RegistryObject<Item> STONE_BUTCHER_KNIFE = ITEMS.register(
            "stone_butcher_knife", () -> new AxeItem(Tiers.STONE, 3.0F, -2.4F,
                    new Item.Properties()));

    public static final RegistryObject<Item> NAGA_HELMET = ITEMS.register(
            "naga_helmet", () -> new NagaArmorItem(ArmorItem.Type.HELMET, new Item.Properties()));

    public static final RegistryObject<Item> NAGA_BOOTS = ITEMS.register(
            "naga_boots", () -> new NagaArmorItem(ArmorItem.Type.BOOTS, new Item.Properties()));

    public static final RegistryObject<Item> UNSETTLING_HELMET = ITEMS.register("unsettling_helmet", () -> new UnsettlingArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> UNSETTLING_LEGGINGS = ITEMS.register("unsettling_leggings", () -> new UnsettlingArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> UNSETTLING_BOOTS = ITEMS.register("unsettling_boots", () -> new UnsettlingArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> DARKNESS_LEGGINGS = armor("darkness_leggings", DarknessArmorMaterial.INSTANCE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> DARKNESS_BOOTS = armor("darkness_boots", DarknessArmorMaterial.INSTANCE, ArmorItem.Type.BOOTS);

    /** Chatarra de Wrought: la suelta el Wroughtnaut (12) y se usa para craftear el set de Wrought. */
    public static final RegistryObject<Item> WROUGHT_SCRAP = ITEMS.register(
            "wrought_scrap", () -> new Item(new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> WROUGHT_CHESTPLATE = ITEMS.register(
            "wrought_chestplate", () -> new ArmorItem(ModArmorMaterials.WROUGHT,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> WROUGHT_LEGGINGS = ITEMS.register(
            "wrought_leggings", () -> new ArmorItem(ModArmorMaterials.WROUGHT,
                    ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> WROUGHT_BOOTS = ITEMS.register(
            "wrought_boots", () -> new ArmorItem(ModArmorMaterials.WROUGHT,
                    ArmorItem.Type.BOOTS, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> SAPPHIRE_SWORD = ITEMS.register(
            "sapphire_sword", () -> new SwordItem(
                    ModTiers.SAPPHIRE_TIER, 3, -2.4F, new Item.Properties()));

    public static final RegistryObject<Item> SAPPHIRE_PICKAXE = ITEMS.register(
            "sapphire_pickaxe", () -> new PickaxeItem(
                    ModTiers.SAPPHIRE_TIER, 1, -2.8F, new Item.Properties()));

    public static final RegistryObject<Item> SAPPHIRE_AXE = ITEMS.register(
            "sapphire_axe", () -> new AxeItem(
                    ModTiers.SAPPHIRE_TIER, 5.0F, -3.0F, new Item.Properties()));

    public static final RegistryObject<Item> SAPPHIRE_SHOVEL = ITEMS.register(
            "sapphire_shovel", () -> new ShovelItem(
                    ModTiers.SAPPHIRE_TIER, 1.5F, -3.0F, new Item.Properties()));

    public static final RegistryObject<Item> SAPPHIRE_HOE = ITEMS.register(
            "sapphire_hoe", () -> new HoeItem(
                    ModTiers.SAPPHIRE_TIER, -3, 0.0F, new Item.Properties()));

    public static final RegistryObject<Item> DARK_METAL_PICKAXE = ITEMS.register(
            "dark_metal_pickaxe", () -> new PickaxeItem(
                    ModTiers.DARK_METAL_TIER, 1, -2.8F, new Item.Properties()));

    public static final RegistryObject<Item> DARK_METAL_AXE = ITEMS.register(
            "dark_metal_axe", () -> new AxeItem(
                    ModTiers.DARK_METAL_TIER, 5.0F, -3.0F, new Item.Properties()));

    public static final RegistryObject<Item> DARK_METAL_SHOVEL = ITEMS.register(
            "dark_metal_shovel", () -> new ShovelItem(
                    ModTiers.DARK_METAL_TIER, 1.5F, -3.0F, new Item.Properties()));

    public static final RegistryObject<Item> DARK_METAL_HOE = ITEMS.register(
            "dark_metal_hoe", () -> new HoeItem(
                    ModTiers.DARK_METAL_TIER, -3, 0.0F, new Item.Properties()));

    /** Battlemage de gravitite, la de netherite de Iron's Spellbooks con otra tela: solo existe si esta ese mod. */
    public static final List<RegistryObject<Item>> GRAVITITE_MAGE = new ArrayList<>();

    static {
        if (ModList.get().isLoaded("irons_spellbooks")) {
            for (var type : ArmorItem.Type.values()) {
                GRAVITITE_MAGE.add(ITEMS.register("gravitite_mage_" + type.getName(), () -> GravititeMageArmorItem.of(type)));
            }
        }
    }

    /** Para mejorar la Netherite Battlemage a Shadow-Walker. */
    public static final RegistryObject<Item> LUNAR_RUNE = ITEMS.register("lunar_rune", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** Todavia no se usa para nada; aparece muy de vez en cuando en los cofres de las mazmorras (ver RunicPlateLoot). */
    public static final RegistryObject<Item> RUNIC_PLATE = ITEMS.register("runic_plate", () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> PRISMA_CONVERTIDOR = ITEMS.register(
            "prisma_convertidor", () -> new ElementalConverterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static void register(IEventBus eventBus) {
        MaterialWeapons.registerAll(ITEMS);
        ITEMS.register(eventBus);
    }
}
