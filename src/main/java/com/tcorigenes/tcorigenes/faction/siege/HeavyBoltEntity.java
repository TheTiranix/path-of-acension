// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.siege;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** El virote de la ballesta pesada: rapido, casi derecho, y un 3% de lo que pega es daño real (ignora la armadura y nunca mata solo, como el de los puntos debiles). */
public class HeavyBoltEntity extends AbstractArrow {
    static final float SPEED = 4.2F;
    private static final float REAL = 0.03F;
    private float damage = HeavyCrossbowBlock.Tier.WOOD.damage;

    public HeavyBoltEntity(EntityType<? extends HeavyBoltEntity> type, Level level) {
        super(type, level);
    }

    HeavyBoltEntity(Level level, LivingEntity shooter, Vec3 from, HeavyCrossbowBlock.Tier tier, double boost) {
        super(ModEntityTypes.HEAVY_BOLT.get(), from.x, from.y, from.z, level);
        setOwner(shooter);
        damage = (float) (tier.damage * boost);
        pickup = Pickup.DISALLOWED;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        DamageSource source = damageSources().arrow(this, owner == null ? this : owner);
        if (!target.hurt(source, damage * (1.0F - REAL))) {
            super.onHitEntity(hit); // un escudo o alguien invulnerable: rebota como cualquier flecha
            return;
        }
        if (target instanceof LivingEntity living && living.isAlive()) {
            living.setHealth(Math.max(Math.min(0.5F, living.getHealth()), living.getHealth() - damage * REAL));
            Vec3 push = getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().scale(0.9);
            living.push(push.x, 0.15, push.z);
        }
        playSound(getDefaultHitGroundSoundEvent(), 1.2F, 0.7F);
        discard();
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(Items.ARROW);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Bolt", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Bolt");
    }
}
