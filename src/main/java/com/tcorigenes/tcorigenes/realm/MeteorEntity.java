// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Un meteorito: cae derecho, lastima a los que esten cerca y a la vista de donde pega, y deja un crater. Los tira MoonHazards. */
public class MeteorEntity extends Entity implements GeoEntity {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "meteor"));
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.FLOAT);
    private static final int LIFE = 200;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** size: el radio en bloques, de 0.6 a 1.6; los medianos llegan a 3.4 y los gigantes a 7. */
    static void drop(ServerLevel level, Vec3 from, Vec3 to, double speed, float size) {
        MeteorEntity meteor = ModEntityTypes.METEOR.get().create(level);
        if (meteor != null) {
            meteor.entityData.set(SIZE, size);
            meteor.setPos(from);
            meteor.setDeltaMovement(to.subtract(from).normalize().scale(speed));
            level.addFreshEntity(meteor);
        }
    }

    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position(), move = getDeltaMovement(), to = from.add(move);
        if (level().isClientSide) {
            trail(from, move);
        } else {
            if (move.lengthSqr() < 0.01) { // puesto con /summon: viene de arriba a pegar justo ahi
                drop((ServerLevel) level(), from.add(22, 60, 14), from, 2.1, size());
                discard();
                return;
            }
            BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS) {
                strike((ServerLevel) level(), hit.getLocation());
                discard();
                return;
            }
            if (tickCount > LIFE || to.y < level().getMinBuildHeight()) {
                discard();
                return;
            }
        }
        setPos(to);
    }

    /** La estela: fuego cerca y humo que queda flotando. */
    private void trail(Vec3 from, Vec3 move) {
        float size = size();
        for (int i = 0; i < 5; i++) {
            Vec3 at = from.add(move.scale(-random.nextFloat())).add(random.nextGaussian() * size * 0.4, random.nextGaussian() * size * 0.4, random.nextGaussian() * size * 0.4);
            level().addAlwaysVisibleParticle(i < 3 ? ParticleTypes.FLAME : ParticleTypes.CAMPFIRE_COSY_SMOKE, true, at.x, at.y, at.z, move.x * 0.08, move.y * 0.08, move.z * 0.08);
        }
    }

    /** A mas cerca, mas vida saca: del total, para que se sienta con cualquier armadura. Atras de una pared no llega. */
    private void strike(ServerLevel level, Vec3 at) {
        float size = size();
        double reach = 2.5 + 2.5 * size;
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE), this);
        Vec3 open = at.subtract(getDeltaMovement().normalize().scale(0.6));
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(at.subtract(position())).inflate(reach))) {
            double near = 1 - victim.getBoundingBox().getCenter().distanceTo(at) / (reach + 0.5 * victim.getBbHeight());
            double seen = near <= 0 ? 0 : Explosion.getSeenPercent(open, victim);
            if (seen > 0) {
                victim.hurt(source, (float) (victim.getMaxHealth() * (0.14 + 0.15 * size) * Math.min(1, near * 1.5) * seen));
                Vec3 away = victim.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.9 * near * size);
                victim.push(away.x, 0.35 * near * size, away.z);
                victim.hurtMarked = true;
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.5, at.z, (int) (14 * size), size * 0.8, 0.4, size * 0.8, 0.03);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, (int) (10 * size), size * 0.5, 0.2, size * 0.5, 0);
        BlockState ground = level.getBlockState(BlockPos.containing(at.subtract(0, 0.2, 0)));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.STONE.defaultBlockState() : ground), at.x, at.y + 0.6, at.z, (int) (60 * size), size, 0.5, size, 0.35);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 3.0F + 1.5F * size, 0.9F - 0.2F * size);
        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            // rompe lo que haya, tambien lo construido: los chicos como un creeper o una TNT (3 a 4), los medianos 5 a 6, los gigantes 7 a 9
            level.explode(this, at.x, at.y - 0.2, at.z, 2.6F + 0.95F * size, Level.ExplosionInteraction.BLOCK);
            crater(level, BlockPos.containing(at), size);
        }
    }

    /** El fondo quemado del pozo; solo en el suelo de la Luna. */
    private static void crater(ServerLevel level, BlockPos center, float size) {
        BlockState burnt = natural("moon_basalt").defaultBlockState();
        double r = 0.8 + 1.1 * size;
        int reach = (int) Math.ceil(r);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            double d = Math.sqrt(pos.distSqr(center)) + 0.8 * level.random.nextFloat() - 0.4; // el borde, desparejo
            BlockState state = level.getBlockState(pos);
            if (d <= r && (state.is(natural("moon_dust")) || state.is(natural("bright_moon_dust")) || state.is(natural("moon_rock")) || state.is(natural("moon_basalt")))) {
                level.setBlock(pos, d < r - 0.9 ? Blocks.AIR.defaultBlockState() : burnt, 3);
            }
        }
    }

    private static Block natural(String name) {
        return ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("tcorigenes", name));
    }

    /** Se ve venir de lejos. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320.0 * 320.0;
    }

    /** Lo mueve cada lado por su cuenta: va derecho. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SIZE, 1.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Size")) {
            entityData.set(SIZE, Mth.clamp(tag.getFloat("Size"), 0.3F, 7.0F));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Size", size());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
