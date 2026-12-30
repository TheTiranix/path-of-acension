// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.worldgen;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * En que capas del overworld sale cada mineral de los mods. Corre despues de los demas y toca lo que cada mod ya puso: a unos les cambia la altura, a
 * otros los saca, y los que tienen que salir "como el diamante" son una copia de las vetas del diamante de ese bioma, sea cual sea su generacion.
 */
public record OreLayers() implements BiomeModifier {
    private static final OreLayers IT = new OreLayers();
    private static final Codec<OreLayers> CODEC = Codec.unit(IT);
    private static final DeferredRegister<Codec<? extends BiomeModifier>> TYPES = DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, "tcorigenes");

    static {
        TYPES.register("ore_layers", () -> CODEC);
    }

    /** Entre que alturas nacen las vetas. Una veta baja hasta 4 bloques desde donde nace: con 34 nada queda por debajo de la capa 30. */
    private record Range(int low, int high, boolean peak) {
        private HeightRangePlacement placement() {
            return peak ? HeightRangePlacement.triangle(VerticalAnchor.absolute(low), VerticalAnchor.absolute(high))
                    : HeightRangePlacement.uniform(VerticalAnchor.absolute(low), VerticalAnchor.absolute(high));
        }
    }

    private static final Map<String, Range> MOVED = Map.of(
            "mekanism:ore_tin_small", new Range(34, 90, true),
            "mekanism:ore_tin_large", new Range(34, 84, true),
            "mekanism:ore_lead_normal", new Range(34, 80, true),
            "mekanism:ore_fluorite_normal", new Range(34, 70, false),
            "mekanism:ore_fluorite_buried", new Range(34, 62, true),
            "create:zinc_ore", new Range(34, 80, false),
            "mekanism:ore_uranium_small", new Range(14, 28, false),
            "mekanism:ore_uranium_buried", new Range(14, 28, false));

    private static final Set<String> REMOVED = Set.of("valoria:sapphire_ore_placed", "valoria:sapphire_geode", "valoria:ruby_ore_placed", "valoria:ruby_geode", "iceandfire:sapphire_ore",
            "born_in_chaos_v1:infected_diamond_ore_feature", "born_in_chaos_v1:infected_deepslate_diamond_ore_feature");

    private static final Set<String> DIAMOND = Set.of("minecraft:ore_diamond", "minecraft:ore_diamond_large", "minecraft:ore_diamond_buried");

    /** Una copia de las vetas del diamante: con que bloques, y que parte de ellas salen. */
    private record Like(String stone, String deepslate, float share) {
    }

    private static final List<Like> LIKE_DIAMOND = List.of(new Like("iceandfire:sapphire_ore", "tcorigenes:deepslate_sapphire_ore", 0.9F),
            new Like("born_in_chaos_v1:infected_diamond_ore", "born_in_chaos_v1:infected_deepslate_diamond_ore", 0.1F));

    /** Deja pasar esa parte de las vetas, al azar. */
    private static final class Share extends PlacementFilter {
        private final float share;

        private Share(float share) {
            this.share = share;
        }

        @Override
        protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
            return random.nextFloat() < share;
        }

        @Override
        public PlacementModifierType<?> type() {
            return PlacementModifierType.RARITY_FILTER; // nunca se escribe a disco
        }
    }

    /** Todos los biomas comparten la misma copia: el orden de generacion se arma comparando los objetos. */
    private static final Map<PlacedFeature, Holder<PlacedFeature>[]> COPIES = new ConcurrentHashMap<>();

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC;
    }

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.AFTER_EVERYTHING || !biome.is(BiomeTags.IS_OVERWORLD)) {
            return;
        }
        for (GenerationStep.Decoration step : GenerationStep.Decoration.values()) {
            List<Holder<PlacedFeature>> features = builder.getGenerationSettings().getFeatures(step);
            List<Holder<PlacedFeature>> out = new ArrayList<>();
            for (Holder<PlacedFeature> each : features) {
                String name = each.unwrapKey().map(key -> key.location().toString()).orElse("");
                if (MOVED.containsKey(name)) {
                    out.add(copies(each, feature -> new Holder[] {moved(feature, MOVED.get(name).placement())})[0]);
                } else if (!REMOVED.contains(name)) {
                    out.add(each);
                    if (DIAMOND.contains(name)) {
                        out.addAll(List.of(copies(each, OreLayers::likes)));
                    }
                }
            }
            if (!out.equals(features)) {
                features.clear();
                features.addAll(out);
            }
        }
    }

    private static Holder<PlacedFeature>[] copies(Holder<PlacedFeature> feature, Function<PlacedFeature, Holder<PlacedFeature>[]> make) {
        return COPIES.computeIfAbsent(feature.value(), make);
    }

    private static Holder<PlacedFeature> moved(PlacedFeature old, HeightRangePlacement height) {
        List<PlacementModifier> placement = new ArrayList<>(old.placement());
        placement.replaceAll(each -> each instanceof HeightRangePlacement ? height : each);
        return Holder.direct(new PlacedFeature(old.feature(), placement));
    }

    @SuppressWarnings("unchecked")
    private static Holder<PlacedFeature>[] likes(PlacedFeature diamond) {
        List<Holder<PlacedFeature>> out = new ArrayList<>();
        for (Like like : LIKE_DIAMOND) {
            Block stone = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(like.stone));
            Block deepslate = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(like.deepslate));
            if (!(diamond.feature().value().config() instanceof OreConfiguration ore) || stone == null || stone == Blocks.AIR || deepslate == null || deepslate == Blocks.AIR) {
                continue;
            }
            List<OreConfiguration.TargetBlockState> targets = ore.targetStates.stream()
                    .map(t -> OreConfiguration.target(t.target, (t.state.is(Blocks.DEEPSLATE_DIAMOND_ORE) ? deepslate : stone).defaultBlockState())).toList();
            List<PlacementModifier> placement = new ArrayList<>(diamond.placement());
            placement.add(1, new Share(like.share)); // despues de cuantas por chunk
            out.add(Holder.direct(new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(targets, ore.size, ore.discardChanceOnAirExposure))), placement)));
        }
        return out.toArray(new Holder[0]);
    }
}
