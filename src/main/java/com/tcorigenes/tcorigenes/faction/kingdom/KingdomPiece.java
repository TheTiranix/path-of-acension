// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.GuardGear;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.faction.ModStructurePieceTypes;
import com.tcorigenes.tcorigenes.faction.Mounts;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.ref.SoftReference;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Pasa el plano de la ciudad (Blueprint) al mundo, de a un chunk por vez, y empareja el terreno alrededor. No usa el paso
 * normal de las estructuras: arboles, rocas y manchas de suelo de los generadores del pack la pisarian. Corre cuando el
 * chunk ya termino de decorarse (ver KingdomDecorationMixin).
 */
public class KingdomPiece extends StructurePiece {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Franja de terreno alrededor de la ciudad que se acomoda en pendiente. */
    private static final int EDGE = 20;
    /** Hasta donde se buscan ramas sueltas alrededor del chunk. */
    private static final int LEAVES = 10;
    private static final int MAX_FOUNDATION = 40;
    /** Cuanta gente nace en la calle, adentro de los edificios y en las torres, segun el tamaño. */
    private static final int[] PEOPLE = {34, 68, 106};
    private static final int[] INDOORS = {9, 20, 36};
    private static final int[] ARCHERS = {8, 18, 30};
    private static final int[] MAGES = {1, 4, 8};
    private static final int[] BUILDERS = {3, 7, 12};
    private static final int[] HEALERS = {2, 4, 7};
    /** Techo de la caverna del Nether: por encima esta la roca madre. */
    private static final int CAVE_TOP = 112;
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final String kingdom;
    private final int size;
    private final long seed;
    private final KingdomStructure.Mode mode;
    private final BlockPos center;

    public KingdomPiece(String kingdom, int size, long seed, KingdomStructure.Mode mode, BlockPos center, LevelHeightAccessor heights) {
        super(ModStructurePieceTypes.KINGDOM, 0, box(size, center, heights));
        this.kingdom = kingdom;
        this.size = size;
        this.seed = seed;
        this.mode = mode;
        this.center = center;
    }

    public KingdomPiece(CompoundTag tag) {
        super(ModStructurePieceTypes.KINGDOM, tag);
        this.kingdom = tag.getString("Kingdom");
        this.size = tag.getInt("Size");
        this.seed = tag.getLong("Seed");
        this.mode = KingdomStructure.Mode.values()[tag.getInt("Mode")];
        this.center = BlockPos.of(tag.getLong("Center"));
    }

    private static BoundingBox box(int size, BlockPos center, LevelHeightAccessor heights) {
        int r = Cities.RADIUS[size] + EDGE;
        return new BoundingBox(center.getX() - r, heights.getMinBuildHeight(), center.getZ() - r,
                center.getX() + r, heights.getMaxBuildHeight() - 1, center.getZ() + r);
    }

    /** Si ese lugar es parte de una ciudad: su contorno y margin bloques mas (hasta EDGE), desde los sotanos hasta los techos. */
    public static boolean isInCity(ServerLevel level, BlockPos pos, int margin) {
        for (var entry : level.structureManager().getAllStructuresAt(pos).entrySet()) {
            if (!(entry.getKey() instanceof KingdomStructure)) {
                continue;
            }
            boolean[] in = {false};
            level.structureManager().fillStartsForStructure(entry.getKey(), entry.getValue(), start -> {
                for (StructurePiece piece : start.getPieces()) {
                    in[0] |= piece instanceof KingdomPiece city && city.covers(pos, margin);
                }
            });
            if (in[0]) {
                return true;
            }
        }
        return false;
    }

    BlockPos center() {
        return center;
    }

    int size() {
        return size;
    }

    int radius() {
        return Cities.RADIUS[size];
    }

    Kingdom kingdom() {
        return Kingdom.byId(kingdom);
    }

