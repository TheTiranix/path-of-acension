// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.tcorigenes.tcorigenes.item.ModItems;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Llevarlo encima quita el daño de caida; en la mano, ademas, la caida se vuelve un mazazo. Usado contra alguien lo sentencia: no se cura ni se teletransporta. */
@EventBusSubscriber(modid = "tcorigenes")
public class MazoItem extends LegendarioItem {
    private static final String SENTENCE_KEY = "pa_sentencia";
    private static final int SENTENCE = 160;
    private final Multimap<Attribute, AttributeModifier> attributes = ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 44.0, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -3.1, AttributeModifier.Operation.ADDITION));

    public MazoItem() {
        super(4);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND ? attributes : super.getAttributeModifiers(slot, stack);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || !player.getInventory().hasAnyMatching(stack -> stack.is(ModItems.MAZO_DE_MINOS.get()))) {
            return;
        }
        event.setCanceled(true);
        if (event.getDistance() < 5.0F || !player.isHolding(ModItems.MAZO_DE_MINOS.get()) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        double radius = Math.min(16.0, 4.0 + event.getDistance() / 5.0);
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * Math.min(6.0, 1.0 + event.getDistance() / 10.0));
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 4.0, radius), e -> e != player && !(e instanceof Player)
                && !(e instanceof OwnableEntity pet && pet.getOwnerUUID() != null))) {
            hit.hurt(player.damageSources().playerAttack(player), damage);
            hit.setDeltaMovement(hit.getDeltaMovement().add(0.0, 0.6, 0.0));
        }
        BlockState floor = player.getBlockStateOn();
        for (double r = 2.0; r < radius; r += 2.0) {
            for (int i = 0; i < r * 5; i++) {
                double a = Math.PI * 2 * i / (r * 5);
                level.sendParticles(floor.isAir() ? ParticleTypes.CLOUD : new BlockParticleOption(ParticleTypes.BLOCK, floor), player.getX() + Math.cos(a) * r, player.getY() + 0.2, player.getZ() + Math.sin(a) * r, 3, 0.2, 0.2, 0.2, 0.2);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 2.0F, 0.5F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.7F);
    }

    // ------------------------------------------------------------------ la sentencia

    public static boolean sentenced(Entity entity) {
        return entity.getPersistentData().getLong(SENTENCE_KEY) > entity.level().getGameTime();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        LivingEntity guilty = aimed(player, 28.0, 0.4);
        if (guilty == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer judge) {
            guilty.getPersistentData().putLong(SENTENCE_KEY, level.getGameTime() + SENTENCE);
            guilty.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SENTENCE, 4), judge);
            guilty.addEffect(new MobEffectInstance(MobEffects.GLOWING, SENTENCE, 0), judge);
            judge.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, guilty.getX(), guilty.getY(0.5), guilty.getZ(), 60, guilty.getBbWidth() * 0.6, guilty.getBbHeight() * 0.4, guilty.getBbWidth() * 0.6, 0.02);
            level.playSound(null, guilty.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2.0F, 0.6F);
            player.displayClientMessage(Component.translatable("tcorigenes.hell.sentenced", guilty.getDisplayName()), true);
            player.getCooldowns().addCooldown(this, 400);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (sentenced(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (!(event instanceof EntityTeleportEvent.TeleportCommand) && !(event instanceof EntityTeleportEvent.SpreadPlayersCommand) && sentenced(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
