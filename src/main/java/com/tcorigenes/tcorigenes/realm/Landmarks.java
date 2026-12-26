// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.tcorigenes.tcorigenes.faction.kingdom.Outposts;
import com.tcorigenes.tcorigenes.heaven.HeavenChunkGenerator;
import com.tcorigenes.tcorigenes.heaven.Sight;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

/**
 * Las obras que el juego no conoce como estructuras (las dibujan los generadores de las dimensiones propias, y las avanzadas salen de los territorios), para
 * que /locate las encuentre. Cada una es un archivo vacio en data/tcorigenes/worldgen/structure, sin structure_set: el juego nunca las genera por su cuenta.
 */
public final class Landmarks extends Structure {
    public static final Codec<Landmarks> CODEC = simpleCodec(Landmarks::new);
    public static final StructureType<Landmarks> TYPE = () -> CODEC;

    private Landmarks(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return Optional.empty();
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }

    /** La mas cercana de esas; null si no pide ninguna nuestra o si en esta dimension no hay. */
    @Nullable
    public static Pair<BlockPos, Holder<Structure>> nearest(ServerLevel level, HolderSet<Structure> wanted, BlockPos from) {
        Map<String, Holder<Structure>> names = wanted.stream().filter(h -> h.value() instanceof Landmarks && h.unwrapKey().isPresent())
                .collect(Collectors.toMap(h -> h.unwrapKey().get().location().getPath(), h -> h, (a, b) -> a));
        if (names.isEmpty()) {
            return null;
        }
        if (!(level.getChunkSource().getGenerator() instanceof HeavenChunkGenerator generator)) {
            BlockPos outpost = names.containsKey("outpost") ? Outposts.nearest(level, from.getX(), from.getZ()) : null;
            return outpost == null ? null : Pair.of(outpost, names.get("outpost"));
        }
        for (int reach : new int[] {700, 2800, 11000, 24000}) {
            Sight best = closest(generator.sights(from.getX(), from.getZ(), reach), names, from, reach);
            if (best != null) {
                return Pair.of(new BlockPos(best.x(), 0, best.z()), names.get(best.name()));
            }
        }
        Sight center = closest(generator.sights(0, 0, 1500), names, from, Double.MAX_VALUE); // lo que hay una sola vez, en el medio, se encuentra desde cualquier lado
        return center == null ? null : Pair.of(new BlockPos(center.x(), 0, center.z()), names.get(center.name()));
    }

    @Nullable
    private static Sight closest(List<Sight> sights, Map<String, Holder<Structure>> names, BlockPos from, double least) {
        Sight best = null;
        for (Sight sight : sights) {
            double away = Math.hypot(sight.x() - from.getX(), sight.z() - from.getZ());
            if (away <= least && names.containsKey(sight.name())) {
                best = sight;
                least = away;
            }
        }
        return best;
    }
}
