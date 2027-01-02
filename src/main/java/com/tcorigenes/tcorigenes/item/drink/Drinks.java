// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item.drink;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Lo que le sumamos a la barra de Valoria: petacas de cada bebida, vino blanco y copas. Y donde aparecen: nunca mucho. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Drinks {
    public static final RegistryObject<Item> EMPTY_FLASK = ModItems.ITEMS.register("flask", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> WINE_GLASS = ModItems.ITEMS.register("wine_glass", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Map<String, RegistryObject<Item>> FLASKS = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> GLASSES = List.of(glass("red"), glass("white"));
    public static final RegistryObject<Block> WHITE_WINE = ModBlocks.BLOCKS.register("white_wine_bottle", () -> new WineBottleBlock(BlockBehaviour.Properties.copy(Blocks.GLASS).instabreak().noOcclusion()));
    public static final RegistryObject<Item> WHITE_WINE_ITEM = ModItems.ITEMS.register("white_wine_bottle", () -> new PlaceableWine(WHITE_WINE.get()));

    static {
        for (String kind : Drink.KINDS) {
            FLASKS.put(kind, ModItems.ITEMS.register(kind + "_flask", () -> new DrinkItem(new Drink(Drink.Vessel.FLASK, Drink.STRONG.contains(kind)), EMPTY_FLASK)));
        }
    }

    /** Donde alguien guardaria de tomar, y los lugares de los que salen ademas las pociones de sobriedad. */
    private static final Pattern CELLAR = Pattern.compile("barrel|pub|tavern|inn[_/]|kitchen|cellar|brew|village|shipwreck_supply|campsite|outpost|mansion|cabin|ship"),
            DUNGEON = Pattern.compile("dungeon|stronghold|mineshaft|catacomb|keep|bastion|castle|tower|crypt|tomb|temple|fortress|ruin|blood|kayra");
    private static final float IN_CELLAR = 0.13F, IN_DUNGEON = 0.07F, SOBER = 0.05F;

    private Drinks() {
    }

    private static RegistryObject<Item> glass(String color) {
        return ModItems.ITEMS.register(color + "_wine_glass", () -> new DrinkItem(new Drink(Drink.Vessel.CUP, false), WINE_GLASS));
    }

    /** Solo para que se cargue la clase antes de registrar. */
    public static void register() {
    }

    /** Una botella o una petaca cualquiera. */
    public static ItemStack any(RandomSource random) {
        String kind = Drink.KINDS.get(random.nextInt(Drink.KINDS.size()));
        Item bottle = random.nextInt(5) < 2 ? bottle(kind) : null;
        return new ItemStack(bottle != null ? bottle : FLASKS.get(kind).get());
    }

    private static Item bottle(String kind) {
        if (kind.equals("white_wine")) {
            return WHITE_WINE_ITEM.get();
        }
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("valoria", kind.equals("red_wine") ? "wine_bottle" : kind.equals("beer") ? "beer_cup" : kind + "_bottle"));
        return item == Items.AIR ? null : item;
    }

    @SubscribeEvent
    public static void onLoot(LootTableLoadEvent event) {
        String path = event.getName().getPath();
        if (!path.startsWith("chest") && !path.contains("barrel") || path.contains("additional_") || event.getName().getNamespace().equals("tcorigenes")) {
            return;
        }
        boolean dungeon = DUNGEON.matcher(path).find();
        if (!dungeon && !CELLAR.matcher(path).find()) {
            return;
        }
        LootPool.Builder pool = LootPool.lootPool().name("tcorigenes:bebidas").when(LootItemRandomChanceCondition.randomChance(dungeon ? IN_DUNGEON : IN_CELLAR));
        for (String kind : Drink.KINDS) {
            Item bottle = bottle(kind);
            if (bottle != null) {
                pool.add(LootItem.lootTableItem(bottle).setWeight(2));
            }
            pool.add(LootItem.lootTableItem(FLASKS.get(kind).get()).setWeight(3));
        }
        event.getTable().addPool(pool.build());
        if (dungeon) {
            event.getTable().addPool(LootPool.lootPool().name("tcorigenes:sobriedad").when(LootItemRandomChanceCondition.randomChance(SOBER))
                    .add(LootItem.lootTableItem(Items.POTION).apply(SetPotionFunction.setPotion(ModEffects.SOBRIETY_POTION.get()))).build());
        }
    }

    /** Al pasar una botella a una petaca o a las copas, la botella vacia queda. */
    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getCrafting().getItem() instanceof DrinkItem && !event.getEntity().level().isClientSide()) {
            for (int i = 0; i < event.getInventory().getContainerSize(); i++) {
                Drink poured = Drink.of(event.getInventory().getItem(i));
                if (poured != null && poured.vessel() == Drink.Vessel.BOTTLE) {
                    event.getEntity().getInventory().placeItemBackInInventory(new ItemStack(PlaceableWine.bottle()));
                }
            }
        }
    }
}
