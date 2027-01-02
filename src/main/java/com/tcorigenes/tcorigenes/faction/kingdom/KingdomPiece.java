// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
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
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlock;
import com.tcorigenes.tcorigenes.faction.social.Serfs;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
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
    private static final int EDGE = Town.EDGE;
    /** Hasta donde se buscan ramas sueltas alrededor del chunk. */
    private static final int LEAVES = 10;
    private static final int MAX_FOUNDATION = 40;
    /** Cuantos vecinos nacen en la calle y adentro de los edificios, y cuantos de cada oficio: las tres primeras son del casco segun el tamaño, las otras de cada barrio. */
    private static final int[] PEOPLE = {9, 27, 44, 1, 5, 10};
    private static final int[] INDOORS = {3, 11, 20, 1, 2, 6};
    private static final int[] GUARDS = {3, 11, 20, 0, 2, 4};
    private static final int[] ARCHERS = {2, 7, 11, 0, 1, 2};
    private static final int[] MAGES = {0, 1, 3, 0, 0, 0};
    private static final int[] BUILDERS = {1, 3, 5, 0, 1, 1};
    private static final int[] HEALERS = {1, 2, 3, 0, 0, 1};
    /** El numero de parte de una avanzada (ver Outposts), y la franja de terreno que se acomoda alrededor. */
    private static final int OUTPOST = 5;
    private static final int OUTPOST_EDGE = 8;
    /** El de una aldea sometida (ver Hamlets). */
    private static final int HAMLET = 6;
    /** Techo de la caverna del Nether: por encima esta la roca madre. */
    private static final int CAVE_TOP = 112;
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final String kingdom;
    private final int size;
    private final long seed;
    private final KingdomStructure.Mode mode;
    private final BlockPos center;
    /** Barrios que rodean al casco, uno por bit; 0 en las ciudades de antes. */
    private final int quarters;
    /** 0 es el casco, lo unico que se guarda con la estructura; de 1 a 4, un barrio (ver Atlas). */
    private final int part;
    /** El centro de la ciudad entera; center es el del plano de esta parte. */
    private final BlockPos hub;

    public KingdomPiece(String kingdom, int size, long seed, KingdomStructure.Mode mode, BlockPos center, LevelHeightAccessor heights, int quarters) {
        super(ModStructurePieceTypes.KINGDOM, 0, box(size, center, heights));
        this.kingdom = kingdom;
        this.size = size;
        this.seed = seed;
        this.mode = mode;
        this.center = center;
        this.quarters = quarters;
        this.part = 0;
        this.hub = center;
    }

    private KingdomPiece(KingdomPiece city, int part, int quarters) {
        super(ModStructurePieceTypes.KINGDOM, 0, part == 0 ? city.getBoundingBox() : box(city, part));
        this.kingdom = city.kingdom;
        this.size = city.size;
        this.seed = city.seed;
        this.mode = city.mode;
        this.hub = city.hub;
        this.center = hub.offset(Suburbs.centerX(part, size), 0, Suburbs.centerZ(part, size));
        this.quarters = quarters;
        this.part = part;
    }

    public KingdomPiece(CompoundTag tag) {
        super(ModStructurePieceTypes.KINGDOM, tag);
        this.kingdom = tag.getString("Kingdom");
        this.size = tag.getInt("Size");
        this.seed = tag.getLong("Seed");
        this.mode = KingdomStructure.Mode.values()[tag.getInt("Mode")];
        this.center = BlockPos.of(tag.getLong("Center"));
        this.quarters = tag.getInt("Quarters");
        this.part = 0;
        this.hub = center;
    }

    private KingdomPiece(Outposts.Outpost outpost, LevelHeightAccessor heights) {
        this(outpost, heights, OUTPOST);
    }

    /** Una avanzada o una aldea sometida. */
    private KingdomPiece(Outposts.Outpost outpost, LevelHeightAccessor heights, int part) {
        super(ModStructurePieceTypes.KINGDOM, 0, new BoundingBox(outpost.center()).inflatedBy((part == OUTPOST ? OutpostPlan.RADIUS : HamletPlan.RADIUS) + OUTPOST_EDGE));
        this.boundingBox = new BoundingBox(boundingBox.minX(), heights.getMinBuildHeight(), boundingBox.minZ(), boundingBox.maxX(), heights.getMaxBuildHeight() - 1, boundingBox.maxZ());
        this.kingdom = outpost.owner().id();
        this.size = 0;
        this.seed = outpost.seed();
        this.mode = KingdomStructure.Mode.GROUND;
        this.center = outpost.center();
        this.quarters = 0;
        this.part = part;
        this.hub = center;
    }

    /** El color de la bandera de un reino. */
    public static String color(Kingdom kingdom) {
        return OutpostPlan.cloth(kingdom.id());
    }

    /** La avanzada esta construida: en lo generado antes de que existieran no hay nada. */
    public static boolean isMast(ServerLevel level, Outposts.Outpost outpost) {
        return level.getBlockState(outpost.center().above(5)).is(BlockTags.FENCES);
    }

    /** Mas cerca que esto del centro de una avanzada ya se paso el cerco. */
    public static final double FORT = OutpostPlan.WALL - 1.5;

    /** Por donde se entra a la avanzada, del lado de afuera. */
    public static List<BlockPos> gates(Outposts.Outpost outpost) {
        return Arrays.stream(OutpostPlan.gates(outpost.seed())).map(at -> outpost.center().offset(at[0], 1, at[1])).toList();
    }

    /** Todo lo que lleva el color del dueño pasa al del nuevo (bandera, estandartes y carpas), y el cofre tambien. */
    public static void raiseFlag(ServerLevel level, Outposts.Outpost outpost, Kingdom kingdom) {
        KingdomPiece piece = new KingdomPiece(outpost, level);
        Blueprint bp = OutpostPlan.build(piece.kingdom, piece.seed);
        // las de antes del plano nuevo tienen el mastil mas corto y las carpas en otro lado: en esas se mira lo que hay puesto
        boolean older = !level.getBlockState(outpost.center().above(OutpostPlan.MAST)).is(BlockTags.FENCES);
        String old = color(older && kingdom == outpost.owner() ? outpost.rival() : outpost.owner()) + "_";
        for (int y = 1; y <= bp.maxY; y++) {
            for (int x = -bp.radius; x <= bp.radius; x++) {
                for (int z = -bp.radius; z <= bp.radius; z++) {
                    BlockPos at = outpost.center().offset(x, y, z);
                    String name = older ? BlockStateParser.serialize(level.getBlockState(at)).replace("minecraft:", "") : bp.name(bp.get(x, y, z));
                    if (level.getBlockEntity(at) instanceof PrivateChestBlockEntity chest) {
                        chest.setKingdom(kingdom.id());
                        chest.setChanged();
                    } else if (name.startsWith(old) && !name.contains("_bed")) {
                        if (level.getBlockState(at).is(BlockTags.WOOL) || level.getBlockState(at).is(BlockTags.BANNERS)) {
                            level.setBlock(at, parse(color(kingdom) + "_" + name.substring(old.length())), Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }
    }

    /** A las avanzadas de antes se les corren las camas, que atravesaban la lona, se les suman las ballestas de las torres y se les bajan las barandas que no dejaban tirar. */
    public static void mend(ServerLevel level, Outposts.Outpost outpost, Kingdom holder) {
        if (!level.getBlockState(outpost.center().above(OutpostPlan.MAST)).is(BlockTags.FENCES)) {
            return; // de las que tenian otro plano
        }
        KingdomPiece piece = new KingdomPiece(outpost, level);
        Plan plan = piece.plan(piece.biome(level));
        String own = color(outpost.owner()) + "_";
        for (int y = 1; y <= plan.bp.maxY; y++) {
            for (int x = -plan.bp.radius; x <= plan.bp.radius; x++) {
                for (int z = -plan.bp.radius; z <= plan.bp.radius; z++) {
                    short id = plan.bp.get(x, y, z);
                    BlockPos at = outpost.center().offset(x, y, z);
                    BlockState now = level.getBlockState(at);
                    BlockState wanted = id > Blueprint.NATURAL ? plan.states[id] : Blocks.AIR.defaultBlockState();
                    boolean bed = (now.is(BlockTags.BEDS) || wanted.is(BlockTags.BEDS)) && now != wanted;
                    boolean rail = (y == 5 || y == 8) && now.is(BlockTags.FENCES) && !wanted.is(BlockTags.FENCES);
                    if (bed || rail || wanted.getBlock() instanceof HeavyCrossbowBlock && now.isAir()) {
                        put(level, at, wanted.is(BlockTags.WOOL) && plan.bp.name(id).startsWith(own) ? parse(color(holder) + "_wool") : wanted);
                    }
                }
            }
        }
    }

    /** Lo que le falta a una avanzada para estar como en su plano, de abajo hacia arriba. Los cofres y demas muebles con algo adentro no se reponen. */
    public static List<Map.Entry<BlockPos, BlockState>> broken(ServerLevel level, Outposts.Outpost outpost, Kingdom holder) {
        List<Map.Entry<BlockPos, BlockState>> out = new ArrayList<>();
        if (!level.getBlockState(outpost.center().above(OutpostPlan.MAST)).is(BlockTags.FENCES) && !level.getBlockState(outpost.center().above()).is(BlockTags.LOGS)) {
            return out; // de las que tenian otro plano
        }
        KingdomPiece piece = new KingdomPiece(outpost, level);
        Plan plan = piece.plan(piece.biome(level));
        String own = color(outpost.owner()) + "_", now = color(holder) + "_";
        for (int y = 0; y <= plan.bp.maxY; y++) {
            for (int x = -plan.bp.radius; x <= plan.bp.radius; x++) {
                for (int z = -plan.bp.radius; z <= plan.bp.radius; z++) {
                    short id = plan.bp.get(x, y, z);
                    BlockPos at = outpost.center().offset(x, y, z);
                    if (id < Blueprint.NATURAL || !level.getBlockState(at).canBeReplaced()) {
                        continue;
                    }
                    BlockState wanted = id == Blueprint.NATURAL ? piece.soil() : plan.states[id];
                    String name = id == Blueprint.NATURAL ? "" : plan.bp.name(id);
                    if (name.startsWith(own) && !name.contains("_bed")) {
                        wanted = parse(now + name.substring(own.length()));
                    }
                    if (!wanted.isAir() && !wanted.canBeReplaced() && !(wanted.getBlock() instanceof EntityBlock && !wanted.is(BlockTags.BANNERS) && !wanted.is(BlockTags.BEDS) && !wanted.is(BlockTags.CAMPFIRES))) {
                        out.add(Map.entry(at, wanted));
                    }
                }
            }
        }
        return out;
    }

    /** Los puestos de una avanzada: donde va cada uno y de que. */
    public static List<Map.Entry<BlockPos, Blueprint.Job>> posts(Outposts.Outpost outpost) {
        return OutpostPlan.build(outpost.owner().id(), outpost.seed()).people.stream().map(s -> Map.entry(outpost.center().offset(s.x(), s.y(), s.z()), s.job())).toList();
    }

    private static BoundingBox box(KingdomPiece city, int part) {
        int far = Cities.RADIUS[city.size] * 2 + EDGE;
        int x = city.hub.getX();
        int z = city.hub.getZ();
        boolean east = Town.sideX(part) > 0;
        boolean south = Town.sideZ(part) > 0;
        BoundingBox tall = city.getBoundingBox();
        return new BoundingBox(x - (east ? EDGE : far), tall.minY(), z - (south ? EDGE : far), x + (east ? far : EDGE), tall.maxY(), z + (south ? far : EDGE));
    }

    /** La misma ciudad con esos barrios. */
    KingdomPiece with(int which) {
        return which == quarters ? this : new KingdomPiece(this, 0, which);
    }

    KingdomPiece part(int which) {
        return new KingdomPiece(this, which, quarters);
    }

    int quarters() {
        return quarters;
    }

    boolean has(int which) {
        return which == 0 || (quarters >> which - 1 & 1) != 0;
    }

    BlockPos hub() {
        return hub;
    }

    int part() {
        return part;
    }

    /** A menos de reach bloques de lo que ocupa esta parte. */
    boolean isWithin(BlockPos pos, int reach) {
        int r = Cities.RADIUS[size];
        double dx = pos.getX() - center.getX();
        double dz = pos.getZ() - center.getZ();
        return part == 0 ? Math.hypot(dx, dz) <= r + reach : Math.hypot(Math.max(0, Math.abs(dx) - r), Math.max(0, Math.abs(dz) - r)) <= reach;
    }

    /** De las partes de la ciudad, la que tiene ese lugar es esta. Sin el mapa a mano se decide a ojo. */
    boolean owns(BlockPos pos, @Nullable Town town) {
        int dx = pos.getX() - hub.getX();
        int dz = pos.getZ() - hub.getZ();
        if (quarters == 0) {
            return true;
        }
        int quarter = Town.quadrant(dx, dz);
        return part == (town != null ? town.owner(dx, dz) : Math.hypot(dx, dz) > Cities.RADIUS[size] && has(quarter) ? quarter : 0);
    }

    private static BoundingBox box(int size, BlockPos center, LevelHeightAccessor heights) {
        int r = Cities.RADIUS[size] + EDGE;
        return new BoundingBox(center.getX() - r, heights.getMinBuildHeight(), center.getZ() - r,
                center.getX() + r, heights.getMaxBuildHeight() - 1, center.getZ() + r);
    }

    /** Si ese lugar es parte de una ciudad: su contorno y margin bloques mas, desde los sotanos hasta los techos. */
    public static boolean isInCity(ServerLevel level, BlockPos pos, int margin) {
        for (KingdomPiece city : Atlas.near(level, pos.getX(), pos.getZ(), margin, false)) {
            if (city.covers(pos, margin)) {
                return true;
            }
        }
        // las puestas con un comando no estan en la grilla
        for (var entry : level.structureManager().getAllStructuresAt(pos).entrySet()) {
            if (!(entry.getKey() instanceof KingdomStructure)) {
                continue;
            }
            boolean[] in = {false};
            level.structureManager().fillStartsForStructure(entry.getKey(), entry.getValue(), start -> {
                for (StructurePiece piece : start.getPieces()) {
                    in[0] |= piece instanceof KingdomPiece city && city.with(0).covers(pos, margin);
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

    boolean isGround() {
        return mode == KingdomStructure.Mode.GROUND;
    }

    /** El de la ciudad entera. */
    int radius() {
        return Cities.RADIUS[size] * (quarters == 0 ? 1 : 2);
    }

    private int rank() {
        return part == 0 ? size : size + Cities.SUBURB;
    }

    Kingdom kingdom() {
        return Kingdom.byId(kingdom);
    }

    boolean covers(BlockPos pos, int margin) {
        int dy = pos.getY() - center.getY();
        int dx = pos.getX() - hub.getX();
        int dz = pos.getZ() - hub.getZ();
        int far = Math.max(Math.abs(dx), Math.abs(dz)); // hay ciudades cuadradas: las esquinas tambien son ciudad
        return dy >= -24 && dy <= 110 && (far <= Cities.RADIUS[size] + margin || far <= radius() + margin && has(Town.quadrant(dx, dz)));
    }

    /** Durante la generacion: si hay una ciudad ahi o pegada. */
    public static boolean isNearCity(WorldGenLevel level, BlockPos pos) {
        return !Atlas.near(level.getLevel(), pos.getX(), pos.getZ(), 48, true).isEmpty();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kingdom", kingdom);
        tag.putInt("Size", size);
        tag.putLong("Seed", seed);
        tag.putInt("Mode", mode.ordinal());
        tag.putLong("Center", center.asLong());
        tag.putInt("Quarters", quarters);
    }

    // ------------------------------------------------------------------ plano ya traducido a bloques del juego

    /** Una parte de una ciudad. Sin barrios, edge es la distancia de cada columna de afuera a la ciudad (0 adentro, 127 lejos); con barrios lo sabe town. */
    /** shelves: las librerias buenas que puede haber, y fine, cuantas de cada diez lo son. */
    record Plan(Blueprint bp, BlockState[] states, List<BlockState> shelves, int fine, @Nullable byte[] edge, @Nullable Town town, int part, int cx, int cz) {
        /** 0 si la columna es de esta parte; si es de afuera y esta es la parte mas cercana, a cuantos bloques queda; si no, 127. */
        int edge(int x, int z) {
            if (town != null) {
                return town.owner(x + cx, z + cz) == part ? town.edge(x + cx, z + cz) : 127;
            }
            int r = bp.radius + EDGE;
            return Math.abs(x) > r || Math.abs(z) > r ? 127 : edge[(z + r) * (r * 2 + 1) + x + r];
        }

        boolean isTemple(BlockPos in) {
            return bp.wing(in.getX(), in.getY(), in.getZ()) == Blueprint.Wing.SACRED;
        }

        /** Ahi hay ciudad, de esta parte o de otra. */
        boolean isCity(int x, int z) {
            return town != null ? town.isLand(x + cx, z + cz) : edge(x, z) == 0;
        }

        /** Para Routes: que otra parte de la ciudad hay ahi, o -1. */
        int beyond(int x, int z) {
            return town != null && town.isLand(x + cx, z + cz) && town.owner(x + cx, z + cz) != part ? town.owner(x + cx, z + cz) : -1;
        }

        /** Distancia hasta el borde de la ciudad, desde adentro. */
        double depth(int x, int z) {
            return town != null ? town.depth(x + cx, z + cz) : bp.radius - bp.far(x, z);
        }
    }

    private static final Interner<String> LOCKS = Interners.newWeakInterner();
    private static final Map<String, SoftReference<Object>> MADE = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, SoftReference<Object>> eldest) {
            return size() > 16;
        }
    };

    /** Los planos se piden una vez por chunk y tardan segundos: quedan guardados mientras haya memoria. Dos distintos se arman a la vez; el mismo, una sola. */
    @SuppressWarnings("unchecked")
    private static <T> T made(String key, Supplier<T> maker) {
        synchronized (LOCKS.intern(key)) {
            Object known;
            synchronized (MADE) {
                SoftReference<Object> held = MADE.get(key);
                known = held == null ? null : held.get();
            }
            if (known == null) {
                known = maker.get();
                synchronized (MADE) {
                    MADE.put(key, new SoftReference<>(known));
                }
            }
            return (T) known;
        }
    }

    /** El mapa de la ciudad entera, o null si no tiene barrios. */
    @Nullable
    Town town() {
        return quarters == 0 ? null : made(kingdom + size + ":" + seed + "/" + quarters, () -> new Town(kingdom, size, seed, quarters));
    }

    /** A esta distancia de una parte de una ciudad su plano se empieza a armar, para que el terreno no tenga que esperarlo despues. */
    private static final int SOON = 170;
    private static final Set<String> PREPARED = ConcurrentHashMap.newKeySet();
    private static CompletableFuture<?> preparing = CompletableFuture.completedFuture(null);

    /** De a uno: son pesados, y el resto de los nucleos esta generando terreno. */
    private void prepare(String biome) {
        if (PREPARED.add(key(biome))) {
            synchronized (PREPARED) {
                preparing = preparing.handleAsync((done, failed) -> {
                    plan(biome);
                    return null;
                }, Util.backgroundExecutor());
            }
        }
    }

    private String key(String biome) {
        return kingdom + size + ":" + seed + "/" + quarters + "." + part + biome;
    }

    /** Separa el bioma del escalon de Riches. */
    private static final char RICH = '#';

    private Plan make(String biome) {
        Town town = town();
        Blueprint bp = part == 0 ? Cities.build(kingdom, size, seed) : part == OUTPOST ? OutpostPlan.build(kingdom, seed) : part == HAMLET ? HamletPlan.build(kingdom, seed) : Cities.buildSuburb(kingdom, size, seed, part, town);
        BlockState[] states = new BlockState[bp.paletteSize()];
        int cut = biome.lastIndexOf(RICH);
        String changes = Regional.changes(kingdom, biome.substring(0, cut));
        String crossbow = "heavy_crossbow_" + HeavyCrossbowBlock.Tier.of(Kingdom.byId(kingdom), Integer.parseInt(biome.substring(cut + 1)), size).id();
        for (short id = Blueprint.AIR; id < states.length; id++) {
            states[id] = id == Blueprint.NATURAL ? null : parse(Regional.apply(bp.name(id).replace("heavy_crossbow_wood", crossbow), changes, name -> BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(name))));
        }
        byte[] edge = null;
        if (town == null) {
            int r = bp.radius + EDGE;
            int n = r * 2 + 1;
            edge = Town.distances(n, i -> bp.isLand(i % n - r, i / n - r), null);
        }
        int rich = Integer.parseInt(biome.substring(cut + 1));
        List<BlockState> shelves = SHELVES.get(rich).stream().map(name -> new ResourceLocation("apotheosis", name)).filter(BuiltInRegistries.BLOCK::containsKey).map(name -> BuiltInRegistries.BLOCK.get(name).defaultBlockState()).toList();
        return new Plan(bp, states, shelves, SHELVES_IN_TEN[rich], edge, town, part, town == null ? 0 : Suburbs.centerX(part, size), town == null ? 0 : Suburbs.centerZ(part, size));
    }

    /** En las ciudades lejanas, entre las librerias comunes hay de las de Apotheosis, mejores cuanto mas lejos. */
    private static final List<List<String>> SHELVES = List.of(List.of(), List.of(), List.of("hellshelf", "seashelf", "sightshelf"),
            List.of("infused_hellshelf", "infused_seashelf", "blazing_hellshelf", "glowing_hellshelf", "crystal_seashelf", "heart_seashelf", "deepshelf", "endshelf", "sightshelf"));
    private static final int[] SHELVES_IN_TEN = {0, 0, 3, 4};

    /** Lo que va en ese lugar: una libreria puede ser de las buenas, siempre la misma para el mismo lugar. */
    private static BlockState at(Plan plan, short id, BlockPos pos) {
        BlockState state = plan.states[id];
        if (state == null || !state.is(Blocks.BOOKSHELF) || plan.shelves.isEmpty()) {
            return state;
        }
        long roll = Mth.getSeed(pos) >>> 7;
        return Math.floorMod(roll, 10) < plan.fine ? plan.shelves.get((int) Math.floorMod(roll / 10, (long) plan.shelves.size())) : state;
    }

    /** El bioma del centro, igual para todos los chunks de la ciudad, y que tan lejos esta del spawn. */
    String biome(WorldGenLevel level) {
        return level.getBiome(hub).unwrapKey().map(key -> key.location().getPath()).orElse("") + RICH + Riches.byDistance(level.getLevel(), hub.getX(), hub.getZ());
    }

    Plan plan(String biome) {
        return made(key(biome), () -> make(biome));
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
            return id > Blueprint.NATURAL ? at(plan, id, pos) : null;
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

    /** Los puestos de guardia de las puertas de la muralla. */
    static List<BlockPos> gates(Plan plan, BlockPos center) {
        return plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.WATCH).map(s -> center.offset(s.x(), s.y(), s.z())).toList();
    }

    /** Un guardia nuevo para esa puerta. */
    void relieve(ServerLevel level, BlockPos post) {
        FactionNpcEntity npc = ModEntityTypes.FACTION_NPC.get().create(level);
        if (npc != null) {
            npc.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            npc.settle(Kingdom.byId(kingdom), Blueprint.Job.WATCH, level.random);
            npc.setHome(post);
            level.addFreshEntity(npc);
        }
    }

    /** Un barril o un cofre de la ciudad que nadie abrio todavia: se puede sacar sin que nadie pierda nada. */
    private static boolean isUntouched(@Nullable BlockEntity thing) {
        return thing instanceof RandomizableContainerBlockEntity && thing.saveWithoutMetadata().contains("LootTable");
    }

    /** Deja ese lugar como va en el plano de hoy, salvo que haya un cofre o algo asi. Un estandarte colgado, solo donde hay lugar y pared. */
    void redo(ServerLevel level, Plan plan, BlockPos pos) {
        int dy = pos.getY() - center.getY();
        short id = plan.bp.get(pos.getX() - center.getX(), dy, pos.getZ() - center.getZ());
        BlockState wanted = id == Blueprint.EMPTY && dy > 0 ? Blocks.AIR.defaultBlockState() : id == Blueprint.EMPTY || id == Blueprint.NATURAL ? null : at(plan, id, pos);
        BlockState now = level.getBlockState(pos);
        if (wanted != null && wanted != now && (level.getBlockEntity(pos) == null || now.getBlock() instanceof AbstractBannerBlock || isUntouched(level.getBlockEntity(pos)))
                && !(wanted.getBlock() instanceof WallBannerBlock && !(now.isAir() && wanted.canSurvive(level, pos)))
                && !(wanted.getBlock() instanceof BedBlock && !fitsBed(level, pos, wanted))) {
            if (isUntouched(level.getBlockEntity(pos))) {
                level.removeBlockEntity(pos); // si no, tira al piso lo que tendria adentro
            }
            level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            loot(level, plan, pos, wanted, level.random);
        }
    }

    /** Entra esa mitad de la cama: piso abajo, y aire o alfombra en los dos lugares (o la otra mitad, recien puesta). */
    private static boolean fitsBed(ServerLevel level, BlockPos pos, BlockState half) {
        BlockPos other = pos.relative(BedBlock.getConnectedDirection(half));
        BlockState there = level.getBlockState(other);
        boolean pair = there.is(half.getBlock()) && there.getValue(BedBlock.FACING) == half.getValue(BedBlock.FACING) && there.getValue(BedBlock.PART) != half.getValue(BedBlock.PART);
        return isBare(level, pos) && (pair || isBare(level, other));
    }

    private static boolean isBare(ServerLevel level, BlockPos pos) {
        BlockState now = level.getBlockState(pos);
        return (now.isAir() || now.is(BlockTags.WOOL_CARPETS)) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static BlockState parse(String name) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name, false).blockState();
        } catch (CommandSyntaxException e) {
            LOGGER.error("Bloque desconocido en el plano de un reino: {}", name);
            return Blocks.AIR.defaultBlockState();
        }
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
                    Atlas.whole(level.getLevel(), city, true).build(level, box, RandomSource.create(city.seed ^ chunk.toLong()));
                }
            }
        }
        BlockPos middle = chunk.getMiddleBlockPosition(0);
        for (KingdomPiece city : Atlas.near(level.getLevel(), middle.getX(), middle.getZ(), SOON, true)) {
            for (int i = 0; i <= 4; i++) {
                KingdomPiece piece = !city.has(i) ? null : i == 0 ? city : city.part(i);
                if (piece == null) {
                    continue;
                }
                if (i > 0 && piece.getBoundingBox().intersects(box)) {
                    piece.build(level, box, RandomSource.create(city.seed ^ chunk.toLong() + i));
                } else if (piece.isWithin(middle, SOON)) {
                    piece.prepare(piece.biome(level));
                }
            }
        }
        for (Outposts.Outpost outpost : Outposts.near(level.getLevel(), chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), (OutpostPlan.RADIUS + OUTPOST_EDGE) * 2, true)) {
            KingdomPiece post = new KingdomPiece(outpost, level);
            if (post.getBoundingBox().intersects(box)) {
                post.build(level, box, RandomSource.create(outpost.seed() ^ chunk.toLong()));
            }
        }
        for (Outposts.Outpost hamlet : Hamlets.near(level.getLevel(), chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), (HamletPlan.RADIUS + OUTPOST_EDGE) * 2)) {
            KingdomPiece piece = new KingdomPiece(hamlet, level, HAMLET);
            if (piece.getBoundingBox().intersects(box)) {
                piece.build(level, box, RandomSource.create(hamlet.seed() ^ chunk.toLong()));
            }
        }
        Borders.mark(level, chunk);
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
                if (edge > (part >= OUTPOST ? OUTPOST_EDGE : EDGE)) {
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
        int clear = mode == KingdomStructure.Mode.CAVE ? Math.min(CAVE_TOP, y0 + Math.max(top + 3, dome(plan, dx, dz)))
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
                put(level, at, at(plan, id, at));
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
    private static int dome(Plan plan, int dx, int dz) {
        double in = Math.max(0, plan.depth(dx, dz));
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
                BlockState state = id == Blueprint.NATURAL ? Blocks.GRASS_BLOCK.defaultBlockState() : at(plan, id, at.setY(y0 + dy));
                put(level, at, state);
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
                BlockState wanted = at(plan, id, at);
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
                if (plan.isCity(x - center.getX(), z - center.getZ())) {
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
            case "nythros_1" -> Blocks.SNOW_BLOCK.defaultBlockState();
            case "nythros_2" -> Blocks.END_STONE.defaultBlockState();
            case "deiros_1" -> Blocks.RED_SAND.defaultBlockState();
            case "deiros_2" -> mode == KingdomStructure.Mode.CAVE ? Blocks.CRIMSON_NYLIUM.defaultBlockState() : Blocks.SAND.defaultBlockState();
            case "hereje" -> mode == KingdomStructure.Mode.CAVE ? Blocks.WARPED_NYLIUM.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            default -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
    }

    private BlockState soil() {
        return mode == KingdomStructure.Mode.CAVE ? Blocks.NETHERRACK.defaultBlockState() : switch (kingdom) {
            case "nythros_2" -> Blocks.END_STONE.defaultBlockState();
            case "deiros_1" -> Blocks.RED_SANDSTONE.defaultBlockState();
            case "deiros_2" -> Blocks.SANDSTONE.defaultBlockState();
            default -> Blocks.DIRT.defaultBlockState();
        };
    }

    private BlockState rock() {
        return mode == KingdomStructure.Mode.CAVE ? Blocks.NETHERRACK.defaultBlockState() : switch (kingdom) {
            case "nythros_2" -> Blocks.END_STONE.defaultBlockState();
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
            Pantry.fill(barrel, plan.bp.barrels, rank(), random);
        }
    }

    // ------------------------------------------------------------------ gente

    private void people(WorldGenLevel level, Plan plan, BoundingBox box, RandomSource random) {
        if (part >= OUTPOST) {
            people(level, plan, plan.bp.people, Integer.MAX_VALUE, box, random);
            return;
        }
        int rank = rank();
        List<Blueprint.Spot> usual = plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.CITIZEN).toList();
        List<Blueprint.Spot> posts = plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.GUARD).toList();
        people(level, plan, usual.stream().filter(s -> plan.bp.top(s.x(), s.z()) < s.y()).toList(), PEOPLE[rank], box, random);
        people(level, plan, usual.stream().filter(s -> plan.bp.top(s.x(), s.z()) >= s.y()).toList(), INDOORS[rank], box, random);
        people(level, plan, posts, GUARDS[rank], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.ARCHER).toList(), ARCHERS[rank], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.GUNNER).toList(), Integer.MAX_VALUE, box, random);
        // los magos van donde ya habia puestos de guardia, primero cerca del templo y del palacio
        people(level, plan, posts.stream().sorted(Comparator.comparingInt(s -> {
            Blueprint.Wing wing = plan.bp.wing(s.x(), s.y(), s.z());
            return wing == Blueprint.Wing.SACRED ? 0 : wing == Blueprint.Wing.ROYAL ? 1 : 2;
        })).limit(MAGES[rank] * 2L).map(s -> new Blueprint.Spot(s.x(), s.y(), s.z(), Blueprint.Job.MAGE)).toList(), MAGES[rank], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.SENTRY || s.job() == Blueprint.Job.WATCH).toList(), Integer.MAX_VALUE, box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.HEALER).toList(), HEALERS[rank], box, random);
        people(level, plan, plan.bp.people.stream().filter(s -> s.job() == Blueprint.Job.BUILDER).toList(), BUILDERS[rank], box, random);
        stands(level, plan, box, random);
    }

    /** Los soportes con armadura que van en box y todavia no estan. */
    void stands(WorldGenLevel level, Plan plan, BoundingBox box, RandomSource random) {
        for (Blueprint.Stand spot : plan.bp.stands) {
            BlockPos at = center.offset(spot.x(), spot.y(), spot.z());
            ArmorStand stand = box.isInside(at) && level.getEntitiesOfClass(ArmorStand.class, new AABB(at)).isEmpty() ? EntityType.ARMOR_STAND.create(level.getLevel()) : null;
            if (stand != null) {
                // no se rompe ni se le saca nada sin tirar la moneda (faction.social.Stands)
                CompoundTag tag = new CompoundTag();
                tag.putBoolean("ShowArms", true);
                tag.putInt("DisabledSlots", 0x3F3F3F);
                stand.readAdditionalSaveData(tag);
                stand.setInvulnerable(true);
                GuardGear.dress(stand, Kingdom.byId(kingdom), Riches.at(level.getLevel(), hub.getX(), hub.getZ()), random);
                stand.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, spot.dir() * 90.0F, 0.0F);
                level.addFreshEntity(stand);
            }
        }
    }

    /** Uno de cada cinco de los que estan en la calle anda montado. */
    @Nullable
    private Mob mount(WorldGenLevel level, Blueprint bp, Blueprint.Spot spot, RandomSource random) {
        if (part >= OUTPOST || spot.job() != Blueprint.Job.CITIZEN && spot.job() != Blueprint.Job.GUARD || random.nextInt(5) != 0) {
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

    private void serf(WorldGenLevel level, BlockPos at, RandomSource random) {
        Villager serf = EntityType.VILLAGER.create(level.getLevel());
        if (serf != null) {
            serf.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            serf.setVillagerData(serf.getVillagerData().setType(VillagerType.byBiome(level.getBiome(at))));
            serf.setBaby(random.nextInt(6) == 0);
            serf.setPersistenceRequired();
            Serfs.bind(serf, kingdom);
            level.addFreshEntity(serf);
        }
    }

    private void people(WorldGenLevel level, Plan plan, List<Blueprint.Spot> spots, int most, BoundingBox box, RandomSource random) {
        if (most == 0) {
            return;
        }
        double step = Math.max(1.0, (double) spots.size() / most);
        for (double i = 0; i < spots.size(); i += step) {
            Blueprint.Spot spot = spots.get((int) i);
            BlockPos at = center.offset(spot.x(), spot.y(), spot.z());
            if (!box.isInside(at)) {
                continue;
            }
            if (part == HAMLET && spot.job() == Blueprint.Job.CITIZEN) {
                serf(level, at, random);
                continue;
            }
            FactionNpcEntity npc = ModEntityTypes.FACTION_NPC.get().create(level.getLevel());
            if (npc != null) {
                npc.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F); // antes de vestirlo: el equipo depende de donde esta
                npc.settle(Kingdom.byId(kingdom), spot.job(), random, part < OUTPOST && spot.job() == Blueprint.Job.CITIZEN && random.nextFloat() < FactionNpcEntity.CHILDREN);
                if (spot.archer()) {
                    npc.arm();
                }
                if (part == OUTPOST) {
                    npc.enlist();
                }
                npc.setHome(at);
                Mob mount = npc.isBaby() ? null : mount(level, plan.bp, spot, random);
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
