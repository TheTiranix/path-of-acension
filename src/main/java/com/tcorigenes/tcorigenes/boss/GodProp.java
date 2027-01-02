// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import java.util.HashSet;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static java.util.Map.entry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Lo que un dios tira o deja colgado en el aire. Que es lo dice KIND, que es el nombre de su modelo (geo/god_KIND.geo.json, animacion "animation.KIND.girar").
 * Con velocidad es un proyectil que puede ir buscando a alguien; quieto, se apaga solo cuando se le acaba el tiempo.
 */
public class GodProp extends Projectile implements GeoEntity {
    static final String ORBE = "orbe", BRASA = "brasa", PLUMA = "pluma", OJO = "ojo", ESPADA = "espada_luz", COMETA = "cometa", FLECHA = "flecha", HOJA = "hoja", RAIZ = "raiz",
            MEDIALUNA = "medialuna", LUNA = "luna_menor", RUEDA = "rueda", ESPINA = "espina", MANO = "mano", ESPADA_PATER = "espada_pater";

    /** Cuanto dobla por tick el que busca a alguien, hasta que velocidad llega, a cuanto alcanza al explotar, que estela deja y que le hace al que toca. */
    private record Kind(double turn, double pace, double blast, ParticleOptions trail, Consumer<LivingEntity> touch) {
    }

