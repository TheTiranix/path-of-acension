// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.NeonPointPacket;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El neon cargado se mina con siete golpes en siete puntos que se encienden de a uno. Tardar demasiado apaga los que ya se dieron; un golpe en cualquier otro lado lo
 * desestabiliza: se oye subir la carga y explota la mena entera.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class NeonMining {
    public static final int POINTS = 7;
    /** A cuanto del centro del punto todavia cuenta, y cuanto se lo espera. */
    private static final double TARGET = 0.17;
    private static final int PATIENCE = 60, FUSE = 30, VEIN = 96;
    private static final float HURTS = 40.0F;
    private static final double BLAST = 3.5;
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "neon"));

    private static final class Work {
        final BlockPos pos;
        Vec3 point;
        Direction face;
        int done;
        long until;

        Work(BlockPos pos) {
            this.pos = pos;
        }
    }

    private record Fuse(ServerLevel level, BlockPos pos, long at) {
    }

    private static final Map<UUID, Work> WORKS = new HashMap<>();
    private static final List<Fuse> FUSES = new ArrayList<>();

    private NeonMining() {
    }

    /** Si ese jugador lo tiene que minar asi: en creativo se rompe de un golpe. */
    public static boolean applies(Player player, BlockState state) {
        return NeonBlock.isCharged(state) && !player.isCreative() && !player.isSpectator();
    }

    public static boolean hasPick(Player player, BlockState state) {
        return player.getMainHandItem().is(ItemTags.PICKAXES) && player.getMainHandItem().isCorrectToolForDrops(state);
    }

    /** El golpe comun no lo toca: los de verdad llegan por strike. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHit(PlayerInteractEvent.LeftClickBlock event) {
        if (applies(event.getEntity(), event.getLevel().getBlockState(event.getPos()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 2 != 0) {
            return;
        }
        Work work = WORKS.get(player.getUUID());
        BlockPos looking = null;
        if (player.pick(player.getBlockReach(), 1.0F, false) instanceof BlockHitResult hit) {
            BlockState state = player.level().getBlockState(hit.getBlockPos());
            looking = applies(player, state) && hasPick(player, state) ? hit.getBlockPos() : null;
        }
        long now = player.level().getGameTime();
        if (work != null && (!NeonBlock.isCharged(player.level().getBlockState(work.pos)) || looking == null && now > work.until || looking != null && !looking.equals(work.pos))) {
            stop(player, work);
            work = null;
        }
        if (work == null && looking != null && !isLit(player.serverLevel(), looking)) {
            work = new Work(looking.immutable());
            WORKS.put(player.getUUID(), work);
            next(player, work);
        } else if (work != null && now > work.until) { // tardo demasiado: se apagan los que ya habia dado
            if (work.done > 0) {
                player.level().playSound(null, work.pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.7F);
            }
            work.done = 0;
            next(player, work);
        }
    }

    private static void stop(ServerPlayer player, Work work) {
        WORKS.remove(player.getUUID());
        player.level().destroyBlockProgress(crack(player), work.pos, -1);
        Networking.sendToPlayer(player, NeonPointPacket.NONE);
    }

    private static int crack(ServerPlayer player) {
        return -1 - player.getId();
    }

    /** Enciende otro punto, en una cara que se vea desde donde esta. */
    private static void next(ServerPlayer player, Work work) {
        Vec3 eye = player.getEyePosition(), center = Vec3.atCenterOf(work.pos);
        List<Direction> faces = new ArrayList<>();
        for (Direction face : Direction.values()) {
            Vec3 out = Vec3.atLowerCornerOf(face.getNormal());
            BlockPos front = work.pos.relative(face);
            if (eye.subtract(center).dot(out) > 0.75 && !player.level().getBlockState(front).isSolidRender(player.level(), front)) {
                faces.add(face);
            }
        }
        if (faces.isEmpty()) {
            faces.add(Direction.orderedByNearest(player)[0].getOpposite());
        }
        Vec3 before = work.point;
        for (int attempt = 0; attempt < 8; attempt++) {
            work.face = faces.get(player.getRandom().nextInt(faces.size()));
            double a = (player.getRandom().nextDouble() - 0.5) * 0.72, b = (player.getRandom().nextDouble() - 0.5) * 0.72;
            Vec3 out = Vec3.atLowerCornerOf(work.face.getNormal());
            Vec3 side = work.face.getAxis() == Direction.Axis.X ? new Vec3(0.0, a, b) : work.face.getAxis() == Direction.Axis.Y ? new Vec3(a, 0.0, b) : new Vec3(a, b, 0.0);
            work.point = center.add(out.scale(0.5)).add(side);
            if (before == null || before.distanceTo(work.point) > 0.35) {
                break;
            }
        }
        work.until = player.level().getGameTime() + PATIENCE;
        player.level().destroyBlockProgress(crack(player), work.pos, work.done == 0 ? -1 : work.done * 10 / POINTS);
        Networking.sendToPlayer(player, new NeonPointPacket(work.pos, work.point, work.face, work.done));
    }

    /** Un golpe de pico en ese lugar del bloque. */
    public static void strike(ServerPlayer player, BlockPos pos, Vec3 at) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (!level.isLoaded(pos) || !applies(player, state) || !hasPick(player, state) || player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > player.getBlockReach() + 1.5) {
            return;
        }
        Work work = WORKS.get(player.getUUID());
        if (work == null || !work.pos.equals(pos)) {
            return; // todavia no se encendio ninguno
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        if (at.distanceTo(work.point) > TARGET) {
            stop(player, work);
            FUSES.add(new Fuse(level, pos.immutable(), level.getGameTime() + FUSE));
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.5F, 0.6F);
            return;
        }
        work.done++;
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.6F, 0.7F + work.done * 0.15F);
        level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, 0.5F, 1.8F);
        sparks(level, work.point, state, 14, 0.06);
        if (work.done < POINTS) {
            next(player, work);
            return;
        }
        stop(player, work);
        sparks(level, Vec3.atCenterOf(pos), state, 60, 0.4);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.8F);
        player.gameMode.destroyBlock(pos);
    }

    private static void sparks(ServerLevel level, Vec3 at, BlockState state, int count, double wide) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, count, wide, wide, wide, 0.35);
        if (state.getBlock() instanceof NeonBlock neon) {
            level.sendParticles(new DustParticleOptions(neon.color(), 1.0F), at.x, at.y, at.z, count, wide * 1.6, wide * 1.6, wide * 1.6, 0.0);
        }
    }

    // ------------------------------------------------------------------ cuando se desestabiliza

    private static boolean isLit(ServerLevel level, BlockPos pos) {
        return FUSES.stream().anyMatch(fuse -> fuse.level == level && fuse.pos.closerThan(pos, 8.0));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FUSES.isEmpty() || !(event.level instanceof ServerLevel level)) {
            return;
        }
        for (Fuse fuse : List.copyOf(FUSES)) {
            if (fuse.level != level) {
                continue;
            }
            int left = (int) (fuse.at - level.getGameTime());
            if (left <= 0) {
                FUSES.remove(fuse);
                explode(level, fuse.pos);
            } else if (left % 3 == 0) { // cada vez mas agudo y mas seguido
                level.playSound(null, fuse.pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 2.5F, 0.5F + 1.5F * (FUSE - left) / FUSE);
                level.playSound(null, fuse.pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.5F, 0.8F + 1.2F * (FUSE - left) / FUSE);
                sparks(level, Vec3.atCenterOf(fuse.pos), level.getBlockState(fuse.pos), 10 + FUSE - left, 0.5);
            }
        }
    }

    private static void explode(ServerLevel level, BlockPos origin) {
        Set<BlockPos> vein = new LinkedHashSet<>();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>(List.of(origin));
        while (!pending.isEmpty() && vein.size() < VEIN) {
            BlockPos at = pending.poll();
            if (!NeonBlock.isCharged(level.getBlockState(at)) || !vein.add(at)) {
                continue;
            }
            BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1)).forEach(near -> pending.add(near.immutable()));
        }
        Vec3 heart = Vec3.atCenterOf(origin);
        level.playSound(null, origin, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 8.0F, 0.8F);
        level.playSound(null, origin, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 6.0F, 1.3F);
        level.playSound(null, origin, SoundEvents.TRIDENT_THUNDER, SoundSource.BLOCKS, 4.0F, 1.6F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, heart.x, heart.y, heart.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLASH, heart.x, heart.y, heart.z, 2, 0.3, 0.3, 0.3, 0.0);
        AABB reach = new AABB(origin);
        for (BlockPos at : vein) {
            sparks(level, Vec3.atCenterOf(at), level.getBlockState(at), 20, 0.5);
            reach = reach.minmax(new AABB(at));
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (BlockPos at : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 1, 1))) { // y un poco de lo que habia alrededor
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && state.getDestroySpeed(level, at) >= 0.0F && state.getDestroySpeed(level, at) < 10.0F && level.getBlockEntity(at) == null && level.random.nextInt(3) > 0) {
                level.destroyBlock(at, true);
            }
        }
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE));
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, reach.inflate(BLAST))) {
            near.invulnerableTime = 0;
            near.hurt(source, HURTS);
            near.addEffect(new MobEffectInstance(ModEffects.NEON_INTOXICATION.get(), 20 * 40));
            Vec3 away = near.position().subtract(heart).normalize();
            near.push(away.x * 0.9, 0.45, away.z * 0.9);
            near.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WORKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        WORKS.clear();
        FUSES.clear();
    }
}
