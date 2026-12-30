// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Que ciudades hay cerca de un lugar sin tener cargado el chunk donde empiezan. Una estructura solo llega a 8 chunks de su comienzo y las ciudades con
 * barrios miden mas: lo de afuera se arma preguntando aca. Si el chunk del comienzo ya existe vale lo que tenga guardado (una ciudad de antes no gana
 * barrios); si todavia no, se calcula lo mismo que va a salir cuando se genere. Medir el terreno de una ciudad que no existe lleva hasta un segundo: lo
 * averiguado queda guardado con el mundo, y el hilo del juego nunca espera (wait en false): lo que falta queda pedido y esta para la proxima.
 */
public final class Atlas {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<LevelAccessor, Atlas> LEVELS = new IdentityHashMap<>();
    /** Subirlo al cambiar como se elige donde va una ciudad o de que tamaño: lo guardado deja de valer. */
    private static final int RULES = 1;

    /** Lo ya averiguado, por grupo de ciudades y chunk. Con otros mods o paquetes de datos el terreno puede ser otro: se empieza de nuevo. */
    private static final class Known extends SavedData {
        private final int stamp;
        private final Map<String, Map<Long, Optional<KingdomPiece>>> grids = new ConcurrentHashMap<>();

        private Known(int stamp) {
            this.stamp = stamp;
        }

        private static Known load(CompoundTag tag, int stamp) {
            Known out = new Known(stamp);
            CompoundTag grids = tag.getInt("Stamp") == stamp ? tag.getCompound("Grids") : new CompoundTag();
            for (String name : grids.getAllKeys()) {
                Map<Long, Optional<KingdomPiece>> cities = out.of(name);
                for (long chunk : grids.getCompound(name).getLongArray("Empty")) {
                    cities.put(chunk, Optional.empty());
                }
                for (Tag city : grids.getCompound(name).getList("Cities", Tag.TAG_COMPOUND)) {
                    cities.put(((CompoundTag) city).getLong("Chunk"), Optional.of(new KingdomPiece((CompoundTag) city)));
                }
            }
            return out;
        }

        private Map<Long, Optional<KingdomPiece>> of(String name) {
            return grids.computeIfAbsent(name, n -> new ConcurrentHashMap<>());
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag all = new CompoundTag();
            grids.forEach((name, cities) -> {
                ListTag list = new ListTag();
                List<Long> empty = new ArrayList<>();
                cities.forEach((chunk, city) -> {
                    if (city.isEmpty()) {
                        empty.add(chunk);
                    } else {
                        CompoundTag one = city.get().createTag(null); // el contexto es para las piezas de plantillas
                        one.putLong("Chunk", chunk);
                        list.add(one);
                    }
                });
                CompoundTag grid = new CompoundTag();
                grid.putLongArray("Empty", empty);
                grid.put("Cities", list);
                all.put(name, grid);
            });
            tag.putInt("Stamp", stamp);
            tag.put("Grids", all);
            return tag;
        }
    }

    /** Un grupo de ciudades que comparten grilla, y la que hay en cada lugar ya mirado. */
    private record Grid(StructureSet set, RandomSpreadStructurePlacement spread, Map<Long, Optional<KingdomPiece>> cities, Set<Long> asked) {
    }

    private final ServerLevel level;
    private final List<Grid> grids = new ArrayList<>();
    private final Known known;
    private final Map<Long, Integer> quarters = new ConcurrentHashMap<>();
    private final boolean ground;