    private static final Consumer<LivingEntity> NOTHING = hit -> {
    }, POISON = hit -> hit.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1)),
            WITHER = hit -> hit.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1)), HOLD = hit -> hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 4)),
            DARK = hit -> hit.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0));
    private static final Kind FIRE = new Kind(0.09, 1.3, 1.8, ParticleTypes.FLAME, hit -> hit.setSecondsOnFire(4));
    private static final Map<String, Kind> KINDS = Map.ofEntries(entry(OJO, new Kind(0.13, 0.75, 3.0, ParticleTypes.PORTAL, NOTHING)),
            entry(ESPADA, new Kind(0.0, 1.5, 2.2, ParticleTypes.END_ROD, NOTHING)), entry(COMETA, new Kind(0.1, 1.0, 2.6, ParticleTypes.END_ROD, NOTHING)),
            entry(FLECHA, new Kind(0.0, 2.2, 1.6, ParticleTypes.HAPPY_VILLAGER, POISON)), entry(HOJA, new Kind(0.11, 0.95, 1.6, ParticleTypes.CHERRY_LEAVES, POISON)),
            entry(RAIZ, new Kind(0.0, 0.0, 1.5, ParticleTypes.COMPOSTER, POISON)),
            entry(MEDIALUNA, new Kind(0.12, 1.2, 1.8, ParticleTypes.END_ROD, NOTHING)), entry(LUNA, new Kind(0.0, 1.8, 3.2, ParticleTypes.END_ROD, DARK)),
            entry(RUEDA, new Kind(0.1, 1.1, 2.2, ParticleTypes.GLOW, NOTHING)), entry(ESPINA, new Kind(0.06, 1.6, 1.3, ParticleTypes.GLOW, WITHER)),
            entry(MANO, new Kind(0.0, 0.0, 1.6, ParticleTypes.GLOW, HOLD)), entry(ESPADA_PATER, new Kind(0.0, 1.9, 0.9, ParticleTypes.END_ROD, NOTHING)));
    /** Los que brotan del piso: avisan, salen de golpe y se vuelven a meter. */
    private static final Set<String> SPROUTS = Set.of(RAIZ, MANO);
    private static final int WARNING = 13, SPROUT = 40;
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(GodProp.class, EntityDataSerializers.STRING);
    /** Lo que tira la forma final es de su tamaño. */
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GodProp.class, EntityDataSerializers.FLOAT);
    private static final float GIANT = 3.0F;
    private static final int FLIGHT = 120;
    /** Cuando empieza a buscar. */
    private static final int LOOSE = 12;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private float damage;
    private int life = FLIGHT;
    @Nullable
    private LivingEntity prey;
    /** Cuantos ticks va para adelante lo que despues vuelve a la mano de su dueño; y a los que ya corto en este viaje. */
    private static final int OUTWARD = 20;
    private boolean returning;
    private final Set<LivingEntity> cut = new HashSet<>();

    public GodProp(EntityType<? extends GodProp> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static GodProp make(ServerLevel level, LivingEntity owner, String kind, Vec3 at) {
        GodProp prop = new GodProp(ModEntityTypes.GOD_PROP.get(), level);
        prop.setOwner(owner);
        prop.entityData.set(KIND, kind);
        prop.entityData.set(SIZE, owner instanceof GodBossEntity god && god.last() ? GIANT : 1.0F);
        prop.setPos(at);
        return prop;
    }

    static GodProp hang(ServerLevel level, LivingEntity owner, String kind, Vec3 at, int life) {
        GodProp prop = make(level, owner, kind, at);
        prop.life = life;
        level.addFreshEntity(prop);
        return prop;
    }

    static void shoot(ServerLevel level, LivingEntity owner, String kind, Vec3 from, Vec3 speed, float damage, @Nullable LivingEntity prey) {
        GodProp prop = make(level, owner, kind, from);
        prop.damage = damage;
        prop.prey = prey;
        prop.setDeltaMovement(speed);
        level.addFreshEntity(prop);
    }

    /** Algo que va, corta a los que cruza y vuelve solo a su dueño: desaparece cuando lo agarra. */
    static GodProp hurl(ServerLevel level, LivingEntity owner, String kind, Vec3 from, Vec3 speed, float damage) {
        GodProp prop = make(level, owner, kind, from);
        prop.damage = damage;
        prop.setDeltaMovement(speed);
        level.addFreshEntity(prop);
        return prop;
    }

    public boolean comesBack() {
        return ESPADA_PATER.equals(kind());
    }

    private void roundTrip(ServerLevel level, Vec3 speed) {
        Vec3 hand = getOwner().position().add(0.0, getOwner().getBbHeight() * 0.65, 0.0), way = hand.subtract(position());
        BlockHitResult wall = level.clip(new ClipContext(position(), position().add(speed), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (!returning && wall.getType() != HitResult.Type.MISS && wall.getDirection() == Direction.UP) { // el piso no la frena: sigue a ras
            speed = new Vec3(speed.x, 0.0, speed.z);
            setDeltaMovement(speed);
        } else if (!returning && (tickCount > OUTWARD || wall.getType() != HitResult.Type.MISS)) {
            returning = true;
            cut.clear();
            level.playSound(null, blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
        if (returning) {
            double pace = Math.min(traits().pace(), speed.length() + 0.1);
            if (way.length() <= pace + 1.0) {
                discard();
                return;
            }
            speed = way.normalize().scale(pace);
            setDeltaMovement(speed);
            hasImpulse = true;
        }
        setPos(position().add(speed));
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.6, 0.4, 1.6).expandTowards(speed.scale(-1.0)),
                e -> getOwner() instanceof GodBossEntity god && e != god && god.isFoe(e) && !cut.contains(e))) { // gira: corta a lo ancho de la hoja
            cut.add(near);
            near.invulnerableTime = 0;
            near.hurt(damageSources().mobProjectile(this, (LivingEntity) getOwner()), damage);
        }
        if (tickCount % 4 == 0) {
            level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 0.6F);
        }
    }

    /** Algo que brota del piso en ese lugar: al que siga ahi cuando sale lo lastima y lo levanta. */
    static void sprout(ServerLevel level, LivingEntity owner, String kind, Vec3 at, float damage) {
        GodProp prop = make(level, owner, kind, at);
        prop.damage = damage;
        prop.life = SPROUT;
        level.addFreshEntity(prop);
    }

    public String kind() {
        return this.entityData.get(KIND);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    /** A cuanto alcanza: crece menos que lo que se ve, para que se pueda esquivar. */
    private double blast() {
        return traits().blast() * (1.0 + size()) * 0.5;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(size());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) {
            refreshDimensions();
        }
    }

    public boolean sprouts() {
        return SPROUTS.contains(kind());
    }

    private Kind traits() {
        return KINDS.getOrDefault(kind(), FIRE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(KIND, BRASA);
        this.entityData.define(SIZE, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 speed = getDeltaMovement();
        if (!(level() instanceof ServerLevel level)) {
            setPos(position().add(speed));
            level().addParticle(traits().trail(), getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, 0.01, 0.0);
            return;
        }
        if (tickCount > life && prey != null) {
            burst(level);
            return;
        }
        if (tickCount > life || getOwner() == null || !getOwner().isAlive()) {
            discard();
            return;
        }
        if (comesBack()) {
            roundTrip(level, speed);
            return;
        }
        if (speed.lengthSqr() < 1.0E-4) {
            if (sprouts() && tickCount == WARNING) {
                for (LivingEntity near : touched(level, getBoundingBox().inflate(blast() - 0.4, 0.0, blast() - 0.4).expandTowards(0.0, 3.0, 0.0))) {
                    if (kind().equals(RAIZ)) { // la raiz levanta; la mano agarra
                        near.setDeltaMovement(near.getDeltaMovement().x, Math.max(near.getDeltaMovement().y, 0.75), near.getDeltaMovement().z); // varias juntas no lo tiran mas alto
                        near.hurtMarked = true;
                    }
                }
                level.playSound(null, blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
            return;
        }
        if (prey != null && prey.isAlive() && tickCount > LOOSE) {
            double pace = Math.min(traits().pace() * (size() > 1.0F ? 1.6 : 1.0), speed.length() * 1.03);
            speed = speed.normalize().lerp(prey.getBoundingBox().getCenter().subtract(position()).normalize(), traits().turn()).normalize().scale(pace);
            setDeltaMovement(speed);
            hasImpulse = true;
        }
        Vec3 from = position(), to = from.add(speed);
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        EntityHitResult struck = ProjectileUtil.getEntityHitResult(level, this, from, to, getBoundingBox().expandTowards(speed).inflate(1.0),
                e -> e instanceof LivingEntity living && living.isAlive() && getOwner() instanceof GodBossEntity god && living != god && god.isFoe(living));
        setPos(to);
        if (struck != null || wall.getType() != HitResult.Type.MISS) {
            burst(level);
        }
    }

    private void burst(ServerLevel level) {
        touched(level, getBoundingBox().inflate(blast()));
        level.sendParticles(traits().trail(), getX(), getY(), getZ(), 40, 0.4 * size(), 0.4 * size(), 0.4 * size(), 0.15);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), (int) (2 * size()), 0.3 * size(), 0.3 * size(), 0.3 * size(), 0.0);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 1.5F);
        discard();
    }

    /** Lastima a los que pelean con el dios en esa zona. */
    private List<LivingEntity> touched(ServerLevel level, AABB zone) {
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, zone, e -> getOwner() instanceof GodBossEntity god && e != god && god.isFoe(e));
        for (LivingEntity near : hit) {
            near.invulnerableTime = 0;
            near.hurt(damageSources().mobProjectile(this, (LivingEntity) getOwner()), damage);
            traits().touch().accept(near);
        }
        return hit;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "girar", 0, state -> state.setAndContinue(sprouts() ? RawAnimation.begin().thenPlayAndHold("animation." + kind() + ".brotar") : RawAnimation.begin().thenLoop("animation." + kind() + ".girar"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
