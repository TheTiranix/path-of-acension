// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.hell.BarcaItem;
import com.tcorigenes.tcorigenes.hell.ColmilloItem;
import com.tcorigenes.tcorigenes.hell.MazoItem;
import com.tcorigenes.tcorigenes.hell.PlumaItem;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "tcorigenes");

    public static final RegistryObject<Item> ORBE_DE_ORIGENES = ITEMS.register(
            "orbe_de_origenes", () -> new OrbOrigenesItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ANILLO_DE_PURIFICACION = ITEMS.register(
            "anillo_de_purificacion", () -> new AnilloPurificacionItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BATERIA_LUNAR = ITEMS.register(
            "bateria_lunar", () -> new BateriaLunarItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> VINCULO_DE_CARNE = ITEMS.register(
            "vinculo_de_carne", () -> new VinculoDeCarneItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> ESCAFANDRA = ITEMS.register(
            "escafandra", () -> new EscafandraItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> MEMORIA_DEL_CIELO = ITEMS.register(
            "memoria_del_cielo", () -> new MemoriaDelCieloItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** Los legendarios del Infierno, uno por guardian. */
    public static final RegistryObject<Item> BARCA_DE_CARONTE = ITEMS.register("barca_de_caronte", BarcaItem::new);
    public static final RegistryObject<Item> COLMILLO_DE_CERBERO = ITEMS.register("colmillo_de_cerbero", ColmilloItem::new);
    public static final RegistryObject<Item> MAZO_DE_MINOS = ITEMS.register("mazo_de_minos", MazoItem::new);
    /** Lo que suelta el mineral de acero negro de la Luna. */
    public static final RegistryObject<Item> RAW_BLACK_STEEL = ITEMS.register("raw_black_steel", () -> new Item(new Item.Properties()));
    /** Lo que sueltan las menas de dark metal: la nuestra del End y la de Born in Chaos. */
    public static final RegistryObject<Item> RAW_DARK_METAL = ITEMS.register("raw_dark_metal", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLUMA_DE_ALECTO = ITEMS.register("pluma_de_alecto", PlumaItem::new);

    /** Lo que se junta a mano al empezar (ver core.BareHands) y el hacha que se arma con eso. */
    public static final RegistryObject<Item> WEAK_BRANCH = ITEMS.register("weak_branch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STRONG_BRANCH = ITEMS.register("strong_branch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DRIED_HERB = ITEMS.register("dried_herb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CIGAR = ITEMS.register("cigar", () -> new SmokableItem(new Item.Properties().stacksTo(16), false));
    public static final RegistryObject<Item> PIPE = ITEMS.register("pipe", () -> new SmokableItem(new Item.Properties().durability(64), true));
    /** Los tomos que enseñan recetas, en el orden de Tomes.IDS. */
    public static final List<RegistryObject<Item>> TOMES = Tomes.IDS.stream().map(id -> ITEMS.<Item>register("tomo_" + id, () -> new TomeItem(id))).toList();
    public static final RegistryObject<Item> PLANT_FIBER = ITEMS.register("plant_fiber", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> IMPROVISED_AXE = ITEMS.register("improvised_axe",
            () -> new AxeItem(ImprovisedTier.INSTANCE, 2.0F, -3.3F, new Item.Properties()));

    public static final RegistryObject<Item> BRAZALETE_CUERO = ITEMS.register(
            "brazalete_cuero", () -> new BrazaleteItem(new Item.Properties().stacksTo(1), 0.25));

    public static final RegistryObject<Item> BRAZALETE_HIERRO = ITEMS.register(
            "brazalete_hierro", () -> new BrazaleteItem(new Item.Properties().stacksTo(1), 0.5));

    public static final RegistryObject<Item> BRAZALETE_DARK_METAL = ITEMS.register(
            "brazalete_dark_metal", () -> new BrazaleteItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), 1.0));

    /** Huevo del dummy de daño (ver DamageDummyEntity). */
    public static final RegistryObject<Item> HOMBRE_ALARGADO_EGG = ITEMS.register(
            "hombre_alargado_spawn_egg", () -> new ForgeSpawnEggItem(ModEntityTypes.HOMBRE_ALARGADO, 0x09080A, 0xA09E9C, new Item.Properties()));

    public static final RegistryObject<Item> DAMAGE_DUMMY_EGG = ITEMS.register(
            "damage_dummy_spawn_egg", () -> new ForgeSpawnEggItem(
                    ModEntityTypes.DAMAGE_DUMMY, 0xC8A464, 0x7A4A1E, new Item.Properties()));

    /** Huevos de aparicion de los dioses jefe (colores: fondo y manchas). */
    private static RegistryObject<Item> godEgg(String name,
            RegistryObject<EntityType<GodBossEntity>> type,
            int base, int spots) {
        return ITEMS.register("god_" + name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    public static final List<RegistryObject<Item>> GOD_EGGS = List.of(
            godEgg("pater", ModEntityTypes.GOD_PATER, 0xE8E2DA, 0xD62226),
            godEgg("luna", ModEntityTypes.GOD_LUNA, 0x969498, 0xFF8C1E),
            godEgg("deiros", ModEntityTypes.GOD_DEIROS, 0xD6D0C4, 0x2C282A),
            godEgg("meidris", ModEntityTypes.GOD_MEIDRIS, 0x969496, 0xFF9628),
            godEgg("filis", ModEntityTypes.GOD_FILIS, 0x6E185C, 0x32823A),
            godEgg("tempo", ModEntityTypes.GOD_TEMPO, 0x0C0C10, 0xBE96FF),
            godEgg("nythros", ModEntityTypes.GOD_NYTHROS, 0x1E3A48, 0x80DCE4));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
