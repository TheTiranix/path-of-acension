// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import com.tcorigenes.tcorigenes.client.RankingButtons;
import com.tcorigenes.tcorigenes.compat.ItemConversion;
import com.tcorigenes.tcorigenes.compat.ItemStatRanking.ArmorCategory;
import com.tcorigenes.tcorigenes.compat.ItemStatRanking;
import com.tcorigenes.tcorigenes.compat.LightArmorSets;
import com.tcorigenes.tcorigenes.core.Tr;
import com.tcorigenes.tcorigenes.weapon.RemovedItems;
import com.tudominio.testamentodelacarne.crafting.CraftingGate;
import com.tudominio.testamentodelacarne.crafting.ModCrafting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

/**
 * Categorias de JEI "Ordenado por daño" y "Ordenado por armadura" (esta ultima separada en
 * cascos, pecheras, pantalones, botas y otros), de menor a mayor. Se abren con los botones del
 * inventario (ver client.RankingButtons).
 */
@JeiPlugin
public class ModJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_ID = ResourceLocation.fromNamespaceAndPath("tcorigenes", "jei_plugin");
    public static final RecipeType<StatSortRecipe> DAMAGE_SORT = RecipeType.create("tcorigenes", "damage_sort", StatSortRecipe.class);
    public static final RecipeType<StatSortRecipe> PROJECTILE_SORT = RecipeType.create("tcorigenes", "projectile_sort", StatSortRecipe.class);
    /** Sets de armadura livianos para magos, ordenados por proteccion total (ver LightArmorSets). */
    public static final RecipeType<SetSortRecipe> MAGE_SETS = RecipeType.create("tcorigenes", "mage_sets", SetSortRecipe.class);
    /** Los sets de cuatro piezas, de cualquier peso: es una solapa mas del orden de armaduras. */
    public static final RecipeType<SetSortRecipe> FULL_SETS = RecipeType.create("tcorigenes", "full_sets", SetSortRecipe.class);
    public static final Map<ArmorCategory, RecipeType<StatSortRecipe>> ARMOR_SORT = new EnumMap<>(ArmorCategory.class);

    static {
        for (ArmorCategory category : ArmorCategory.values()) {
            ARMOR_SORT.put(category, RecipeType.create("tcorigenes", "armor_" + category.name().toLowerCase(), StatSortRecipe.class));
        }
    }

    /** Recetas que solo se pueden hacer en la mesa tier 2 (3x3) y en las tier 3 y 4 (5x5), ver CraftingGate. */
    public static final RecipeType<CraftingRecipe> TIER2_CRAFTING =
            RecipeType.create("tcorigenes", "tier2_crafting", CraftingRecipe.class);
    public static final RecipeType<CraftingRecipe> TIER3_CRAFTING =
            RecipeType.create("tcorigenes", "tier3_crafting", CraftingRecipe.class);
    public static final RecipeType<CraftingRecipe> TIER4_CRAFTING =
            RecipeType.create("tcorigenes", "tier4_crafting", CraftingRecipe.class);
    /** Las de la mesa celestial: todo Celestisynth, con lo de la starlit factory. */
    public static final RecipeType<CraftingRecipe> CELESTIAL_CRAFTING =
            RecipeType.create("tcorigenes", "celestial_crafting", CraftingRecipe.class);

    /** Vacio si no esta Celestisynth. */
    private static ItemStack celestialTable() {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("celestisynth", "celestial_crafting_table")));
    }

    private static IJeiRuntime runtime;

    /** Recetas de crafteo comun (con su nivel) calculadas de la lista del cliente; null si todavia no hay mundo. */
    private static List<CraftingRecipe> craftingRecipes(int tier) {
        return craftingRecipes(tier, true);
    }

    /** own: con las recetas propias de cada mesa, que no estan en la categoria de crafteo comun. */
    private static List<CraftingRecipe> craftingRecipes(int tier, boolean own) {
        var level = Minecraft.getInstance().level;
        List<CraftingRecipe> result = new ArrayList<>();
        if (level == null) {
            return result;
        }
        var manager = level.getRecipeManager();
        for (var recipe : manager.getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
            if (CraftingGate.requiredTier(recipe, level.registryAccess()) == tier) {
                result.add(recipe);
            }
        }
        if (own) {
            manager.getAllRecipesFor(ModCrafting.TIER3_TYPE.get()).stream().filter(recipe -> CraftingGate.requiredTier(recipe, level.registryAccess()) == tier).forEach(result::add);
        }
        if (tier == CraftingGate.CELESTIAL && own) {
            result.addAll(CraftingGate.starlit(manager, level.registryAccess()));
        }
        return result;
    }

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        SearchWatch.start(jeiRuntime);
        runtime = jeiRuntime;
        // Armas eliminadas del pack (ver RemovedItems): fuera de JEI.
        List<ItemStack> hidden = new ArrayList<>();
        for (ResourceLocation id : RemovedItems.IDS) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && item != Items.AIR) {
                hidden.add(new ItemStack(item));
            }
        }
        for (ResourceLocation id : ItemConversion.MAP.keySet()) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && item != Items.AIR) {
                hidden.add(new ItemStack(item)); // el bronce de Valoria se convierte en el de Mekanism: fuera de JEI
            }
        }
        if (!hidden.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
        // Las recetas de las mesas con nivel salen de la categoria de crafteo comun (ya estan en las suyas).
        List<CraftingRecipe> gated = new ArrayList<>(craftingRecipes(2));
        gated.addAll(craftingRecipes(3, false));
        gated.addAll(craftingRecipes(4, false));
        gated.addAll(craftingRecipes(CraftingGate.CELESTIAL, false));
        if (!gated.isEmpty()) {
            jeiRuntime.getRecipeManager().hideRecipes(RecipeTypes.CRAFTING, gated);
        }
        Set<Recipe<?>> elsewhere = Collections.newSetFromMap(new IdentityHashMap<>());
        elsewhere.addAll(gated);
        KnowledgeFilter.start(jeiRuntime, elsewhere);
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        KnowledgeFilter.start(null, Set.of());
    }

    public static void showDamage() {
        if (runtime != null) {
            runtime.getRecipesGui().showTypes(List.of(DAMAGE_SORT));
        }
    }

    public static void showProjectiles() {
        if (runtime != null) {
            runtime.getRecipesGui().showTypes(List.of(PROJECTILE_SORT));
        }
    }

    public static void showArmor() {
        if (runtime != null) {
            List<RecipeType<?>> types = new ArrayList<>(ARMOR_SORT.values());
            types.add(FULL_SETS);
            runtime.getRecipesGui().showTypes(types);
        }
    }

    public static void showMageSets() {
        if (runtime != null) {
            runtime.getRecipesGui().showTypes(List.of(MAGE_SETS));
        }
    }

    private static Item iconOf(ArmorCategory category) {
        return switch (category) {
            case HELMET -> Items.NETHERITE_HELMET;
            case CHESTPLATE -> Items.NETHERITE_CHESTPLATE;
            case LEGGINGS -> Items.NETHERITE_LEGGINGS;
            case BOOTS -> Items.NETHERITE_BOOTS;
            case OTHER -> Items.SHIELD;
        };
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new StatSortCategory(DAMAGE_SORT, Component.translatable("pa.msg.cb5ca8a8aa"),
                new ItemStack(Items.NETHERITE_SWORD), guiHelper));
        registration.addRecipeCategories(new StatSortCategory(PROJECTILE_SORT, Component.translatable("pa.jei.projectiles"), new ItemStack(Items.BOW), guiHelper));
        for (ArmorCategory category : ArmorCategory.values()) {
            registration.addRecipeCategories(new StatSortCategory(ARMOR_SORT.get(category),
                    Component.translatable("pa.msg.6174639ae2", category.label()), new ItemStack(iconOf(category)), guiHelper));
        }
        registration.addRecipeCategories(new SetSortCategory(FULL_SETS, Component.translatable("pa.jei.full_sets"), new ItemStack(Items.ARMOR_STAND), guiHelper));
        registration.addRecipeCategories(new SetSortCategory(MAGE_SETS, Component.literal(Tr.s("Sets livianos (magos)")),
                new ItemStack(Items.LEATHER_CHESTPLATE), guiHelper));
        registration.addRecipeCategories(new TieredCraftingCategory(TIER2_CRAFTING, Component.translatable("pa.msg.13e24d7260"),
                new ItemStack(ModCrafting.TIER2_TABLE_ITEM.get()), 3, guiHelper));
        registration.addRecipeCategories(new TieredCraftingCategory(TIER3_CRAFTING, Component.translatable("pa.msg.230719fc3d"),
                new ItemStack(ModCrafting.TIER3_TABLE_ITEM.get()), 5, guiHelper));
        registration.addRecipeCategories(new TieredCraftingCategory(TIER4_CRAFTING, Component.translatable("container.testamentodelacarne.tier4_crafting"),
                new ItemStack(ModCrafting.TIER4_TABLE_ITEM.get()), 5, guiHelper));
        if (!celestialTable().isEmpty()) {
            registration.addRecipeCategories(new TieredCraftingCategory(CELESTIAL_CRAFTING, Component.translatable("container.testamentodelacarne.celestial_crafting"), celestialTable(), 9, guiHelper));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<StatEntry> damageEntries = ItemStatRanking.damageRanking();
        LoggerFactory.getLogger(ModJeiPlugin.class).info(
                "[tcorigenes] JEI: {} items con daño, {} con armadura", damageEntries.size(), ItemStatRanking.armorRanking().size());

        registration.addRecipes(MAGE_SETS, pages(LightArmorSets.sets()));
        registration.addRecipes(FULL_SETS, pages(LightArmorSets.complete()));
        registration.addRecipes(TIER2_CRAFTING, craftingRecipes(2));
        registration.addRecipes(TIER3_CRAFTING, craftingRecipes(3));
        registration.addRecipes(TIER4_CRAFTING, craftingRecipes(4));
        if (!celestialTable().isEmpty()) {
            registration.addRecipes(CELESTIAL_CRAFTING, craftingRecipes(CraftingGate.CELESTIAL));
        }
        registration.addRecipes(DAMAGE_SORT, chunk(damageEntries, "Daño"));
        registration.addRecipes(PROJECTILE_SORT, chunk(ItemStatRanking.projectileRanking(), "Daño"));
        for (ArmorCategory category : ArmorCategory.values()) {
            registration.addRecipes(ARMOR_SORT.get(category), chunk(ItemStatRanking.armorRanking(category), "Armadura"));
        }
    }

    private static List<SetSortRecipe> pages(List<LightArmorSets.ArmorSet> sets) {
        List<SetSortRecipe> pages = new ArrayList<>();
        for (int i = 0; i < sets.size(); i += SetSortCategory.ROWS_PER_PAGE) {
            pages.add(new SetSortRecipe(sets.subList(i, Math.min(i + SetSortCategory.ROWS_PER_PAGE, sets.size()))));
        }
        return pages;
    }

    /** Parte la lista completa en tandas de GRID_COLUMNS*GRID_ROWS para que cada pagina de JEI
     *  muestre una grilla llena en vez de un solo item. */
    private static List<StatSortRecipe> chunk(List<StatEntry> sorted, String label) {
        int pageSize = StatSortCategory.GRID_COLUMNS * StatSortCategory.GRID_ROWS;
        List<StatSortRecipe> pages = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i += pageSize) {
            pages.add(new StatSortRecipe(sorted.subList(i, Math.min(i + pageSize, sorted.size())), label));
        }
        return pages;
    }

    /** Reserva la zona de los botones de ranking para que la lista de items de JEI no los tape. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(InventoryScreen.class, rankingButtonsArea());
        registration.addGuiContainerHandler(CreativeModeInventoryScreen.class, rankingButtonsArea());
    }

    private static <T extends AbstractContainerScreen<?>> IGuiContainerHandler<T> rankingButtonsArea() {
        return new IGuiContainerHandler<T>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(T screen) {
                return List.of(RankingButtons.area(screen));
            }
        };
    }

    /** Las listas ordenadas no llevan: JEI esconde la categoria entera si el jugador no conoce ninguno de sus catalizadores, y el boton no abria nada. */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        var tier2 = ModCrafting.TIER2_TABLE_ITEM.get();
        var tier3 = ModCrafting.TIER3_TABLE_ITEM.get();
        var tier4 = ModCrafting.TIER4_TABLE_ITEM.get();
        registration.addRecipeCatalysts(TIER2_CRAFTING, tier2, tier3, tier4);
        registration.addRecipeCatalysts(TIER3_CRAFTING, tier3, tier4);
        registration.addRecipeCatalysts(TIER4_CRAFTING, tier4);
        // las mesas de nivel tambien hacen las recetas comunes
        registration.addRecipeCatalysts(RecipeTypes.CRAFTING, tier2, tier3, tier4);
        if (!celestialTable().isEmpty()) {
            for (var type : List.of(TIER2_CRAFTING, TIER3_CRAFTING, TIER4_CRAFTING, CELESTIAL_CRAFTING, RecipeTypes.CRAFTING)) {
                registration.addRecipeCatalyst(celestialTable(), type);
            }
        }
    }
}
