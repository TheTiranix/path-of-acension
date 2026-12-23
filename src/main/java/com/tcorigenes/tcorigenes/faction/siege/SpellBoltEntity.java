// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.siege;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tudominio.elementaldamage.ElementalDamageSource;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** El hechizo de un mago de la ciudad: va derecho, se ve por la estela que deja y no lastima a los suyos. */
public class SpellBoltEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private float damage;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
    }

    public SpellBoltEntity(Level level, LivingEntity mage, Element element, float damage) {
        super(ModEntityTypes.SPELL_BOLT.get(), mage, level);
        this.damage = damage;
        entityData.set(ELEMENT, element.ordinal());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, 0);
    }

    private Element element() {
        return Element.values()[Math.floorMod(entityData.get(ELEMENT), Element.values().length)];
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            for (int i = 0; i < 4; i++) {
                double back = i / 4.0;
                level().addParticle(element().particle, getX() - getDeltaMovement().x * back, getY() + 0.12 - getDeltaMovement().y * back, getZ() - getDeltaMovement().z * back,
                        random.nextGaussian() * 0.01, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01);
            }
        } else if (tickCount > 70) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(getOwner() != null && (getOwner().isAlliedTo(target) || target == getOwner()));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (hit.getEntity() instanceof LivingEntity target && ElementalDamageSource.hurt(target, element().damage, getOwner() == null ? this : getOwner(), damage)) {
            element().touch(target);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(element().particle, getX(), getY(), getZ(), 18, 0.25, 0.25, 0.25, 0.08);
            playSound(element().sound, 1.0F, 1.2F);
            discard();
        }
    }
}
