// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Lo que vive en las cuatro dimensiones sin fin: una sola clase, y cada especie es un renglon. Modelos de tools/realm_models/criaturas.py. */
public class RealmCreature extends PathfinderMob implements GeoEntity {
    private enum Way {
        SWIM, FLY, WALK
    }

    public enum Species {
        /** El rape: la luz la lleva el, y atras viene la boca. */
        RAPE_ABISAL(Way.SWIM, true, 2.4F, 2.2F, 1.6F, 90, 14, 1.1, 0x131A33, 0x8CFFEE, () -> SoundEvents.ELDER_GUARDIAN_AMBIENT, () -> SoundEvents.GUARDIAN_HURT),
        PEZ_PELICANO(Way.SWIM, true, 1.8F, 1.6F, 1.3F, 70, 11, 1.3, 0x0B0F1F, 0xC58CFF, () -> SoundEvents.GUARDIAN_AMBIENT, () -> SoundEvents.GUARDIAN_HURT),
        MEDUSA_CORONA(Way.SWIM, false, 2.0F, 3.0F, 1.5F, 30, 0, 0.35, 0x3A2670, 0x9DFFF0, () -> null, () -> SoundEvents.SLIME_HURT),
        CENTINELA(Way.FLY, true, 1.5F, 2.0F, 1.2F, 60, 9, 1.0, 0x4A566A, 0xFF3CAA, () -> SoundEvents.BEACON_AMBIENT, () -> SoundEvents.IRON_GOLEM_HURT),
        CHATARRERO(Way.WALK, true, 1.4F, 1.9F, 1.1F, 80, 12, 0.33, 0x6E4A30, 0xFFA032, () -> SoundEvents.PISTON_EXTEND, () -> SoundEvents.IRON_GOLEM_HURT),
        TRAJE_VACIO(Way.WALK, true, 0.8F, 2.2F, 0.95F, 85, 13, 0.21, 0xD4D4D0, 0xCE9634, () -> SoundEvents.PLAYER_BREATH, () -> SoundEvents.ARMOR_EQUIP_LEATHER),
        TARDIGRADO(Way.WALK, false, 2.8F, 2.6F, 1.6F, 120, 0, 0.13, 0xBAAEA4, 0x4A1E42, () -> SoundEvents.SNIFFER_IDLE, () -> SoundEvents.SNIFFER_HURT),
        ESCORPION_SOLAR(Way.WALK, true, 2.4F, 1.7F, 1.25F, 100, 15, 0.30, 0xE2D6C0, 0xFFBE50, () -> SoundEvents.SPIDER_AMBIENT, () -> SoundEvents.SPIDER_HURT),
        MANTA_DE_ARENA(Way.FLY, false, 2.4F, 0.9F, 1.5F, 45, 0, 0.8, 0xE8DCC4, 0x967868, () -> SoundEvents.PHANTOM_FLAP, () -> SoundEvents.PHANTOM_HURT);

        public final String id = name().toLowerCase(Locale.ROOT);
        /** Cuanto se agranda el modelo al dibujarlo. */
        public final float scale;
        private final Way way;
        private final boolean hostile;
        private final float width;
        private final float height;
        private final double health;
        private final double damage;
        private final double speed;
        private final int back;
        private final int spots;
        private final Supplier<SoundEvent> voice;
        private final Supplier<SoundEvent> pain;

        Species(Way way, boolean hostile, float width, float height, float scale, double health, double damage, double speed, int back, int spots, Supplier<SoundEvent> voice, Supplier<SoundEvent> pain) {
            this.way = way;
            this.hostile = hostile;
            this.width = width;
            this.height = height;
            this.scale = scale;
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.back = back;
            this.spots = spots;
            this.voice = voice;
            this.pain = pain;
        }

        private MobCategory category() {
            return hostile ? MobCategory.MONSTER : way == Way.SWIM ? MobCategory.WATER_AMBIENT : way == Way.FLY ? MobCategory.AMBIENT : MobCategory.CREATURE;
        }

        /** Solo los que caminan tienen una animacion para cuando estan parados. */
        private boolean rests() {
            return way == Way.WALK;
        }
    }

    public static final Map<Species, RegistryObject<EntityType<RealmCreature>>> TYPES = new EnumMap<>(Species.class);
    public static final Map<Species, RegistryObject<Item>> EGGS = new EnumMap<>(Species.class);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Species species;

    private RealmCreature(EntityType<RealmCreature> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        xpReward = species.hostile ? 15 : 3;
        if (species.way == Way.SWIM) {
            moveControl = new SmoothSwimmingMoveControl(this, 60, 8, 0.02F, 0.1F, true);
            lookControl = new SmoothSwimmingLookControl(this, 10);
            setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        } else if (species.way == Way.FLY) {
            moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(true);
        }
        navigation = createNavigation(level); // el constructor de Mob la arma antes de saber la especie
        if (!level.isClientSide) {
            goals();
        }
    }

