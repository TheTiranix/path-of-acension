// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Que guardianes vencio cada jugador (uno por uno: el que llega despues tiene su propia pelea) y cuando aparecen. */
@EventBusSubscriber(modid = "tcorigenes")
public final class HellEvents {
    /** El puesto de un guardian. needs: los que hay que haber vencido para que aparezca. reach: hasta donde cuenta que se esta peleando con el. */
    public record Post(String name, int bit, int needs, Supplier<? extends EntityType<? extends Guardian>> type, Supplier<Item> prize, Vec3 at, float yaw, double reach) {
        boolean near(Player player) {
            return player.getY() > at.y - 25.0 && player.getY() < at.y + 70.0 && Math.hypot(player.getX() - at.x, player.getZ() - at.z) < reach;
        }
    }

    public static final Post CARONTE = new Post("caronte", 1, 0, ModEntityTypes.CARONTE, ModItems.BARCA_DE_CARONTE, new Vec3(0.0, HellShape.LAKE, HellShape.FERRY_Z), 90.0F, 95.0);
    public static final Post CERBERO = new Post("cerbero", 2, 1, ModEntityTypes.CERBERO, ModItems.COLMILLO_DE_CERBERO, new Vec3(HellShape.KENNEL_X, HellShape.LAKE + 2, HellShape.KENNEL_Z), 0.0F, 88.0);
    public static final Post MINOS = new Post("minos", 4, 3, ModEntityTypes.MINOS, ModItems.MAZO_DE_MINOS, new Vec3(HellShape.CITY_X, HellShape.CITY_Y, HellShape.CITY_Z), 90.0F, 58.0);
    public static final Post ALECTO = new Post("alecto", 8, 7, ModEntityTypes.ALECTO, ModItems.PLUMA_DE_ALECTO, new Vec3(HellShape.NEST_CX, HellShape.NEST_Y, HellShape.NEST_CZ), 0.0F, 60.0);
    public static final List<Post> POSTS = List.of(CARONTE, CERBERO, MINOS, ALECTO);
    private static final int ALL = 15, DEIROS = 16;
    private static final String BEATEN_KEY = "pa_hell_beaten", HERE_KEY = "pa_hell";
    /** Donde espera Deiros: la cuenca de la que se arranco. */
    private static final Vec3 SOCKET = new Vec3(0.0, 128.0, HellShape.SOCKET_Z);
    private static final ResourceKey<DamageType> ACID = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("alexscaves", "acid"));
    private static final Set<Block> EYE = Set.of(Blocks.ORANGE_CONCRETE, Blocks.SEA_LANTERN, Blocks.BLACK_CONCRETE, Blocks.SMOOTH_QUARTZ, Blocks.RED_CONCRETE);
    private static int empty;

    private HellEvents() {
    }

    private static int beaten(Player player) {
        return HeavenGate.persisted(player).getInt(BEATEN_KEY);
    }

    public static boolean beaten(Player player, Post guardian) {
        return (beaten(player) & guardian.bit) != 0;
    }

    private static void mark(Player player, int bits) {
        HeavenGate.persisted(player).putInt(BEATEN_KEY, beaten(player) | bits);
    }

    static void beat(ServerPlayer player, Post guardian) {
        if (!beaten(player, guardian)) {
            give(player, guardian);
            mark(player, guardian.bit);
        }
    }

    /** Su legendario. Si no tiene lugar queda en el suelo, y ese no desaparece. */
    static void give(ServerPlayer player, Post guardian) {
        ItemStack prize = new ItemStack(guardian.prize.get());
        if (player.getInventory().hasAnyMatching(stack -> stack.is(guardian.prize.get()))) {
            return;
        }
        if (!player.getInventory().add(prize)) {
            ItemEntity dropped = player.drop(prize, false);
            if (dropped != null) {
                dropped.setUnlimitedLifetime();
                dropped.setNoPickUpDelay();
            }
        }
        player.displayClientMessage(Component.translatable("tcorigenes.hell.prize", guardian.prize.get().getDescription()), true);
    }

    /** Para probar o para el que se perdio: lo deja en la puerta de un guardian, con todo lo que hace falta para llegar ahi. */
    public static boolean visit(ServerPlayer player, int stop) {
        ServerLevel hell = player.server.getLevel(DimensionTravelCommand.HELL);
        if (hell == null) {
            return false;
        }
        for (int i = 0; i < Math.min(stop, POSTS.size()); i++) {
            beat(player, POSTS.get(i));
        }
        double[] door = switch (stop) {
            case 0 -> new double[] {0.5, HellShape.LAKE + 4, HellShape.FERRY_Z + 72.5, 180.0};
            case 1 -> new double[] {HellShape.KENNEL_X, HellShape.LAKE + 2, HellShape.KENNEL_Z + 54.0, 180.0};
            case 2 -> new double[] {HellShape.CITY_X - 40.0, HellShape.CITY_Y, HellShape.CITY_Z, -90.0};
            case 3 -> new double[] {HellShape.NEST_CX, HellShape.NEST_Y, HellShape.NEST_CZ + 40.0, 180.0};
            default -> new double[] {30.5, HellShape.SKULL_Y, HellShape.SOCKET_Z + 34.0, 180.0};
        };
        HeavenGate.remember(player);
        player.stopRiding();
        player.teleportTo(hell, door[0], door[1], door[2], (float) door[3], 0.0F);
        player.resetFallDistance();
        return true;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != DimensionTravelCommand.HELL || level.getGameTime() % 20 != 0) {
            return;
        }
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        ServerPlayer worthy = null;
        boolean anyone = false;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            for (Post post : POSTS) {
                if (!peaceful && !beaten(player, post) && (beaten(player) & post.needs) == post.needs && post.near(player)) {
                    spawn(level, post);
                }
            }
            double far = Math.hypot(player.getX(), player.getZ() - HellShape.SOCKET_Z);
            if (far < 150.0) {
                closeEyes(level, beaten(player));
                anyone = true;
            }
            if (far < 70.0 && player.getY() > HellShape.SKULL_Y - 4 && player.getY() < 215.0 && (beaten(player) & ALL) == ALL && (beaten(player) & DEIROS) == 0) {
                worthy = player;
            }
        }
        deiros(level, peaceful ? null : worthy, anyone);
        if (level.getGameTime() % 40 == 0) {
            HellLife.tick(level);
        }
    }

    private static void spawn(ServerLevel level, Post post) {
        BlockPos at = BlockPos.containing(post.at);
        if (!level.isPositionEntityTicking(at) || !level.getEntities(post.type.get(), guardian -> true).isEmpty()) { // sin cargar, el juego no lo ve y se crearia otro cada segundo
            return;
        }
        Guardian guardian = post.type.get().create(level);
        if (guardian != null) {
            guardian.moveTo(post.at.x, post.at.y, post.at.z, post.yaw, 0.0F);
            guardian.facing = post.yaw;
            level.addFreshEntity(guardian);
        }
    }

    // ------------------------------------------------------------------ Deiros

    /** Los cuatro ojos que Deiros dejo en la frente de su cadaver (HellShape.eyes) se cierran de a uno, con cada guardian que cae. */
    private static void closeEyes(ServerLevel level, int beaten) {
        for (int i = 0; i < POSTS.size(); i++) {
            double[] at = HellShape.browEye(i);
            BlockPos column = BlockPos.containing(at[0], 0.0, at[1]);
            if ((beaten & 1 << i) == 0 || !level.isLoaded(column)) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
            if (!EYE.contains(level.getBlockState(top).getBlock())) { // ya esta cerrado
                continue;
            }
            for (BlockPos part : BlockPos.betweenClosed(top.offset(-11, -14, -11), top.offset(11, 8, 11))) {
                if (EYE.contains(level.getBlockState(part).getBlock())) {
                    level.setBlock(part, Blocks.NETHER_WART_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            level.playSound(null, top, SoundEvents.WARDEN_DEATH, SoundSource.HOSTILE, 8.0F, 0.6F);
        }
    }

    /** Aparece cuando entra alguien que vencio a los cuatro. Si todos se van o mueren, se vuelve a esconder. */
    private static void deiros(ServerLevel level, ServerPlayer worthy, boolean anyone) {
        List<? extends GodBossEntity> here = level.getEntities(ModEntityTypes.GOD_DEIROS.get(), god -> god.getPersistentData().getBoolean(HERE_KEY));
        if (!here.isEmpty()) {
            empty = anyone ? 0 : empty + 1;
            if (empty > 10) {
                here.forEach(GodBossEntity::discard);
                return;
            }
            for (GodBossEntity god : here) { // no sale de su craneo: se lo podria perder en medio del valle
                if (Math.hypot(god.getX(), god.getZ() - HellShape.SOCKET_Z) > 75.0) {
                    god.teleportTo(SOCKET.x, SOCKET.y, SOCKET.z);
                }
            }
            return;
        }
        if (worthy == null || !level.isPositionEntityTicking(BlockPos.containing(SOCKET))) {
            return;
        }
        GodBossEntity god = ModEntityTypes.GOD_DEIROS.get().create(level);
        if (god == null) {
            return;
        }
        empty = 0;
        god.getPersistentData().putBoolean(HERE_KEY, true);
        god.moveTo(SOCKET.x, SOCKET.y, SOCKET.z, 0.0F, 0.0F);
        level.addFreshEntity(god);
        god.setTarget(worthy);
        level.playSound(null, BlockPos.containing(SOCKET), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 8.0F, 0.4F);
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.translatable("tcorigenes.hell.deiros.wake"));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof GodBossEntity god) || !god.getPersistentData().getBoolean(HERE_KEY) || !(god.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (Math.hypot(player.getX(), player.getZ() - HellShape.SOCKET_Z) < 100.0 && (beaten(player) & ALL) == ALL) {
                mark(player, DEIROS);
            }
            player.sendSystemMessage(Component.translatable("tcorigenes.hell.deiros.death"));
        }
        for (BlockPos at : BlockPos.betweenClosed(-26, 114, HellShape.SEAL_FROM, 26, 166, HellShape.SEAL_TO)) { // se abre la garganta: por ahi se vuelve al vientre caminando
            if (Math.hypot(at.getX(), at.getY() - 140) < 21.0) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** En la barca de Caronte nadie se quema ni se corroe, salvo que se lo haga alguien. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity().getVehicle() instanceof BarcaEntity && event.getSource().getEntity() == null
                && (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(ACID))) {
            event.setCanceled(true);
        }
    }
}
