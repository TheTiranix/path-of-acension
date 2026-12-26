// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.siege;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Hacia donde apunta, quien la tiene agarrada y cuanto le falta para estar cargada. */
public class HeavyCrossbowBlockEntity extends BlockEntity {
    /** Altura del perno sobre el que gira. */
    public static final double PIVOT = 1.1;
    public static final int RELOAD = 60;
    private static final double HOLD = 3.2;
    private static final float UP = -55.0F;
    private static final float DOWN = 60.0F;
    /** Las que hay cargadas en cada mundo del servidor, para que un guardia encuentre una sin recorrer bloques. */
    private static final Map<Level, Set<BlockPos>> LOADED = new IdentityHashMap<>();

    private float yaw;
    private float pitch;
    private int reload;
    @Nullable
    private LivingEntity user;
    private boolean dirty;
    /** En el cliente: quien la tiene, y el giro que se va viendo. */
    private int userId = -1;
    private float shownYaw = Float.NaN;
    private float shownPitch;
    private float oldYaw;
    private float oldPitch;

    public HeavyCrossbowBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.HEAVY_CROSSBOW_ENTITY.get(), pos, state);
        yaw = state.getValue(HorizontalDirectionalBlock.FACING).toYRot();
    }

    // ------------------------------------------------------------------ cuales hay

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel) {
            LOADED.computeIfAbsent(level, l -> new HashSet<>()).add(worldPosition.immutable());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Set<BlockPos> all = level instanceof ServerLevel ? LOADED.get(level) : null;
        if (all != null) {
            all.remove(worldPosition);
            if (all.isEmpty()) {
                LOADED.remove(level);
            }
        }
    }

    /** Las cargadas a menos de reach bloques, en una lista aparte: se las puede cambiar mientras se la recorre. */
    public static List<BlockPos> near(Level level, BlockPos center, double reach) {
        return LOADED.getOrDefault(level, Set.of()).stream().filter(pos -> pos.distSqr(center) < reach * reach).toList();
    }

    /** La libre mas cercana a menos de reach bloques, desde la que se ve a target. */
    @Nullable
    public static HeavyCrossbowBlockEntity find(FactionNpcEntity npc, LivingEntity target, double reach) {
        HeavyCrossbowBlockEntity best = null;
        double least = reach * reach;
        for (BlockPos pos : LOADED.getOrDefault(npc.level(), Set.of())) {
            double far = pos.distToCenterSqr(npc.position());
            if (far < least && npc.level().getBlockEntity(pos) instanceof HeavyCrossbowBlockEntity crossbow && crossbow.isFree() && crossbow.sees(target)) {
                best = crossbow;
                least = far;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ usarla

    public Vec3 pivot() {
        return Vec3.atBottomCenterOf(worldPosition).add(0.0, PIVOT, 0.0);
    }

    public boolean isFree() {
        return user == null;
    }

    public boolean isReady() {
        return reload == 0;
    }

    public boolean isHeldBy(LivingEntity who) {
        return user == who;
    }

    public static boolean isManning(LivingEntity who) {
        return near(who.level(), who.blockPosition(), HOLD + 1.0).stream()
                .anyMatch(pos -> who.level().getBlockEntity(pos) instanceof HeavyCrossbowBlockEntity crossbow && crossbow.isHeldBy(who));
    }

    public void take(LivingEntity who) {
        user = who;
        sync();
    }

    public void release(LivingEntity who) {
        if (user == who) {
            user = null;
            sync();
        }
    }

    /** Un jugador hizo clic en ella. */
    void grab(ServerPlayer player) {
        if (user != null && user != player) {
            player.displayClientMessage(Component.translatable("pa.ballesta.ocupada", user.getName()).withStyle(ChatFormatting.RED), true);
        } else if (user == null) {
            take(player);
            player.displayClientMessage(Component.translatable("pa.ballesta.usar").withStyle(ChatFormatting.GOLD), true);
        }
    }

    public boolean sees(LivingEntity target) {
        Vec3 to = target.getEyePosition().subtract(pivot());
        float up = pitchOf(to);
        return up > UP && up < DOWN && level.clip(new ClipContext(muzzle(to.normalize()), target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
    }

    /** Un poco afuera: por delante de la media losa y del borde de la tronera. */
    private Vec3 muzzle(Vec3 way) {
        return pivot().add(0.0, 0.2, 0.0).add(way.scale(1.4));
    }

    private static float yawOf(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static float pitchOf(Vec3 way) {
        return (float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    /** Gira hacia ahi hasta speed grados. Devuelve si ya quedo apuntando. */
    public boolean aim(Vec3 way, float speed) {
        float wantedYaw = yawOf(way);
        float wantedPitch = Mth.clamp(pitchOf(way), UP, DOWN);
        float turn = Mth.wrapDegrees(wantedYaw - yaw);
        float tilt = wantedPitch - pitch;
        if (Math.abs(turn) > 0.5F || Math.abs(tilt) > 0.5F) {
            yaw = Mth.wrapDegrees(yaw + Mth.clamp(turn, -speed, speed));
            pitch += Mth.clamp(tilt, -speed, speed);
            dirty = true;
        }
        return Math.abs(turn) < 3.0F && Math.abs(tilt) < 3.0F;
    }

    /** Suelta el virote. boost: cuanto mas pega el que tira que uno sin nivel. */
    public void fire(LivingEntity shooter, Vec3 way, float spread, double boost) {
        Vec3 from = muzzle(way);
        HeavyBoltEntity bolt = new HeavyBoltEntity(level, shooter, from, ((HeavyCrossbowBlock) getBlockState().getBlock()).tier, boost);
        bolt.shoot(way.x, way.y, way.z, HeavyBoltEntity.SPEED, spread);
        level.addFreshEntity(bolt);
        level.playSound(null, worldPosition, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 2.5F, 0.55F);
        reload = RELOAD;
        sync();
    }

    /** Tiro de un jugador: sale hacia donde mira, y gasta una flecha. */
    public void fire(ServerPlayer player) {
        if (user != player || !isReady()) {
            return;
        }
        ItemStack ammo = player.getProjectile(new ItemStack(Items.BOW));
        if (ammo.isEmpty() && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("pa.ballesta.flechas").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            ammo.shrink(1);
        }
        fire(player, lookOf(player).normalize(), 0.4F, 1.0);
    }

    /** Del perno a lo que tiene en la mira. */
    private Vec3 lookOf(LivingEntity player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(120.0));
        HitResult hit = level.clip(new ClipContext(eye.add(player.getLookAngle().scale(1.5)), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(eye) < 5.0 ? end : hit.getLocation();
        return at.subtract(pivot().add(0.0, 0.2, 0.0));
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, HeavyCrossbowBlockEntity crossbow) {
        if (crossbow.reload > 0 && --crossbow.reload == 0) {
            level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_END, SoundSource.BLOCKS, 1.4F, 0.6F);
            crossbow.sync();
        } else if (crossbow.reload == RELOAD - 14) {
            level.playSound(null, pos, SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.BLOCKS, 1.2F, 0.5F);
        }
        LivingEntity user = crossbow.user;
        if (user != null && (!user.isAlive() || user.isRemoved() || user.level() != level || user.distanceToSqr(Vec3.atBottomCenterOf(pos)) > HOLD * HOLD
                || user instanceof ServerPlayer player && (player.isShiftKeyDown() || player.isSpectator()))) {
            crossbow.release(user);
        } else if (user instanceof ServerPlayer player) {
            crossbow.aim(crossbow.lookOf(player), 25.0F);
        }
        if (crossbow.dirty && level.getGameTime() % 2 == 0) {
            crossbow.sync();
        }
    }

    // ------------------------------------------------------------------ guardar y mostrar

    private void sync() {
        dirty = false;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Yaw", yaw);
        tag.putFloat("Pitch", pitch);
        tag.putInt("Reload", reload);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Yaw")) {
            yaw = tag.getFloat("Yaw");
            pitch = tag.getFloat("Pitch");
        }
        reload = tag.getInt("Reload");
        userId = tag.contains("User") ? tag.getInt("User") : -1;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        tag.putInt("User", user == null ? -1 : user.getId());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, HeavyCrossbowBlockEntity crossbow) {
        if (Float.isNaN(crossbow.shownYaw)) {
            crossbow.shownYaw = crossbow.yaw;
            crossbow.shownPitch = crossbow.pitch;
        }
        crossbow.oldYaw = crossbow.shownYaw;
        crossbow.oldPitch = crossbow.shownPitch;
        crossbow.shownYaw += Mth.wrapDegrees(crossbow.yaw - crossbow.shownYaw) * 0.6F;
        crossbow.shownPitch += (crossbow.pitch - crossbow.shownPitch) * 0.6F;
        if (crossbow.reload > 0) {
            crossbow.reload--; // el servidor avisa cuando empieza y cuando termina
        }
    }

    public int userId() {
        return userId;
    }

    public float yaw(float partial) {
        return Float.isNaN(shownYaw) ? yaw : Mth.rotLerp(partial, oldYaw, shownYaw);
    }

    public float pitch(float partial) {
        return Float.isNaN(shownYaw) ? pitch : Mth.lerp(partial, oldPitch, shownPitch);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1.0);
    }
}