    /** Hay que llamarlo durante el alta, para que se llenen los registros. */
    public static void register() {
        for (Species species : Species.values()) {
            TYPES.put(species, ModEntityTypes.ENTITY_TYPES.register(species.id, () -> EntityType.Builder.<RealmCreature>of((type, level) -> new RealmCreature(type, level, species), species.category())
                    .sized(species.width, species.height).clientTrackingRange(8).build(species.id)));
            EGGS.put(species, ModItems.ITEMS.register(species.id + "_spawn_egg", () -> new ForgeSpawnEggItem(TYPES.get(species), species.back, species.spots, new Item.Properties())));
        }
    }

    public static AttributeSupplier attributes(Species species) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, species.health).add(Attributes.ATTACK_DAMAGE, species.damage).add(Attributes.MOVEMENT_SPEED, species.speed)
                .add(Attributes.FLYING_SPEED, species.speed * 0.5).add(Attributes.FOLLOW_RANGE, 28.0).add(Attributes.KNOCKBACK_RESISTANCE, species.width > 2.0F ? 0.6 : 0.2).build();
    }

    public static void placements(SpawnPlacementRegisterEvent event) {
        TYPES.forEach((species, type) -> event.register(type.get(), species.way == Way.SWIM ? SpawnPlacements.Type.IN_WATER : species.way == Way.FLY ? SpawnPlacements.Type.NO_RESTRICTIONS : SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (kind, level, reason, pos, random) -> (!species.hostile || level.getDifficulty() != Difficulty.PEACEFUL) && fits(species, level, pos),
                SpawnPlacementRegisterEvent.Operation.REPLACE));
    }

    private static boolean fits(Species species, LevelReader level, BlockPos pos) {
        return switch (species.way) {
            case SWIM -> level.getFluidState(pos).is(Fluids.WATER) && level.getFluidState(pos.above(2)).is(Fluids.WATER);
            case FLY -> level.canSeeSky(pos) && pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) + 20;
            case WALK -> level.getBlockState(pos.below()).isSolidRender(level, pos.below());
        };
    }

    private void goals() {
        if (species.hostile) {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, species.way == Way.WALK ? 1.25 : 1.4, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        } else {
            goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        }
        goalSelector.addGoal(5, switch (species.way) {
            case SWIM -> new RandomSwimmingGoal(this, 1.0, 10);
            case FLY -> new WaterAvoidingRandomFlyingGoal(this, 1.0);
            case WALK -> new RandomStrollGoal(this, 1.0, 60);
        });
        if (species.way == Way.WALK) {
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 9.0F));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (species == null) {
            return super.createNavigation(level);
        }
        if (species.way == Way.FLY) {
            FlyingPathNavigation flying = new FlyingPathNavigation(this, level);
            flying.setCanFloat(true);
            return flying;
        }
        return species.way == Way.SWIM ? new WaterBoundPathNavigation(this, level) : super.createNavigation(level);
    }

    @Override
    public void travel(Vec3 way) {
        if (species.way == Way.SWIM && isEffectiveAi() && isInWater()) {
            moveRelative(getSpeed(), way);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(way);
        }
    }

    @Override
    public MobType getMobType() {
        return species.way == Way.SWIM ? MobType.WATER : super.getMobType();
    }

    /** En el agua, en el vacio o en el humo: ninguno de estos se ahoga. */
    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    /** Un Mob cualquiera no puede nacer adentro del agua. */
    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return species.way == Way.SWIM ? level.isUnobstructed(this) : super.checkSpawnObstruction(level);
    }

    @Override
    public boolean isPushedByFluid() {
        return species.way == Way.WALK;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return species.way == Way.WALK && super.causeFallDamage(distance * 0.4F, multiplier, source);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("cuerpo", "atacar");
        return super.doHurtTarget(target);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return species.hostile;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return species.category() != MobCategory.CREATURE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return species.voice.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    public float getVoicePitch() {
        return 0.62F + random.nextFloat() * 0.14F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return species.pain.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species.pain.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String base = "animation." + species.id + ".";
        RawAnimation move = RawAnimation.begin().thenLoop(base + "mover"), rest = RawAnimation.begin().thenLoop(base + "quieto");
        AnimationController<RealmCreature> body = new AnimationController<>(this, "cuerpo", 5, state -> state.setAndContinue(species.rests() && !state.isMoving() ? rest : move));
        if (species.hostile) {
            body.triggerableAnim("atacar", RawAnimation.begin().thenPlay(base + "atacar"));
        }
        controllers.add(body);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
