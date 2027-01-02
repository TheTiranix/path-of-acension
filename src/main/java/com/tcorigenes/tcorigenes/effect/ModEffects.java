// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import com.tcorigenes.tcorigenes.core.AutomataBattery;
import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Enzima Acuatica: efecto beneficioso que vuelve al Ender Warrior inmune a TODO daño por agua
 * (nadar, lluvia, beber agua/pociones, ahogo). Es solo el marcador: las reglas que lo consultan
 * estan en ModEvents y EnderWarriorRules. Se consigue con una pocion (ver TCOrigenes#commonSetup).
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, TCOrigenes.MOD_ID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(ForgeRegistries.POTIONS, TCOrigenes.MOD_ID);

    private static class MarkerEffect extends MobEffect {
        MarkerEffect(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    public static final RegistryObject<MobEffect> AQUATIC_ENZYME = EFFECTS.register("enzima_acuatica", () -> new MarkerEffect(0x2A6BFF));

    /** No tener sed: la barra queda llena mientras dura. */
    public static final RegistryObject<MobEffect> NO_THIRST = EFFECTS.register("sin_sed", () -> new MarkerEffect(0x3FC9D6) {
        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof ServerPlayer player && TanCompat.isLoaded()) {
                TanCompat.fillThirst(player);
            }
        }
    });

    /** La estamina de ParCool baja un 20% mas despacio por nivel, uno encima del otro, y desde el nivel 10 no baja (ver TirelessMixin). */
    public static final RegistryObject<MobEffect> TIRELESS = EFFECTS.register("incansable", () -> new MarkerEffect(0xF2B632));

    /** Solo el icono y lo que le queda: lo demas lo hace ability.ArcaneApotheosis. */
    public static final RegistryObject<MobEffect> APOTHEOSIS = EFFECTS.register("apoteosis", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x8A5CFF) {
    });

    /** La falta de aire de la Luna: un poco menos de fuerza y de velocidad. El mareo, el daño y la muerte los pone realm.MoonHazards. */
    public static final RegistryObject<MobEffect> HYPOXIA = EFFECTS.register("hipoxia", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x6F8FC8) {
    }.addAttributeModifier(Attributes.ATTACK_DAMAGE, "5b1f1c30-0a52-4b1e-9d2a-7e1a00000061", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b1f1c30-0a52-4b1e-9d2a-7e1a00000062", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** Por dejar que el neon explote (realm.NeonMining): la carga queda en el cuerpo, saca un poco de vida cada tanto y los musculos no responden. */
    public static final RegistryObject<MobEffect> NEON_INTOXICATION = EFFECTS.register("neon_intoxication", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x3CF2FF) {
        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 40 == 0;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            entity.hurt(entity.damageSources().magic(), 2.0F + amplifier);
            if (entity.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY(0.5), entity.getZ(), 16, 0.3, 0.6, 0.3, 0.3);
            }
        }
    }.addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b1f1c30-0a52-4b1e-9d2a-7e1a000000c5", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "5b1f1c30-0a52-4b1e-9d2a-7e1a000000c6", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** Por mirar al sol de Ashen Realm (realm.AshenHazards). La mancha la dibuja client.SunGlare. */
    public static final RegistryObject<MobEffect> BURNT_SIGHT = EFFECTS.register("vista_quemada", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFFB84A) {
    });

    public static final RegistryObject<Potion> AQUATIC_ENZYME_POTION = POTIONS.register("enzima_acuatica",
            () -> new Potion("enzima_acuatica", new MobEffectInstance(AQUATIC_ENZYME.get(), 20 * 60 * 3)));

    public static final RegistryObject<Potion> NO_THIRST_POTION = POTIONS.register("sin_sed",
            () -> new Potion("sin_sed", new MobEffectInstance(NO_THIRST.get(), 20 * 60 * 8)));

    public static final RegistryObject<Potion> TIRELESS_POTION = POTIONS.register("incansable",
            () -> new Potion("incansable", new MobEffectInstance(TIRELESS.get(), 20 * 60 * 8)));

    /** Cuanto gasta de verdad algo que costaba amount; lo que no llega a uno entero sale a suerte, para que lo que cuesta de a uno tambien rinda. */
    public static int effort(Player player, int amount) {
        if (AutomataBattery.isAutomata(player)) {
            return 0; // no se cansa: lo suyo es la bateria
        }
        MobEffectInstance tireless = player.getEffect(TIRELESS.get());
        if (tireless == null || amount <= 0) {
            return amount;
        }
        double left = tireless.getAmplifier() >= 9 ? 0.0 : amount * Math.pow(0.8, tireless.getAmplifier() + 1);
        return (int) left + (player.getRandom().nextDouble() < left - (int) left ? 1 : 0);
    }

    private ModEffects() {
    }

    public static void register(IEventBus modEventBus) {
        EFFECTS.register(modEventBus);
        POTIONS.register(modEventBus);
    }
}
