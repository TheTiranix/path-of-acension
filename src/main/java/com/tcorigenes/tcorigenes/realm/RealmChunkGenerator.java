// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tcorigenes.tcorigenes.heaven.HeavenCanvas;
import com.tcorigenes.tcorigenes.heaven.HeavenChunkGenerator;
import com.tcorigenes.tcorigenes.heaven.Sight;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/** Pasa a bloques las cuatro dimensiones sin fin (ver Realm), con la misma maquina que el Cielo. Cual es y sus biomas salen de data/tcorigenes/dimension. */
public final class RealmChunkGenerator extends HeavenChunkGenerator {
    public static final Codec<RealmChunkGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("realm").forGetter(generator -> generator.zones.name),
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(generator -> generator.zones.biomes)
    ).apply(instance, instance.stable((name, biomes) -> new RealmChunkGenerator(new Zones(name, biomes)))));

    private final Zones zones;

    private RealmChunkGenerator(Zones zones) {
        super(zones);
        this.zones = zones;
    }

    private static final class Zones extends BiomeSource {
        private static final Codec<Zones> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("realm").forGetter(zones -> zones.name),
                Biome.CODEC.listOf().fieldOf("biomes").forGetter(zones -> zones.biomes)).apply(instance, Zones::new));
        private final String name;
        private final Realm realm;
        private final List<Holder<Biome>> biomes;

        private Zones(String name, List<Holder<Biome>> biomes) {
            this.name = name;
            this.realm = Realm.of(name);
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
            return biomes.get(Math.min(biomes.size() - 1, realm.biome(x << 2, y << 2, z << 2)));
        }
    }

    /** Ver ModStructureTypes: estos registros solo aceptan altas durante RegisterEvent. */
    public static void register(IEventBus modEventBus) {
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("tcorigenes", "realm");
        modEventBus.addListener((RegisterEvent event) -> {
            event.register(Registries.CHUNK_GENERATOR, helper -> helper.register(name, CODEC));
            event.register(Registries.BIOME_SOURCE, helper -> helper.register(name, Zones.CODEC));
        });
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    protected HeavenCanvas paint(int chunkX, int chunkZ) {
        return zones.realm.draw(chunkX, chunkZ);
    }

    /** Las piramides y ruinas del desierto del overworld tambien salen en el blanco. */
    @Override
    protected boolean hasStructures() {
        return zones.name.equals("ashen_realm");
    }

    @Override
    protected String loot(int x, int z) {
        return "tcorigenes:chests/" + zones.name;
    }

    @Override
    public List<Sight> sights(int x, int z, int reach) {
        return zones.realm.sights(x, z, reach);
    }

    @Override
    protected int lowest() {
        return zones.realm.minY;
    }

    @Override
    protected int highest() {
        return zones.realm.maxY;
    }

    @Override
    public int getMinY() {
        return zones.realm.minY;
    }

    @Override
    public int getGenDepth() {
        return zones.realm.maxY + 1 - zones.realm.minY;
    }

    @Override
    public int getSeaLevel() {
        return zones.realm.sea();
    }

    /** Sin dibujar el chunk entero: el suelo se sabe con una cuenta. */
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        int top = (int) Math.round(zones.realm.top(x, z));
        return 1 + (type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG ? top : Math.max(top, zones.realm.sea()));
    }
}
