// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes;

import com.tcorigenes.tcorigenes.ability.AbilityRegistry;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.compat.PlayerReviveCompat;
import com.tcorigenes.tcorigenes.core.capability.event.ModCommands;
import com.tcorigenes.tcorigenes.core.capability.event.ModEvents;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.faction.ModStructurePieceTypes;
import com.tcorigenes.tcorigenes.faction.ModStructureTypes;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.item.ModItems;
import com.tcorigenes.tcorigenes.networking.Networking;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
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
        ModItems.register(modEventBus);
        com.tcorigenes.tcorigenes.effect.ModEffects.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModEntityTypes.register(modEventBus);
        com.tcorigenes.tcorigenes.hell.ModSounds.SOUNDS.register(modEventBus);
        ModStructurePieceTypes.register(modEventBus);
        com.tcorigenes.tcorigenes.faction.kingdom.Riches.register(modEventBus);
        ModStructureTypes.register(modEventBus);
        com.tcorigenes.tcorigenes.heaven.HeavenChunkGenerator.register(modEventBus);
        com.tcorigenes.tcorigenes.hell.HellChunkGenerator.register(modEventBus);
        com.tcorigenes.tcorigenes.realm.RealmChunkGenerator.register(modEventBus);
        com.tcorigenes.tcorigenes.worldgen.OreLayers.register(modEventBus);
        AbilityRegistry.registerDefaults();
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(TCOrigenes::registerAttributes);
        modEventBus.addListener(com.tcorigenes.tcorigenes.realm.RealmCreature::placements);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(TCOrigenes::registerOverlays));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings::onRegisterKeyMappings));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(TCOrigenes::registerEntityRenderers));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(com.tcorigenes.tcorigenes.client.ModModelLayers::registerLayerDefinitions));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modEventBus.addListener(com.tcorigenes.tcorigenes.client.RaceRenderEvents::onAddLayers));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(com.tcorigenes.tcorigenes.client.RaceRenderEvents.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(com.tcorigenes.tcorigenes.client.MobLevelDisplay.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(com.tcorigenes.tcorigenes.client.RankingButtons.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(com.tcorigenes.tcorigenes.client.WeaponWeightTooltip.class));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.register(com.tcorigenes.tcorigenes.client.PacifistButton.class));
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, com.tcorigenes.tcorigenes.client.HudConfig.SPEC, "tcorigenes-client.toml");
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(ModEvents.class);
        MinecraftForge.EVENT_BUS.register(ModCommands.class);
        PlayerReviveCompat.register();
        com.tcorigenes.tcorigenes.compat.MagicRestrictions.register();
        com.tcorigenes.tcorigenes.compat.MagicBalance.register();
    }

    private static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("ability_cooldown", new com.tcorigenes.tcorigenes.ability.client.AbilityHudOverlay());
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntityTypes.FACTION_NPC.get(), FactionNpcEntity.createAttributes().build());
        event.put(ModEntityTypes.ANIMA_SPIRIT.get(), com.tcorigenes.tcorigenes.ability.AnimaSpiritEntity.createAttributes().build());
        event.put(ModEntityTypes.DAMAGE_DUMMY.get(), com.tcorigenes.tcorigenes.core.DamageDummyEntity.createAttributes().build());
        event.put(ModEntityTypes.CARONTE.get(), com.tcorigenes.tcorigenes.hell.CaronteEntity.createAttributes().build());
        event.put(ModEntityTypes.CERBERO.get(), com.tcorigenes.tcorigenes.hell.CerberoEntity.createAttributes().build());
        event.put(ModEntityTypes.MINOS.get(), com.tcorigenes.tcorigenes.hell.MinosEntity.createAttributes().build());
        event.put(ModEntityTypes.ALMA.get(), com.tcorigenes.tcorigenes.hell.AlmaEntity.createAttributes().build());
        event.put(ModEntityTypes.MALEBRANCHE.get(), com.tcorigenes.tcorigenes.hell.MalebrancheEntity.createAttributes().build());
        com.tcorigenes.tcorigenes.realm.RealmCreature.TYPES.forEach((species, type) -> event.put(type.get(), com.tcorigenes.tcorigenes.realm.RealmCreature.attributes(species)));
        event.put(ModEntityTypes.DIABLILLO.get(), com.tcorigenes.tcorigenes.hell.DiablilloEntity.createAttributes().build());
        event.put(ModEntityTypes.ALECTO.get(), com.tcorigenes.tcorigenes.hell.AlectoEntity.createAttributes().build());
        for (var god : ModEntityTypes.GODS) {
            event.put(god.get(), com.tcorigenes.tcorigenes.boss.GodBossEntity.createAttributes().build());
        }
    }

    private static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntityTypes.FACTION_NPC.get(), com.tcorigenes.tcorigenes.faction.client.FactionNpcRenderer::new);
        event.registerBlockEntityRenderer(com.tcorigenes.tcorigenes.block.ModBlocks.PRIVATE_CHEST_ENTITY.get(), com.tcorigenes.tcorigenes.client.PrivateChestRenderer::new);
        event.registerBlockEntityRenderer(com.tcorigenes.tcorigenes.block.ModBlocks.HEAVY_CROSSBOW_ENTITY.get(), com.tcorigenes.tcorigenes.faction.client.HeavyCrossbowRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.HEAVY_BOLT.get(), com.tcorigenes.tcorigenes.faction.client.HeavyBoltRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.SPELL_BOLT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.WEAK_POINT.get(), com.tcorigenes.tcorigenes.client.WeakPointRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.ANIMA_SPIRIT.get(), com.tcorigenes.tcorigenes.client.AnimaSpiritRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.DAMAGE_DUMMY.get(), com.tcorigenes.tcorigenes.client.DamageDummyRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.CARONTE.get(), com.tcorigenes.tcorigenes.client.hell.CaronteRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.BARCA_DE_CARONTE.get(), com.tcorigenes.tcorigenes.client.hell.BarcaRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.CERBERO.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "cerbero", 2.2F));
        event.registerEntityRenderer(ModEntityTypes.MINOS.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "minos", 2.2F));
        event.registerEntityRenderer(ModEntityTypes.ALECTO.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "alecto", 1.6F));
        event.registerEntityRenderer(ModEntityTypes.ALMA.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "alma", 1.0F));
        event.registerEntityRenderer(ModEntityTypes.MALEBRANCHE.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "malebranche", 1.15F));
        event.registerEntityRenderer(ModEntityTypes.DIABLILLO.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, "diablillo", 1.1F));
        com.tcorigenes.tcorigenes.realm.RealmCreature.TYPES.forEach((species, type) ->
                event.registerEntityRenderer(type.get(), context -> new com.tcorigenes.tcorigenes.client.hell.GuardianRenderer<>(context, species.id, species.scale)));
        event.registerEntityRenderer(ModEntityTypes.METEOR.get(), com.tcorigenes.tcorigenes.client.MeteorRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.AGARRE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        for (int i = 0; i < ModEntityTypes.GOD_NAMES.length; i++) {
            String god = ModEntityTypes.GOD_NAMES[i];
            if (com.tcorigenes.tcorigenes.boss.GodBossEntity.usesGeoModel(god)) { // modelo y animaciones de Blockbench (GeckoLib)
                event.registerEntityRenderer(ModEntityTypes.GODS.get(i).get(), context -> new com.tcorigenes.tcorigenes.client.boss.GodGeoRenderer(context, god));
            } else {
                event.registerEntityRenderer(ModEntityTypes.GODS.get(i).get(), context -> new com.tcorigenes.tcorigenes.client.boss.GodBossRenderer(context, god));
            }
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Networking::register);
        event.enqueueWork(() -> net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE.setSyncable(true)); // el viento de Ashen lo mueve cada cliente
        if (net.minecraftforge.fml.ModList.get().isLoaded("toughasnails")) {
            event.enqueueWork(com.tcorigenes.tcorigenes.compat.TanCompat::registerClimate);
        }
        // Pocion de Enzima Acuatica: pocion rara (awkward) + cristales de prismarina.
        event.enqueueWork(() -> net.minecraftforge.common.brewing.BrewingRecipeRegistry.addRecipe(
                net.minecraftforge.common.crafting.StrictNBTIngredient.of(net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION), net.minecraft.world.item.alchemy.Potions.AWKWARD)),
                net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.world.item.Items.PRISMARINE_CRYSTALS),
                net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),
                        com.tcorigenes.tcorigenes.effect.ModEffects.AQUATIC_ENZYME_POTION.get())));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.WEAK_BRANCH);
            event.accept(ModItems.STRONG_BRANCH);
            event.accept(ModItems.PLANT_FIBER);
            event.accept(ModItems.IMPROVISED_AXE);
            event.accept(ModItems.ORBE_DE_ORIGENES);
            com.tcorigenes.tcorigenes.realm.RealmBlocks.ITEMS.forEach(item -> event.accept(item));
            event.accept(ModItems.RAW_BLACK_STEEL);
            com.tcorigenes.tcorigenes.realm.RealmCreature.EGGS.values().forEach(egg -> event.accept(egg));
            event.accept(ModItems.DAMAGE_DUMMY_EGG);
            ModItems.GOD_EGGS.forEach(egg -> event.accept(egg));
            event.accept(ModItems.ANILLO_DE_PURIFICACION);
            event.accept(ModItems.BATERIA_LUNAR);
            event.accept(ModItems.VINCULO_DE_CARNE);
            event.accept(ModItems.ESCAFANDRA);
            event.accept(ModItems.MEMORIA_DEL_CIELO);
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
            event.accept(ModBlocks.ALTAR_TEMPO_ITEM);
            event.accept(ModBlocks.PLAYER_RESPAWN_BLOCK_ITEM);
            event.accept(ModBlocks.PRIVATE_CHEST_ITEM);
            ModBlocks.HEAVY_CROSSBOW_ITEMS.forEach(event::accept);
            event.accept(ModBlocks.DEEPSLATE_SAPPHIRE_ORE_ITEM);
            event.accept(ModBlocks.END_DARK_METAL_ORE_ITEM);
        }
    }
}
