// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.dream;

import com.tcorigenes.tcorigenes.hell.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * El Hombre Alargado, el de la paralisis del sueño. Primero se lo ve parado a lo lejos, mirando, y cuando uno lo mira un rato ya no esta. Despues acosa: se acerca por la espalda mientras no lo miran, y
 * mirado se queda quieto. Y al final se endereza, grita y corre. Todavia no aparece en ningun lado: solo con /summon o con su huevo. Modelo de tools/hell_models/alargado.py.
 */
public class HombreAlargadoEntity extends Monster implements GeoEntity {
    public enum Phase {
        WATCH, STALK, RISE, RUSH
    }

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(HombreAlargadoEntity.class, EntityDataSerializers.INT);
    /** Cuantas veces se deja ver de lejos, y cuantas se acerca, antes de pasar a lo siguiente. */
    private static final int SIGHTINGS = 3, VISITS = 3;
    /** Lo que mas dura el acoso, lo que tarda en enderezarse y lo que corre antes de rendirse por un rato. */
    private static final int STALKS = 20 * 75, RISES = 34, RUSHES = 20 * 28;
    /** Cuanto aguanta que lo miren, de lejos y de cerca. */
    private static final int STARE = 34, STARE_CLOSE = 40;
    /** Los zarpazos: en que tick de la animacion lastiman, lo que duran y el descanso. */
    private static final int FIRST = 7, SECOND = 9, SWING = 14, REST = 5;
    private static final double REACH = 2.3;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int time;
    private int count;
    private int stared;
    private int swing;
    private int path;
    private int alone;