    private Atlas(ServerLevel level) {
        this.level = level;
        int stamp = Objects.hash(RULES, level.getSeed(), ModList.get().getMods().stream().map(mod -> mod.getModId() + mod.getVersion()).sorted().toList(),
                List.copyOf(level.getServer().getPackRepository().getSelectedIds()));
        this.known = level.getDataStorage().computeIfAbsent(tag -> Known.load(tag, stamp), () -> new Known(stamp), "tcorigenes_atlas");
        boolean any = false;
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.value().placement() instanceof RandomSpreadStructurePlacement spread && set.value().structures().stream().anyMatch(e -> e.structure().value() instanceof KingdomStructure)) {
                any |= set.value().structures().stream().anyMatch(e -> e.structure().value() instanceof KingdomStructure city && city.mode() == KingdomStructure.Mode.GROUND);
                grids.add(new Grid(set.value(), spread, known.of(set.unwrapKey().map(key -> key.location().toString()).orElse("")), ConcurrentHashMap.newKeySet()));
            }
        }
        this.ground = any && !level.dimensionType().hasCeiling();
    }

    /** Al cargarse el mundo, desde el hilo del juego: los datos guardados no se pueden abrir desde otro. */
    static void open(ServerLevel level) {
        of(level);
    }

    private static Atlas of(ServerLevel level) {
        synchronized (LEVELS) {
            return LEVELS.computeIfAbsent(level, l -> new Atlas(level));
        }
    }

    static void forget(LevelAccessor level) {
        synchronized (LEVELS) {
            LEVELS.remove(level);
        }
    }

    /** Las ciudades (el casco, con los barrios que tiene) que podrian llegar a menos de margin bloques de ese lugar. */
    static List<KingdomPiece> near(ServerLevel level, int x, int z, int margin, boolean wait) {
        Atlas atlas = of(level);
        List<KingdomPiece> cores = new ArrayList<>();
        atlas.cores(x, z, margin + Cities.RADIUS[2] * 2, wait, cores);
        List<KingdomPiece> out = new ArrayList<>();
        for (KingdomPiece city : cores) {
            Integer quarters = atlas.quarters(city, wait);
            if (quarters == null) {
                continue;
            }
            KingdomPiece whole = city.with(quarters);
            if (Math.max(Math.abs(x - city.center().getX()), Math.abs(z - city.center().getZ())) <= whole.radius() + margin) {
                out.add(whole);
            }
        }
        return out;
    }

    /** La misma ciudad con los barrios que le quedaron; sin ninguno si no salio de la grilla (puesta con un comando). null si todavia no se sabe. */
    @Nullable
    static KingdomPiece whole(ServerLevel level, KingdomPiece city, boolean wait) {
        Atlas atlas = of(level);
        List<KingdomPiece> cores = new ArrayList<>();
        if (!atlas.cores(city.center().getX(), city.center().getZ(), 1, wait, cores)) {
            return null;
        }
        Integer quarters = cores.stream().anyMatch(c -> c.center().equals(city.center())) ? atlas.quarters(city, wait) : (Integer) 0;
        return quarters == null ? null : city.with(quarters);
    }

    /** Los cascos que empiezan a menos de reach bloques. Sin wait, si falta averiguar alguno devuelve null y lo deja pedido. */
    @Nullable
    static List<KingdomPiece> cities(ServerLevel level, int x, int z, int reach, boolean wait) {
        List<KingdomPiece> out = new ArrayList<>();
        return of(level).cores(x, z, reach, wait, out) ? out : null;
    }

    /** En este mundo hay ciudades apoyadas en el terreno, no solo flotando o en una caverna. */
    static boolean hasGroundCities(ServerLevel level) {
        return of(level).ground;
    }

    /** Agrega a out los cascos que empiezan cerca; false si falta averiguar alguno. */
    private boolean cores(int x, int z, int reach, boolean wait, List<KingdomPiece> out) {
        boolean missing = false;
        for (KingdomPiece city : Founders.cities(level)) {
            if (Math.max(Math.abs(city.center().getX() - x), Math.abs(city.center().getZ() - z)) <= reach) {
                out.add(city);
            }
        }
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        for (Grid grid : grids) {
            int step = grid.spread.spacing();
            int n = reach / (step * 16) + 1;
            for (int i = -n; i <= n; i++) {
                for (int j = -n; j <= n; j++) {
                    ChunkPos chunk = grid.spread.getPotentialStructureChunk(seed, (x >> 4) + i * step, (z >> 4) + j * step);
                    if (Math.max(Math.abs(chunk.getMiddleBlockX() - x), Math.abs(chunk.getMiddleBlockZ() - z)) <= reach) {
                        long key = chunk.toLong();
                        Optional<KingdomPiece> city = grid.cities.get(key);
                        if (city == null && wait) {
                            city = look(grid, chunk);
                        } else if (city == null) {
                            missing = true;
                            if (grid.asked.add(key)) {
                                CompletableFuture.runAsync(() -> look(grid, chunk), Util.backgroundExecutor());
                            }
                            continue;
                        }
                        city.ifPresent(out::add);
                    }
                }
            }
        }
        return !missing;
    }

    private Optional<KingdomPiece> look(Grid grid, ChunkPos chunk) {
        return grid.cities.computeIfAbsent(chunk.toLong(), key -> {
            known.setDirty();
            return Optional.ofNullable(find(grid.set, chunk));
        });
    }

    /** Los barrios para los que daba el terreno, menos los que chocarian con otra ciudad: cede la mas chica, y entre iguales siempre la misma. null si falta averiguar alguna. */
    @Nullable
    private Integer quarters(KingdomPiece city, boolean wait) {
        if (city.quarters() == 0) {
            return 0;
        }
        Integer known = quarters.get(city.center().asLong());
        List<KingdomPiece> others = new ArrayList<>();
        if (known != null || !cores(city.center().getX(), city.center().getZ(), Cities.RADIUS[2] * 4 + Town.EDGE * 2, wait, others)) {
            return known;
        }
        return quarters.computeIfAbsent(city.center().asLong(), key -> {
            int left = city.quarters();
            for (KingdomPiece other : others) {
                if (other.center().equals(city.center())) {
                    continue;
                }
                boolean yields = other.size() > city.size() || other.size() == city.size() && other.center().asLong() > city.center().asLong();
                int reach = Cities.RADIUS[other.size()] * (yields && other.quarters() != 0 ? 2 : 1) + Town.EDGE;
                for (int part = 1; part <= 4; part++) {
                    left &= city.with(15).part(part).isWithin(other.center(), reach) ? ~(1 << part - 1) : ~0;
                }
            }
            return left;
        });
    }

    private KingdomPiece find(StructureSet set, ChunkPos chunk) {
        if (Founders.blocks(level.getChunkSource().getGenerator(), chunk)) {
            return null;
        }
        try {
            CompoundTag saved = level.getChunkSource().chunkMap.read(chunk).join().orElse(null);
            CompoundTag starts = saved == null ? null : saved.getCompound("structures").getCompound("starts");
            if (saved != null && !saved.getString("Status").replace("minecraft:", "").equals("empty")) {
                for (String key : starts.getAllKeys()) {
                    for (Tag piece : starts.getCompound(key).getList("Children", Tag.TAG_COMPOUND)) {
                        if (piece instanceof CompoundTag tag && tag.contains("Kingdom") && set.structures().stream().anyMatch(e -> e.structure().is(new ResourceLocation(key)))) {
                            return new KingdomPiece(tag);
                        }
                    }
                }
                return null;
            }
        } catch (RuntimeException e) {
            LOGGER.warn("No se pudo leer el comienzo de una ciudad en {}", chunk, e);
        }
        return future(set, chunk);
    }

    /** Lo mismo que ChunkGenerator.createStructures para ese chunk y ese grupo. */
    private KingdomPiece future(StructureSet set, ChunkPos chunk) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        if (!set.placement().isStructureChunk(state, chunk.x, chunk.z)) {
            return null;
        }
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(state.getLevelSeed(), chunk.x, chunk.z);
        List<StructureSet.StructureSelectionEntry> left = new ArrayList<>(set.structures());
        int total = left.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        Holder<Biome> biome = null;
        while (!left.isEmpty()) {
            int roll = left.size() == 1 && set.structures().size() == 1 ? 0 : random.nextInt(total);
            int i = 0;
            while ((roll -= left.get(i).weight()) >= 0) {
                i++;
            }
            Structure structure = left.get(i).structure().value();
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            if (structure instanceof KingdomStructure city && city.mode() != KingdomStructure.Mode.CAVE) { // el bioma descarta a casi todas: se mira una vez para las nueve
                biome = biome != null ? biome : KingdomStructure.biome(generator, state.randomState(), level, chunk);
                if (!structure.biomes().contains(biome)) {
                    total -= left.remove(i).weight();
                    continue;
                }
            }
            StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), state.randomState(), level.getStructureManager(),
                    state.getLevelSeed(), chunk, 0, level, structure.biomes()::contains);
            if (start.isValid()) {
                for (StructurePiece piece : start.getPieces()) {
                    if (piece instanceof KingdomPiece city) {
                        return city;
                    }
                }
                return null;
            }
            total -= left.remove(i).weight();
        }
        return null;
    }
}
