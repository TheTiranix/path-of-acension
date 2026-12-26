// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Los demonios del canto XXI. Su trabajo es azotar condenados; si aparece alguien vivo, lo dejan para despues. */
public class MalebrancheEntity extends Monster implements GeoEntity {
    private static final double REACH = 3.6;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Al que le esta por pegar y cuantos ticks faltan: el golpe entra cuando baja el gancho, no cuando lo levanta. */
    private LivingEntity victim;
    private int swing;

    public MalebrancheEntity(EntityType<? extends MalebrancheEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 160.0).add(Attributes.ATTACK_DAMAGE, 16.0).add(Attributes.ARMOR, 8.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.ATTACK_KNOCKBACK, 0.8);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity enemy, double distance) {
                if (distance <= REACH * REACH && isTimeToAttack()) {
                    resetAttackCooldown();
                    strike(enemy);
                }
            }
        });
        goalSelector.addGoal(3, new Torment());
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.75, 60));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(MalebrancheEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Va hasta un condenado y lo azota, una y otra vez. */
    private final class Torment extends Goal {
        private AlmaEntity soul;
        private int rest = 40;
        private int left;

        private Torment() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || --rest > 0) {
                return false;
            }
            rest = 40;
            soul = level().getEntitiesOfClass(AlmaEntity.class, getBoundingBox().inflate(18.0, 6.0, 18.0), LivingEntity::isAlive).stream()
                    .min(Comparator.comparingDouble(MalebrancheEntity.this::distanceToSqr)).orElse(null);
            return soul != null;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && getTarget() == null && soul.isAlive() && distanceToSqr(soul) < 30 * 30;
        }

        @Override
        public void start() {
            left = 260;
        }

        @Override
        public void tick() {
            left--;
            getLookControl().setLookAt(soul, 30.0F, 30.0F);
            if (distanceToSqr(soul) > 2.8 * 2.8) {
                if (left % 10 == 0) {
                    getNavigation().moveTo(soul, 1.0);
                }
            } else {
                getNavigation().stop();
                if (left % 45 == 0) {
                    strike(soul);
                } else if (left % 45 == 20 && random.nextInt(3) == 0) {
                    laugh();
                }
            }
        }

        @Override
        public void stop() {
            rest = 60 + random.nextInt(120);
            getNavigation().stop();
        }
    }

    private void strike(LivingEntity enemy) {
        boolean stab = random.nextInt(3) == 0;
        triggerAnim("cuerpo", stab ? "pinchar" : "azotar");
        victim = enemy;
        swing = stab ? 9 : 11;
    }

    private void laugh() {
        triggerAnim("cuerpo", "reir");
        playSound(ModSounds.IMP_LAUGH.get(), 1.2F, 0.55F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (swing > 0 && --swing == 0 && victim != null) {
            playSound(ModSounds.DEMON_WHIP.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
            if (victim.isAlive() && distanceToSqr(victim) < (REACH + 1.0) * (REACH + 1.0)) {
                if (victim instanceof AlmaEntity soul) {
                    soul.whipped();
                } else if (doHurtTarget(victim) && !victim.isAlive()) {
                    laugh();
                }
            }
            victim = null;
        }
    }

    /** Aca siempre esta iluminado por la lava: no hace falta la oscuridad. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0.0F;
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 40 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.DEMON_IDLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DEMON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DEMON_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.HOGLIN_STEP, 0.3F, 0.8F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<MalebrancheEntity> body = new AnimationController<>(this, "cuerpo", 4, state -> state.setAndContinue(deathTime > 0
                ? RawAnimation.begin().thenPlayAndHold("animation.malebranche.muerte") : RawAnimation.begin().thenLoop("animation.malebranche." + (state.isMoving() ? "caminar" : "quieto"))));
        for (String move : new String[] {"azotar", "pinchar", "reir"}) {
            body.triggerableAnim(move, RawAnimation.begin().thenPlay("animation.malebranche." + move));
        }
        controllers.add(body);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
