// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Las avanzadas: puestos chicos cerca de las fronteras, que es por lo que se pelean los reinos. Donde va cada una sale solo de la semilla del mundo y de
 * donde estan las ciudades, asi que se sabe sin haber generado el lugar.
 */
public final class Outposts {
    /** Una posible cada tantos chunks. */
    private static final int CELL = 15;
    /** Hasta donde se busca tierra enemiga para poner una. */
    private static final int[] SCOUT = {110, 220, 330};
    private static final int AWAY = 70;
    /** Hasta cuantas celdas a la redonda busca /locate. */
    private static final int FAR = 24;
    private static final int STEEP = 7;

    /** owner la construyo; rival es el que la quiere. */
    public record Outpost(BlockPos center, Kingdom owner, Kingdom rival, long seed) {
    }

    private static final Map<LevelAccessor, Outposts> LEVELS = new IdentityHashMap<>();

    private final ServerLevel level;
    private final Map<Long, Optional<Outpost>> known = new ConcurrentHashMap<>();
    private final Set<Long> asked = ConcurrentHashMap.newKeySet();

    private Outposts(ServerLevel level) {
        this.level = level;
    }

    private static Outposts of(ServerLevel level) {
        synchronized (LEVELS) {
            return LEVELS.computeIfAbsent(level, l -> new Outposts(level));
        }
    }

    static void forget(LevelAccessor level) {
        synchronized (LEVELS) {
            LEVELS.remove(level);
        }
    }

    /** Las que hay a menos de reach bloques. Sin wait, las que todavia no se calcularon quedan para la proxima. */
    public static List<Outpost> near(ServerLevel level, int x, int z, int reach, boolean wait) {
        List<Outpost> out = new ArrayList<>();
        if (!Atlas.hasGroundCities(level)) {
            return out;
        }
        Outposts all = of(level);
        int cx = Math.floorDiv(x >> 4, CELL);
        int cz = Math.floorDiv(z >> 4, CELL);
        int n = reach / (CELL * 16) + 1;
        for (int i = cx - n; i <= cx + n; i++) {
            for (int j = cz - n; j <= cz + n; j++) {
                int cellX = i;
                int cellZ = j;
                long key = ChunkPos.asLong(i, j);
                Optional<Outpost> one = all.known.get(key);
                if (one == null && wait) {
                    one = all.known.computeIfAbsent(key, k -> Optional.ofNullable(all.find(cellX, cellZ)));
                } else if (one == null) {
                    if (all.asked.add(key)) {
                        CompletableFuture.runAsync(() -> all.known.computeIfAbsent(key, k -> Optional.ofNullable(all.find(cellX, cellZ))), Util.backgroundExecutor());
                    }
                    continue;
                }
                one.filter(o -> Math.hypot(o.center.getX() - x, o.center.getZ() - z) <= reach).ifPresent(out::add);
            }
        }
        return out;
    }

    /** La mas cercana, para /locate. Va de adentro hacia afuera y corta apenas sabe que no puede haber otra mas cerca: cada lugar nuevo cuesta calcularlo. */
    @org.jetbrains.annotations.Nullable
    public static BlockPos nearest(ServerLevel level, int x, int z) {
        if (!Atlas.hasGroundCities(level)) {
            return null;
        }
        Outposts all = of(level);
        int cx = Math.floorDiv(x >> 4, CELL);
        int cz = Math.floorDiv(z >> 4, CELL);
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (int ring = 0; ring <= FAR && least > (ring - 1) * CELL * 16; ring++) {
            for (int i = -ring; i <= ring; i++) {
                for (int j = -ring; j <= ring; j += Math.abs(i) == ring ? 1 : 2 * ring) {
                    int cellX = cx + i;
                    int cellZ = cz + j;
                    Optional<Outpost> one = all.known.computeIfAbsent(ChunkPos.asLong(cellX, cellZ), k -> Optional.ofNullable(all.find(cellX, cellZ)));
                    if (one.isPresent()) {
                        double away = Math.hypot(one.get().center.getX() - x, one.get().center.getZ() - z);
                        if (away < least) {
                            least = away;
                            best = one.get().center;
                        }
                    }
                }
            }
        }
        return best;
    }

    @org.jetbrains.annotations.Nullable
    private Outpost find(int cellX, int cellZ) {
        Random random = new Random(level.getSeed() ^ cellX * 341873128712L ^ cellZ * 132897987541L ^ 0x5A17L);
        ChunkPos chunk = new ChunkPos(cellX * CELL + 2 + random.nextInt(CELL - 4), cellZ * CELL + 2 + random.nextInt(CELL - 4));
        long seed = random.nextLong();
        double lonely = random.nextDouble();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        Kingdom owner = Territory.natural(level, x, z, true).kingdom();
        if (owner == null || !Atlas.near(level, x, z, AWAY, true).isEmpty()) {
            return null;
        }
        Kingdom rival = null;
        boolean edge = false;
        for (int far : SCOUT) {
            for (int i = 0; i < 8 && rival == null; i++) {
                Kingdom other = Territory.natural(level, x + (int) (Math.cos(i * Math.PI / 4) * far), z + (int) (Math.sin(i * Math.PI / 4) * far), true).kingdom();
                rival = owner.isAtWar(other) ? other : null;
                edge |= other != owner;
            }
        }
        if (rival == null && (!edge || lonely > 0.45)) {
            return null; // tierra adentro no hace falta vigilar nada
        }
        // donde no hay un enemigo del otro lado vienen los Herejes, que no reconocen a ningun reino; y a ellos los corre el que tengan mas a mano
        rival = rival != null ? rival : owner != Kingdom.HEREJE ? Kingdom.HEREJE : random.nextBoolean() ? Kingdom.PATER_1 : Kingdom.DEIROS_1;
        Integer floor = floor(x, z);
        return floor == null ? null : new Outpost(new BlockPos(x, floor, z), owner, rival, seed);
    }

    /** Altura del lugar si es parejo y seco. */
    @org.jetbrains.annotations.Nullable
    private Integer floor(int x, int z) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState state = level.getChunkSource().randomState();
        int[] heights = new int[9];
        for (int i = 0; i < 9; i++) {
            int px = x + (i % 3 - 1) * 10;
            int pz = z + (i / 3 - 1) * 10;
            heights[i] = generator.getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, level, state) - 1;
            if (heights[i] + 1 > generator.getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, level, state)) {
                return null;
            }
        }
        Arrays.sort(heights);
        return heights[8] - heights[0] > STEEP ? null : heights[4];
    }
}
