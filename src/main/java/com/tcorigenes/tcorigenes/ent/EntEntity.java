// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ent;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.DifficultyInstance;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El ent. Mientras duerme no se ve: es un arbol de verdad, con sus bloques, y lo unico raro son unas particulas al pie. Cuando le quieren sacar un bloque
 * (ver Ents) se lleva el arbol entero puesto y lo dibuja el (client.EntRenderer), asi que es siempre identico al que estaba ahi.
 */
public final class EntEntity extends Monster {
    /** Lo que tarda en despertarse, en levantar el brazo y bajarlo, y en caer al morir. */
    public static final int WAKE = 70, SWING = 22, FALL = 34;
    private static final int HIT_AT = 13;
    /** Los manglares son mucho mas grandes que un abedul. */
    private static final int MOST_LOGS = 14, MOST_LEAVES = 260, BIG_LOGS = 60, BIG_LEAVES = 700, REACH = 3, BIG_REACH = 6;
    private static final byte SWINGS = 60;
    private static final DustParticleOptions BROWN = new DustParticleOptions(new Vector3f(0.47F, 0.27F, 0.10F), 1.7F);

    /** El arbol: "p" los bloques distintos y "b" de a cuatro numeros (x, y, z y cual), desde el pie. Vacio mientras duerme. */
    private static final EntityDataAccessor<CompoundTag> TREE = SynchedEntityData.defineId(EntEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(EntEntity.class, EntityDataSerializers.BOOLEAN);

    /** Hace cuanto empezo a despertarse; en el cliente, tambien cuanto lleva el manotazo. */
    private int awake;
    private int swing = -1;

    public EntEntity(EntityType<? extends EntEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
        setMaxUpStep(1.2F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_KNOCKBACK, 1.4);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TREE, new CompoundTag());
        entityData.define(ASLEEP, true);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            protected double getAttackReachSqr(LivingEntity target) {
                return 14.0 + target.getBbWidth();
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distance) {
                if (distance <= getAttackReachSqr(target) && swing < 0) {
                    startSwing();
                }
            }
        });
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isAsleep() {
        return entityData.get(ASLEEP);
    }

    public CompoundTag tree() {
        return entityData.get(TREE);
    }

    public int awakeTicks() {
        return awake;
    }

    /** Los ticks que lleva el manotazo, o -1. */
    public int swingTicks() {
        return swing;
    }

    // ---------------------------------------------------------------- el arbol

    /** Los bloques del arbol que sale de ese pie: el tronco derecho para arriba y las hojas pegadas; null si no es un arbol que le sirva. */
    static List<BlockPos> treeAt(Level level, BlockPos foot) {
        if (!level.getBlockState(foot).is(BlockTags.LOGS)) {
            return null;
        }
        List<BlockPos> tree = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(foot));
        Deque<BlockPos> next = new ArrayDeque<>(List.of(foot));
        int logs = 0, leaves = 0;
        boolean big = level.getBlockState(foot).is(Blocks.MANGROVE_LOG);
        int reach = big ? BIG_REACH : REACH;
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            BlockState state = level.getBlockState(at);
            boolean log = state.is(BlockTags.LOGS);
            if (!log && !state.is(BlockTags.LEAVES)) {
                continue;
            }
            tree.add(at);
            if (log ? ++logs > (big ? BIG_LOGS : MOST_LOGS) : ++leaves > (big ? BIG_LEAVES : MOST_LEAVES)) {
                return null;
            }
            for (Direction side : Direction.values()) {
                BlockPos beside = at.relative(side);
                boolean close = Math.abs(beside.getX() - foot.getX()) <= reach && Math.abs(beside.getZ() - foot.getZ()) <= reach && beside.getY() >= foot.getY();
                if (close && seen.add(beside) && (log || !level.getBlockState(beside).is(BlockTags.LOGS))) { // de una hoja no se pasa al tronco del arbol de al lado
                    next.add(beside);
                }
            }
        }
        return logs >= 4 && leaves >= 14 ? tree : null;
    }

    /** Puesto con un huevo o un comando no hay ningun arbol, y no se lo veia: se le hace uno. El ent sale despierto y el ent tree, dormido. */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor accessor, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        setPersistenceRequired();
        moveTo(getBlockX() + 0.5, getBlockY(), getBlockZ() + 0.5, 0.0F, 0.0F);
        if (treeAt(level(), blockPosition()) == null) {
            Ents.grow(accessor.getLevel(), blockPosition());
        }
        if (getType() == ModEntityTypes.ENT.get()) {
            wake(null);
        }
        return super.finalizeSpawn(accessor, difficulty, reason, group, tag);
    }

    /** Se saca los bloques al mundo y se los pone. */
    void wake(LivingEntity culprit) {
        if (!isAsleep() || !(level() instanceof ServerLevel level)) {
            return;
        }
        List<BlockPos> tree = treeAt(level, blockPosition());
        if (tree == null) {
            discard();
            return;
        }
        List<BlockState> kinds = new ArrayList<>();
        int[] blocks = new int[tree.size() * 4];
        for (int i = 0; i < tree.size(); i++) {
            BlockPos at = tree.get(i);
            BlockState state = level.getBlockState(at);
            if (!kinds.contains(state)) {
                kinds.add(state);
            }
            blocks[i * 4] = at.getX() - getBlockX();
            blocks[i * 4 + 1] = at.getY() - getBlockY();
            blocks[i * 4 + 2] = at.getZ() - getBlockZ();
            blocks[i * 4 + 3] = kinds.indexOf(state);
        }
        for (BlockPos at : tree) { // sin avisar a los vecinos: las hojas no se caen y nada suelta nada
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        ListTag palette = new ListTag();
        kinds.forEach(state -> palette.add(NbtUtils.writeBlockState(state)));
        CompoundTag data = new CompoundTag();
        data.put("p", palette);
        data.putIntArray("b", blocks);
        entityData.set(TREE, data);
        entityData.set(ASLEEP, false);
        awake = 0;
        if (culprit != null) {
            setTarget(culprit);
            float yaw = (float) Math.toDegrees(Math.atan2(getX() - culprit.getX(), culprit.getZ() - getZ()));
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
        level.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, getSoundSource(), 1.6F, 0.5F);
    }

    private BlockState log() {
        ListTag palette = tree().getList("p", Tag.TAG_COMPOUND);
        return palette.isEmpty() ? Blocks.OAK_LOG.defaultBlockState() : NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), palette.getCompound(0));
    }

    // ---------------------------------------------------------------- la vida

    @Override
    public void tick() {
        super.tick();
        if (isAsleep()) {
            if (level().isClientSide()) {
                shed();
            } else if (tickCount % 40 == 0 && !level().getBlockState(blockPosition()).is(BlockTags.LOGS)) {
                discard(); // el arbol ya no esta
            }
            return;
        }
        awake++;
        if (level() instanceof ServerLevel level) {
            waking(level);
        }
        if (swing >= 0 && ++swing > SWING) {
            swing = -1;
        }
        if (swing == HIT_AT && !level().isClientSide()) {
            slam();
        }
    }

    /** La pista de que hay uno durmiendo: de las hojas le cae polvo marron. */
    private void shed() {
        for (int i = 0; i < 4; i++) {
            BlockPos leaf = blockPosition().offset(random.nextInt(9) - 4, 2 + random.nextInt(12), random.nextInt(9) - 4);
            if (level().getBlockState(leaf).is(BlockTags.LEAVES)) {
                level().addParticle(BROWN, leaf.getX() + random.nextDouble(), leaf.getY() - 0.05 - random.nextDouble() * 0.4, leaf.getZ() + random.nextDouble(), 0.0, -0.05, 0.0);
            }
        }
    }

    private void waking(ServerLevel level) {
        if (awake > WAKE) {
            return;
        }
        BlockState log = log(), under = level.getBlockState(blockPosition().below());
        if (awake < 26 && awake % 2 == 0) { // tiembla y se le caen hojas
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, tree().getList("p", Tag.TAG_COMPOUND).size() > 1
                    ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tree().getList("p", Tag.TAG_COMPOUND).getCompound(1)) : log), getX(), getY() + 4.0, getZ(), 14, 1.6, 0.9, 1.6, 0.05);
        }
        if (awake > 14 && awake < 48 && awake % 3 == 0) { // arranca las raices
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? Blocks.DIRT.defaultBlockState() : under), getX(), getY() + 0.2, getZ(), 18, 0.7, 0.1, 0.7, 0.12);
            level.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, getSoundSource(), 1.2F, 0.6F);
        }
        if (awake == 8 || awake == 22 || awake == 36) {
            level.playSound(null, blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, getSoundSource(), 1.4F, 0.35F + awake * 0.004F);
        }
        if (awake == 50) { // abre los ojos y grita
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, getSoundSource(), 1.6F, 0.55F);
            level.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, getSoundSource(), 1.6F, 0.4F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.0, getZ(), 20, 0.5, 0.6, 0.5, 0.03);
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0), e -> e != this && e.isAlive())) {
                Vec3 away = near.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.8);
                near.push(away.x, 0.3, away.z);
                near.hurtMarked = true;
            }
        }
    }

    private void startSwing() {
        swing = 0;
        level().broadcastEntityEvent(this, SWINGS);
        playSound(SoundEvents.WOODEN_DOOR_OPEN, 1.0F, 0.45F);
    }

    /** El brazo cae sobre lo que tenga adelante. */
    private void slam() {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot);
        for (LivingEntity near : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.2, 0.5, 3.2), e -> e != this && e.isAlive() && !(e instanceof EntEntity))) {
            Vec3 to = near.position().subtract(position()).multiply(1, 0, 1);
            if (to.length() < 1.3 || to.normalize().dot(ahead) > 0.35) {
                doHurtTarget(near);
            }
        }
        BlockPos under = BlockPos.containing(position().add(ahead.scale(2.4))).below();
        if (level() instanceof ServerLevel level && !level.getBlockState(under).isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under)), under.getX() + 0.5, under.getY() + 1.1, under.getZ() + 0.5, 30, 0.7, 0.1, 0.7, 0.15);
        }
        playSound(SoundEvents.WOOD_BREAK, 1.4F, 0.6F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SWINGS) {
            swing = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep() || awake < WAKE;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isAsleep()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public boolean isNoGravity() {
        return isAsleep() || super.isNoGravity();
    }

    @Override
    public void push(Entity other) {
        if (!isAsleep()) {
            super.push(other);
        }
    }

    @Override
    public boolean isPushable() {
        return !isAsleep() && super.isPushable();
    }

    @Override
    public boolean isPickable() {
        return !isAsleep() && super.isPickable();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return (isAsleep() || awake < 50) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isAsleep() ? EntityDimensions.fixed(0.9F, 1.0F) : super.getDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (ASLEEP.equals(key)) {
            refreshDimensions();
            if (level().isClientSide()) {
                awake = tickCount < 3 ? WAKE : 0; // el que lo ve llegar ya despierto no ve la transformacion
            }
        }
        super.onSyncedDataUpdated(key);
    }

    /** Cae como un arbol talado y recien despues desaparece. */
    @Override
    protected void tickDeath() {
        if (++deathTime < FALL + 12) {
            return;
        }
        if (level() instanceof ServerLevel level && !isRemoved()) {
            Vec3 along = Vec3.directionFromRotation(0.0F, yBodyRot);
            BlockParticleOption bark = new BlockParticleOption(ParticleTypes.BLOCK, log());
            for (int i = 0; i < 6; i++) {
                level.sendParticles(bark, getX() + along.x * i, getY() + 0.5, getZ() + along.z * i, 25, 0.6, 0.4, 0.6, 0.1);
            }
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        spawnAtLocation(new ItemStack(log().getBlock(), 3 + random.nextInt(4 + looting)));
        spawnAtLocation(new ItemStack(Items.STICK, 2 + random.nextInt(5)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SoundEvents.WOODEN_TRAPDOOR_CLOSE;
    }

    @Override
    public float getVoicePitch() {
        return 0.4F + random.nextFloat() * 0.1F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ROOTED_DIRT_STEP, 0.9F, 0.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("dormido", isAsleep());
        tag.put("arbol", tree());
        tag.putInt("despierto", awake);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(TREE, tag.getCompound("arbol"));
        entityData.set(ASLEEP, tag.getBoolean("dormido"));
        awake = tag.getInt("despierto");
    }
}
