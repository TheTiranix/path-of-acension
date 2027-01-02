// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import net.minecraft.world.item.Rarity;
import com.tcorigenes.tcorigenes.realm.ElectrifiedWaterBlock;
import com.tcorigenes.tcorigenes.client.PrivateChestRenderer;
import com.tcorigenes.tcorigenes.compat.LootrCompat;
import com.tcorigenes.tcorigenes.compat.LootrPrivateChest;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlock;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlockEntity;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tcorigenes.tcorigenes.realm.PrimalPortal;
import com.tcorigenes.tcorigenes.realm.TidalPortal;
import com.tcorigenes.tcorigenes.realm.RealmBlocks;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "tcorigenes");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "tcorigenes");

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "tcorigenes");

    /** Sin objeto: la hace el Autómata en el mundo (core.AutomataBattery). */
    public static final RegistryObject<Block> ELECTRIFIED_WATER = BLOCKS.register("electrified_water", () -> new ElectrifiedWaterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER)
            .replaceable().noCollission().strength(100.0F).lightLevel(state -> 9).noLootTable().liquid()));

    public static final RegistryObject<Block> ALTAR_PATER = BLOCKS.register(
            "altar_pater", () -> new AltarBlock(Deity.PATER, altarProperties()));
    public static final RegistryObject<Block> ALTAR_FILIS = BLOCKS.register(
            "altar_filis", () -> new AltarBlock(Deity.FILIS, altarProperties()));
    public static final RegistryObject<Block> ALTAR_LUNA = BLOCKS.register(
            "altar_luna", () -> new AltarBlock(Deity.LUNA, altarProperties()));
    public static final RegistryObject<Block> ALTAR_MEIDRIS = BLOCKS.register(
            "altar_meidris", () -> new AltarBlock(Deity.MEIDRIS, altarProperties()));
    public static final RegistryObject<Block> ALTAR_DEIROS = BLOCKS.register(
            "altar_deiros", () -> new AltarBlock(Deity.DEIROS, altarProperties()));
    public static final RegistryObject<Block> ALTAR_TEMPO = BLOCKS.register(
            "altar_tempo", () -> new AltarBlock(Deity.TEMPO, altarProperties()));
    public static final RegistryObject<Block> ALTAR_NYTHROS = BLOCKS.register(
            "altar_nythros", () -> new AltarBlock(Deity.NYTHROS, altarProperties()));

    public static final RegistryObject<Item> ALTAR_PATER_ITEM = ITEMS.register(
            "altar_pater", () -> new BlockItem(ALTAR_PATER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_FILIS_ITEM = ITEMS.register(
            "altar_filis", () -> new BlockItem(ALTAR_FILIS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_LUNA_ITEM = ITEMS.register(
            "altar_luna", () -> new BlockItem(ALTAR_LUNA.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_MEIDRIS_ITEM = ITEMS.register(
            "altar_meidris", () -> new BlockItem(ALTAR_MEIDRIS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_DEIROS_ITEM = ITEMS.register(
            "altar_deiros", () -> new BlockItem(ALTAR_DEIROS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_TEMPO_ITEM = ITEMS.register(
            "altar_tempo", () -> new BlockItem(ALTAR_TEMPO.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALTAR_NYTHROS_ITEM = ITEMS.register(
            "altar_nythros", () -> new BlockItem(ALTAR_NYTHROS.get(), new Item.Properties()));

    public static final RegistryObject<Block> PLAYER_RESPAWN_BLOCK = BLOCKS.register(
            "player_respawn_block", () -> new PlayerRespawnBlock(altarProperties()));
    public static final RegistryObject<Item> PLAYER_RESPAWN_BLOCK_ITEM = ITEMS.register(
            "player_respawn_block", () -> new BlockItem(PLAYER_RESPAWN_BLOCK.get(), new Item.Properties()));

    /** La planta de la hierba alucinogena: rara, y solo en algunos biomas (data/tcorigenes/worldgen). */
    public static final RegistryObject<Block> HALLUCINOGENIC_PLANT = BLOCKS.register("hallucinogenic_plant",
            () -> new FlowerBlock(() -> MobEffects.CONFUSION, 8, BlockBehaviour.Properties.copy(Blocks.DANDELION).lightLevel(state -> 3)));
    public static final RegistryObject<Item> HALLUCINOGENIC_PLANT_ITEM = ITEMS.register("hallucinogenic_plant", () -> new BlockItem(HALLUCINOGENIC_PLANT.get(), new Item.Properties()));

    /** Cofre de los reinos: abrirlo es robar (ver faction.social.Crimes). */
    public static final RegistryObject<Block> PRIVATE_CHEST = BLOCKS.register(
            "private_chest", () -> new PrivateChestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.5F).sound(SoundType.WOOD)));
    public static final RegistryObject<Item> PRIVATE_CHEST_ITEM = ITEMS.register(
            "private_chest", () -> new BlockItem(PRIVATE_CHEST.get(), new Item.Properties()) {
                @Override
                public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                    consumer.accept(PrivateChestRenderer.ITEM);
                }
            });
    /** Donde se investiga lo que no se sabe hacer. */
    public static final RegistryObject<Block> RESEARCH_TABLE = BLOCKS.register("research_table", () -> new ResearchTableBlock(BlockBehaviour.Properties.copy(Blocks.LECTERN).noOcclusion()));
    public static final RegistryObject<Item> RESEARCH_TABLE_ITEM = ITEMS.register("research_table", () -> new BlockItem(RESEARCH_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ResearchTableBlockEntity>> RESEARCH_TABLE_ENTITY = BLOCK_ENTITIES.register("research_table", () -> BlockEntityType.Builder.of(ResearchTableBlockEntity::new, RESEARCH_TABLE.get()).build(null));

    /** El gancho de carnicero con un trozo de carne colgado: no hay objeto, se pone colgando uno (item.MeatChunkItem). */
    public static final RegistryObject<Block> HOOKED_MEAT = BLOCKS.register("hooked_meat",
            () -> new HookedMeatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<BlockEntityType<HookedMeatBlockEntity>> HOOKED_MEAT_ENTITY = BLOCK_ENTITIES.register("hooked_meat", () -> BlockEntityType.Builder.of(HookedMeatBlockEntity::new, HOOKED_MEAT.get()).build(null));

    public static final RegistryObject<BlockEntityType<PrivateChestBlockEntity>> PRIVATE_CHEST_ENTITY = BLOCK_ENTITIES.register(
            "private_chest", () -> BlockEntityType.Builder.of(
                    LootrCompat.LOADED ? LootrPrivateChest::new : PrivateChestBlockEntity::new, PRIVATE_CHEST.get()).build(null));

    /** Minerales propios de otros mods, en la piedra que les faltaba (tools/gen_ores.py). */
    public static final RegistryObject<Block> DEEPSLATE_SAPPHIRE_ORE = BLOCKS.register("deepslate_sapphire_ore",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE), UniformInt.of(3, 7)));
    public static final RegistryObject<Block> END_DARK_METAL_ORE = BLOCKS.register("end_dark_metal_ore",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.END_STONE).strength(4.5F, 9.0F), UniformInt.of(2, 5)));
    /** El rubi y el cobalto de Valoria, solo en su dimension (tools/gen_valoria_gear.py). */
    public static final List<RegistryObject<Item>> VOID_ORES = new ArrayList<>();

    static {
        for (String ore : List.of("void_ruby_ore", "void_cobalt_ore")) {
            RegistryObject<Block> block = BLOCKS.register(ore, () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE), UniformInt.of(3, 7)));
            VOID_ORES.add(ITEMS.register(ore, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    /** El cosmisium: un pedazo de cielo enterrado en el Infierno (hell.HellWastes). Suelta esquirlas. */
    public static final RegistryObject<Block> COSMISIUM_ORE = BLOCKS.register("cosmisium_ore",
            () -> new CosmisiumOreBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE).lightLevel(state -> 7), UniformInt.of(5, 10)));
    public static final RegistryObject<Item> COSMISIUM_ORE_ITEM = ITEMS.register("cosmisium_ore", () -> new BlockItem(COSMISIUM_ORE.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> DEEPSLATE_SAPPHIRE_ORE_ITEM = ITEMS.register("deepslate_sapphire_ore", () -> new BlockItem(DEEPSLATE_SAPPHIRE_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> END_DARK_METAL_ORE_ITEM = ITEMS.register("end_dark_metal_ore", () -> new BlockItem(END_DARK_METAL_ORE.get(), new Item.Properties()));

    /** Ballestas pesadas fijas, una por material (faction.siege). */
    public static final Map<HeavyCrossbowBlock.Tier, RegistryObject<Block>> HEAVY_CROSSBOWS = new EnumMap<>(HeavyCrossbowBlock.Tier.class);
    public static final List<RegistryObject<Item>> HEAVY_CROSSBOW_ITEMS = new ArrayList<>();

    static {
        for (HeavyCrossbowBlock.Tier tier : HeavyCrossbowBlock.Tier.values()) {
            RegistryObject<Block> block = BLOCKS.register("heavy_crossbow_" + tier.id(), () -> new HeavyCrossbowBlock(tier,
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(4.0F, 8.0F).sound(SoundType.WOOD).noOcclusion()));
            HEAVY_CROSSBOWS.put(tier, block);
            HEAVY_CROSSBOW_ITEMS.add(ITEMS.register("heavy_crossbow_" + tier.id(), () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    public static final RegistryObject<BlockEntityType<HeavyCrossbowBlockEntity>> HEAVY_CROSSBOW_ENTITY = BLOCK_ENTITIES.register("heavy_crossbow",
            () -> BlockEntityType.Builder.of(HeavyCrossbowBlockEntity::new, HEAVY_CROSSBOWS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private static BlockBehaviour.Properties altarProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.0F, 12.0F).sound(SoundType.STONE);
    }

    public static void register(IEventBus eventBus) {
        RealmBlocks.register();
        PrimalPortal.register();
        TidalPortal.register();
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
    }
}
