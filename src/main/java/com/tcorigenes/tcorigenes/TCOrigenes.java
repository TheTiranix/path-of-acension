// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes;

import com.tcorigenes.tcorigenes.knowledge.RoomCondition;
import java.util.stream.IntStream;
import com.tcorigenes.tcorigenes.client.ResearchTableRenderer;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import com.tcorigenes.tcorigenes.item.TomeItem;
import com.tcorigenes.tcorigenes.ability.AbilityRegistry;
import com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity;
import com.tcorigenes.tcorigenes.ability.client.AbilityHudOverlay;
import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.client.AirSlashRenderer;
import com.tcorigenes.tcorigenes.client.AnimaSpiritRenderer;
import com.tcorigenes.tcorigenes.client.DamageDummyRenderer;
import com.tcorigenes.tcorigenes.client.EntRenderer;
import com.tcorigenes.tcorigenes.client.HudConfig;
import com.tcorigenes.tcorigenes.client.MeteorRenderer;
import com.tcorigenes.tcorigenes.client.MobLevelDisplay;
import com.tcorigenes.tcorigenes.client.ModModelLayers;
import com.tcorigenes.tcorigenes.client.PacifistButton;
import com.tcorigenes.tcorigenes.client.PrivateChestRenderer;
import com.tcorigenes.tcorigenes.client.RaceRenderEvents;
import com.tcorigenes.tcorigenes.client.RankingButtons;
import com.tcorigenes.tcorigenes.client.StealthEye;
import com.tcorigenes.tcorigenes.client.WeakPointRenderer;
import com.tcorigenes.tcorigenes.client.WeaponWeightTooltip;
import com.tcorigenes.tcorigenes.client.boss.GodBossRenderer;
import com.tcorigenes.tcorigenes.client.boss.GodGeoRenderer;
import com.tcorigenes.tcorigenes.client.boss.GodPropRenderer;
import com.tcorigenes.tcorigenes.client.hell.AlargadoRenderer;
import com.tcorigenes.tcorigenes.client.hell.BarcaRenderer;
import com.tcorigenes.tcorigenes.client.hell.CaronteRenderer;
import com.tcorigenes.tcorigenes.client.hell.GuardianRenderer;
import com.tcorigenes.tcorigenes.compat.GasMask;
import com.tcorigenes.tcorigenes.compat.MagicBalance;
import com.tcorigenes.tcorigenes.compat.MagicRestrictions;
import com.tcorigenes.tcorigenes.compat.PlayerReviveCompat;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.core.DamageDummyEntity;
import com.tcorigenes.tcorigenes.core.capability.event.ModCommands;
import com.tcorigenes.tcorigenes.core.capability.event.ModEvents;
import com.tcorigenes.tcorigenes.dream.HombreAlargadoEntity;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.ent.EntEntity;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.faction.ModStructurePieceTypes;
import com.tcorigenes.tcorigenes.faction.ModStructureTypes;
import com.tcorigenes.tcorigenes.faction.client.FactionNpcRenderer;
import com.tcorigenes.tcorigenes.faction.client.HeavyBoltRenderer;
import com.tcorigenes.tcorigenes.faction.client.HeavyCrossbowRenderer;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Riches;
import com.tcorigenes.tcorigenes.heaven.ArchangelEntity;
import com.tcorigenes.tcorigenes.heaven.HeavenChunkGenerator;
import com.tcorigenes.tcorigenes.hell.AlectoEntity;
import com.tcorigenes.tcorigenes.hell.AlmaEntity;
import com.tcorigenes.tcorigenes.hell.CaronteEntity;
import com.tcorigenes.tcorigenes.hell.CerberoEntity;
import com.tcorigenes.tcorigenes.hell.DiablilloEntity;
import com.tcorigenes.tcorigenes.hell.HellChunkGenerator;
import com.tcorigenes.tcorigenes.hell.MalebrancheEntity;
import com.tcorigenes.tcorigenes.hell.MinosEntity;
import com.tcorigenes.tcorigenes.hell.ModSounds;
import com.tcorigenes.tcorigenes.item.ModItems;
import com.tcorigenes.tcorigenes.item.drink.Drinks;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.realm.RealmBlocks;
import com.tcorigenes.tcorigenes.realm.RealmChunkGenerator;
import com.tcorigenes.tcorigenes.realm.RealmCreature;
import com.tcorigenes.tcorigenes.worldgen.OreLayers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Mod separado "tcorigenes": sistema de razas propio (no usa Origins/Apoli, que estan
 * instalados en el pack pero sin usar todavia). El Orbe de Origenes abre una GUI para
 * elegir 1 de 8 razas; la raza se guarda en una Capability (PlayerRaceProvider) y otorga
 * bonos de atributos (ver RaceAttributeManager y ModEvents).
 */
