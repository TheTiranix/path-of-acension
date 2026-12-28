// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.siege;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tudominio.elementaldamage.ModDamageTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** La magia de los magos de cada reino: de que daño es, como se ve y que mas hace. */
public enum Element {
    LUZ(ModDamageTypes.LIGHT, ParticleTypes.END_ROD, SoundEvents.AMETHYST_BLOCK_CHIME, MobEffects.GLOWING, 100, 0),
    AIRE(ModDamageTypes.AIR, ParticleTypes.CLOUD, SoundEvents.PHANTOM_FLAP, MobEffects.LEVITATION, 14, 1),
    AGUA(ModDamageTypes.WATER_ELEMENTAL, ParticleTypes.SPLASH, SoundEvents.PLAYER_SPLASH, MobEffects.MOVEMENT_SLOWDOWN, 60, 0),
    TIERRA(ModDamageTypes.EARTH, ParticleTypes.CRIT, SoundEvents.ROOTED_DIRT_BREAK, MobEffects.MOVEMENT_SLOWDOWN, 50, 1),
    FUEGO(ModDamageTypes.FIRE_ELEMENTAL, ParticleTypes.FLAME, SoundEvents.BLAZE_SHOOT, null, 0, 0),
    LUNAR(ModDamageTypes.LUNAR, ParticleTypes.WITCH, SoundEvents.ILLUSIONER_CAST_SPELL, MobEffects.WEAKNESS, 80, 0),
    NATURAL(ModDamageTypes.NATURAL, ParticleTypes.COMPOSTER, SoundEvents.AZALEA_LEAVES_BREAK, MobEffects.POISON, 60, 0),
    HIELO(ModDamageTypes.ICE, ParticleTypes.SNOWFLAKE, SoundEvents.GLASS_BREAK, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);

    public final ResourceKey<DamageType> damage;
    public final ParticleOptions particle;
    public final SoundEvent sound;
    private final MobEffect effect;
    private final int lasts;
    private final int level;

    Element(ResourceKey<DamageType> damage, ParticleOptions particle, SoundEvent sound, MobEffect effect, int lasts, int level) {
        this.damage = damage;
        this.particle = particle;
        this.sound = sound;
        this.effect = effect;
        this.lasts = lasts;
        this.level = level;
    }

    public static Element of(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1, TEMPO -> LUZ;
            case PATER_2 -> AIRE;
            case FILIS -> AGUA;
            case DEIROS_1 -> TIERRA;
            case DEIROS_2 -> FUEGO;
            case LUNA -> LUNAR;
            case MEIDRIS_1, MEIDRIS_2 -> NATURAL;
            case NYTHROS_1, NYTHROS_2 -> HIELO;
            case HEREJE -> HIELO;
        };
    }

    public void touch(LivingEntity target) {
        if (this == FUEGO) {
            target.setSecondsOnFire(4);
        } else if (effect != null) {
            target.addEffect(new MobEffectInstance(effect, lasts, level));
        }
    }
}
