// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Las reglas del Cielo: lo perfecto no se toca (Pater castiga con un rayo a quien rompe o pone un bloque adentro de la muralla), los guardianes
 * aparecen segun la zona, y Pater solo despierta cuando suenan las cuatro campanas de sus templos.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class HeavenEvents {
    private static final String STRIKE_KEY = "pa_heaven_strike";
    private static final int ALL_BELLS = 0b1111;
    /** Pater no se aleja mas que esto de su trono: no se lo puede sacar del palacio y dejarlo perdido. */
    private static final double LEASH = 500.0;
    // Mobs de HolyHell (viene en el modpack); sin ese mod el Cielo queda vacio de guardianes.
    private static final List<String> RUINS_MOBS = List.of("holyhell:heretic", "holyhell:heretic", "holyhell:kamikaze", "holyhell:kamikaze", "holyhell:revenant");
    private static final List<String> GUARDIANS = List.of("holyhell:angel", "holyhell:angel", "holyhell:cherub", "holyhell:holy_spirit");

    private static final List<String> WILDLIFE = List.of("aether:sheepuff", "aether:phyg", "aether:flying_cow", "aether:aerbunny", "aether:moa");

    private HeavenEvents() {
    }

    /** Que campanas ya sonaron (un bit por eje). Con las cuatro, Pater esta despierto hasta que lo maten. */
    static final class Bells extends SavedData {
        private int rung;
        /** Pater ya aparecio: no se lo vuelve a crear aunque ahora este en un chunk sin cargar. */
        private boolean summoned;

        static Bells get(ServerLevel heaven) {
            return heaven.getDataStorage().computeIfAbsent(Bells::load, Bells::new, "tcorigenes_heaven_bells");
        }

        private static Bells load(CompoundTag tag) {
            Bells bells = new Bells();
            bells.rung = tag.getInt("rung");
            bells.summoned = tag.getBoolean("summoned");
            return bells;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putInt("rung", rung);
            tag.putBoolean("summoned", summoned);
            return tag;
        }

        private void set(int bells, boolean pater) {
            rung = bells;
            summoned = pater;
            setDirty();
        }
    }

    private static boolean isHeaven(Level level) {
        return level.dimension() == DimensionTravelCommand.HEAVEN;
    }

    // ------------------------------------------------------------------ lo perfecto no se toca

    private static boolean forbidden(LevelAccessor accessor, BlockPos pos, Player player) {
        if (!(accessor instanceof Level level) || !isHeaven(level) || !HeavenShape.isPerfect(pos.getX(), pos.getZ()) || player != null && player.isCreative()) {
            return false;
        }
        if (player instanceof ServerPlayer guilty && level instanceof ServerLevel server) {
            guilty.displayClientMessage(Component.translatable("tcorigenes.heaven.untouchable"), true);
            CompoundTag data = guilty.getPersistentData();
            if (server.getGameTime() - data.getLong(STRIKE_KEY) > 20) {
                data.putLong(STRIKE_KEY, server.getGameTime());
                HeavenGate.strike(server, guilty.blockPosition(), false);
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (forbidden(event.getLevel(), event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (forbidden(event.getLevel(), event.getPos(), event.getEntity() instanceof Player player ? player : null)) {
            event.setCanceled(true);
        }
    }

    /** Azada, pala y hacha (labrar, hacer camino, pelar troncos). */
    @SubscribeEvent
    public static void onTool(BlockEvent.BlockToolModificationEvent event) {
        if (!event.isSimulated() && forbidden(event.getLevel(), event.getPos(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (event.getTarget() != null && event.getTarget().getType() == HitResult.Type.BLOCK
                && forbidden(event.getLevel(), BlockPos.containing(event.getTarget().getLocation()), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (isHeaven(event.getLevel())) {
            event.getAffectedBlocks().removeIf(pos -> HeavenShape.isPerfect(pos.getX(), pos.getZ()));
        }
    }

    /** El trigo de los campos no se pisa. */
    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getLevel() instanceof Level level && isHeaven(level) && HeavenShape.isPerfect(event.getPos().getX(), event.getPos().getZ())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ las cuatro campanas

    @SubscribeEvent
    public static void onBell(PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getLevel() instanceof ServerLevel level) || !isHeaven(level)
                || pos.getY() != HeavenShape.BELL_Y || Math.abs(pos.getX()) + Math.abs(pos.getZ()) != HeavenShape.BELL_R
                || pos.getX() != 0 && pos.getZ() != 0 || !level.getBlockState(pos).is(Blocks.BELL)) {
            return;
        }
        int bit = pos.getX() > 0 ? 1 : pos.getX() < 0 ? 2 : pos.getZ() > 0 ? 4 : 8;
        Bells bells = Bells.get(level);
        if ((bells.rung & bit) != 0) {
            event.getEntity().displayClientMessage(Component.translatable(bells.rung == ALL_BELLS ? "tcorigenes.heaven.awake" : "tcorigenes.heaven.bell_again"), true);
            return;
        }
        bells.set(bells.rung | bit, false);
        int count = Integer.bitCount(bells.rung);
        announce(level, Component.translatable("tcorigenes.heaven.bell", count));
        for (int i = 0; i < 3 + count; i++) {
            spawnGuard(level, pos, 8, 20, GUARDIANS);
        }
        if (bells.rung == ALL_BELLS) {
            announce(level, Component.translatable("tcorigenes.heaven.pater_wakes"));
            for (ServerPlayer player : level.players()) {
                level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
        }
    }

    /** Sonaron las cuatro. */
    static boolean isAwake(ServerLevel level) {
        return Bells.get(level).rung == ALL_BELLS;
    }

    private static void announce(ServerLevel level, Component message) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(message);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().getType() == ModEntityTypes.GOD_PATER.get() && event.getEntity().level() instanceof ServerLevel level && isHeaven(level)) {
            Bells.get(level).set(0, false);
            announce(level, Component.translatable("tcorigenes.heaven.pater_falls"));
        }
    }

    // ------------------------------------------------------------------ guardianes

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || !isHeaven(level) || level.getGameTime() % 60 != 0) {
            return;
        }
        Bells bells = Bells.get(level);
        if (level.getDifficulty() == Difficulty.PEACEFUL) { // el juego borra a Pater en pacifico: al volver a otra dificultad tiene que reaparecer
            if (bells.summoned) {
                bells.set(bells.rung, false);
            }
            return;
        }
        boolean awake = bells.rung == ALL_BELLS;
        if (awake) {
            keepPater(level, bells);
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        int[] landing = HeavenIsles.landing();
        for (ServerPlayer player : level.players()) {
            HeavenShape.Zone zone = HeavenShape.zone(player.getBlockX(), player.getBlockZ());
            boolean safe = Math.hypot(player.getX() - landing[0], player.getZ() - landing[1]) < 50.0 || player.distanceToSqr(0.0, player.getY(), HeavenShape.ARRIVAL_Z) < 50 * 50 || zone == HeavenShape.Zone.THRONE && awake;
            if (player.isSpectator() || safe) {
                continue;
            }
            boolean perfect = HeavenShape.isPerfect(player.getBlockX(), player.getBlockZ());
            int around = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0), mob -> mob instanceof Enemy).size();
            if (Math.hypot(player.getX(), player.getZ()) > HeavenIsles.FROM) {
                wildlife(level, player);
            }
            if (around < (perfect ? 7 : 5)) {
                spawnGuard(level, player.blockPosition(), 22, 44, perfect ? GUARDIANS : RUINS_MOBS);
            }
        }
    }

    /** En las islas lejanas viven los animales del Aether, y entre isla e isla nadan las ballenas del cielo. */
    private static void wildlife(ServerLevel level, ServerPlayer player) {
        AABB sky = player.getBoundingBox().inflate(80.0);
        EntityType.byString("aether:aerwhale").filter(whale -> level.getEntities(whale, sky.inflate(40.0), found -> true).size() < 2).ifPresent(whale -> {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            BlockPos at = player.blockPosition().offset((int) (70 * Math.cos(angle)), 8 + level.getRandom().nextInt(16), (int) (70 * Math.sin(angle)));
            if (level.hasChunkAt(at) && level.noCollision(whale.getAABB(at.getX(), at.getY(), at.getZ()))) {
                whale.spawn(level, at, MobSpawnType.EVENT);
            }
        });
        if (level.getEntitiesOfClass(Animal.class, sky).size() < 8) {
            spawnGuard(level, player.blockPosition(), 18, 60, WILDLIFE);
        }
    }

    /** Aparece (una sola vez) cuando alguien llega al palacio, y vuelve al trono si se alejo de mas. */
    private static void keepPater(ServerLevel level, Bells bells) {
        BlockPos throne = new BlockPos(0, HeavenShape.SEAT_Y, 0);
        if (!bells.summoned) {
            boolean visited = level.players().stream().anyMatch(p -> !p.isSpectator() && Math.hypot(p.getX(), p.getZ()) < 200.0 && p.getY() > HeavenShape.PALACE - 4);
            if (visited && ModEntityTypes.GOD_PATER.get().spawn(level, throne, MobSpawnType.EVENT) != null) {
                bells.set(bells.rung, true);
                HeavenGate.strike(level, throne, true);
            }
            return;
        }
        List<GodBossEntity> found = level.getEntitiesOfClass(GodBossEntity.class, new AABB(throne).inflate(640.0, 260.0, 640.0), god -> "pater".equals(god.god()));
        for (GodBossEntity pater : found) {
            if (pater != found.get(0)) { // estaba en un chunk sin cargar mientras el mundo paso por pacifico
                pater.discard();
            } else if (Math.hypot(pater.getX(), pater.getZ()) > LEASH) {
                pater.setTarget(null);
                pater.moveTo(throne, pater.getYRot(), 0.0F);
            } else if (pater.getTarget() == null) { // en su palacio sabe donde esta cada uno, aunque no lo vea
                pater.setTarget(level.getNearestPlayer(pater.getX(), pater.getY(), pater.getZ(), 260.0, true));
            }
        }
    }

    private static void spawnGuard(ServerLevel level, BlockPos around, int min, int max, List<String> types) {
        EntityType<?> type = EntityType.byString(types.get(level.getRandom().nextInt(types.size()))).orElse(null);
        BlockPos at = type == null ? null : spot(level, around, min, max, type);
        if (at != null) {
            type.spawn(level, at, MobSpawnType.EVENT);
        }
    }

    /** Un lugar con piso a esa distancia, donde type entre parado; null si no se encontro. */
    public static BlockPos spot(ServerLevel level, BlockPos around, int min, int max, EntityType<?> type) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = min + random.nextDouble() * (max - min);
            BlockPos at = floor(level, around.getX() + (int) (Math.cos(angle) * distance), around.getY(), around.getZ() + (int) (Math.sin(angle) * distance), type);
            if (at != null) {
                return at;
            }
        }
        return null;
    }

    /** El primer piso con lugar cerca de esa altura: sirve igual adentro de un templo que en el pasto. */
    public static BlockPos floor(ServerLevel level, int x, int around, int z, EntityType<?> type) {
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos(x, around, z);
        if (!level.hasChunkAt(spot)) {
            return null;
        }
        for (int y = around + 8; y > around - 16; y--) {
            if (level.getBlockState(spot.set(x, y - 1, z)).isFaceSturdy(level, spot, Direction.UP) && level.noCollision(type.getAABB(x + 0.5, y, z + 0.5))) {
                return new BlockPos(x, y, z);
            }
        }
        return null;
    }
}