@Mod(TCOrigenes.MOD_ID)
public class TCOrigenes {
    public static final String MOD_ID = "tcorigenes";
    public static final String NBT_KEY_RACE = "player_race_data";
    public static final String NBT_KEY_REGEN_TIMER = "player_regen_timer";

    public TCOrigenes() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        Drinks.register();
        ModItems.register(modEventBus);
        RoomCondition.register(modEventBus);
        ModEffects.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModEntityTypes.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        ModStructurePieceTypes.register(modEventBus);
        Riches.register(modEventBus);
        ModStructureTypes.register(modEventBus);
        HeavenChunkGenerator.register(modEventBus);
        HellChunkGenerator.register(modEventBus);
        RealmChunkGenerator.register(modEventBus);
        OreLayers.register(modEventBus);
        AbilityRegistry.registerDefaults();
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(TCOrigenes::registerAttributes);
        modEventBus.addListener(RealmCreature::placements);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(TCOrigenes::registerOverlays));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(AbilityKeyBindings::onRegisterKeyMappings));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(TCOrigenes::registerEntityRenderers));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(ModModelLayers::registerLayerDefinitions));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(RaceRenderEvents::onAddLayers));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(RaceRenderEvents.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(MobLevelDisplay.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(RankingButtons.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(WeaponWeightTooltip.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(PacifistButton.class));
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HudConfig.SPEC, "tcorigenes-client.toml");
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(ModEvents.class);
        MinecraftForge.EVENT_BUS.register(ModCommands.class);
        PlayerReviveCompat.register();
        MagicRestrictions.register();
        MagicBalance.register();
    }

    private static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("ability_cooldown", new AbilityHudOverlay());
        event.registerAboveAll("stealth_eye", new StealthEye());
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntityTypes.FACTION_NPC.get(), FactionNpcEntity.createAttributes().build());
        event.put(ModEntityTypes.ANIMA_SPIRIT.get(), AnimaSpiritEntity.createAttributes().build());
        event.put(ModEntityTypes.DAMAGE_DUMMY.get(), DamageDummyEntity.createAttributes().build());
        event.put(ModEntityTypes.ENT.get(), EntEntity.createAttributes().build());
        event.put(ModEntityTypes.ENT_TREE.get(), EntEntity.createAttributes().build());
        event.put(ModEntityTypes.CARONTE.get(), CaronteEntity.createAttributes().build());
        event.put(ModEntityTypes.CERBERO.get(), CerberoEntity.createAttributes().build());
        event.put(ModEntityTypes.ARCANGEL.get(), ArchangelEntity.createAttributes().build());
        event.put(ModEntityTypes.MINOS.get(), MinosEntity.createAttributes().build());
        event.put(ModEntityTypes.ALMA.get(), AlmaEntity.createAttributes().build());
        event.put(ModEntityTypes.MALEBRANCHE.get(), MalebrancheEntity.createAttributes().build());
        RealmCreature.TYPES.forEach((species, type) -> event.put(type.get(), RealmCreature.attributes(species)));
        event.put(ModEntityTypes.DIABLILLO.get(), DiablilloEntity.createAttributes().build());
        event.put(ModEntityTypes.HOMBRE_ALARGADO.get(), HombreAlargadoEntity.createAttributes().build());
        event.put(ModEntityTypes.ALECTO.get(), AlectoEntity.createAttributes().build());
        for (var god : ModEntityTypes.GODS) {
            event.put(god.get(), GodBossEntity.createAttributes().build());
        }
    }

    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntityTypes.FACTION_NPC.get(), FactionNpcRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.PRIVATE_CHEST_ENTITY.get(), PrivateChestRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.RESEARCH_TABLE_ENTITY.get(), ResearchTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.HEAVY_CROSSBOW_ENTITY.get(), HeavyCrossbowRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.HEAVY_BOLT.get(), HeavyBoltRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.SPELL_BOLT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.WEAK_POINT.get(), WeakPointRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.ANIMA_SPIRIT.get(), AnimaSpiritRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.DAMAGE_DUMMY.get(), DamageDummyRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.ENT.get(), EntRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.ENT_TREE.get(), EntRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.CARONTE.get(), CaronteRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.BARCA_DE_CARONTE.get(), BarcaRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.CERBERO.get(), context -> new GuardianRenderer<>(context, "cerbero", 2.2F));
        event.registerEntityRenderer(ModEntityTypes.ARCANGEL.get(), context -> new GuardianRenderer<>(context, "arcangel", 1.0F));
        event.registerEntityRenderer(ModEntityTypes.MINOS.get(), context -> new GuardianRenderer<>(context, "minos", 2.2F));
        event.registerEntityRenderer(ModEntityTypes.ALECTO.get(), context -> new GuardianRenderer<>(context, "alecto", 1.6F));
        event.registerEntityRenderer(ModEntityTypes.ALMA.get(), context -> new GuardianRenderer<>(context, "alma", 1.0F));
        event.registerEntityRenderer(ModEntityTypes.MALEBRANCHE.get(), context -> new GuardianRenderer<>(context, "malebranche", 1.15F));
        event.registerEntityRenderer(ModEntityTypes.DIABLILLO.get(), context -> new GuardianRenderer<>(context, "diablillo", 1.1F));
        RealmCreature.TYPES.forEach((species, type) ->
                event.registerEntityRenderer(type.get(), context -> new GuardianRenderer<>(context, species.id, species.scale)));
        event.registerEntityRenderer(ModEntityTypes.HOMBRE_ALARGADO.get(), AlargadoRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.METEOR.get(), MeteorRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.AIR_SLASH.get(), AirSlashRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.AGARRE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.GOD_PROP.get(), GodPropRenderer::new);
        for (int i = 0; i < ModEntityTypes.GOD_NAMES.length; i++) {
            String god = ModEntityTypes.GOD_NAMES[i];
            if (GodBossEntity.usesGeoModel(god)) { // modelo y animaciones de Blockbench (GeckoLib)
                event.registerEntityRenderer(ModEntityTypes.GODS.get(i).get(), context -> new GodGeoRenderer(context));
            } else {
                event.registerEntityRenderer(ModEntityTypes.GODS.get(i).get(), context -> new GodBossRenderer(context, god));
            }
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Networking::register);
        event.enqueueWork(GasMask::setup);
        event.enqueueWork(() -> Attributes.KNOCKBACK_RESISTANCE.setSyncable(true)); // el viento de Ashen lo mueve cada cliente
        if (ModList.get().isLoaded("toughasnails")) {
            event.enqueueWork(TanCompat::registerClimate);
        }
        event.enqueueWork(() -> {
            brew(Items.PRISMARINE_CRYSTALS, ModEffects.AQUATIC_ENZYME_POTION.get());
            brew(Items.CACTUS, ModEffects.NO_THIRST_POTION.get());
            brew(Items.AMETHYST_SHARD, ModEffects.SERENITY_POTION.get());
        });
    }

    /** Las pociones propias salen de la pocion rara (awkward) y un ingrediente. */
    private static void brew(Item ingredient, Potion result) {
        BrewingRecipeRegistry.addRecipe(StrictNBTIngredient.of(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD)), Ingredient.of(ingredient),
                PotionUtils.setPotion(new ItemStack(Items.POTION), result));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.WEAK_BRANCH);
            event.accept(ModItems.STRONG_BRANCH);
            event.accept(ModItems.PLANT_FIBER);
            event.accept(ModItems.DRIED_HERB);
            event.accept(ModItems.CIGAR);
            event.accept(ModItems.PIPE);
            event.accept(ModItems.HALLUCINOGENIC_HERB);
            event.accept(ModBlocks.HALLUCINOGENIC_PLANT_ITEM);
            event.accept(Drinks.WHITE_WINE_ITEM);
            event.accept(Drinks.WINE_GLASS);
            Drinks.GLASSES.forEach(event::accept);
            event.accept(Drinks.EMPTY_FLASK);
            Drinks.FLASKS.values().forEach(event::accept);
            event.accept(ModItems.IMPROVISED_AXE);
            event.accept(ModItems.ORBE_DE_ORIGENES);
            RealmBlocks.ITEMS.forEach(item -> event.accept(item));
            ModItems.ARCANS.forEach(coin -> event.accept(coin));
            event.accept(ModBlocks.COSMISIUM_ORE_ITEM);
            event.accept(ModItems.COSMISIUM_SHARD);
            event.accept(ModItems.COSMISIUM);
            event.accept(ModItems.COMPENDIUM);
            event.accept(ModItems.ALARM_DETECTOR);
            event.accept(ModBlocks.RESEARCH_TABLE_ITEM);
            event.accept(ModItems.RAW_BLACK_STEEL);
            event.accept(ModItems.RAW_DARK_METAL);
            RealmCreature.EGGS.values().forEach(egg -> event.accept(egg));
            event.accept(ModItems.HOMBRE_ALARGADO_EGG);
            event.accept(ModItems.DAMAGE_DUMMY_EGG);
            ModItems.GOD_EGGS.forEach(egg -> event.accept(egg));
            ModItems.EGGS.forEach(egg -> event.accept(egg));
            ModItems.TOMES.forEach(tome -> IntStream.rangeClosed(1, Tomes.VOLUMES).forEach(volume -> event.accept(((TomeItem) tome.get()).stack(volume))));
            event.accept(ModItems.ANILLO_DE_PURIFICACION);
            event.accept(ModItems.BATERIA_LUNAR);
            event.accept(ModItems.VINCULO_DE_CARNE);
            event.accept(ModItems.ESCAFANDRA);
            event.accept(ModItems.MEMORIA_DEL_CIELO);
            event.accept(ModItems.TWILIGHT_CRYSTAL);
            event.accept(ModItems.IDOLO_PRIMIGENIO);
            event.accept(ModItems.ABYSSAL_EYE);
            event.accept(ModItems.BARCA_DE_CARONTE);
            event.accept(ModItems.COLMILLO_DE_CERBERO);
            event.accept(ModItems.MAZO_DE_MINOS);
            event.accept(ModItems.PLUMA_DE_ALECTO);
            event.accept(ModItems.BRAZALETE_CUERO);
            event.accept(ModItems.BRAZALETE_HIERRO);
            event.accept(ModItems.BRAZALETE_DARK_METAL);
            event.accept(ModBlocks.ALTAR_PATER_ITEM);
            event.accept(ModBlocks.ALTAR_FILIS_ITEM);
            event.accept(ModBlocks.ALTAR_LUNA_ITEM);
            event.accept(ModBlocks.ALTAR_MEIDRIS_ITEM);
            event.accept(ModBlocks.ALTAR_DEIROS_ITEM);
            event.accept(ModBlocks.PLAYER_RESPAWN_BLOCK_ITEM);
            event.accept(ModBlocks.PRIVATE_CHEST_ITEM);
            ModBlocks.HEAVY_CROSSBOW_ITEMS.forEach(event::accept);
            event.accept(ModBlocks.DEEPSLATE_SAPPHIRE_ORE_ITEM);
            event.accept(ModBlocks.END_DARK_METAL_ORE_ITEM);
            ModBlocks.VOID_ORES.forEach(event::accept);
        }
    }
}
