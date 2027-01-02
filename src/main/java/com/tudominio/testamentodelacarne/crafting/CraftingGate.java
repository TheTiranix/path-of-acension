// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Nivel de mesa que pide cada receta de crafteo (pedido de alejandr0):
 * - nivel 5 (mesa celestial, la mas avanzada): todo lo de Celestisynth; ademas hace, sin esperar, lo de su starlit factory;
 * - nivel 4: lo que se hace con materiales de Tidal Ossuary y Synthetic Wasteland (TIER4_PREFIXES);
 * - nivel 3 (mesa de 5x5): las recetas propias de ese tipo (Tier3ShapedRecipe) y cualquiera que fabrique armas, herramientas o
 *   armaduras de arcane, black steel, dragonsteel, fiery o wintry (las recetas viejas de 3x3 de esos items se sacan con KubeJS);
 * - nivel 2: los lingotes de netherite y de gravitite, las llaves de los portales (FIXED) y todo crafteo que use dark metal, gravitite, zanite o netherite como ingrediente (un ingrediente cuenta solo si TODOS
 *   sus items lo son: una etiqueta generica de lingotes no);
 * - nivel 1: el resto (la mesa comun).
 * El nivel de la mesa que se esta usando lo fija CraftingMenuMixin mientras se calcula el resultado.
 */
@EventBusSubscriber(modid = "testamentodelacarne")
public final class CraftingGate {
    /** El nivel de la mesa celestial, la mas alta. */
    public static final int CELESTIAL = 5;
    /** Nivel de la mesa que esta calculando un resultado ahora mismo (-1 = ninguna, no se filtra). Lo pone CraftingMenuMixin. */
    public static int currentTier = -1;
    /** Quien la esta usando. */
    public static Player currentPlayer;

    private static final String[] TIER2_MARKERS = {"dark_metal", "darkmetal", "gravitite", "zanite", "netherite"};
    private static final Map<String, Integer> FIXED = Map.of("minecraft:netherite_ingot", 2, "testamentodelacarne:gravitite_ingot", 2, "testamentodelacarne:tier3_crafting_table", 2, "tcorigenes:twilight_crystal", 2, "tcorigenes:idolo_primigenio", 2);
    private static final ResourceLocation TWILIGHT_CRYSTAL = ResourceLocation.fromNamespaceAndPath("tcorigenes", "twilight_crystal");
    private static final List<String> TIER3_PREFIXES = List.of(
            "testamentodelacarne:arcane_", "testamentodelacarne:black_steel_", "cataclysm:black_steel_",
            "iceandfire:dragonsteel_", "testamentodelacarne:dragonsteel_", "testamentodelacarne:fiery_", "testamentodelacarne:wintry_", "testamentodelacarne:neon_", "twilightforest:fiery_");
    /** Lo que se hace con materiales de Synthetic Wasteland y Tidal Ossuary. */
    private static final List<String> TIER4_PREFIXES = List.of("testamentodelacarne:neon_");
    private static final List<String> ARMOR_SUFFIXES = List.of("_helmet", "_chestplate", "_leggings", "_boots");
    /** Los colores de escama de dragon de Ice and Fire: los otros "armor_" son de cobre, plata y bronce. */
    private static final List<String> DRAGONS = List.of("red", "bronze", "green", "gray", "blue", "white", "sapphire", "silver", "electric", "amythest", "copper", "black");
    private static final Map<ResourceLocation, Integer> CACHE = new HashMap<>();

    private CraftingGate() {
    }

    @SubscribeEvent
    public static void onTags(TagsUpdatedEvent event) {
        CACHE.clear();
    }

    private static boolean isRealmGear(ResourceLocation id) {
        return id != null && TIER4_PREFIXES.stream().anyMatch(id.toString()::startsWith);
    }

