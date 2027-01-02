// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Mesas de crafteo con nivel (pedido de alejandr0): tier 2 (3x3, detalles de metal oscuro; dark metal, gravitite, zanite y
 * netherite solo se craftean aca o en una mayor), tier 3 (5x5, detalles dorados; arcane, black steel y dragonsteel) y tier 4 (5x5; lo
 * de Tidal Ossuary y Synthetic Wasteland). Las dos ultimas piden una estructura alrededor (TableRig). Ver CraftingGate para las reglas y
 * CraftingMenuMixin para como se aplican. La de nivel 5 es la mesa celestial de Celestisynth.
 */
public final class ModCrafting {
    private static final String MODID = "testamentodelacarne";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MODID);

    public static final RegistryObject<RecipeType<Tier3ShapedRecipe>> TIER3_TYPE = RECIPE_TYPES.register("tier3_crafting",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(MODID, "tier3_crafting")));
    public static final RegistryObject<RecipeSerializer<Tier3ShapedRecipe>> TIER3_SERIALIZER = RECIPE_SERIALIZERS.register("tier3_shaped",
            Tier3ShapedRecipe.Serializer::new);
    public static final RegistryObject<MenuType<Tier3CraftingMenu>> TIER3_MENU = MENUS.register("tier3_crafting",
            () -> IForgeMenuType.create((id, inventory, data) -> new Tier3CraftingMenu(id, inventory, 3)));
    public static final RegistryObject<MenuType<Tier3CraftingMenu>> TIER4_MENU = MENUS.register("tier4_crafting",
            () -> IForgeMenuType.create((id, inventory, data) -> new Tier3CraftingMenu(id, inventory, 4)));
    public static final RegistryObject<MenuType<Tier3CraftingMenu>> CELESTIAL_MENU = MENUS.register("celestial_crafting",
            () -> IForgeMenuType.create((id, inventory, data) -> new Tier3CraftingMenu(id, inventory, CraftingGate.CELESTIAL)));

    public static final RegistryObject<Block> TIER2_TABLE = BLOCKS.register("tier2_crafting_table",
            () -> new Tier2Table(BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE).strength(3.0F, 6.0F)));
    public static final RegistryObject<Block> TIER3_TABLE = BLOCKS.register("tier3_crafting_table",
            () -> new RiggedTable(BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE).strength(4.0F, 8.0F).lightLevel(state -> 6), TableRig.TIER3, 3));
    public static final RegistryObject<Block> TIER4_TABLE = BLOCKS.register("tier4_crafting_table", ArcaneTable::new);
    public static final RegistryObject<Item> TIER2_TABLE_ITEM = ITEMS.register("tier2_crafting_table",
            () -> new BlockItem(TIER2_TABLE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TIER3_TABLE_ITEM = ITEMS.register("tier3_crafting_table",
            () -> new BlockItem(TIER3_TABLE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TIER4_TABLE_ITEM = ITEMS.register("tier4_crafting_table",
            () -> new BlockItem(TIER4_TABLE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    private ModCrafting() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
    }

    /** Mesa tier 2: abre el mismo 3x3 de vanilla, con nivel 2. */
    public static class Tier2Table extends CraftingTableBlock {
        public Tier2Table(Properties properties) {
            super(properties);
        }

        @Override
        public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
            return new SimpleMenuProvider((id, inventory, player) ->
                    new TieredCraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos), 2, this),
                    Component.translatable("container.testamentodelacarne.tier2_crafting"));
        }
    }

    /** Mesas de nivel 3 y 4: abren la grilla de 5x5, si alrededor esta su estructura. */
    public static class RiggedTable extends Block {
        private final TableRig rig;
        private final int tier;

        public RiggedTable(Properties properties, TableRig rig, int tier) {
            super(properties);
            this.rig = rig;
            this.tier = tier;
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (this.rig.ready(level, pos, player)) {
                openGrid(level, pos, player, this, this.tier, "container.testamentodelacarne." + this.rig.id + "_crafting");
            }
            return InteractionResult.CONSUME;
        }
    }

    /** Abre la grilla de esa mesa: 5x5 las de nivel 3 y 4, 9x9 la celestial. */
    public static void openGrid(Level level, BlockPos pos, Player player, Block table, int tier, String title) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                new Tier3CraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos), table, tier), Component.translatable(title)));
    }
}
