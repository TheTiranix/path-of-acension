// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.heaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Un arcangel de las puertas del Cielo (modelo: tools/hell_models/arcangel.bbmodel). Quien aparece, a quien le habla y a quien persigue lo decide GateGuards; aca
 * esta como vuela y como pega. No se guarda con el mundo: cada puerta vuelve a tener los suyos cuando alguien se acerca.
 */
public class ArchangelEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSTURE = SynchedEntityData.defineId(ArchangelEntity.class, EntityDataSerializers.INT);
    /** Que esta haciendo: de guardia con la espada plantada, volando o peleando con la espada en alto. */
    private static final int GUARDING = 0, FLYING = 1, FIGHTING = 2;
    private static final RawAnimation[] LOOPS = {RawAnimation.begin().thenLoop("animation.arcangel.vigilar"), RawAnimation.begin().thenLoop("animation.arcangel.volar"),
            RawAnimation.begin().thenLoop("animation.arcangel.combate")};
    private static final double SPEED = 1.7, REACH = 5.5;
    /** Entre un golpe y el siguiente, y en que tick de la animacion llega la espada. */
    private static final int SWING = 24, HIT = 11;
    /** Lo que tarda en alzar la espada antes de salir a buscar a alguien. */
    private static final int DRAW = 17;
    /** Su puesto y hacia donde mira; null si solo bajo a buscar a alguien. */
    @Nullable
    private BlockPos post;
    private float facing;
    private int swing, idle, draw;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public ArchangelEntity(EntityType<? extends ArchangelEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.xpReward = 400;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 150_000.0).add(Attributes.ATTACK_DAMAGE, 900.0).add(Attributes.ARMOR, 40.0).add(Attributes.FOLLOW_RANGE, 200.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    void station(@Nullable BlockPos post, float facing) {
        this.post = post;
        this.facing = facing;
        setYRot(facing);
    }

    @Nullable
    BlockPos post() {
        return post;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(POSTURE, GUARDING);
    }

    @Override
    public void tick() {
        super.tick();
        yBodyRot = yHeadRot = getYRot();
        if (level() instanceof ServerLevel level && isAlive()) {
            act(level);
        } else if (level().isClientSide && random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(1.6), getY() + random.nextDouble() * 6.0, getRandomZ(1.6), 0.0, 0.02, 0.0);
        }
    }

    private void act(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target != null && !(target instanceof ServerPlayer player && GateGuards.isHunted(player, this))) {
            setTarget(null);
            target = null;
        }
        if (target != null) {
            idle = 0;
            if (draw < DRAW) { // primero alza la espada
                if (draw++ == 0) {
                    this.entityData.set(POSTURE, FIGHTING);
                    triggerAnim("cuerpo", "alzar");
                    playSound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.5F);
                }
                turn(yawTo(target.position()), 30.0F);
            } else {
                chase(level, target);
            }
            return;
        }
        swing = draw = 0;
        Vec3 home = post == null ? position() : Vec3.atBottomCenterOf(post);
        if (position().distanceToSqr(home) > 0.04) {
            fly(home, facing);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        this.entityData.set(POSTURE, GUARDING);
        if (post == null && ++idle > 100) { // ya no tiene a quien buscar
            HeavenGate.strike(level, blockPosition(), true);
            discard();
            return;
        }
        Player near = level.getNearestPlayer(getX(), getY(), getZ(), 24.0, false);
        turn(near == null || post == null ? facing : yawTo(near.position()), 6.0F);
    }

    private void chase(ServerLevel level, LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        if (to.length() > REACH - 1.5) {
            fly(target.position().subtract(to.normalize().scale(REACH - 2.0)), yawTo(target.position()));
        } else {
            setDeltaMovement(Vec3.ZERO);
            this.entityData.set(POSTURE, FIGHTING);
            turn(yawTo(target.position()), 40.0F);
        }
        if (swing > 0) {
            swing--;
            if (swing == SWING - HIT && to.length() < REACH + 2.0) {
                HeavenGate.strike(level, target.blockPosition(), true);
                target.invulnerableTime = 0;
                target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        } else if (to.length() < REACH) {
            swing = SWING;
            triggerAnim("cuerpo", "castigar");
            playSound(SoundEvents.TRIDENT_THROW, 2.0F, 0.6F);
        }
    }

    private void fly(Vec3 to, float yaw) {
        Vec3 way = to.subtract(position());
        double length = way.length();
        Vec3 step = length <= SPEED ? way : way.scale(SPEED / length);
        setPos(position().add(step));
        setDeltaMovement(Vec3.ZERO);
        this.entityData.set(POSTURE, length > SPEED ? FLYING : getTarget() != null ? FIGHTING : GUARDING);
        turn(length > 3.0 ? yawTo(to) : yaw, 30.0F);
    }

    private float yawTo(Vec3 at) {
        return (float) Math.toDegrees(Math.atan2(at.z - getZ(), at.x - getX())) - 90.0F;
    }

    private void turn(float yaw, float most) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
    }

    /** La palma adelante. */
    void halt() {
        triggerAnim("cuerpo", "advertir");
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer visitor && getTarget() == null) {
            GateGuards.talk(visitor, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            GateGuards.offend(player);
            setTarget(player);
            GateGuards.alert(this, player);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            GateGuards.fallen(this, level);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.0, getZ(), 200, 1.0, 2.5, 1.0, 0.25);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() { // el cuerpo apunta a donde dice el servidor
            }
        };
    }

    @Override
    public void travel(Vec3 input) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ArchangelEntity> body = new AnimationController<>(this, "cuerpo", 4, state -> state.setAndContinue(LOOPS[this.entityData.get(POSTURE)]));
        for (String name : new String[] {"advertir", "alzar", "castigar"}) {
            body.triggerableAnim(name, RawAnimation.begin().thenPlay("animation.arcangel." + name));
        }
        controllers.add(body);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
