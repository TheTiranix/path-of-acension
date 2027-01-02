// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlock;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlockEntity;
import com.tcorigenes.tcorigenes.faction.social.Stands;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que le rompieron a las ciudades de un mundo. Cada bloque que desaparece (ver KingdomBlocksMixin) se compara con el plano de su ciudad: si era del
 * reino queda anotado y la gente va a reponerlo (RebuildGoal). El terreno de abajo y lo que puso un jugador no son del reino.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Repairs extends SavedData {
    private static final String NAME = "tcorigenes_reparaciones";
    /** Con un jugador a esta distancia del borde, el plano de la ciudad se tiene a mano: tarda unos segundos, y a caballo se llega rapido a la muralla. */
    private static final int NEAR = 160;
    /** Hasta donde se busca al guardia de una puerta, y cuanto tarda en llegar otro si no esta; la primera vez, casi nada. */
    private static final double SEARCH = 48.0;
    private static final long RELIEF = 2400;
    private static final long FIRST = 200;
    /** Cuantos reparan a la vez: con mas, tantos caminos juntos traban el juego. */
    private static final int WORKERS = 14;
    /** Cuantos trabajan en el mismo agujero: con mas se estorban los andamios. */
    private static final int TEAM = 3;
    /** Cuanto tardan los constructores en enterarse de algo roto: si paso cerca suyo, y si paso lejos. Lo que no pudieron reponer lo dejan un rato. */
    private static final long SEEN = 300;
    private static final long HEARD = 1200;
    private static final double SIGHT = 24.0;
    private static final long LATER = 600;
    /** El tablon de un andamio que nadie desarmo se cae solo. */
    private static final long SCAFFOLD = 3600;
    private static final Block PLANK = Blocks.SPRUCE_PLANKS;
    private static final Map<Level, Repairs> LEVELS = new IdentityHashMap<>();

    /** Una parte de una ciudad: el casco o un barrio (ver Town). Cada una arma y suelta su plano por separado. */
    private static final class City {
        private final KingdomPiece piece;
        /** El mapa de la ciudad entera, compartido por sus partes; esta desde que alguna armo su plano. */
        private final KingdomPiece.Plan[] whole;
        /** Lo que se rompio mientras se armaba el plano, que tarda unos segundos. */
        private final Map<BlockPos, BlockState> unsure = new HashMap<>();
        private CompletableFuture<KingdomPiece.Plan> building;
        private KingdomPiece.Plan plan;
        /** Por donde se camina; se arma con el plano y se va con el. */
        private Routes routes;

        private City(KingdomPiece piece, KingdomPiece.Plan[] whole) {
            this.piece = piece;
            this.whole = whole;
        }

        private boolean owns(BlockPos pos) {
            return piece.covers(pos, 0) && piece.owns(pos, whole[0] == null ? null : whole[0].town());
        }

        private boolean isSame(City other) {
            return piece.hub().equals(other.piece.hub());
        }

        private void open(ServerLevel level) {
            if (plan == null && building == null) {
                String biome = piece.biome(level);
                building = CompletableFuture.supplyAsync(() -> {
                    KingdomPiece.Plan made = piece.plan(biome);
                    routes = new Routes(new Walk(made.bp()));
                    return made;
                }, Util.backgroundExecutor());
            }
        }
    }

    private final ServerLevel level;
    private final LongOpenHashSet broken = new LongOpenHashSet();
    /** Repuestos alguna vez: si los vuelven a romper no sueltan nada, para que la ciudad no sea una mina de oro sin fin. */
    private final LongOpenHashSet rebuilt = new LongOpenHashSet();
    /** Que partes corregidas del plano (Blueprint.redone) ya se pusieron al dia, por chunk. */
    private final LongOpenHashSet renewed = new LongOpenHashSet();
    private final Map<BlockPos, FactionNpcEntity> sleepers = new HashMap<>();
    /** Desde cuando falta el guardia de cada puerta, y las que alguna vez lo tuvieron. */
    private final Long2LongOpenHashMap missing = new Long2LongOpenHashMap();
    private final LongOpenHashSet posted = new LongOpenHashSet();
    /** Los que ya tienen quien los reponga, y hasta cuando se le guarda el lugar: puede morirse en el camino. */
    private final Long2LongOpenHashMap claimed = new Long2LongOpenHashMap();
    /** Lo que sacaron los constructores para pasar: lo cierra el mismo que lo abrio. */
    private final Long2LongOpenHashMap opened = new Long2LongOpenHashMap();
    /** Desde cuando se pueden enterar los que estan lejos. */
    private final Long2LongOpenHashMap news = new Long2LongOpenHashMap();
    /** A los que un constructor ya no pudo llegar una vez. */
    private final LongOpenHashSet failed = new LongOpenHashSet();
    /** Los tablones de los andamios, y hasta cuando duran. */
    private final Long2LongOpenHashMap scaffold = new Long2LongOpenHashMap();
    /** Como era el suelo que se rompio: el plano solo dice "suelo del lugar". */
    private final Long2ObjectOpenHashMap<BlockState> earth = new Long2ObjectOpenHashMap<>();
    private final List<City> cities = new ArrayList<>();
    private final Set<Map.Entry<KingdomStructure, Long>> found = new HashSet<>();
    private final Set<BlockPos> known = new HashSet<>();
    private final List<Map.Entry<KingdomStructure, Long>> pending = new ArrayList<>();

    private Repairs(ServerLevel level) {
        this.level = level;
    }

    private static Repairs of(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> level.getDataStorage().computeIfAbsent(tag -> {
            Repairs out = new Repairs(level);
            for (long pos : tag.getLongArray("Broken")) {
                out.broken.add(pos);
            }
            for (long pos : tag.getLongArray("Rebuilt")) {
                out.rebuilt.add(pos);
            }
            for (long part : tag.getLongArray("Renewed")) {
                out.renewed.add(part);
            }
            for (long post : tag.getLongArray("Posted")) {
                out.posted.add(post);
            }
            for (long plank : tag.getLongArray("Scaffold")) {
                out.scaffold.put(plank, 0L);
            }
            return out;
        }, () -> new Repairs(level), NAME));
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Broken", broken.toLongArray());
        tag.putLongArray("Rebuilt", rebuilt.toLongArray());
        tag.putLongArray("Renewed", renewed.toLongArray());
        tag.putLongArray("Posted", posted.toLongArray());
        tag.putLongArray("Scaffold", scaffold.keySet().toLongArray());
        return tag;
    }

    // ------------------------------------------------------------------ que ciudades hay cargadas

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getChunk().getAllReferences().forEach((structure, starts) -> {
                if (structure instanceof KingdomStructure city) {
                    Repairs repairs = of(level);
                    for (long start : starts) {
                        Map.Entry<KingdomStructure, Long> key = Map.entry(city, start);
                        if (repairs.found.add(key)) {
                            repairs.pending.add(key); // buscar el comienzo carga otro chunk: despues, en el tick
                        }
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Founders.open(level);
            Atlas.open(level);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        LEVELS.remove(event.getLevel());
        Atlas.forget(event.getLevel());
        Founders.forget(event.getLevel());
        Outposts.forget(event.getLevel());
        Hamlets.forget(event.getLevel());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        Repairs repairs = event.phase == TickEvent.Phase.END ? LEVELS.get(event.level) : null;
        if (repairs != null) {
            repairs.tick();
        }
    }

    private void tick() {
        List<Map.Entry<KingdomStructure, Long>> now = List.copyOf(pending); // al buscar uno se puede cargar otro chunk y sumarse a la lista
        pending.clear();
        for (Map.Entry<KingdomStructure, Long> key : now) {
            boolean ready = true;
            StructureStart start = level.getChunk(ChunkPos.getX(key.getValue()), ChunkPos.getZ(key.getValue()), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(key.getKey());
            for (StructurePiece piece : start == null ? List.<StructurePiece>of() : start.getPieces()) {
                KingdomPiece whole = piece instanceof KingdomPiece city ? Atlas.whole(level, city, false) : null;
                if (whole != null) {
                    add(whole);
                } else if (piece instanceof KingdomPiece) {
                    ready = false; // en un momento se sabe
                }
            }
            if (!ready) {
                pending.add(key);
            }
        }
        if (level.getGameTime() % 40 == 0) {
            // a los barrios se llega sin cargar el chunk donde empieza la ciudad
            level.players().forEach(p -> Atlas.near(level, p.getBlockX(), p.getBlockZ(), NEAR, false).forEach(this::add));
        }
        if (level.getGameTime() % 100 == 0) {
            claimed.values().removeIf(until -> until < level.getGameTime());
            opened.values().removeIf(until -> until < level.getGameTime());
            news.keySet().removeIf((long pos) -> !broken.contains(pos));
            for (long plank : scaffold.keySet().toLongArray()) {
                BlockPos pos = BlockPos.of(plank);
                if (scaffold.get(plank) < level.getGameTime() && level.isLoaded(pos) && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.above())).isEmpty()) {
                    dismantle(level, pos);
                }
            }
            if (broken.removeIf((long pos) -> isWhole(BlockPos.of(pos)))) {
                setDirty();
            }
        }
        for (City city : cities) {
            if (city.building != null && city.building.isDone()) {
                city.plan = city.building.isCompletedExceptionally() ? null : city.building.join();
                city.whole[0] = city.plan == null ? city.whole[0] : city.plan;
                city.building = null;
                city.unsure.forEach((pos, old) -> damage(city, pos, old));
                city.unsure.clear();
            }
            if (level.getGameTime() % 40 == 0) {
                if (level.players().stream().anyMatch(p -> city.piece.isWithin(p.blockPosition(), NEAR))) {
                    city.open(level);
                    renew(city);
                    relieve(city);
                } else {
                    city.plan = null;
                    city.routes = null;
                }
            }
        }
    }

    /** En las puertas de la muralla siempre hay guardias: al que falta un rato lo reemplazan, cuando no hay nadie mirando de cerca. */
    private void relieve(City city) {
        if (city.plan == null) {
            return;
        }
        long now = level.getGameTime();
        for (BlockPos post : KingdomPiece.gates(city.plan, city.piece.center())) {
            long key = post.asLong();
            if (!level.isPositionEntityTicking(post) || !city.owns(post)) {
                missing.remove(key);
            } else if (!level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(post).inflate(SEARCH), n -> n.isAlive() && n.job() == Blueprint.Job.WATCH && post.equals(n.getRestrictCenter())).isEmpty()) {
                missing.remove(key);
                if (posted.add(key)) {
                    setDirty();
                }
            } else if (!missing.containsKey(key)) {
                missing.put(key, now);
            } else if (now - missing.get(key) > (posted.contains(key) ? RELIEF : FIRST)
                    && !level.hasNearbyAlivePlayer(post.getX(), post.getY(), post.getZ(), posted.contains(key) ? 24.0 : 6.0)) {
                city.piece.relieve(level, post);
                missing.remove(key);
            }
        }
    }

    /** Pone como va en el plano de hoy lo que se corrigio despues de hecha la ciudad: una sola vez cada parte, a medida que se carga. */
    private void renew(City city) {
        if (city.plan == null) {
            return;
        }
        for (int[] box : city.plan.bp().redone) {
            BlockPos from = city.piece.center().offset(box[0], box[1], box[2]);
            BlockPos to = city.piece.center().offset(box[3], box[4], box[5]);
            ChunkPos.rangeClosed(new ChunkPos(from), new ChunkPos(to)).filter(chunk -> level.hasChunk(chunk.x, chunk.z) && level.areEntitiesLoaded(chunk.toLong()) && renewed.add(from.asLong() * 31 + chunk.toLong())).forEach(chunk -> {
                BlockPos.betweenClosed(Math.max(from.getX(), chunk.getMinBlockX()), from.getY(), Math.max(from.getZ(), chunk.getMinBlockZ()),
                        Math.min(to.getX(), chunk.getMaxBlockX()), to.getY(), Math.min(to.getZ(), chunk.getMaxBlockZ())).forEach(pos -> city.piece.redo(level, city.plan, pos));
                city.piece.stands(level, city.plan, new BoundingBox(Math.max(from.getX(), chunk.getMinBlockX()), from.getY(), Math.max(from.getZ(), chunk.getMinBlockZ()),
                        Math.min(to.getX(), chunk.getMaxBlockX()), to.getY(), Math.min(to.getZ(), chunk.getMaxBlockZ())), level.random);
                setDirty();
            });
        }
        // de antes: estandartes de pie, uno cada pocos pasos en todas las salas (los que tienen dibujo los puso un jugador), y soportes de armadura en casi todas
        Set<BlockPos> stands = new HashSet<>();
        city.plan.bp().stands.forEach(s -> stands.add(city.piece.center().offset(s.x(), s.y(), s.z())));
        int reach = Cities.RADIUS[city.piece.size()];
        ChunkPos.rangeClosed(new ChunkPos(city.piece.center().offset(-reach, 0, -reach)), new ChunkPos(city.piece.center().offset(reach, 0, reach)))
                .filter(chunk -> level.hasChunk(chunk.x, chunk.z) && level.areEntitiesLoaded(chunk.toLong()) && renewed.add(city.piece.center().asLong() * 31 + chunk.toLong())).forEach(chunk -> {
                    for (BlockEntity one : List.copyOf(level.getChunk(chunk.x, chunk.z).getBlockEntities().values())) {
                        if (one instanceof BannerBlockEntity && one.getBlockState().getBlock() instanceof BannerBlock && !one.saveWithoutMetadata().contains("Patterns")
                                && city.owns(one.getBlockPos())) {
                            city.piece.redo(level, city.plan, one.getBlockPos());
                        }
                    }
                    AABB column = new AABB(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX() + 1, level.getMaxBuildHeight(), chunk.getMaxBlockZ() + 1);
                    level.getEntitiesOfClass(ArmorStand.class, column, s -> Stands.isLocked(s) && city.owns(s.blockPosition()) && !stands.contains(s.blockPosition())).forEach(Entity::discard);
                    setDirty();
                });
        for (BlockPos pos : HeavyCrossbowBlockEntity.near(level, city.piece.center(), city.piece.radius())) {
            // las de antes de que el material dependiera del reino y de la distancia
            BlockState wanted = city.owns(pos) ? city.piece.wanted(level, city.plan, pos) : null;
            if (wanted != null && wanted.getBlock() instanceof HeavyCrossbowBlock && !level.getBlockState(pos).is(wanted.getBlock())) {
                level.setBlockAndUpdate(pos, wanted);
            }
        }
    }

    private void add(KingdomPiece city) {
        if (known.add(city.hub())) {
            KingdomPiece.Plan[] whole = new KingdomPiece.Plan[1];
            for (int part = 0; part <= 4; part++) {
                if (city.has(part)) {
                    cities.add(new City(part == 0 ? city : city.part(part), whole));
                }
            }
        }
    }

    /** Alguien ya lo dejo como iba, o el plano de hoy no pide nada ahi. */
    private boolean isWhole(BlockPos pos) {
        City city = level.isLoaded(pos) ? at(pos) : null;
        if (city == null || city.plan == null) {
            return false;
        }
        BlockState wanted = city.piece.wanted(level, city.plan, pos);
        return wanted == null || wanted.isAir() || wanted.getBlock() == level.getBlockState(pos).getBlock();
    }

    /** A menos de margin bloques del borde de una ciudad ya cargada. */
    public static boolean isNear(ServerLevel level, BlockPos pos, int margin) {
        Repairs repairs = LEVELS.get(level);
        for (City city : repairs == null ? List.<City>of() : repairs.cities) {
            if (city.piece.covers(pos, margin)) {
                KingdomPiece.Plan plan = city.whole[0];
                BlockPos hub = city.piece.hub();
                int x = pos.getX() - hub.getX();
                int z = pos.getZ() - hub.getZ();
                if (plan == null || margin > Town.EDGE || (plan.town() != null ? plan.town().edge(x, z) : plan.edge(x, z)) <= margin) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Le rompieron algo a la ciudad cerca de ahi y todavia no se repuso. */
    public static boolean isDamaged(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        int near = 0;
        for (LongIterator it = repairs == null ? null : repairs.broken.iterator(); it != null && it.hasNext() && near < 8; ) {
            long at = it.nextLong();
            near += Math.abs(BlockPos.getX(at) - pos.getX()) < 40 && Math.abs(BlockPos.getZ(at) - pos.getZ()) < 40 ? 1 : 0;
        }
        return near >= 8;
    }

    /** Hasta cuantas celdas mas adelante se arma el camino de una vez. */
    private static final int AHEAD = 22;

    /**
     * El camino de from hacia target por el mapa de la ciudad; null si alguno de los dos esta afuera, no se llega caminando o algo que no es de la
     * ciudad tapa los primeros pasos: ahi conviene buscar mirando los bloques.
     */
    @Nullable
    public static Path route(ServerLevel level, Entity target, BlockPos from) {
        return route(level, target.getUUID(), target.blockPosition(), from);
    }

    /** who: de quien es el mapa de pasos hacia ese lugar; se guarda mientras lo siga pidiendo. */
    @Nullable
    public static Path route(ServerLevel level, UUID who, BlockPos to, BlockPos from) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(from);
        City there = city == null ? null : repairs.at(to);
        if (there == null || city.plan == null || city.routes == null || !city.isSame(there)) {
            return null;
        }
        Routes.Beyond beyond = there == city ? null : city.plan::beyond;
        BlockPos center = city.piece.center();
        BlockPos at = to.subtract(center);
        BlockPos own = from.subtract(center);
        List<int[]> steps = city.routes.toward(who, new int[] {at.getX(), at.getY(), at.getZ()}, new int[] {own.getX(), own.getY(), own.getZ()},
                AHEAD, level.getGameTime(), beyond, there.piece.part());
        if (steps == null) {
            return null;
        }
        city.routes.smooth(steps);
        List<Node> nodes = new ArrayList<>();
        int last = 0;
        for (int i = 0; i < steps.size(); i++) {
            int[] step = steps.get(i);
            if (i < 8 && !repairs.isClear(city, center.offset(step[0], step[1], step[2]))) {
                return null;
            }
            // se saltea los pasos del medio de un tramo derecho: si no, caminaria en escalerita
            if (i > 0 && i < steps.size() - 1 && city.routes.isStraight(steps.get(last), steps.get(i + 1)) && i + 1 - last < 12) {
                continue;
            }
            last = i;
            Node node = new Node(center.getX() + step[0], center.getY() + step[1], center.getZ() + step[2]);
            node.type = BlockPathTypes.WALKABLE;
            nodes.add(node);
        }
        return new Path(nodes, to, true);
    }

    /** Ahi se pasa: los pies y la cabeza libres o como los dejo el reino, y el piso en su lugar. */
    private boolean isClear(City city, BlockPos feet) {
        for (int dy = -1; dy <= 1; dy++) {
            BlockPos pos = feet.above(dy);
            BlockState state = level.getBlockState(pos);
            boolean solid = !state.getCollisionShape(level, pos).isEmpty();
            if (solid != dy < 0) {
                BlockState wanted = city.piece.wanted(level, city.plan, pos);
                if (wanted == null ? dy >= 0 : wanted.getBlock() != state.getBlock()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** De cada lugar con nombre de la ciudad que hay ahi, el mas cercano. Vacio fuera de una ciudad o si su plano todavia no esta listo. */
    public static Map<String, BlockPos> places(ServerLevel level, BlockPos pos) {
        Map<String, BlockPos> out = new LinkedHashMap<>();
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(pos);
        if (city == null || city.plan == null) {
            return out;
        }
        out.put("plaza", city.piece.hub().above());
        for (City part : repairs.cities) {
            BlockPos center = part.piece.center();
            if (part.plan != null && part.isSame(city)) {
                part.plan.bp().places.forEach((name, all) -> all.stream().map(p -> center.offset(p[0], p[1], p[2]))
                        .forEach(p -> out.merge(name, p, (a, b) -> a.distSqr(pos) <= b.distSqr(pos) ? a : b)));
            }
        }
        return out;
    }

    /** La cama libre mas cercana a ese lugar en su ciudad, a menos de reach bloques, o null. cot: un catre de la sala de curaciones. */
    @Nullable
    public static BlockPos bed(ServerLevel level, BlockPos from, double reach, boolean cot, Predicate<BlockPos> fits) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(from);
        List<BlockPos> all = new ArrayList<>();
        for (City part : city == null ? List.<City>of() : repairs.cities) {
            if (part.plan != null && part.isSame(city)) {
                BlockPos center = part.piece.center();
                (cot ? part.plan.bp().cots : part.plan.bp().beds).stream().map(b -> center.offset(b[0], b[1], b[2])).filter(b -> b.distSqr(from) < reach * reach && fits.test(b)).forEach(all::add);
            }
        }
        all.sort(Comparator.comparingDouble(b -> b.distSqr(from)));
        for (BlockPos bed : all) {
            FactionNpcEntity owner = repairs.sleepers.get(bed);
            if (owner != null && owner.isAlive() && bed.equals(owner.bed()) || !level.isLoaded(bed)) {
                continue;
            }
            BlockState state = level.getBlockState(bed);
            if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD && !state.getValue(BedBlock.OCCUPIED)) {
                return bed;
            }
        }
        return null;
    }

    /** Esa cama es de ese mientras diga que es la suya (FactionNpcEntity.bed). */
    public static void reserve(ServerLevel level, BlockPos bed, FactionNpcEntity npc) {
        Repairs repairs = LEVELS.get(level);
        if (repairs != null) {
            repairs.sleepers.put(bed, npc);
        }
    }

    @Nullable
    private City at(BlockPos pos) {
        for (City city : cities) {
            if (city.owns(pos)) {
                return city;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ lo que se rompe

    /** Cambio un bloque del mundo (ver KingdomBlocksMixin). Se llama por cada cambio: tiene que salir rapido. */
    public static void changed(Level world, BlockPos pos, BlockState old, BlockState now) {
        if (old.isAir() || !isGone(now) || !(world instanceof ServerLevel server) || !server.getServer().isSameThread()) {
            return;
        }
        Repairs repairs = LEVELS.get(world);
        City city = repairs == null ? null : repairs.at(pos);
        if (city == null) {
            return;
        }
        if (city.plan == null) {
            city.open(repairs.level);
            city.unsure.putIfAbsent(pos.immutable(), old);
        } else {
            repairs.damage(city, pos, old);
        }
    }

    /** Vacio, tapado por agua o fuego, o quemado por un dragon. */
    private static boolean isGone(BlockState now) {
        return now.isAir() || now.getBlock() instanceof LiquidBlock || now.getBlock() instanceof BaseFireBlock
                || BuiltInRegistries.BLOCK.getKey(now.getBlock()).getNamespace().equals("iceandfire");
    }

    private void damage(City city, BlockPos pos, BlockState old) {
        BlockState wanted = city.piece.wanted(level, city.plan, pos);
        if (wanted == null || wanted.isAir()) {
            return;
        }
        if (city.piece.isEarth(city.plan, pos)) {
            if (!old.is(BlockTags.DIRT) && !old.is(BlockTags.SAND) && !old.is(BlockTags.TERRACOTTA) && !old.is(BlockTags.NYLIUM)
                    && !old.is(BlockTags.BASE_STONE_OVERWORLD) && !old.is(BlockTags.BASE_STONE_NETHER) && old.getBlock() != wanted.getBlock()) {
                return;
            }
            earth.put(pos.asLong(), old);
        } else if (old.getBlock() != wanted.getBlock() || old.is(BlockTags.ICE) || old.is(Blocks.SNOW) || old.getBlock() instanceof CropBlock || old.getBlock() instanceof BaseFireBlock) {
            return; // el hielo y la nieve se derriten solos, y un cultivo repuesto maduro seria comida gratis
        }
        broken.add(pos.asLong());
        news.put(pos.asLong(), level.getGameTime() + HEARD);
        setDirty();
    }

    /** Una ciudad vista de lejos. edge: cuanto falta desde el lugar por el que se pregunto hasta el borde; negativo del lado de afuera. */
    public record Place(Kingdom kingdom, BlockPos center, int size, int radius, double edge) {
    }

    /** Un lugar respecto de la muralla. depth: cuanto mas adentro; gate: a cuanto queda la puerta mas cercana; up: altura sobre la calle; open: de ese lado no hay muralla. */
    public record Wall(double depth, double gate, int up, boolean open) {
    }

    /** Las salidas de la ciudad que hay ahi, adonde se paran los guardias de la puerta; vacio si no tiene muralla o su plano no esta listo. */
    public static List<BlockPos> gates(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(pos);
        return city == null ? List.of() : repairs.cities.stream().filter(c -> c.plan != null && c.isSame(city)).flatMap(c -> KingdomPiece.gates(c.plan, c.piece.center()).stream()).toList();
    }

    /** null si no hay muralla o todavia no esta su mapa. */
    @Nullable
    public static Wall wall(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        for (City city : repairs == null ? List.<City>of() : repairs.cities) {
            Blueprint bp = city.plan == null || city.piece.part() != 0 ? null : city.plan.bp();
            if (bp == null || bp.wall == 0 || !city.piece.covers(pos, 8)) {
                continue;
            }
            int x = pos.getX() - city.piece.center().getX();
            int z = pos.getZ() - city.piece.center().getZ();
            int[] gate = bp.gates.stream().min(Comparator.comparingDouble(g -> Math.hypot(x - g[0], z - g[1]))).orElseThrow();
            return new Wall(bp.wall - bp.far(x, z), Math.hypot(x - gate[0], z - gate[1]), pos.getY() - city.piece.center().getY(), gate[2] == 0);
        }
        return null;
    }

    /** La ciudad en la que esta ese lugar, o null. */
    @Nullable
    public static Place place(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(pos);
        if (city == null) {
            return null;
        }
        int x = pos.getX() - city.piece.center().getX();
        int z = pos.getZ() - city.piece.center().getZ();
        double edge = city.plan == null ? city.piece.radius() - Math.sqrt(city.piece.hub().distToCenterSqr(pos.getX(), city.piece.hub().getY(), pos.getZ()))
                : city.plan.isCity(x, z) ? city.plan.depth(x, z) : -city.plan.edge(x, z);
        return new Place(city.piece.kingdom(), city.piece.hub(), city.piece.size(), city.piece.radius(), edge);
    }

    /** Adentro de un templo de la ciudad. */
    public static boolean isTemple(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(pos);
        BlockPos in = city == null || city.plan == null ? null : pos.subtract(city.piece.center());
        return in != null && city.plan.isTemple(in) && !level.canSeeSky(pos);
    }

    /** El reino que puso el bloque que hay ahi, o null si no es de ninguno. */
    @Nullable
    public static Kingdom owner(ServerLevel level, BlockPos pos) {
        Place place = isOwn(level, pos) ? place(level, pos) : null;
        return place == null ? null : place.kingdom();
    }

    /** El bloque que hay ahi es el que puso el reino. */
    public static boolean isOwn(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        City city = repairs == null ? null : repairs.at(pos);
        BlockState wanted = city == null || city.plan == null ? null : city.piece.wanted(level, city.plan, pos);
        return wanted != null && wanted.getBlock() == level.getBlockState(pos).getBlock();
    }

    /** Ya se repuso antes y sigue siendo el del reino. */
    private boolean isWorthless(BlockPos pos, BlockState state) {
        City city = rebuilt.contains(pos.asLong()) ? at(pos) : null;
        BlockState wanted = city == null || city.plan == null ? null : city.piece.wanted(level, city.plan, pos);
        return wanted != null && wanted.getBlock() == state.getBlock();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        Repairs repairs = event.getPlayer().isCreative() ? null : LEVELS.get(event.getLevel());
        if (repairs != null && repairs.isWorthless(event.getPos(), event.getState())) {
            event.setCanceled(true);
            repairs.level.destroyBlock(event.getPos(), false, event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Repairs repairs = LEVELS.get(event.getLevel());
        if (repairs != null && !repairs.rebuilt.isEmpty()) {
            event.getAffectedBlocks().removeIf(pos -> repairs.isWorthless(pos, repairs.level.getBlockState(pos))
                    && repairs.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
        }
    }

    // ------------------------------------------------------------------ los que reparan

    /** Hay algo roto sin nadie que lo reponga, y lugar para uno mas trabajando. */
    public static boolean hasWork(FactionNpcEntity npc) {
        Repairs repairs = LEVELS.get(npc.level());
        return repairs != null && repairs.broken.size() > repairs.claimed.size() + repairs.opened.size() && repairs.claimed.size() < WORKERS;
    }

    /**
     * El bloque roto que le conviene reponer a ese, de abajo hacia arriba, o null. Queda reservado hasta que lo ponga o lo suelte.
     * arm: reach se mide desde los ojos, y no cuenta lo que tarda en enterarse: lo tiene enfrente. tall: hasta cuanto mas arriba o mas abajo.
     */
    @Nullable
    public static BlockPos claim(FactionNpcEntity npc, double reach, double tall, boolean arm) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs == null || !hasWork(npc)) {
            return null;
        }
        long now = npc.level().getGameTime();
        long best = 0;
        double least = Double.MAX_VALUE;
        for (LongIterator it = repairs.broken.iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            double dx = BlockPos.getX(pos) + 0.5 - npc.getX();
            double dy = arm ? BlockPos.getY(pos) + 0.5 - npc.getEyeY() : 0.0;
            double dz = BlockPos.getZ(pos) + 0.5 - npc.getZ();
            double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double cost = far + BlockPos.getY(pos) * 3.0;
            if (cost < least && far < reach && (arm || tall < SEARCH || !isCrowded(repairs, pos)) && Math.abs(BlockPos.getY(pos) - npc.getY()) < tall && (arm || now >= repairs.news.get(pos) - (far < SIGHT ? HEARD - SEEN : 0)) && !repairs.claimed.containsKey(pos) && !repairs.opened.containsKey(pos)
                    && repairs.canFix(BlockPos.of(pos)) && !Fights.isNear(npc.level(), BlockPos.of(pos))) {
                best = pos;
                least = cost;
            }
        }
        if (least == Double.MAX_VALUE) {
            return null;
        }
        repairs.claimed.put(best, now + 800);
        return BlockPos.of(best);
    }

    /** Se esta peleando ahi, o recien termino: no es momento de reparar. */
    public static boolean isEmbattled(FactionNpcEntity npc, BlockPos pos) {
        return Fights.isNear(npc.level(), pos);
    }

    public static void release(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs != null) {
            repairs.claimed.remove(pos.asLong());
            repairs.opened.remove(pos.asLong());
        }
    }

    /** No pudo llegar: nadie lo intenta de nuevo por un rato. A la segunda vez lo repone igual, desde donde esta: puede haber quedado encerrado en la roca. */
    public static void giveUp(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs != null && !repairs.failed.add(pos.asLong())) {
            fix(npc, pos);
        } else if (repairs != null) {
            repairs.claimed.remove(pos.asLong());
            repairs.news.put(pos.asLong(), npc.level().getGameTime() + LATER + HEARD - SEEN); // LATER para el que esta cerca
        }
    }

    /** Lo puede sacar un constructor para pasar: es de la ciudad y no guarda nada. */
    public static boolean canOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0.0F && isOwn(level, pos);
    }

    /** Saca un bloque de la ciudad para pasar; queda anotado como roto y reservado para el que lo saco. */
    public static boolean open(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs == null || !canOpen(repairs.level, pos) || !repairs.level.destroyBlock(pos, false, npc)) {
            return false;
        }
        repairs.opened.put(pos.asLong(), npc.level().getGameTime() + 6000);
        return true;
    }

    /** Un tablon para subir. */
    public static boolean scaffold(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = npc.level() instanceof ServerLevel level ? of(level) : null;
        if (repairs == null || !repairs.level.getBlockState(pos).canBeReplaced()) {
            return false;
        }
        repairs.scaffold.put(pos.asLong(), npc.level().getGameTime() + SCAFFOLD);
        repairs.setDirty();
        repairs.level.playSound(null, pos, SoundType.WOOD.getPlaceSound(), SoundSource.BLOCKS, 0.9F, 0.8F);
        return repairs.level.setBlockAndUpdate(pos, PLANK.defaultBlockState());
    }

    static boolean isCrowded(Repairs repairs, long pos) {
        int near = 0;
        for (LongIterator it = repairs.claimed.keySet().iterator(); it.hasNext(); ) {
            long other = it.nextLong();
            near += Math.abs(BlockPos.getX(other) - BlockPos.getX(pos)) + Math.abs(BlockPos.getY(other) - BlockPos.getY(pos)) + Math.abs(BlockPos.getZ(other) - BlockPos.getZ(pos)) < 12 ? 1 : 0;
        }
        return near >= TEAM;
    }

    public static boolean isScaffold(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        return repairs != null && repairs.scaffold.containsKey(pos.asLong()) && level.getBlockState(pos).is(PLANK);
    }

    public static void dismantle(ServerLevel level, BlockPos pos) {
        Repairs repairs = LEVELS.get(level);
        if (repairs != null && repairs.scaffold.containsKey(pos.asLong())) {
            repairs.scaffold.remove(pos.asLong());
            repairs.setDirty();
            if (level.getBlockState(pos).is(PLANK)) {
                level.destroyBlock(pos, false);
                City city = repairs.at(pos);
                BlockState wanted = city == null || city.plan == null ? null : city.piece.wanted(level, city.plan, pos);
                if (wanted != null && wanted.getBlock() instanceof LiquidBlock) {
                    level.setBlockAndUpdate(pos, wanted); // cruzo un foso: el agua que tapo el tablon no vuelve sola
                }
            }
        }
    }

    /** Un lugar de ese constructor sigue siendo suyo: hay obras que llevan mas de lo que dura la reserva. */
    public static void keep(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs != null) {
            repairs.claimed.put(pos.asLong(), npc.level().getGameTime() + 800);
        }
    }

    /** Donde guarda la ciudad los materiales: el deposito mas cercano, o el centro si no tiene ninguno. */
    @Nullable
    public static BlockPos depot(ServerLevel level, BlockPos pos) {
        Map<String, BlockPos> places = places(level, pos);
        return places.getOrDefault("deposito", places.get("plaza"));
    }

    /** Hay lugar: nadie parado ahi ni un bloque que haya puesto un jugador. */
    private boolean canFix(BlockPos pos) {
        City city = level.isLoaded(pos) ? at(pos) : null;
        if (city == null || city.plan == null) {
            return false;
        }
        BlockState now = level.getBlockState(pos);
        BlockState wanted = city.piece.wanted(level, city.plan, pos);
        return wanted != null && (isGone(now) || now.canBeReplaced()) && level.isUnobstructed(wanted, pos, CollisionContext.empty());
    }

    /** Como no se avisa a los vecinos, los muros, cercas, rejas y escaleras de ese lugar y de alrededor se vuelven a unir a mano. */
    private static void connect(ServerLevel level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(at);
            if (at.distManhattan(pos) <= 1 && (state.getBlock() instanceof WallBlock || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof StairBlock)) {
                level.setBlock(at.immutable(), Block.updateFromNeighbourShapes(state, level, at.immutable()), KingdomPiece.FLAGS);
            }
        }
    }

    public static void fix(FactionNpcEntity npc, BlockPos pos) {
        Repairs repairs = LEVELS.get(npc.level());
        if (repairs == null) {
            return;
        }
        release(npc, pos);
        if (!repairs.canFix(pos)) {
            return;
        }
        City city = repairs.at(pos);
        BlockState state = repairs.earth.remove(pos.asLong());
        state = state == null ? city.piece.wanted(repairs.level, city.plan, pos) : state;
        // sin avisar a los vecinos, como al generarse: una antorcha repuesta antes que su pared no se cae
        repairs.level.setBlock(pos, state, KingdomPiece.FLAGS);
        connect(repairs.level, pos);
        if (repairs.level.getBlockEntity(pos) instanceof PrivateChestBlockEntity chest) {
            chest.setKingdom(npc.getKingdom().id()); // vuelve vacio
        }
        repairs.level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.9F, 0.8F);
        repairs.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 0.0);
        repairs.broken.remove(pos.asLong());
        repairs.failed.remove(pos.asLong());
        repairs.rebuilt.add(pos.asLong());
        repairs.setDirty();
    }
}
