// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Un demonio chico: da vueltas alrededor de su presa, se rie y le tira fuego. */
public class DiablilloEntity extends FlyingMob implements GeoEntity, Enemy {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 goal = Vec3.ZERO;
    private int shot = 60;

    public DiablilloEntity(EntityType<? extends DiablilloEntity> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 45.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.FOLLOW_RANGE, 30.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity prey = getTarget();
        if (prey != null && (!prey.isAlive() || distanceToSqr(prey) > 48 * 48)) {
            setTarget(null);
            prey = null;
        }
        if (prey != null) {
            double turn = tickCount * 0.035 + getId();
            goal = prey.position().add(Math.cos(turn) * 7.0, 3.0 + 1.5 * Math.sin(tickCount * 0.07 + getId()), Math.sin(turn) * 7.0);
            if (--shot <= 0 && hasLineOfSight(prey)) {
                shot = 45 + random.nextInt(35);
                spit(prey);
            }
        } else if (tickCount % 60 == 0 || goal == Vec3.ZERO || horizontalCollision) {
            double x = getX() + random.nextInt(25) - 12, z = getZ() + random.nextInt(25) - 12;
            goal = new Vec3(x, Mth.clamp(level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 4.0 + random.nextInt(5), getY() - 6.0, getY() + 6.0), z);
        }
        Vec3 way = goal.subtract(position());
        double far = way.length();
        if (far > 0.8) {
            setDeltaMovement(getDeltaMovement().scale(0.94).add(way.scale((prey == null ? 0.018 : 0.045) / far)));
        }
        Vec3 look = prey != null ? prey.position().subtract(position()) : getDeltaMovement();
        if (look.horizontalDistanceSqr() > 1.0E-4) {
            setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Mth.atan2(-look.x, look.z)), 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    private void spit(LivingEntity prey) {
        triggerAnim("cuerpo", "azotar");
        Vec3 way = prey.getEyePosition().subtract(getEyePosition());
        SmallFireball ember = new SmallFireball(level(), this, way.x, way.y - 0.3, way.z) {
            @Override
            protected void onHitBlock(BlockHitResult hit) { // que no deje todo prendido fuego
            }
        };
        ember.setPos(getX(), getEyeY() - 0.2, getZ());
        level().addFreshEntity(ember);
        playSound(SoundEvents.BLAZE_SHOOT, 0.7F, 1.5F);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == Difficulty.PEACEFUL) {
            discard();
        } else {
            super.checkDespawn();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.IMP_LAUGH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DEMON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DEMON_HURT.get();
    }

    @Override
    public float getVoicePitch() {
        return isDeadOrDying() || hurtTime > 0 ? 1.7F : 1.0F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "cuerpo", 4, state -> state.setAndContinue(deathTime > 0
                ? RawAnimation.begin().thenPlayAndHold("animation.diablillo.muerte") : RawAnimation.begin().thenLoop("animation.diablillo.volar")))
                .triggerableAnim("azotar", RawAnimation.begin().thenPlay("animation.diablillo.azotar")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
