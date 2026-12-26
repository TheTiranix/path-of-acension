// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Un condenado. No le hace nada a nadie: llora, suplica, se arrastra o camina en fila con su cadena. Si pasa alguien cerca le pide ayuda, y matarlo es soltarlo. */
public class AlmaEntity extends PathfinderMob implements GeoEntity {
    private static final List<String> PENAS = List.of("quieto", "llorar", "suplicar", "retorcerse", "caminar", "arrastrarse");
    private static final int STILL = 0, BEG = 2, WALK = 4, CRAWL = 5;
    private static final EntityDataAccessor<Integer> PENA = SynchedEntityData.defineId(AlmaEntity.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** La pena que le toco; PENA cambia un rato cuando le habla a alguien. */
    private int own;
    private int begging;
    /** Hacia donde camina, en radianes: las del mismo grupo van para el mismo lado. */
    float heading;

    public AlmaEntity(EntityType<? extends AlmaEntity> type, Level level) {
        super(type, level);
        xpReward = 3;
        heading = random.nextFloat() * 6.28F;
        suffer(random.nextInt(PENAS.size()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    void suffer(int pena) {
        own = Math.floorMod(pena, PENAS.size());
        entityData.set(PENA, own);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PENA, STILL);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("pena", own);
        tag.putFloat("rumbo", heading);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("pena")) {
            suffer(tag.getInt("pena"));
            heading = tag.getFloat("rumbo");
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Wander());
    }

    private final class Wander extends Goal {
        private int wait;

        private Wander() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return entityData.get(PENA) >= WALK;
        }

        @Override
        public void tick() {
            if (--wait > 0) {
                return;
            }
            wait = 15;
            if (!getNavigation().moveTo(getX() + Math.cos(heading) * 9.0, getY(), getZ() + Math.sin(heading) * 9.0, entityData.get(PENA) == CRAWL ? 0.45 : 1.0) || horizontalCollision) {
                heading += 0.8F + random.nextFloat() * 1.5F; // no hay por donde seguir
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (begging > 0) {
            if (--begging == 0) {
                entityData.set(PENA, own);
            }
        } else if (tickCount % 20 == 0 && (own == STILL || own == WALK) && random.nextInt(3) == 0) {
            Player near = level().getNearestPlayer(this, 5.0);
            if (near != null) { // le pide que la saque de aca
                begging = 100;
                entityData.set(PENA, BEG);
                lookAt(near, 180.0F, 0.0F);
                playSound(ModSounds.SOUL_SOB.get(), 1.0F, getVoicePitch());
            }
        }
        if (entityData.get(PENA) == BEG && begging > 0) {
            Player near = level().getNearestPlayer(this, 12.0);
            if (near != null) {
                getLookControl().setLookAt(near);
            }
        }
        setYBodyRot(yBodyRot);
    }

    /** Un demonio le pego. No muere de eso: esa es la pena. */
    void whipped() {
        triggerAnim("golpe", "golpe");
        playSound(ModSounds.SOUL_HURT.get(), 1.0F, getVoicePitch());
        hurtMarked = true;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.2, getZ(), 12, 0.2, 0.4, 0.2, 0.02);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return (source.getEntity() instanceof Player || source.isCreativePlayer() || source.getEntity() == null) && super.hurt(source, amount);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel level) {
            if (deathTime == 1) {
                level.playSound(null, blockPosition(), ModSounds.SOUL_FREE.get(), getSoundSource(), 1.0F, 1.0F);
            }
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.0 + deathTime * 0.03, getZ(), 1, 0.25, 0.5, 0.25, 0.02);
            if (deathTime >= 34) {
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 14, 0.2, 0.6, 0.2, 0.05);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 520;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return (entityData.get(PENA) == 1 ? ModSounds.SOUL_SOB : ModSounds.SOUL_MOAN).get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SOUL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null; // suena en tickDeath: no grita, descansa
    }

    @Override
    public float getVoicePitch() {
        return 0.82F + Math.floorMod(getId(), 9) * 0.045F; // cada una tiene su voz
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "cuerpo", 6, state -> {
            if (deathTime > 0) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.alma.muerte"));
            }
            int pena = entityData.get(PENA);
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.alma." + PENAS.get(pena == WALK && !state.isMoving() ? STILL : pena)));
        }));
        controllers.add(new AnimationController<>(this, "golpe", 3, state -> PlayState.STOP)
                .triggerableAnim("golpe", RawAnimation.begin().thenPlay("animation.alma.golpe")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
