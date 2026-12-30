// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.mojang.logging.LogUtils;
import com.tudominio.testamentodelacarne.crafting.ModCrafting;
import com.tudominio.testamentodelacarne.networking.packet.Networking;
import com.tudominio.testamentodelacarne.util.ModTiers;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/**
 * Recuperada por decompilacion de mods/examplemod-1.0.0.jar (build del 2025-07-19) y reescrita
 * con mappings oficiales legibles. Logica y valores preservados 1:1 respecto al original.
 */
@Mod(TestamentoDeLaCarne.MODID)
public class TestamentoDeLaCarne {
    public static final String MODID = "testamentodelacarne";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> TESTAMENTO_TAB = CREATIVE_MODE_TABS.register(
            "testamento_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack((ItemLike) ModItems.FRAGMENTO_DE_MEMORIA.get()))
                    .title(Component.translatable("creativetab.testamento_tab"))
                    .displayItems((params, output) -> {
                        output.accept((ItemLike) ModItems.FRAGMENTO_DE_MEMORIA.get());
                        output.accept((ItemLike) ModItems.CORAZON_DE_PIEDRA_INERTE.get());
                        output.accept((ItemLike) ModItems.ENGRANAJE_ARCANO.get());
                        output.accept((ItemLike) ModItems.LENTE_DE_LA_VERDAD_OCULTA.get());
                        output.accept((ItemLike) ModItems.LAGRIMA_CONSAGRADA.get());
                        output.accept((ItemLike) ModItems.BUSCADOR_DE_ECOS.get());
                        output.accept((ItemLike) ModItems.NUCLEO_DE_AUTOMATA.get());
                        output.accept((ItemLike) ModItems.ALMA_CORRUPTA.get());
                        output.accept((ItemLike) ModItems.RELIQUIA_DEL_APOSTATA.get());
                        output.accept((ItemLike) ModItems.CHASIS_ENGRANAJE.get());
                        output.accept((ItemLike) ModItems.GEMA_SANGRE_IMBUIDA.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_DEMONIO_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_DEMONIO_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_DEMONIO_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_HEREJE_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_HEREJE_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_HEREJE_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_ANGEL_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_ANGEL_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_ANGEL_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_SIERVO_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_SIERVO_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_SIERVO_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_MALNACIDO_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_MALNACIDO_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_MALNACIDO_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_PURIFICADO_3.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_AUTOMATA_1.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_AUTOMATA_2.get());
                        output.accept((ItemLike) ModItems.ESPADA_ANIMA_AUTOMATA_3.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_HELMET.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_BOOTS.get());
                        output.accept((ItemLike) ModItems.DARK_METAL_CHAIN.get());
                        output.accept((ItemLike) ModItems.HOLY_HOOD.get());
                        output.accept((ItemLike) ModItems.HOLY_ROBES.get());
                        output.accept((ItemLike) ModItems.HOLY_TROUSERS.get());
                        output.accept((ItemLike) ModItems.HOLY_FOOTPADS.get());
                        output.accept((ItemLike) ModItems.DARK_CHAINMAIL_HELMET.get());
                        output.accept((ItemLike) ModItems.DARK_CHAINMAIL_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.DARK_CHAINMAIL_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.DARK_CHAINMAIL_BOOTS.get());
                        output.accept((ItemLike) ModItems.DIASCITE_SWORD.get());
                        output.accept((ItemLike) ModItems.DIASCITE_HELMET.get());
                        output.accept((ItemLike) ModItems.DIASCITE_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.DIASCITE_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.DIASCITE_BOOTS.get());
                        output.accept((ItemLike) ModCrafting.TIER2_TABLE_ITEM.get());
                        output.accept((ItemLike) ModCrafting.TIER3_TABLE_ITEM.get());
                        output.accept((ItemLike) ModItems.GRAVITITE_GEM.get());
                        output.accept((ItemLike) ModItems.GRAVITITE_INGOT.get());
                        output.accept((ItemLike) ModItems.BLUE_FLINT_AND_STEEL.get());
                        output.accept((ItemLike) ModItems.ARCANE_SWORD.get());
                        output.accept((ItemLike) ModItems.ARCANE_PICKAXE.get());
                        output.accept((ItemLike) ModItems.ARCANE_AXE.get());
                        output.accept((ItemLike) ModItems.ARCANE_SHOVEL.get());
                        output.accept((ItemLike) ModItems.ARCANE_HOE.get());
                        output.accept((ItemLike) ModItems.ARCANE_HELMET.get());
                        output.accept((ItemLike) ModItems.ARCANE_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.ARCANE_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.ARCANE_BOOTS.get());
                        output.accept((ItemLike) ModItems.BLACK_STEEL_HELMET.get());
                        output.accept((ItemLike) ModItems.BLACK_STEEL_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.BLACK_STEEL_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.BLACK_STEEL_BOOTS.get());
                        output.accept((ItemLike) ModItems.STONE_BUTCHER_KNIFE.get());
                        output.accept((ItemLike) ModItems.NAGA_HELMET.get());
                        output.accept((ItemLike) ModItems.NAGA_BOOTS.get());
                        output.accept((ItemLike) ModItems.UNSETTLING_HELMET.get());
                        output.accept((ItemLike) ModItems.UNSETTLING_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.UNSETTLING_BOOTS.get());
                        output.accept((ItemLike) ModItems.DARKNESS_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.DARKNESS_BOOTS.get());
                        output.accept((ItemLike) ModItems.WROUGHT_SCRAP.get());
                        output.accept((ItemLike) ModItems.WROUGHT_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.WROUGHT_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.WROUGHT_BOOTS.get());
                        output.accept((ItemLike) ModItems.PHOENIX_INGOT.get());
                        output.accept((ItemLike) ModItems.VALKYRIE_INGOT.get());
                        output.accept((ItemLike) ModItems.WINTRY_ESSENCE.get());
                        output.accept((ItemLike) ModItems.WINTRY_INGOT.get());
                        output.accept((ItemLike) ModItems.WINTRY_HELMET.get());
                        output.accept((ItemLike) ModItems.WINTRY_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.WINTRY_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.WINTRY_BOOTS.get());
                        output.accept((ItemLike) ModItems.NEON_INGOT.get());
                        output.accept((ItemLike) ModItems.NEON_HELMET.get());
                        output.accept((ItemLike) ModItems.NEON_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.NEON_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.NEON_BOOTS.get());
                        output.accept((ItemLike) ModItems.WINTRY_SWORD.get());
                        output.accept((ItemLike) ModItems.WINTRY_PICKAXE.get());
                        output.accept((ItemLike) ModItems.WINTRY_AXE.get());
                        output.accept((ItemLike) ModItems.WINTRY_SHOVEL.get());
                        output.accept((ItemLike) ModItems.WINTRY_HOE.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_SWORD.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_PICKAXE.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_AXE.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_SHOVEL.get());
                        output.accept((ItemLike) ModItems.SAPPHIRE_HOE.get());
                        output.accept((ItemLike) ModItems.DARK_METAL_PICKAXE.get());
                        output.accept((ItemLike) ModItems.DARK_METAL_AXE.get());
                        output.accept((ItemLike) ModItems.DARK_METAL_SHOVEL.get());
                        output.accept((ItemLike) ModItems.DARK_METAL_HOE.get());
                        ModItems.GRAVITITE_MAGE.forEach(piece -> output.accept((ItemLike) piece.get()));
                        ModItems.DIVINE.forEach(piece -> output.accept((ItemLike) piece.get()));
                        output.accept((ItemLike) ModItems.LUNAR_RUNE.get());
                        output.accept((ItemLike) ModItems.RUNIC_PLATE.get());
                        output.accept((ItemLike) ModItems.PRISMA_CONVERTIDOR.get());
                        output.accept((ItemLike) ModItems.RUBY_HELMET.get());
                        output.accept((ItemLike) ModItems.RUBY_CHESTPLATE.get());
                        output.accept((ItemLike) ModItems.RUBY_LEGGINGS.get());
                        output.accept((ItemLike) ModItems.RUBY_BOOTS.get());
                        output.accept((ItemLike) ModItems.RUBY_SWORD.get());
                        output.accept((ItemLike) ModItems.RUBY_PICKAXE.get());
                        output.accept((ItemLike) ModItems.RUBY_AXE.get());
                        output.accept((ItemLike) ModItems.RUBY_SHOVEL.get());
                        output.accept((ItemLike) ModItems.RUBY_HOE.get());
                        MaterialWeapons.ALL.forEach(weapon -> output.accept((ItemLike) weapon.get()));
                        ModItems.CELESTIAL_PARTS.forEach(part -> output.accept((ItemLike) part.get()));
                        // Armas de otros mods que no aparecian en el creativo.
                        for (String extra : new String[] {"cataclysm:zweiender", "cataclysm:final_fractal"}) {
                            var item = ForgeRegistries.ITEMS.getValue(
                                    ResourceLocation.tryParse(extra));
                            if (item != null && item != Items.AIR) {
                                output.accept((ItemLike) item);
                            }
                        }
                    })
                    .build()
    );

    public TestamentoDeLaCarne() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModCrafting.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addPackFinders);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Networking::register);
        event.enqueueWork(() -> TierSortingRegistry.registerTier(
                ModTiers.DARK_METAL_TIER,
                ResourceLocation.fromNamespaceAndPath("testamentodelacarne", "dark_metal"),
                List.of(Tiers.DIAMOND), List.of(Tiers.NETHERITE)));
    }

    /**
     * Expone el datapack embebido en este mod (advancements, functions, recetas propias)
     * como un pack de servidor activable via "/datapack enable mod:testamentodelacarne".
     */
    private void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            IModFile modFile = ModList.get().getModFileById(MODID).getFile();
            event.addRepositorySource(packConsumer -> {
                Pack pack = Pack.readMetaAndCreate(
                        "builtin/" + MODID,
                        Component.translatable("pa.msg.99a11a9619"),
                        true,
                        path -> new PathPackResources(modFile.getFileName() + ":" + path, modFile.findResource(path), true),
                        PackType.SERVER_DATA,
                        Pack.Position.TOP,
                        PackSource.BUILT_IN
                );
                if (pack != null) {
                    packConsumer.accept(pack);
                }
            });
        }
    }
}
