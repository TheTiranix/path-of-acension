// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.heaven.HeavenChunkGenerator;
import com.tcorigenes.tcorigenes.heaven.Sight;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/** Pasa a bloques reales lo que dibuja HellShape, con la misma maquina que el Cielo. */
public final class HellChunkGenerator extends HeavenChunkGenerator {
    public static final Codec<HellChunkGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryOps.retrieveElement(biome("hell")),
            RegistryOps.retrieveElement(biome("hell_feathers")),
            RegistryOps.retrieveElement(biome("hell_flesh")),
            RegistryOps.retrieveElement(biome("hell_frost")),
            RegistryOps.retrieveElement(biome("hell_fire")),
            RegistryOps.retrieveElement(biome("hell_souls"))
    ).apply(instance, instance.stable(HellChunkGenerator::new)));

    private HellChunkGenerator(Holder<Biome> ash, Holder<Biome> feathers, Holder<Biome> flesh, Holder<Biome> frost, Holder<Biome> fire, Holder<Biome> souls) {
        super(new Zones(List.of(ash, feathers, flesh, frost, fire, souls)));
    }

    /** Un bioma por zona, en el orden de HellShape.Zone. Adentro del cuerpo es otro bioma que afuera, a la misma altura. */
    private static final class Zones extends BiomeSource {
        private static final Codec<Zones> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Biome.CODEC.listOf().fieldOf("biomes").forGetter(zones -> zones.biomes)).apply(instance, Zones::new));
        private final List<Holder<Biome>> biomes;

        private Zones(List<Holder<Biome>> biomes) {
            this.biomes = biomes;
        }

        @Override
        protected Codec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return biomes.stream();
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            return biomes.get(HellShape.zone(x << 2, y << 2, z << 2).ordinal());
        }
    }

    /** Ver ModStructureTypes: estos registros solo aceptan altas durante RegisterEvent. */
    public static void register(IEventBus modEventBus) {
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("tcorigenes", "hell");
        modEventBus.addListener((RegisterEvent event) -> {
            event.register(Registries.CHUNK_GENERATOR, helper -> helper.register(name, CODEC));
            event.register(Registries.BIOME_SOURCE, helper -> helper.register(name, Zones.CODEC));
        });
    }

    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("tcorigenes", path));
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    protected HeavenCanvas paint(int chunkX, int chunkZ) {
        return HellShape.draw(chunkX, chunkZ);
    }

    @Override
    protected String loot(int x, int z) {
        return "tcorigenes:chests/hell_wastes";
    }

    /** Donde espera cada guardian, segun STOP_NAMES. */
    @Override
    public List<Sight> sights(int x, int z, int reach) {
        List<Sight> out = HellWastes.sights(x, z, reach);
        out.add(new Sight("hell_caronte", HellShape.STOPS[2][0], HellShape.STOPS[2][2]));
        out.add(new Sight("hell_cerbero", HellShape.KENNEL_X, HellShape.KENNEL_Z));
        out.add(new Sight("hell_minos", HellShape.CITY_X, HellShape.CITY_Z));
        out.add(new Sight("hell_alecto", HellShape.NEST_CX, HellShape.NEST_CZ));
        out.add(new Sight("hell_deiros", HellShape.STOPS[11][0], HellShape.STOPS[11][2]));
        return out;
    }

    @Override
    protected int lowest() {
        return HellShape.MIN_Y;
    }

    @Override
    protected int highest() {
        return HellShape.MAX_Y;
    }

    @Override
    public int getMinY() {
        return HellShape.MIN_Y;
    }

    @Override
    public int getGenDepth() {
        return HellShape.MAX_Y + 1 - HellShape.MIN_Y;
    }

    @Override
    public int getSeaLevel() {
        return HellShape.MIN_Y;
    }
}