    private static boolean isTier2Material(ResourceLocation id) {
        String path = id.getPath();
        for (String marker : TIER2_MARKERS) {
            if (path.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static final List<String> GEAR_SUFFIXES = List.of("_sword", "_axe", "_pickaxe", "_shovel", "_hoe", "_helmet", "_chestplate",
            "_leggings", "_boots", "_dagger", "_longsword", "_katana", "_greatsword", "_battleaxe", "_halberd", "_glaive", "_hammer",
            "_quarterstaff", "_spear");

    /** Armaduras que van solo en la mesa de nivel 3: las del Twilight Forest, las de escamas de dragon y las de los dos magos mas altos. */
    private static boolean isTier3Armor(ResourceLocation id) {
        String path = id.getPath();
        for (String suffix : ARMOR_SUFFIXES) {
            if (path.endsWith(suffix)) {
                String set = path.substring(0, path.length() - suffix.length());
                return switch (id.getNamespace()) {
                    case "twilightforest" -> true;
                    case "iceandfire" -> set.startsWith("armor_") && DRAGONS.contains(set.substring("armor_".length()));
                    case "irons_spellbooks" -> set.equals("electromancer") || set.equals("archevoker");
                    default -> false;
                };
            }
        }
        return false;
    }

    /** Armas, herramientas y armaduras de arcane, black steel y dragonsteel (y la Amethyst Rapier y la Spellbreaker). */
    public static boolean isTier3Gear(ResourceLocation id) {
        String s = id.toString();
        if (s.equals("irons_spellbooks:amethyst_rapier") || s.equals("irons_spellbooks:spellbreaker") || isTier3Armor(id)) {
            return true;
        }
        for (String prefix : TIER3_PREFIXES) {
            if (s.startsWith(prefix)) {
                for (String suffix : GEAR_SUFFIXES) {
                    if (s.endsWith(suffix)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Las recetas de la starlit factory como recetas sin forma, para la mesa celestial (vacio si no esta Celestisynth). */
    @SuppressWarnings("unchecked")
    public static List<CraftingRecipe> starlit(RecipeManager manager, RegistryAccess access) {
        var type = (RecipeType<Recipe<Container>>) ForgeRegistries.RECIPE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("celestisynth", "starlit_factory_type"));
        return type == null ? List.of() : manager.getAllRecipesFor(type).stream().map(recipe -> (CraftingRecipe) new ShapelessRecipe(recipe.getId(), "",
                CraftingBookCategory.EQUIPMENT, recipe.getResultItem(access), recipe.getIngredients())).toList();
    }

    /** El cristal del crepusculo solo se arma en el bosque oscuro, el que mas se parece al Twilight Forest. */
    public static boolean allowedHere(CraftingRecipe recipe, Player player) {
        return !recipe.getId().equals(TWILIGHT_CRYSTAL) || player.level().getBiome(player.blockPosition()).is(Biomes.DARK_FOREST);
    }

    public static int requiredTier(CraftingRecipe recipe, RegistryAccess access) {
        Integer cached = CACHE.get(recipe.getId());
        if (cached != null) {
            return cached;
        }
        int tier = 1;
        ItemStack result;
        try {
            result = recipe.getResultItem(access);
        } catch (RuntimeException e) {
            result = ItemStack.EMPTY; // recetas especiales que no saben decir su resultado sin contexto
        }
        ResourceLocation resultId = result.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(result.getItem());
        if (recipe instanceof Tier3ShapedRecipe) { // las de 5x5
            tier = isRealmGear(resultId) ? 4 : 3;
        } else if (resultId != null && (resultId.getNamespace().equals("celestisynth") || resultId.toString().startsWith("testamentodelacarne:divine_"))) {
            tier = CELESTIAL;
        } else if (isRealmGear(resultId)) {
            tier = 4;
        } else if (resultId != null && FIXED.containsKey(resultId.toString())) {
            tier = FIXED.get(resultId.toString());
        } else if (resultId != null && isTier3Gear(resultId)) {
            tier = 3;
        } else {
            for (Ingredient ingredient : recipe.getIngredients()) {
                ItemStack[] items = ingredient.getItems();
                if (items.length == 0) {
                    continue;
                }
                boolean all = true;
                for (ItemStack stack : items) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                    if (id == null || !isTier2Material(id)) {
                        all = false;
                        break;
                    }
                }
                if (all) {
                    tier = 2;
                    break;
                }
            }
        }
        CACHE.put(recipe.getId(), tier);
        return tier;
    }
}
