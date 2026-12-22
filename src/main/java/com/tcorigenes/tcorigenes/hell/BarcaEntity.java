// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * La Barca de Caronte: navega cualquier liquido (agua, lava, acido) sin quemar a quien lleva, y tambien el vacio, donde Caronte cobra: una pepita de
 * oro cada tres segundos. Sin oro se hunde despacio. En el vacio sube y baja hacia donde mira quien rema.
 */
public class BarcaEntity extends Boat implements GeoEntity {
    private static final EntityDataAccessor<Boolean> PAID = SynchedEntityData.defineId(BarcaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int FARE_TICKS = 60, EMPTY_TICKS = 200;
    private static final RawAnimation FLOTAR = RawAnimation.begin().thenLoop("animation.barca.flotar");
    private static final RawAnimation REMAR = RawAnimation.begin().thenLoop("animation.barca.remar");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private int fare, empty;

    public BarcaEntity(EntityType<? extends BarcaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PAID, true);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "barca", 5, state -> state.setAndContinue(getPaddleState(0) || getPaddleState(1) ? REMAR : FLOTAR)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    // ------------------------------------------------------------------ por donde navega

    @Override
    public boolean canBoatInFluid(FluidState state) {
        return !state.isEmpty();
    }

    @Override
    public boolean canBoatInFluid(FluidType type) {
        return !type.isAir();
    }

    /** Lo de abajo no toca a los pasajeros: ni la lava quema ni el acido corroe. */
    @Override
    public boolean shouldUpdateFluidWhileRiding(FluidState state, Entity rider) {
        return false;
    }

    /** El piso de la barca queda por encima del liquido. */
    @Override
    public double getPassengersRidingOffset() {
        return 0.85;
    }

    static boolean overVoid(Level level, double x, double z) {
        return level.hasChunkAt(BlockPos.containing(x, 0.0, z)) && level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) <= level.getMinBuildHeight();
    }

    @Override
    public void tick() {
        boolean rowed = getControllingPassenger() instanceof Player, sailing = rowed && overVoid(level(), getX(), getZ());
        boolean afloat = sailing && entityData.get(PAID);
        setNoGravity(afloat);
        if (isControlledByLocalInstance() && rowed) {
            Vec3 speed = getDeltaMovement();
            if (sailing) { // en el vacio no hay nada que la sostenga: sube o baja a donde mira quien rema
                double climb = getPaddleState(0) && getPaddleState(1) ? -Math.sin(Math.toRadians(getControllingPassenger().getXRot())) * 0.4 : 0.0;
                setDeltaMovement(speed.x, afloat ? Mth.lerp(0.2, speed.y, climb) : Math.max(speed.y, -0.12), speed.z);
            }
            if (getPaddleState(0) && getPaddleState(1) && !onGround()) { // casi el doble de rapida que un bote
                setDeltaMovement(getDeltaMovement().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.032)));
            }
        }
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (Entity rider : getPassengers()) {
            rider.clearFire();
            rider.resetFallDistance();
        }
        empty = getPassengers().isEmpty() ? empty + 1 : 0;
        if (empty > EMPTY_TICKS) {
            vanish();
        } else if (sailing) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.1, getZ(), 2, 0.8, 0.05, 0.8, 0.01);
            if (--fare <= 0) {
                boolean paid = pay();
                if (!paid && entityData.get(PAID)) {
                    ((Player) getControllingPassenger()).displayClientMessage(Component.translatable("tcorigenes.hell.no_fare"), true);
                }
                entityData.set(PAID, paid);
                fare = paid ? FARE_TICKS : 20;
            }
        }
    }

    /** Una pepita de cualquiera de los que viajan. */
    private boolean pay() {
        for (Entity rider : getPassengers()) {
            if (rider instanceof Player player) {
                if (player.isCreative()) {
                    return true;
                }
                int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Items.GOLD_NUGGET));
                if (slot >= 0) {
                    player.getInventory().removeItem(slot, 1);
                    playSound(SoundEvents.CHAIN_PLACE, 0.6F, 1.6F);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        resetFallDistance();
    }

    // ------------------------------------------------------------------ no se rompe: se guarda

    public void vanish() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.5, getZ(), 24, 0.9, 0.4, 0.9, 0.03);
        }
        ejectPassengers();
        discard();
    }

    /** El dueño la guarda con un golpe. Nadie mas la puede sacar, ni remando se la golpea sin querer. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player && !hasPassenger(player) && getPassengers().isEmpty() && (player.isCreative() || player.getUUID().equals(owner))) {
            vanish();
            return true;
        }
        return false;
    }

    @Override
    public Item getDropItem() {
        return ModItems.BARCA_DE_CARONTE.get();
    }
}
