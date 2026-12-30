// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import net.minecraft.tags.BiomeTags;
import net.minecraft.core.QuartPos;
import net.minecraft.Util;
import java.util.stream.Stream;
import java.util.concurrent.CompletableFuture;
import java.util.Objects;
import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Las cuatro ciudades que se fundan alrededor de donde empieza un mundo nuevo, una para cada lado y todas de reinos distintos, para que sus territorios se junten justo ahi
 * (ver FirstSpawn). No salen de la grilla de las demas: se eligen una sola vez, al crear el mundo, y quedan guardadas con el. Cerca de ellas la grilla no pone ninguna otra.
 */
public final class Founders extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = "tcorigenes_fundadoras";
    private static final int SIDES = 4;
    /** Cuanto tiene que mandar cada una donde se empieza (Territory.force): todas parecido. */
    private static final double LEAST = 0.42, MOST = 0.58;
    /** Lugares que se miran para cada lado: cuanto se apartan de su rumbo, en grados, y de la distancia justa. */
    private static final int[] ASIDE = {0, 7, -7, 14, -14, 21, -21, 28, -28};
    private static final double[] FAR = {0.50, 0.47, 0.53, 0.44, 0.56};
    /** Medir el terreno de una ciudad tarda: cuantos lugares por lado y por tamaño, como mucho. */
    private static final int TRIES = 5, BATCH = 3;
    /** A menos de esto del comienzo, o de una de las cuatro, no va ninguna otra. */
    private static final int CLEAR = 1700, APART = 900;

    /** Las del mundo abierto. La generacion las mira desde otros hilos: la lista no cambia nunca. */
    private static volatile Founders current;

    private final List<KingdomPiece> cities;
    private final BlockPos start;
    private ChunkGenerator generator;

    private Founders(BlockPos start, List<KingdomPiece> cities) {
        this.start = start;
        this.cities = List.copyOf(cities);
    }

    private static Founders load(CompoundTag tag) {
        List<KingdomPiece> cities = new ArrayList<>();
        tag.getList("Cities", Tag.TAG_COMPOUND).forEach(city -> cities.add(new KingdomPiece((CompoundTag) city)));
        return new Founders(BlockPos.of(tag.getLong("Start")), cities);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        cities.forEach(city -> list.add(city.createTag(null))); // el contexto es para las piezas de plantillas
        tag.put("Cities", list);
        tag.putLong("Start", start.asLong());
        return tag;
    }

    static void open(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            use(level, level.getDataStorage().get(Founders::load, NAME));
        }
    }

    private static void use(ServerLevel level, @Nullable Founders founders) {
        if (founders != null) {
            founders.generator = level.getChunkSource().getGenerator();
        }
        current = founders;
    }

    static void forget(LevelAccessor level) {
        if (level instanceof ServerLevel gone && gone.dimension() == Level.OVERWORLD) {
            current = null;
        }
    }

    @Nullable
    private static Founders of(ChunkGenerator generator) {
        Founders founders = current;
        return founders != null && founders.generator == generator ? founders : null;
    }

    static List<KingdomPiece> cities(ServerLevel level) {
        Founders founders = of(level.getChunkSource().getGenerator());
        return founders == null ? List.of() : founders.cities;
    }

    /** Ahi no va una ciudad de la grilla. */
    static boolean blocks(ChunkGenerator generator, ChunkPos chunk) {
        Founders founders = of(generator);
        if (founders == null) {
            return false;
        }
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        return far(founders.start, x, z) < CLEAR || founders.cities.stream().anyMatch(city -> far(city.center(), x, z) < APART);
    }

    private static double far(BlockPos from, int x, int z) {
        return Math.hypot(from.getX() - x, from.getZ() - z);
    }

    /** Lo llama la generacion de cada chunk (FoundersMixin): si ahi empieza una de las cuatro, la anota como cualquier otra estructura. */
    public static void place(ChunkGenerator generator, RegistryAccess access, StructureManager structures, ChunkAccess chunk) {
        Founders founders = of(generator);
        if (founders == null) {
            return;
        }
        for (KingdomPiece city : founders.cities) {
            Structure structure = new ChunkPos(city.center()).equals(chunk.getPos())
                    ? access.registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "kingdom_" + city.kingdom().id())) : null;
            if (structure != null) {
                List<StructurePiece> pieces = List.of(new KingdomPiece(city.createTag(null)));
                structures.setStartForStructure(SectionPos.bottomOf(chunk), structure, new StructureStart(structure, chunk.getPos(), 0, new PiecesContainer(pieces)), chunk);
            }
        }
    }

    // ------------------------------------------------------------------ elegirlas

    /** Un lugar medido: que ciudad entra ahi, del reino que sea. */
    private record Place(ChunkPos chunk, Holder<Biome> biome, @Nullable KingdomPiece city) {
    }

    /** Las elige alrededor de donde el juego empezaria el mundo, o del lugar mas cercano con tierra para todos lados. */
    static BlockPos found(ServerLevel level) {
        long begin = System.nanoTime();
        BlockPos start = inland(level, level.getChunkSource().randomState().sampler().findSpawnPosition());
        Random random = new Random(level.getSeed() ^ 0x5F0DA7L);
        List<KingdomStructure> left = new ArrayList<>();
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                if (entry.structure().value() instanceof KingdomStructure city && city.mode() != KingdomStructure.Mode.CAVE) {
                    left.add(city);
                }
            }
        }
        List<KingdomPiece> found = new ArrayList<>();
        if (!left.isEmpty()) {
            Collections.shuffle(left, random);
            // medir el terreno es lo lento: de a tandas, varios a la vez, y solo para los lados que todavia no tienen donde
            KingdomStructure any = left.stream().filter(city -> city.mode() == KingdomStructure.Mode.GROUND).findFirst().orElse(left.get(0));
            double turn = random.nextDouble() * Math.PI * 2.0;
            List<List<ChunkPos>> spots = new ArrayList<>();
            List<List<Place>> sides = new ArrayList<>();
            for (int side = 0; side < SIDES; side++) {
                spots.add(spots(level, start, turn + side * Math.PI * 2.0 / SIDES, random.nextInt(Territory.SIZES)));
                sides.add(new ArrayList<>());
            }
            for (int from = 0; from < TRIES * Territory.SIZES; from += BATCH) {
                List<List<CompletableFuture<Place>>> asked = new ArrayList<>();
                for (int side = 0; side < SIDES; side++) {
                    List<ChunkPos> all = spots.get(side);
                    boolean enough = sides.get(side).stream().anyMatch(place -> isFair(place, start, LEAST, MOST) && left.stream().anyMatch(city -> city.biomes().contains(place.biome)));
                    asked.add(enough || from >= all.size() ? List.of() : all.subList(from, Math.min(all.size(), from + BATCH)).stream()
                            .map(chunk -> CompletableFuture.supplyAsync(() -> measure(level, any, chunk), Util.backgroundExecutor())).toList());
                }
                for (int side = 0; side < SIDES; side++) {
                    asked.get(side).stream().map(CompletableFuture::join).filter(place -> place.city != null).forEach(sides.get(side)::add);
                }
            }
            KingdomPiece[] cities = new KingdomPiece[SIDES];
            // primero cada una en su bioma y con la distancia justa; si para un lado no hay ninguna que sirva, la que sea
            for (int ease = 0; ease < 3; ease++) {
                for (int side = 0; side < SIDES; side++) {
                    if (cities[side] == null) {
                        cities[side] = choose(level, start, sides.get(side), left, ease > 0, ease < 2 ? LEAST : 0.2, ease < 2 ? MOST : 0.75);
                    }
                }
            }
            Stream.of(cities).filter(Objects::nonNull).forEach(found::add);
        }
        Founders founders = new Founders(start, found);
        founders.setDirty();
        level.getDataStorage().set(NAME, founders);
        use(level, founders);
        LOGGER.info("[tcorigenes] Alrededor de {} se fundan {} ({} ms)", start.toShortString(), found.stream().map(c -> c.kingdom().id() + " en " + c.center().toShortString()).toList(),
                (System.nanoTime() - begin) / 1_000_000);
        return start;
    }

    /** El lugar mas cercano a around con tierra en todas las direcciones: en la costa no entran cuatro ciudades. Solo mira biomas, que es rapido. */
    private static BlockPos inland(ServerLevel level, BlockPos around) {
        BlockPos best = around;
        double most = -1.0;
        for (int i = 0; i < 90 && most < 0.96; i++) {
            double far = 330.0 * Math.sqrt(i);
            int x = around.getX() + (int) (far * Math.cos(i * 2.4)), z = around.getZ() + (int) (far * Math.sin(i * 2.4)), land = 0;
            for (int j = 0; j < 36; j++) {
                double away = 450.0 + 400.0 * (j % 3), angle = j / 3 * Math.PI / 6.0;
                land += isLand(level, x + (int) (Math.cos(angle) * away), z + (int) (Math.sin(angle) * away)) ? 1 : 0;
            }
            double score = isLand(level, x, z) ? land / 36.0 : 0.0;
            if (score > most) {
                most = score;
                best = new BlockPos(x, 0, z);
            }
        }
        return best;
    }

    private static boolean isLand(ServerLevel level, int x, int z) {
        Holder<Biome> biome = level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(level.getSeaLevel()), QuartPos.fromBlock(z),
                level.getChunkSource().randomState().sampler());
        return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH);
    }

    /** Los lugares para ese lado que vale la pena medir: de cada tamaño, los que quedan a la distancia justa. */
    private static List<ChunkPos> spots(ServerLevel level, BlockPos start, double way, int first) {
        var state = level.getChunkSource().getGeneratorState();
        Holder<StructureSet> villages = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(BuiltinStructureSets.VILLAGES).orElse(null);
        List<ChunkPos> out = new ArrayList<>();
        for (int i = 0; i < Territory.SIZES; i++) {
            int size = (first + i) % Territory.SIZES, most = out.size() + TRIES;
            for (double far : FAR) {
                for (int aside : ASIDE) {
                    double angle = way + Math.toRadians(aside), away = Territory.reach(size) * far;
                    BlockPos at = new BlockPos(start.getX() + (int) (Math.cos(angle) * away), 0, start.getZ() + (int) (Math.sin(angle) * away));
                    ChunkPos chunk = new ChunkPos(at);
                    if (out.size() < most && isLand(level, at.getX(), at.getZ()) && KingdomStructure.wanted(state.getLevelSeed(), chunk) == size
                            && (villages == null || !state.hasStructureChunkInRange(villages, chunk.x, chunk.z, Cities.RADIUS[size] / 16 + 1))) {
                        out.add(chunk);
                    }
                }
            }
        }
        return out;
    }

    /** Donde empieza el mundo manda lo justo. */
    private static boolean isFair(Place place, BlockPos start, double least, double most) {
        double force = Territory.force(place.city, start.getX(), start.getZ());
        return force >= least && force <= most;
    }

    @Nullable
    private static KingdomPiece choose(ServerLevel level, BlockPos start, List<Place> places, List<KingdomStructure> left, boolean anywhere, double least, double most) {
        for (Place place : places) {
            for (KingdomStructure structure : !isFair(place, start, least, most) ? List.<KingdomStructure>of() : List.copyOf(left)) {
                KingdomPiece city = anywhere || structure.biomes().contains(place.biome) ? build(level, structure, place.chunk) : null;
                if (city != null) {
                    left.remove(structure);
                    return city;
                }
            }
        }
        return null;
    }

    private static Place measure(ServerLevel level, KingdomStructure structure, ChunkPos chunk) {
        return new Place(chunk, KingdomStructure.biome(level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), level, chunk), build(level, structure, chunk));
    }

    @Nullable
    private static KingdomPiece build(ServerLevel level, KingdomStructure structure, ChunkPos chunk) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().getGeneratorState();
        StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), state.randomState(), level.getStructureManager(), state.getLevelSeed(), chunk, 0, level, any -> true);
        return start.isValid() && start.getPieces().get(0) instanceof KingdomPiece city ? city : null;
    }
}
