// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** El punto donde se clavo el Colmillo en una bestia: invisible, se mueve con ella y lleva al jugador colgado. Agachado se suelta. */
public class AgarreEntity extends Entity {
    private static final EntityDataAccessor<Integer> BEAST = SynchedEntityData.defineId(AgarreEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> HOLD = SynchedEntityData.defineId(AgarreEntity.class, EntityDataSerializers.VECTOR3);
    private static final int GRIP = 160;

    public AgarreEntity(EntityType<? extends AgarreEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static void hang(Player player, LivingEntity beast) {
        AgarreEntity grip = ModEntityTypes.AGARRE.get().create(player.level());
        if (grip == null) {
            return;
        }
        AABB body = beast.getBoundingBox();
        Vec3 at = player.position(); // en el borde del cuerpo, un poco mas arriba de donde estaba
        at = new Vec3(Math.max(body.minX, Math.min(body.maxX, at.x)), Math.max(body.minY + 1.0, Math.min(body.maxY - 1.5, at.y + 1.0)), Math.max(body.minZ, Math.min(body.maxZ, at.z)));
        Vec3 hold = at.subtract(beast.position()).yRot((float) Math.toRadians(beast.yBodyRot));
        grip.entityData.set(BEAST, beast.getId());
        grip.entityData.set(HOLD, hold.toVector3f());
        grip.follow(beast);
        player.level().addFreshEntity(grip);
        player.startRiding(grip, true);
    }

    private void follow(LivingEntity beast) {
        setPos(beast.position().add(new Vec3(entityData.get(HOLD)).yRot((float) -Math.toRadians(beast.yBodyRot))));
    }

    @Override
    public void tick() {
        super.tick();
        Entity beast = level().getEntity(entityData.get(BEAST));
        if (beast instanceof LivingEntity living && living.isAlive() && (level().isClientSide || isVehicle() && tickCount < GRIP)) {
            follow(living);
        } else if (!level().isClientSide) {
            ejectPassengers();
            discard();
        }
    }

    /** En el cliente sigue a la bestia el solo: las posiciones del servidor lo harian temblar. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(BEAST, 0);
        entityData.define(HOLD, new Vector3f());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
