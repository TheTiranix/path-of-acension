// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.slf4j.Logger;

/**
 * Que ciudades hay cerca de un lugar sin tener cargado el chunk donde empiezan. Una estructura solo llega a 8 chunks de su comienzo y las ciudades con
 * barrios miden mas: lo de afuera se arma preguntando aca. Si el chunk del comienzo ya existe vale lo que tenga guardado (una ciudad de antes no gana
 * barrios); si todavia no, se calcula lo mismo que va a salir cuando se genere.
 */
public final class Atlas {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<LevelAccessor, Atlas> LEVELS = new IdentityHashMap<>();

    /** Un grupo de ciudades que comparten grilla, y la que hay en cada lugar ya mirado. */
    private record Grid(StructureSet set, RandomSpreadStructurePlacement spread, Map<Long, Optional<KingdomPiece>> cities) {
    }

    private final ServerLevel level;
    private final List<Grid> grids = new ArrayList<>();
    private final Map<Long, Integer> quarters = new ConcurrentHashMap<>();

    private Atlas(ServerLevel level) {
        this.level = level;
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.value().placement() instanceof RandomSpreadStructurePlacement spread && set.value().structures().stream().anyMatch(e -> e.structure().value() instanceof KingdomStructure)) {
                grids.add(new Grid(set.value(), spread, new ConcurrentHashMap<>()));
            }
        }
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
    static List<KingdomPiece> near(ServerLevel level, int x, int z, int margin) {
        Atlas atlas = of(level);
        List<KingdomPiece> out = new ArrayList<>();
        for (KingdomPiece city : atlas.cores(x, z, margin + Cities.RADIUS[2] * 2)) {
            KingdomPiece whole = city.with(atlas.quarters(city));
            if (Math.max(Math.abs(x - city.center().getX()), Math.abs(z - city.center().getZ())) <= whole.radius() + margin) {
                out.add(whole);
            }
        }
        return out;
    }

    /** La misma ciudad con los barrios que le quedaron; sin ninguno si no salio de la grilla (puesta con un comando). */
    static KingdomPiece whole(ServerLevel level, KingdomPiece city) {
        Atlas atlas = of(level);
        boolean known = atlas.cores(city.center().getX(), city.center().getZ(), 1).stream().anyMatch(c -> c.center().equals(city.center()));
        return city.with(known ? atlas.quarters(city) : 0);
    }

    private List<KingdomPiece> cores(int x, int z, int reach) {
        List<KingdomPiece> out = new ArrayList<>();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        for (Grid grid : grids) {
            int step = grid.spread.spacing();
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    ChunkPos chunk = grid.spread.getPotentialStructureChunk(seed, (x >> 4) + i * step, (z >> 4) + j * step);
                    if (Math.max(Math.abs(chunk.getMiddleBlockX() - x), Math.abs(chunk.getMiddleBlockZ() - z)) <= reach) {
                        grid.cities.computeIfAbsent(chunk.toLong(), key -> Optional.ofNullable(find(grid.set, chunk))).ifPresent(out::add);
                    }
                }
            }
        }
        return out;
    }

    /** Los barrios para los que daba el terreno, menos los que chocarian con otra ciudad: cede la mas chica, y entre iguales siempre la misma. */
    private int quarters(KingdomPiece city) {
        if (city.quarters() == 0) {
            return 0;
        }
        return quarters.computeIfAbsent(city.center().asLong(), key -> {
            int left = city.quarters();
            for (KingdomPiece other : cores(city.center().getX(), city.center().getZ(), Cities.RADIUS[2] * 4 + Town.EDGE * 2)) {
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
        while (!left.isEmpty()) {
            int roll = left.size() == 1 && set.structures().size() == 1 ? 0 : random.nextInt(total);
            int i = 0;
            while ((roll -= left.get(i).weight()) >= 0) {
                i++;
            }
            Structure structure = left.get(i).structure().value();
            ChunkGenerator generator = level.getChunkSource().getGenerator();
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
