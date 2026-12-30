// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core.capability.event;

import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import com.tcorigenes.tcorigenes.hell.ModSounds;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.core.Race;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La rata humana: ni los venenos comunes, ni el wither, ni el hambre de una comida podrida le hacen nada, y se las arregla con un tercio de la comida y el agua. */
@EventBusSubscriber(modid = "tcorigenes")
public final class RatRules {
    /** El sigilo con el que nace (ver core.Stealth). */
    public static final double STEALTH = 10.0;
    /** Lo que se ahorra de hambre y de sed. */
    private static final float SPARES = 0.65F;
    private static final Set<MobEffect> IMMUNE = Set.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.HUNGER);
    /** El cansancio de hambre y de sed que tenia el tick anterior. */
    private static final Map<UUID, float[]> BEFORE = new HashMap<>();

    private RatRules() {
    }

    private static final UUID CRAWL_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a000000b1");
    /** Arrastrandose va cuatro veces mas rapido que cualquiera: la tecla llega hasta caminar normal (client.RatSteps) y esto pone el resto. */
    private static final double CRAWL = 0.20;
    private static final float FALL = 0.6F;
    /** Los que cazan y no son chicos: para ellos es una presa. */
    private static final TagKey<EntityType<?>> HUNTERS = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "hunts_rats"));
    private static final int SQUEAK_GAP = 100;
    private static final Map<UUID, Integer> SQUEAKED = new HashMap<>();

    /** Lo que le subio el cansancio (que es lo que despues baja las barras) se le devuelve casi todo. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!isRat(player)) {
            if (BEFORE.remove(player.getUUID()) != null) {
                crawl(player, false);
            }
            return;
        }
        crawl(player, player.isVisuallyCrawling());
        if (player.isSprinting() && player.getRandom().nextInt(160) == 0) {
            squeak(player);
        }
        boolean thirst = TanCompat.isLoaded();
        float food = player.getFoodData().getExhaustionLevel(), water = thirst ? TanCompat.thirstExhaustion(player) : 0.0F;
        float[] before = BEFORE.computeIfAbsent(player.getUUID(), id -> new float[] {food, water});
        if (food > before[0]) {
            player.getFoodData().addExhaustion((before[0] - food) * SPARES);
        }
        if (water > before[1]) {
            TanCompat.addThirstExhaustion(player, (before[1] - water) * SPARES);
        }
        before[0] = player.getFoodData().getExhaustionLevel();
        before[1] = thirst ? TanCompat.thirstExhaustion(player) : 0.0F;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BEFORE.remove(event.getEntity().getUUID());
        SQUEAKED.remove(event.getEntity().getUUID());
    }

    private static void crawl(ServerPlayer player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && on != (speed.getModifier(CRAWL_ID) != null)) {
            speed.removeModifier(CRAWL_ID);
            if (on) {
                speed.addTransientModifier(new AttributeModifier(CRAWL_ID, "Rata arrastrandose", CRAWL, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    /** Un chillidito suelto, sin cansar. */
    private static void squeak(ServerPlayer player) {
        if (player.tickCount - SQUEAKED.getOrDefault(player.getUUID(), -SQUEAK_GAP) >= SQUEAK_GAP) {
            SQUEAKED.put(player.getUUID(), player.tickCount);
            sound(player, ModSounds.RAT_SQUEAK.get(), 0.35F);
        }
    }

    private static void sound(Player player, SoundEvent sound, float volume) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, 0.9F + player.getRandom().nextFloat() * 0.2F);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isRat(player) && player.getRandom().nextInt(6) == 0) {
            squeak(player);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0.0F && isRat(player)) {
            sound(player, ModSounds.RAT_HURT.get(), 0.45F);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && isRat(player)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * FALL);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob hunter && hunter.getType().is(HUNTERS)) {
            hunter.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(hunter, Player.class, 10, true, false,
                    prey -> isRat((Player) prey) && !(hunter instanceof TamableAnimal pet && pet.isTame())));
        }
    }

    public static boolean isRat(Player player) {
        return EnderWarriorSize.raceOf(player) == Race.RATA;
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player player && IMMUNE.contains(event.getEffectInstance().getEffect()) && isRat(player)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().is(DamageTypes.WITHER) && isRat(player)) {
            event.setCanceled(true);
        }
    }
}