    public HombreAlargadoEntity(EntityType<? extends HombreAlargadoEntity> type, Level level) {
        super(type, level);
        xpReward = 40;
        setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 160.0).add(Attributes.ATTACK_DAMAGE, 12.0).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.FOLLOW_RANGE, 80.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null)); // sabe donde esta aunque no lo vea
    }

    public Phase phase() {
        return Phase.values()[Mth.clamp(entityData.get(PHASE), 0, 3)];
    }

    private void enter(Phase phase) {
        entityData.set(PHASE, phase.ordinal());
        time = 0;
        count = 0;
        stared = 0;
        swing = 0;
        path = 0;
        setAggressive(phase == Phase.RUSH);
        getNavigation().stop();
    }

    // ------------------------------------------------------------------ lo que hace

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity prey = getTarget();
        if (prey == null || !prey.isAlive()) {
            if (phase() != Phase.WATCH && ++alone > 60) { // recien cargado tarda un momento en encontrar a quien seguia
                enter(Phase.WATCH);
            }
            return;
        }
        alone = 0;
        time++;
        getLookControl().setLookAt(prey, 40.0F, 40.0F);
        switch (phase()) {
            case WATCH -> watch(prey);
            case STALK -> stalk(prey);
            case RISE -> {
                face(prey);
                if (time >= RISES) {
                    enter(Phase.RUSH);
                }
            }
            case RUSH -> rush(prey);
        }
    }

    /** Parado a lo lejos. Mirarlo un rato, o acercarse, hace que ya no este. */
    private void watch(LivingEntity prey) {
        getNavigation().stop();
        face(prey);
        double far = distanceTo(prey);
        boolean watched = isWatched(prey);
        stared = watched ? stared + 1 : Math.max(0, stared - 1);
        if (stared > STARE || far < 15.0) {
            count++;
            if (count >= SIGHTINGS) {
                vanish(prey, 20.0, 28.0, false);
                enter(Phase.STALK);
            } else {
                vanish(prey, 26.0, 42.0, true);
                stared = 0;
            }
        } else if (!watched && (far > 60.0 || time % 260 == 0)) { // no lo encontro: prueba en otro lado, cada vez mas a la vista
            vanish(prey, 24.0, 38.0, true);
        } else if (time % 150 == 60) {
            whisper(prey, 0.35F);
        }
    }

    /** Se acerca por atras. Mirado se queda quieto, como si siempre hubiera estado ahi. */
    private void stalk(LivingEntity prey) {
        if (count >= VISITS || time > STALKS) {
            rise();
            return;
        }
        double far = distanceTo(prey);
        if (isWatched(prey)) {
            getNavigation().stop();
            face(prey);
            if (++stared > STARE_CLOSE) {
                leave(prey);
            }
            return;
        }
        stared = Math.max(0, stared - 2);
        if (--path <= 0) {
            path = 10;
            if (!getNavigation().moveTo(prey, far > 12.0 ? 0.85 : 0.55) && time % 100 > 80) {
                vanish(prey, 12.0, 20.0, false); // no tiene por donde llegar: aparece de otro lado
            }
        }
        if (far < 9.0 && time % 45 == 0) {
            playSound(ModSounds.ALARGADO_BREATH.get(), 0.9F, 0.9F + random.nextFloat() * 0.15F);
        } else if (time % 130 == 0) {
            whisper(prey, 0.6F);
        }
        if (far < REACH + 0.8) { // lo roza, y ya no esta
            prey.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.25F);
            prey.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0, false, false));
            whisper(prey, 1.0F);
            leave(prey);
        }
    }

    private void leave(LivingEntity prey) {
        count++;
        stared = 0;
        vanish(prey, 15.0, 24.0, false);
    }

    private void rise() {
        enter(Phase.RISE);
        triggerAnim("cuerpo", "erguirse");
        playSound(ModSounds.ALARGADO_SCREAM.get(), 3.0F, 0.95F + random.nextFloat() * 0.1F);
    }

    /** Corre desesperado, pegando zarpazos sin parar de correr. */
    private void rush(LivingEntity prey) {
        double far = distanceTo(prey);
        if (swing > 0) {
            if ((--swing == SWING + REST - FIRST || swing == SWING + REST - SECOND) && isInReach(prey)) {
                prey.invulnerableTime = 0; // son dos golpes, uno con cada brazo
                prey.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F);
            }
        } else if (far < REACH + 1.2 && hasLineOfSight(prey)) {
            swing = SWING + REST;
            triggerAnim("cuerpo", "atacar");
        }
        if (far < REACH - 0.3 && hasLineOfSight(prey)) { // tiene los brazos largos: no se le mete adentro
            getNavigation().stop();
        } else if (--path <= 0) {
            path = 4;
            if (!getNavigation().moveTo(prey, 1.12) && time % 40 == 0) {
                vanish(prey, 6.0, 12.0, false);
            }
        }
        if (far < 4.0) {
            face(prey);
        }
        if (time % 60 == 30) {
            playSound(ModSounds.ALARGADO_SCREAM.get(), 1.6F, 1.15F + random.nextFloat() * 0.25F);
        }
        if (time > RUSHES) {
            vanish(prey, 28.0, 42.0, true);
            enter(Phase.WATCH);
        }
    }

    private boolean isInReach(LivingEntity prey) {
        Vec3 to = prey.position().subtract(position());
        return to.horizontalDistance() < REACH + (getBbWidth() + prey.getBbWidth()) * 0.5 && Math.abs(to.y) < 3.0 && to.normalize().dot(Vec3.directionFromRotation(0.0F, yBodyRot)) > 0.1;
    }

    private void face(LivingEntity prey) {
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Mth.atan2(getX() - prey.getX(), prey.getZ() - getZ())), 25.0F));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Si lo tiene en la pantalla y no hay nada en el medio. */
    private boolean isWatched(LivingEntity prey) {
        Vec3 to = position().add(0.0, getBbHeight() * 0.6, 0.0).subtract(prey.getEyePosition());
        return prey.getViewVector(1.0F).dot(to.normalize()) > 0.68 && prey.hasLineOfSight(this) && !prey.hasEffect(MobEffects.BLINDNESS);
    }

    private void whisper(LivingEntity prey, float volume) {
        if (prey instanceof ServerPlayer player) { // solo lo escucha el
            player.playNotifySound(ModSounds.ALARGADO_WHISPER.get(), SoundSource.HOSTILE, volume, 0.85F + random.nextFloat() * 0.2F);
        }
    }

    // ------------------------------------------------------------------ desaparecer

    /** Ya no esta ahi: esta en otro lado, a esa distancia. inSight: donde se lo pueda ver; si no, donde no este mirando. */
    private void vanish(LivingEntity prey, double near, double far, boolean inSight) {
        Vec3 best = null;
        for (int i = 0; i < 28; i++) {
            double away = near + random.nextDouble() * (far - near);
            double angle = Math.toRadians(prey.getYRot()) + Math.PI / 2 + (inSight ? (random.nextDouble() - 0.5) * 2.6 : Math.PI + (random.nextDouble() - 0.5) * 2.4);
            Vec3 spot = stand(prey.getX() + Math.cos(angle) * away, prey.getY(), prey.getZ() + Math.sin(angle) * away);
            if (spot == null) {
                continue;
            }
            best = spot;
            if (!inSight || level().clip(new ClipContext(prey.getEyePosition(), spot.add(0.0, 2.2, 0.0), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, prey)).getType() == HitResult.Type.MISS) {
                break;
            }
        }
        if (best != null && level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.6, getZ(), 34, 0.3, 1.1, 0.3, 0.01);
            getNavigation().stop();
            teleportTo(best.x, best.y, best.z);
            setDeltaMovement(Vec3.ZERO);
            face(prey);
        }
    }

    /** El piso de esa columna donde entra parado, cerca de esa altura; null si no hay. */
    @Nullable
    private Vec3 stand(double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), 0, Mth.floor(z));
        if (!level().isLoaded(pos.setY(Mth.floor(y)))) {
            return null;
        }
        int open = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        for (int by = Math.min(Mth.floor(y) + 9, Math.max(open, Mth.floor(y) + 2)); by > y - 14; by--) {
            BlockState floor = level().getBlockState(pos.setY(by - 1));
            if (floor.isFaceSturdy(level(), pos, Direction.UP) && floor.getFluidState().isEmpty()) {
                Vec3 at = new Vec3(pos.getX() + 0.5, by, pos.getZ() + 0.5);
                if (level().noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(at))) {
                    return at;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ lo demas

    /** Pegarle antes de tiempo le acaba la paciencia. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive() && phase().ordinal() < Phase.RISE.ordinal() && source.getEntity() instanceof LivingEntity) {
            rise();
        }
        return hurt;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.92F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Mientras acosa no se lo oye caminar. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (phase() == Phase.RUSH) {
            super.playStepSound(pos, state);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ALARGADO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ALARGADO_SCREAM.get();
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 26 && !level().isClientSide() && !isRemoved()) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.3, getZ(), 50, 0.7, 0.1, 0.7, 0.02);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", entityData.get(PHASE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        enter(Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, 3)]); // con /summon ... {Phase:3} ya nace corriendo
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String base = "animation.hombre_alargado.";
        RawAnimation still = RawAnimation.begin().thenLoop(base + "quieto"), walk = RawAnimation.begin().thenLoop(base + "mover"), run = RawAnimation.begin().thenLoop(base + "correr"),
                die = RawAnimation.begin().thenPlayAndHold(base + "muerte");
        controllers.add(new AnimationController<>(this, "cuerpo", 5, state -> state.setAndContinue(deathTime > 0 ? die : !state.isMoving() ? still : phase() == Phase.RUSH ? run : walk))
                .triggerableAnim("erguirse", RawAnimation.begin().thenPlay(base + "erguirse")).triggerableAnim("atacar", RawAnimation.begin().thenPlay(base + "atacar")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