    boolean covers(BlockPos pos, int margin) {
        int dy = pos.getY() - center.getY();
        return dy >= -24 && dy <= 110 && Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ()) <= Cities.RADIUS[size] + margin;
    }

    /** Durante la generacion: si hay una ciudad ahi o pegada. Mira donde empiezan las estructuras, que es lo unico que ya se sabe de los chunks lejanos. */
    public static boolean isNearCity(WorldGenLevel level, BlockPos pos) {
        ChunkPos at = new ChunkPos(pos);
        for (int x = at.x - 8; x <= at.x + 8; x++) {
            for (int z = at.z - 8; z <= at.z + 8; z++) {
                ChunkAccess chunk = level.hasChunk(x, z) ? level.getChunk(x, z, ChunkStatus.EMPTY, false) : null;
                if (chunk == null) {
                    continue;
                }
                for (var start : chunk.getAllStarts().entrySet()) {
                    if (start.getKey() instanceof KingdomStructure && start.getValue().getPieces().stream().anyMatch(piece -> piece instanceof KingdomPiece city
                            && Math.hypot(pos.getX() - city.center.getX(), pos.getZ() - city.center.getZ()) <= Cities.RADIUS[city.size] + 48)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kingdom", kingdom);
        tag.putInt("Size", size);
        tag.putLong("Seed", seed);
        tag.putInt("Mode", mode.ordinal());
        tag.putLong("Center", center.asLong());
    }

    // ------------------------------------------------------------------ plano ya traducido a bloques del juego

    /** edge: distancia de cada columna de afuera a la ciudad, en bloques (0 adentro, 127 lejos). */
    record Plan(Blueprint bp, BlockState[] states, byte[] edge) {
        int edge(int x, int z) {
            int r = bp.radius + EDGE;
            return Math.abs(x) > r || Math.abs(z) > r ? 127 : edge[(z + r) * (r * 2 + 1) + x + r];
        }
    }

    private static final Map<String, SoftReference<Plan>> PLANS = new LinkedHashMap<>(8, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, SoftReference<Plan>> eldest) {
            return size() > 4;
        }
    };

    /** Una ciudad se pide una vez por chunk: el plano queda guardado mientras haya memoria. */
    private static synchronized Plan plan(String kingdom, int size, long seed, String biome) {
        String key = kingdom + size + ":" + seed + biome;
        SoftReference<Plan> known = PLANS.get(key);
        Plan plan = known == null ? null : known.get();
        if (plan == null) {
            Blueprint bp = Cities.build(kingdom, size, seed);
            BlockState[] states = new BlockState[bp.paletteSize()];
            String changes = Regional.changes(kingdom, biome);
            for (short id = Blueprint.AIR; id < states.length; id++) {
                states[id] = id == Blueprint.NATURAL ? null : parse(Regional.apply(bp.name(id), changes, name -> BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(name))));
            }
            plan = new Plan(bp, states, edge(bp));
            PLANS.put(key, new SoftReference<>(plan));
        }
        return plan;
    }

    /** El bioma del centro, igual para todos los chunks de la ciudad. */
    String biome(WorldGenLevel level) {
        return level.getBiome(center).unwrapKey().map(key -> key.location().getPath()).orElse("");
    }

    Plan plan(String biome) {
        return plan(kingdom, size, seed, biome);
    }

    /** Suelo de la ciudad sin nada construido: el de arriba y los tres bloques de abajo. */
    boolean isEarth(Plan plan, BlockPos pos) {
        int dy = pos.getY() - center.getY();
        short id = plan.bp.get(pos.getX() - center.getX(), dy, pos.getZ() - center.getZ());
        return id == Blueprint.NATURAL || id == Blueprint.EMPTY && dy <= 0 && dy >= -3 && mode != KingdomStructure.Mode.SKY;
    }

    /** Lo que tiene que haber en ese lugar segun el plano, o null si no es del reino. */
    @Nullable
    BlockState wanted(ServerLevel level, Plan plan, BlockPos pos) {
        int dx = pos.getX() - center.getX();
        int dy = pos.getY() - center.getY();
        int dz = pos.getZ() - center.getZ();
        if (!plan.bp.inside(dx, dz) || plan.edge(dx, dz) != 0) {
            return null;
        }
        short id = plan.bp.get(dx, dy, dz);
        if (!isEarth(plan, pos)) {
            return id > Blueprint.NATURAL ? plan.states[id] : null;
        }
        if (id != Blueprint.NATURAL && dy < 0) {
            return soil();
        }
        for (Direction side : Direction.Plane.HORIZONTAL) { // como el suelo de al lado
            BlockState next = level.getBlockState(pos.relative(side));
            if (natural(next).is(next.getBlock())) {
                return next;
            }
        }
        return natural(Blocks.AIR.defaultBlockState());
    }

    private static BlockState parse(String name) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name, false).blockState();
        } catch (CommandSyntaxException e) {
            LOGGER.error("Bloque desconocido en el plano de un reino: {}", name);
            return Blocks.AIR.defaultBlockState();
        }
    }

    private static byte[] edge(Blueprint bp) {
        int r = bp.radius + EDGE;
        int n = r * 2 + 1;
        int[] d = new int[n * n];
        for (int i = 0; i < d.length; i++) {
            d[i] = bp.isLand(i % n - r, i / n - r) ? 0 : 9999;
        }
        // dos pasadas: 3 por paso recto, 4 por diagonal
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < d.length; k++) {
                int i = pass == 0 ? k : d.length - 1 - k;
                int s = pass == 0 ? -1 : 1;
                int x = i % n;
                int z = i / n;
                boolean side = x + s >= 0 && x + s < n;
                boolean back = z + s >= 0 && z + s < n;
                boolean other = x - s >= 0 && x - s < n;
                if (side) {
                    d[i] = Math.min(d[i], d[i + s] + 3);
                }
                if (back) {
                    d[i] = Math.min(d[i], d[i + s * n] + 3);
                }
                if (back && side) {
                    d[i] = Math.min(d[i], d[i + s * n + s] + 4);
                }
                if (back && other) {
                    d[i] = Math.min(d[i], d[i + s * n - s] + 4);
                }
            }
        }
        byte[] out = new byte[d.length];
        for (int i = 0; i < d.length; i++) {
            out[i] = (byte) Math.min(127, (d[i] + 2) / 3);
        }
        return out;
    }

    // ------------------------------------------------------------------ mundo

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                             RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        // con el mixin puesto la arma decorated(), cuando ya estan los arboles y demas
        if (!(generator instanceof LateDecorator)) {
            build(level, box, random);
        }
    }

    /** El chunk termino de decorarse: arma la parte de ciudad que le toca, si le toca alguna. */
    public static void decorated(WorldGenLevel level, ChunkPos chunk, StructureManager structures) {
        BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
        for (StructureStart start : structures.startsForStructure(chunk, s -> s instanceof KingdomStructure)) {
            for (StructurePiece piece : start.getPieces()) {
                if (piece instanceof KingdomPiece city && city.getBoundingBox().intersects(box)) {
                    city.build(level, box, RandomSource.create(city.seed ^ chunk.toLong()));
                }
            }
        }
    }

    private void build(WorldGenLevel level, BoundingBox box, RandomSource random) {
        Plan plan = plan(biome(level));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int margin = 16;
        for (int x = box.minX() - margin; x <= box.maxX() + margin; x++) {
            for (int z = box.minZ() - margin; z <= box.maxZ() + margin; z++) {
                int dx = x - center.getX();
                int dz = z - center.getZ();
                int edge = plan.edge(dx, dz);
                if (edge > EDGE) {
                    continue;
                }
                if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) {
                    if (edge == 0 && level.getChunk(x >> 4, z >> 4).getStatus().isOrAfter(ChunkStatus.FEATURES)) {
                        repair(level, plan, at.set(x, 0, z), dx, dz);
                    }
                } else if (mode == KingdomStructure.Mode.SKY) {
                    if (edge == 0) {
                        sky(level, plan, at.set(x, 0, z), dx, dz, random);
                    }
                } else if (edge == 0) {
                    city(level, plan, at.set(x, 0, z), dx, dz, random);
                } else if (mode == KingdomStructure.Mode.CAVE) {
                    caveEdge(level, at.set(x, 0, z), edge);
                } else {
                    slope(level, at.set(x, 0, z), edge);
                }
            }
        }
        if (mode == KingdomStructure.Mode.GROUND) {
            fellTrees(level, plan, box);
        }
        people(level, plan, box, random);
    }

    /** Una columna de la ciudad: bloques del plano, aire por encima y cimientos por debajo. */
    private void city(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos at, int dx, int dz, RandomSource random) {
        Blueprint bp = plan.bp;
        int y0 = center.getY();
        BlockState natural = natural(level.getBlockState(at.setY(ground(level, at))));
        int top = bp.get(dx, 0, dz) == Blueprint.EMPTY ? Math.max(0, bp.top(dx, dz)) : bp.top(dx, dz);
        int clear = mode == KingdomStructure.Mode.CAVE ? Math.min(CAVE_TOP, y0 + Math.max(top + 3, dome(bp, dx, dz)))
                : level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 1;
        for (int y = Math.max(clear, y0 + top); y > y0 + top; y--) {
            put(level, at.setY(y), Blocks.AIR.defaultBlockState());
        }
        if (mode == KingdomStructure.Mode.CAVE && !level.getFluidState(at.setY(clear + 1)).isEmpty()) {
            put(level, at, Blocks.NETHERRACK.defaultBlockState()); // que no chorree lava del techo
        }
        boolean hanging = true; // todavia no se toco terreno firme: los cimientos siguen bajando
        for (int dy = top; dy >= -MAX_FOUNDATION && y0 + dy > level.getMinBuildHeight() + 4; dy--) {
            short id = bp.get(dx, dy, dz);
            at.setY(y0 + dy);
            if (id == Blueprint.NATURAL || id == Blueprint.EMPTY && dy == 0) {
                put(level, at, natural);
            } else if (id != Blueprint.EMPTY) {
                put(level, at, plan.states[id]);
                loot(level, plan, at, plan.states[id], random);
            } else if (dy > 0) {
                put(level, at, Blocks.AIR.defaultBlockState());
            } else if (level.getBlockState(at).isSolid()) {
                hanging &= dy > -4;
            } else if (hanging || dy >= -8) {
                put(level, at, dy >= -3 ? soil() : rock());
            }
        }
    }

    /** Altura libre sobre el suelo de la caverna: una boveda que baja hacia los bordes. */
    private static int dome(Blueprint bp, int dx, int dz) {
        double in = Math.max(0, bp.radius - bp.far(dx, dz));
        return (int) (13 + Math.min(34, in * 1.1) + Math.sin(dx * 0.21) * 1.6 + Math.cos(dz * 0.17 + dx * 0.05) * 1.6);
    }

    /** Terreno de alrededor en el overworld: sube o baja como mucho un bloque por cada bloque de distancia. */
    private void slope(WorldGenLevel level, BlockPos.MutableBlockPos at, int edge) {
        int ground = ground(level, at);
        int reach = edge + (int) (Math.sin(at.getX() * 0.35) + Math.cos(at.getZ() * 0.31) + 2) / 2;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 1;
        int water = ground;
        while (water < surface && !level.getFluidState(at.setY(water + 1)).isEmpty()) {
            water++;
        }
        // un lago mas alto que la ciudad queda del otro lado de un dique, si no se vuelca adentro
        int floor = water > ground && water > center.getY() + reach - 4 ? water : ground;
        int wanted = Math.max(center.getY() - reach, Math.min(center.getY() + reach, floor));
        if (wanted == ground) {
            return;
        }
        BlockState natural = natural(level.getBlockState(at.setY(ground)));
        for (int y = surface; y > wanted; y--) {
            if (wanted < floor || level.getFluidState(at.setY(y)).isEmpty()) { // al rellenar la orilla el agua queda
                put(level, at.setY(y), Blocks.AIR.defaultBlockState());
            }
        }
        for (int y = ground; y < wanted; y++) {
            put(level, at.setY(y), wanted - y > 3 ? rock() : soil());
        }
        put(level, at.setY(wanted), natural);
    }

    private void caveEdge(WorldGenLevel level, BlockPos.MutableBlockPos at, int edge) {
        int y0 = center.getY();
        for (int y = y0 + 13 - edge * 2; y > y0; y--) {
            put(level, at.setY(y), Blocks.AIR.defaultBlockState());
        }
        for (int y = y0 - edge; edge <= 10 && y > y0 - MAX_FOUNDATION && y > 4 && !level.getBlockState(at.setY(y)).isSolid(); y--) {
            put(level, at, rock());
        }
    }

    private void sky(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos at, int dx, int dz, RandomSource random) {
        Blueprint bp = plan.bp;
        int y0 = center.getY();
        for (int dy = bp.top(dx, dz); dy >= bp.minY; dy--) {
            short id = bp.get(dx, dy, dz);
            if (id != Blueprint.EMPTY) {
                BlockState state = id == Blueprint.NATURAL ? Blocks.GRASS_BLOCK.defaultBlockState() : plan.states[id];
                put(level, at.setY(y0 + dy), state);
                loot(level, plan, at, state, random);
            }
        }
        // la escalera y las cascadas siguen hasta el suelo, si abajo hay suelo
        boolean stair = bp.stair != null && Math.hypot(dx - bp.stair[0], dz - bp.stair[1]) <= 6.5;
        BlockState last = plan.states[bp.get(dx, bp.minY, dz)];
        boolean fall = last != null && last.is(Blocks.WATER);
        if (!stair && !fall) {
            return;
        }
        int ground = ground(level, at);
        if (ground <= level.getMinBuildHeight() + 1) {
            return;
        }
        for (int y = y0 + bp.minY - 1; y > ground; y--) {
            short id = fall ? bp.get(dx, bp.minY, dz) : bp.get(dx, bp.minY + Math.floorMod(y - y0 - bp.minY, 16), dz);
            if (id != Blueprint.EMPTY) {
                put(level, at.setY(y), plan.states[id]);
            }
        }
        if (fall) {
            level.scheduleTick(at.setY(ground + 1).immutable(), last.getFluidState().getType(), 5);
        }
    }

    /** Un chunk vecino, ya construido, donde el decorado de este pudo pisar la ciudad: arboles, rocas o suelo cambiado. */
    private void repair(WorldGenLevel level, Plan plan, BlockPos.MutableBlockPos at, int dx, int dz) {
        int top = plan.bp.top(dx, dz);
        if (mode != KingdomStructure.Mode.CAVE) { // en el Nether la superficie es el techo de roca madre
            top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - 1 - center.getY());
        }
        for (int dy = top; dy >= -6; dy--) {
            short id = plan.bp.get(dx, dy, dz);
            BlockState state = level.getBlockState(at.setY(center.getY() + dy));
            if (id > Blueprint.NATURAL) {
                BlockState wanted = plan.states[id];
                if (state.getBlock() != wanted.getBlock() && !(state.is(BlockTags.ICE) && wanted.is(Blocks.WATER))) {
                    put(level, at, wanted);
                }
            } else if (dy > 0 && mode != KingdomStructure.Mode.CAVE && (isTree(state) || state.isSolid())) {
                put(level, at, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Saca lo que quedo flotando de los arboles cortados al nivelar el borde: ramas y hojas que ya no llegan a un tronco con raiz. */
    private void fellTrees(WorldGenLevel level, Plan plan, BoundingBox box) {
        int x0 = box.minX() - LEAVES;
        int x1 = box.maxX() + LEAVES;
        int z0 = box.minZ() - LEAVES;
        int z1 = box.maxZ() + LEAVES;
        LongOpenHashSet loose = new LongOpenHashSet();
        LongArrayFIFOQueue held = new LongArrayFIFOQueue();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (plan.edge(x - center.getX(), z - center.getZ()) == 0) {
                    continue;
                }
                long above = Long.MIN_VALUE;
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1; y > level.getMinBuildHeight(); y--) {
                    BlockState state = level.getBlockState(at.set(x, y, z));
                    if (isTree(state)) {
                        above = at.asLong();
                        loose.add(above);
                        if (x == x0 || x == x1 || z == z0 || z == z1) {
                            held.enqueue(above); // el tronco puede estar mas alla de lo que se mira
                        }
                    } else if (state.isSolid()) {
                        if (above == BlockPos.asLong(x, y + 1, z)) {
                            held.enqueue(above);
                        }
                        break;
                    }
                }
            }
        }
        while (!held.isEmpty()) {
            long pos = held.dequeueLong();
            if (!loose.remove(pos)) {
                continue;
            }
            for (int i = 0; i < 27; i++) {
                long next = BlockPos.offset(pos, i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1);
                if (loose.contains(next)) {
                    held.enqueue(next);
                }
            }
        }
        loose.forEach(pos -> put(level, at.set(pos), Blocks.AIR.defaultBlockState()));
    }

    // ------------------------------------------------------------------ bloques

    private static void put(WorldGenLevel level, BlockPos at, BlockState state) {
        if (level.getBlockState(at) != state) {
            level.setBlock(at, state, FLAGS);
        }
    }

    private static boolean isTree(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.getBlock() instanceof LeavesBlock
                || state.getBlock() instanceof HugeMushroomBlock || state.getBlock() instanceof VineBlock;
    }

    /** Altura del suelo firme de la columna, sin contar arboles, plantas ni agua. */
    private static int ground(WorldGenLevel level, BlockPos.MutableBlockPos at) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ()) - 1;
        while (y > level.getMinBuildHeight() && (isTree(level.getBlockState(at.setY(y))) || !level.getBlockState(at).isSolid())) {
            y--;
        }
        return y;
    }

    /** El suelo que se ve en la ciudad es el del lugar, si sirve como suelo; si no, el tipico del reino. */
    private BlockState natural(BlockState surface) {
        boolean ground = surface.is(BlockTags.DIRT) && !surface.is(Blocks.DIRT) && !surface.is(Blocks.ROOTED_DIRT)
                || surface.is(BlockTags.SAND) || surface.is(BlockTags.TERRACOTTA) || surface.is(BlockTags.NYLIUM)
                || surface.is(BlockTags.SOUL_FIRE_BASE_BLOCKS) || surface.is(Blocks.SNOW_BLOCK);
        return ground ? surface.getBlock().defaultBlockState() : switch (kingdom) {
            case "deiros_1" -> Blocks.RED_SAND.defaultBlockState();
            case "deiros_2" -> mode == KingdomStructure.Mode.CAVE ? Blocks.CRIMSON_NYLIUM.defaultBlockState() : Blocks.SAND.defaultBlockState();
            case "hereje" -> mode == KingdomStructure.Mode.CAVE ? Blocks.WARPED_NYLIUM.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            default -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    private BlockState soil() {
        return mode == KingdomStructure.Mode.CAVE ? Blocks.NETHERRACK.defaultBlockState() : switch (kingdom) {
            case "deiros_1" -> Blocks.RED_SANDSTONE.defaultBlockState();
            case "deiros_2" -> Blocks.SANDSTONE.defaultBlockState();
            default -> Blocks.DIRT.defaultBlockState();
        };
    }

    private BlockState rock() {
        return mode == KingdomStructure.Mode.CAVE ? Blocks.NETHERRACK.defaultBlockState() : switch (kingdom) {
            case "deiros_1" -> Blocks.TERRACOTTA.defaultBlockState();
            case "deiros_2" -> Blocks.SANDSTONE.defaultBlockState();
            default -> Blocks.STONE.defaultBlockState();
        };
    }

    private void loot(WorldGenLevel level, Plan plan, BlockPos at, BlockState state, RandomSource random) {
        if (state.getBlock() instanceof ChestBlock) {
            String table = "chests/kingdom/" + kingdom;
            if (level.getBlockEntity(at) instanceof PrivateChestBlockEntity chest) {
                chest.setKingdom(kingdom);
                table = chest.isSecret() ? "chests/kingdom_secret" : "chests/kingdom_private";
            }
            RandomizableContainerBlockEntity.setLootTable(level, random, at, ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, table));
        } else if (state.is(Blocks.BARREL) && level.getBlockEntity(at) instanceof BarrelBlockEntity barrel) {
            Pantry.fill(barrel, plan.bp.barrels, size, random);
        }
    }

    // ------------------------------------------------------------------ gente

    private void people(WorldGenLevel level, Plan plan, BoundingBox box, RandomSource random) {
        List<Blueprint.Spot> usual = plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.CITIZEN || s.job() == Blueprint.Job.GUARD).toList();
        people(level, plan, usual.stream().filter(s -> plan.bp.top(s.x(), s.z()) < s.y()).toList(), PEOPLE[size], box, random);
        people(level, plan, usual.stream().filter(s -> plan.bp.top(s.x(), s.z()) >= s.y()).toList(), INDOORS[size], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.ARCHER).toList(), ARCHERS[size], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.GUNNER).toList(), Integer.MAX_VALUE, box, random);
        // los magos van donde ya habia puestos de guardia, primero cerca del templo y del palacio
        people(level, plan, usual.stream().filter(s -> s.job() == Blueprint.Job.GUARD).sorted(java.util.Comparator.comparingInt(s -> {
            Blueprint.Wing wing = plan.bp.wing(s.x(), s.y(), s.z());
            return wing == Blueprint.Wing.SACRED ? 0 : wing == Blueprint.Wing.ROYAL ? 1 : 2;
        })).limit(MAGES[size] * 2L).map(s -> new Blueprint.Spot(s.x(), s.y(), s.z(), Blueprint.Job.MAGE)).toList(), MAGES[size], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.SENTRY).toList(), Integer.MAX_VALUE, box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.HEALER).toList(), HEALERS[size], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.BUILDER).toList(), BUILDERS[size], box, random);
        for (Blueprint.Stand spot : plan.bp.stands) {
            BlockPos at = center.offset(spot.x(), spot.y(), spot.z());
            ArmorStand stand = box.isInside(at) ? EntityType.ARMOR_STAND.create(level.getLevel()) : null;
            if (stand != null) {
                // de adorno: no se rompe ni se le saca nada
                CompoundTag tag = new CompoundTag();
                tag.putBoolean("ShowArms", true);
                tag.putInt("DisabledSlots", 0x3F3F3F);
                stand.readAdditionalSaveData(tag);
                stand.setInvulnerable(true);
                GuardGear.dress(stand, Kingdom.byId(kingdom), random);
                stand.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, spot.dir() * 90.0F, 0.0F);
                level.addFreshEntity(stand);
            }
        }
    }

    /** Uno de cada cinco de los que estan en la calle anda montado. */
    @Nullable
    private Mob mount(WorldGenLevel level, Blueprint bp, Blueprint.Spot spot, RandomSource random) {
        if (spot.job() != Blueprint.Job.CITIZEN && spot.job() != Blueprint.Job.GUARD || random.nextInt(5) != 0) {
            return null;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!bp.inside(spot.x() + dx, spot.z() + dz) || bp.top(spot.x() + dx, spot.z() + dz) >= spot.y()) {
                    return null;
                }
            }
        }
        return Mounts.create(level.getLevel(), Kingdom.byId(kingdom), spot.guard(), random);
    }

    private void people(WorldGenLevel level, Plan plan, List<Blueprint.Spot> spots, int most, BoundingBox box, RandomSource random) {
        double step = Math.max(1.0, (double) spots.size() / most);
        for (double i = 0; i < spots.size(); i += step) {
            Blueprint.Spot spot = spots.get((int) i);
            BlockPos at = center.offset(spot.x(), spot.y(), spot.z());
            if (!box.isInside(at)) {
                continue;
            }
            FactionNpcEntity npc = ModEntityTypes.FACTION_NPC.get().create(level.getLevel());
            if (npc != null) {
                npc.settle(Kingdom.byId(kingdom), spot.job(), random);
                if (spot.archer()) {
                    npc.arm();
                }
                npc.setHome(at);
                npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                Mob mount = mount(level, plan.bp, spot, random);
                if (mount == null) {
                    level.addFreshEntity(npc);
                } else {
                    mount.moveTo(npc.getX(), npc.getY(), npc.getZ(), npc.getYRot(), 0.0F);
                    npc.startRiding(mount, true);
                    level.addFreshEntityWithPassengers(mount);
                }
            }
        }
    }
}
