// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import com.tcorigenes.tcorigenes.world.SurfaceSlabs;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/** Pasa a bloques reales lo que dibuja HeavenShape. Sin estructuras ni decoracion de otros mods: nadie toca la obra de Pater. */
public class HeavenChunkGenerator extends ChunkGenerator {
    public static final Codec<HeavenChunkGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryOps.retrieveElement(biome("heaven_throne")),
            RegistryOps.retrieveElement(biome("heaven_gardens")),
            RegistryOps.retrieveElement(biome("heaven_ruins")),
            RegistryOps.retrieveElement(biome("heaven")),
            RegistryOps.retrieveElement(biome("heaven_torn"))
    ).apply(instance, instance.stable(HeavenChunkGenerator::new)));

    private static final Map<Short, BlockState> STATES = new ConcurrentHashMap<>();

    private HeavenChunkGenerator(Holder<Biome> throne, Holder<Biome> gardens, Holder<Biome> ruins, Holder<Biome> threshold, Holder<Biome> torn) {
        this(new Zones(List.of(throne, gardens, ruins, threshold, torn)));
    }

    /** Para otra dimension dibujada igual (ver HellChunkGenerator). */
    protected HeavenChunkGenerator(BiomeSource biomes) {
        super(biomes);
    }

    protected HeavenCanvas paint(int chunkX, int chunkZ) {
        return HeavenShape.draw(chunkX, chunkZ);
    }

    /** Las obras que hay a unos reach bloques (ver Landmarks). */
    public List<Sight> sights(int x, int z, int reach) {
        return HeavenShape.sights(x, z, reach);
    }

    protected int lowest() {
        return HeavenCanvas.MIN_Y;
    }

    protected int highest() {
        return HeavenCanvas.MAX_Y;
    }

    /** Si ademas del dibujo pone las estructuras del juego que acepten sus biomas. */
    protected boolean hasStructures() {
        return false;
    }

    protected String loot(int x, int z) {
        return HeavenShape.isPerfect(x, z) ? "tcorigenes:chests/heaven_gardens" : "tcorigenes:chests/heaven_ruins";
    }

    /** Un bioma por zona, en el orden de HeavenShape.Zone. */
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
            return biomes.get(HeavenShape.zone(x << 2, z << 2).ordinal());
        }
    }

    /** Ver ModStructureTypes: estos registros solo aceptan altas durante RegisterEvent. */
    public static void register(IEventBus modEventBus) {
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath("tcorigenes", "heaven");
        modEventBus.addListener((RegisterEvent event) -> {
            event.register(Registries.CHUNK_GENERATOR, helper -> helper.register(name, CODEC));
            event.register(Registries.BIOME_SOURCE, helper -> helper.register(name, Zones.CODEC));
        });
    }

    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("tcorigenes", path));
    }

    private static BlockState state(short id) {
        return STATES.computeIfAbsent(id, key -> {
            String name = HeavenCanvas.name(key);
            try {
                return parse(name);
            } catch (CommandSyntaxException missing) { // sin el Aether instalado
                try {
                    return parse(name.replace("aether:golden_oak_leaves", "oak_leaves").replace("aether:golden_oak_log", "birch_log")
                            .replace("aether:cold_aercloud", "white_stained_glass"));
                } catch (CommandSyntaxException wrong) {
                    throw new IllegalStateException("Bloque del Cielo mal escrito: " + name, wrong);
                }
            }
        });
    }

    private static BlockState parse(String name) throws CommandSyntaxException {
        return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name, false).blockState();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
        HeavenCanvas canvas = paint(chunk.getPos().x, chunk.getPos().z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections(); // derecho a las secciones: con chunk.setBlockState el mar de Tidal Ossuary tardaba el triple
        for (int i = 0; i < sections.length; i++) {
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            short only = only(canvas, bottom);
            if (only == HeavenCanvas.AIR) {
                continue;
            } else if (only > 0) { // de un solo bloque, casi siempre agua: se guarda como un valor y no como 4096
                sections[i] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, state(only), PalettedContainer.Strategy.SECTION_STATES), sections[i].getBiomes());
                continue;
            }
            LevelChunkSection section = sections[i];
            section.acquire();
            for (int cell = 0; cell < 4096; cell++) {
                int x = canvas.x0 + (cell & 15), y = bottom + (cell >> 8), z = canvas.z0 + (cell >> 4 & 15);
                short id = canvas.get(x, y, z);
                if (id == HeavenCanvas.AIR) {
                    continue;
                }
                BlockState state = state(id);
                pos.set(x, y, z);
                section.setBlockState(x & 15, y & 15, z & 15, state, false);
                if (state.getBlock() instanceof StairBlock || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock) {
                    chunk.markPosForPostprocessing(pos); // las esquinas de las escaleras y las uniones de las vallas se arman cuando ya estan los vecinos
                }
                if (state.hasBlockEntity()) {
                    chunk.setBlockEntityNbt(blockEntity(state, x, y, z));
                }
            }
            section.release();
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(chunk);
    }

    /** El unico bloque de esos 16 de alto, o -1 si hay mas de uno. */
    private static short only(HeavenCanvas canvas, int bottom) {
        short first = canvas.get(canvas.x0, bottom, canvas.z0);
        for (int cell = 1; cell < 4096; cell++) {
            if (canvas.get(canvas.x0 + (cell & 15), bottom + (cell >> 8), canvas.z0 + (cell >> 4 & 15)) != first) {
                return -1;
            }
        }
        return first;
    }

    private CompoundTag blockEntity(BlockState state, int x, int y, int z) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        if (state.is(Blocks.CHEST)) {
            tag.putString("id", "minecraft:chest");
            tag.putString("LootTable", loot(x, z));
        } else {
            tag.putString("id", "DUMMY"); // lo mismo que hace WorldGenRegion: el juego crea la entidad vacia al cargar el chunk
        }
        return tag;
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState randomState, long seed) {
        return hasStructures() ? super.createState(sets, randomState, seed) : ChunkGeneratorStructureState.createForFlat(randomState, seed, this.biomeSource, Stream.empty());
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (hasStructures()) {
            super.applyBiomeDecoration(level, chunk, structures);
        } else {
            SurfaceSlabs.smooth(level, chunk);
        }
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        HeavenCanvas canvas = paint(x >> 4, z >> 4);
        for (int y = highest(); y >= lowest(); y--) {
            if (type.isOpaque().test(state(canvas.get(x, y, z)))) {
                return y + 1;
            }
        }
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        HeavenCanvas canvas = paint(x >> 4, z >> 4);
        BlockState[] column = new BlockState[level.getHeight()];
        for (int i = 0; i < column.length; i++) {
            column[i] = state(canvas.get(x, level.getMinBuildHeight() + i, z));
        }
        return new NoiseColumn(level.getMinBuildHeight(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState randomState, BlockPos pos) {
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public int getGenDepth() {
        return 512;
    }

    @Override
    public int getSeaLevel() {
        return -64;
    }
}
