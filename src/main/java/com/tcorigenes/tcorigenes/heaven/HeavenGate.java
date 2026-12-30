// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Como se sube al Cielo y como se vuelve.
 * Subir: Pater cerro el cielo despues de la Caida y solo escucha lo perfecto. Se ofrece la Memoria del Cielo en su altar, entre cuatro columnas de
 * cuarzo con oro encima; todo lo que haya alrededor tiene que ser simetrico (la misma simetria en ocho partes de sus jardines).
 * Volver: del Cielo no se sale, se cae. Quien salta al vacio (el pozo de la entrada, o cualquier borde) cae sobre el mundo como cayeron los dioses.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class HeavenGate {
    private static final String RETURN_KEY = "pa_heaven_return";
    private static final String FALLING_KEY = "pa_heaven_falling";
    private static final int FALL_Y = 100;
    private static final int RISE_TICKS = 70;
    private static final int REACH = 4;
    private static final Set<Block> QUARTZ = Set.of(Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_BRICKS, Blocks.SMOOTH_QUARTZ, Blocks.CHISELED_QUARTZ_BLOCK);
    /** Altares abiertos y el momento en que suben los que esten adentro. Si el servidor se apaga justo ahi, se vuelve a hacer la ofrenda. */
    private static final Map<BlockPos, Long> OPEN = new HashMap<>();

    private HeavenGate() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
    }

    // ------------------------------------------------------------------ subir

    /** Click con la Memoria del Cielo en el altar de Pater. La memoria no se gasta. */
    public static InteractionResult offer(ServerPlayer player, ServerLevel level, BlockPos altar) {
        if (level.dimension() != Level.OVERWORLD) {
            return refuse(player, Component.translatable("tcorigenes.heaven.wrong_world"));
        }
        if (!level.canSeeSky(altar.above())) {
            return refuse(player, Component.translatable("tcorigenes.heaven.no_sky"));
        }
        if (OPEN.containsKey(altar)) {
            return InteractionResult.CONSUME;
        }
        for (int x = -3; x <= 3; x += 6) {
            for (int z = -3; z <= 3; z += 6) {
                for (int y = 0; y <= 3; y++) {
                    Block block = level.getBlockState(altar.offset(x, y, z)).getBlock();
                    if (y < 3 ? !QUARTZ.contains(block) : block != Blocks.GOLD_BLOCK) {
                        mark(level, altar.offset(x, y, z));
                        return refuse(player, Component.translatable("tcorigenes.heaven.no_pillars"));
                    }
                }
            }
        }
        BlockPos flaw = flaw(level, altar);
        if (flaw != null) {
            mark(level, flaw);
            strike(level, flaw, true);
            return refuse(player, Component.translatable("tcorigenes.heaven.flaw", flaw.getX(), flaw.getY(), flaw.getZ()));
        }
        OPEN.put(altar.immutable(), level.getGameTime() + RISE_TICKS);
        level.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
        for (ServerPlayer inside : inside(level, altar)) {
            inside.addEffect(new MobEffectInstance(MobEffects.LEVITATION, RISE_TICKS, 4, false, false));
            inside.displayClientMessage(Component.translatable("tcorigenes.heaven.rise"), true);
        }
        return InteractionResult.CONSUME;
    }

    /** El primer bloque distinto de su reflejo alrededor del altar (sin contar el piso), o null si es perfecto. */
    private static BlockPos flaw(ServerLevel level, BlockPos altar) {
        for (int y = 0; y <= REACH; y++) {
            for (int x = 0; x <= REACH; x++) {
                for (int z = 0; z <= x; z++) {
                    Block block = level.getBlockState(altar.offset(x, y, z)).getBlock();
                    int[][] images = {{-x, z}, {x, -z}, {-x, -z}, {z, x}, {-z, x}, {z, -x}, {-z, -x}};
                    for (int[] image : images) {
                        if (level.getBlockState(altar.offset(image[0], y, image[1])).getBlock() != block) {
                            return altar.offset(image[0], y, image[1]);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static InteractionResult refuse(ServerPlayer player, Component message) {
        player.displayClientMessage(message, false);
        return InteractionResult.FAIL;
    }

    private static void mark(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.45, 0.45, 0.45, 0.0);
    }

    public static void strike(ServerLevel level, BlockPos pos, boolean onlyShow) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            bolt.setVisualOnly(onlyShow);
            level.addFreshEntity(bolt);
        }
    }

    public static List<ServerPlayer> inside(ServerLevel level, BlockPos altar) {
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(altar).inflate(3.0, 0.0, 3.0).expandTowards(0.0, 40.0, 0.0), p -> p.isAlive() && !p.isSpectator());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || OPEN.isEmpty() || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        OPEN.entrySet().removeIf(entry -> {
            BlockPos altar = entry.getKey();
            for (int i = 0; i < 24; i += 2) {
                level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.0 + i, altar.getZ() + 0.5, 2, 0.35, 0.9, 0.35, 0.02);
            }
            if (level.getGameTime() < entry.getValue()) {
                return false;
            }
            for (ServerPlayer player : inside(level, altar)) {
                player.removeEffect(MobEffects.LEVITATION);
                ascend(player);
            }
            return true;
        });
    }

    /** Lleva al jugador a la entrada del Cielo. Devuelve false si la dimension no existe en este mundo. */
    public static boolean ascend(ServerPlayer player) {
        ServerLevel heaven = player.server.getLevel(DimensionTravelCommand.HEAVEN);
        if (heaven == null) {
            return false;
        }
        remember(player);
        int[] at = HeavenIsles.landing();
        heaven.getChunk(at[0] >> 4, at[1] >> 4); // getHeight no carga el chunk
        double toPater = Math.toDegrees(Math.atan2(at[0], -at[1])); // mirando hacia el trono
        player.teleportTo(heaven, at[0] + 0.5, heaven.getHeight(Heightmap.Types.MOTION_BLOCKING, at[0], at[1]), at[1] + 0.5, (float) toPater, 0.0F);
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.fallDistance = 0.0F;
        heaven.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.0F, 0.6F);
        return true;
    }

    /** Lo que sobrevive a la muerte del jugador. */
    public static CompoundTag persisted(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    // ------------------------------------------------------------------ volver: la Caida

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (player.getY() < FALL_Y && player.level().dimension() == DimensionTravelCommand.HEAVEN && !player.isSpectator() && !player.getAbilities().flying) {
            fall(player);
        } else if (player.getPersistentData().getBoolean(FALLING_KEY)) {
            ServerLevel level = player.serverLevel();
            player.resetFallDistance(); // si el terreno de abajo no termino de cargar, el juego recien cobra la caida despues de aterrizar
            if (player.onGround()) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY(), player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.5F, 0.6F);
            }
            if (player.onGround() || player.isInWater() || player.isInLava() || player.isFallFlying() || player.getAbilities().flying || player.isPassenger()) {
                player.getPersistentData().remove(FALLING_KEY);
            } else {
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.6, 0.3, 0.02);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 2.0, player.getZ(), 3, 0.2, 0.8, 0.2, 0.02);
            }
        }
    }

    /** Desde donde se fue: ahi se vuelve. */
    public static void remember(ServerPlayer player) {
        if (player.level().dimension() == Level.OVERWORLD) {
            persisted(player).putLong(RETURN_KEY, player.blockPosition().asLong());
        }
    }

    public static BlockPos wayBack(ServerPlayer player) {
        CompoundTag saved = persisted(player);
        return saved.contains(RETURN_KEY) ? BlockPos.of(saved.getLong(RETURN_KEY))
                : player.getRespawnPosition() != null && player.getRespawnDimension() == Level.OVERWORLD ? player.getRespawnPosition() : player.server.overworld().getSharedSpawnPos();
    }

    /** Cae envuelto en fuego y no se lastima al llegar. */
    public static void plunge(ServerPlayer player, ServerLevel level, double x, double z) {
        player.getPersistentData().putBoolean(FALLING_KEY, true);
        player.teleportTo(level, x, level.getMaxBuildHeight(), z, player.getYRot(), player.getXRot());
    }

    private static void fall(ServerPlayer player) {
        ServerLevel world = player.server.overworld();
        BlockPos to = wayBack(player);
        Entity mount = player.getRootVehicle();
        if (mount != player) { // la montura espera abajo: el daño de caida de los caballos no pasa por LivingFallEvent y se moriria
            player.stopRiding();
            int ground = world.getMinBuildHeight();
            for (int x = 1; x <= 3; x++) {
                for (int z = -1; z <= 1; z++) {
                    world.getChunk(to.offset(x, 0, z)); // getHeight no carga el chunk
                    ground = Math.max(ground, world.getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX() + x, to.getZ() + z));
                }
            }
            mount.fallDistance = 0.0F;
            mount.teleportTo(world, to.getX() + 2.5, ground, to.getZ() + 0.5, Set.of(), mount.getYRot(), mount.getXRot());
        }
        plunge(player, world, to.getX() + 0.5, to.getZ() + 0.5);
        player.displayClientMessage(Component.translatable("tcorigenes.heaven.fall"), true);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(FALLING_KEY)) {
            event.setCanceled(true);
        }
    }
}
