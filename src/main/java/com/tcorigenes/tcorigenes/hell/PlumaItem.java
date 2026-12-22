// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.UUID;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * En la mano se planea. Usada en el aire es un aletazo (con elytra, un impulso). Agachado marca a quien se apunta, que se ve a traves de las paredes, y
 * agachado sin apuntar a nadie vuela hasta el marcado.
 */
@EventBusSubscriber(modid = "tcorigenes")
public class PlumaItem extends LegendarioItem {
    private static final String BEATS_KEY = "pa_aletazos", HUNT_KEY = "pa_caza", PREY_KEY = "Presa";
    private static final int BEATS = 4, HUNT = 60;
    private static final double GLIDE = -0.14;

    public PlumaItem() {
        super(4);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            return hunt(level, player, stack);
        }
        if (player.onGround() || player.isInWater() || player.isPassenger()) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 look = player.getLookAngle(), speed = player.getDeltaMovement();
        if (player.isFallFlying()) {
            player.setDeltaMovement(speed.scale(0.5).add(look.scale(1.4)));
        } else {
            int beats = player.getPersistentData().getInt(BEATS_KEY);
            if (beats >= BEATS) {
                return InteractionResultHolder.fail(stack);
            }
            player.getPersistentData().putInt(BEATS_KEY, beats + 1);
            player.setDeltaMovement(speed.x + look.x * 0.55, Math.max(speed.y, 0.0) + 0.8, speed.z + look.z * 0.55);
        }
        player.resetFallDistance();
        player.getCooldowns().addCooldown(this, player.isFallFlying() ? 30 : 9);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 14, 0.7, 0.1, 0.7, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.4F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private InteractionResultHolder<ItemStack> hunt(Level level, Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        LivingEntity aimed = aimed(player, 64.0, 0.6);
        if (aimed != null) {
            stack.getOrCreateTag().putUUID(PREY_KEY, aimed.getUUID());
            aimed.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0, false, false), player);
            level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.6F);
            player.displayClientMessage(Component.translatable("tcorigenes.hell.marked", aimed.getDisplayName()), true);
            player.getCooldowns().addCooldown(this, 10);
            return InteractionResultHolder.success(stack);
        }
        UUID id = stack.hasTag() && stack.getTag().hasUUID(PREY_KEY) ? stack.getTag().getUUID(PREY_KEY) : null;
        Entity prey = id == null ? null : server.getEntity(id);
        if (prey == null || !prey.isAlive() || prey == player || prey.distanceTo(player) > 100.0F) {
            player.displayClientMessage(Component.translatable("tcorigenes.hell.no_prey"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.getPersistentData().putInt(HUNT_KEY, HUNT);
        player.getPersistentData().putUUID(PREY_KEY, id);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.5F, 0.8F);
        player.getCooldowns().addCooldown(this, 200);
        return InteractionResultHolder.success(stack);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (player.onGround() || player.isInWater()) {
            player.getPersistentData().remove(BEATS_KEY);
        }
        if (player instanceof ServerPlayer hunter && player.getPersistentData().getInt(HUNT_KEY) > 0) {
            chase(hunter);
        }
        if (player.onGround() || player.isShiftKeyDown() || player.isFallFlying() || player.isPassenger() || player.getAbilities().flying || player.isInWater() || player.isInLava()
                || !player.isHolding(ModItems.PLUMA_DE_ALECTO.get())) {
            return;
        }
        player.resetFallDistance();
        Vec3 speed = player.getDeltaMovement();
        if (speed.y < GLIDE) {
            Vec3 way = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(0.014);
            player.setDeltaMovement(speed.x + way.x, GLIDE, speed.z + way.z);
        }
    }

    private static void chase(ServerPlayer player) {
        int left = player.getPersistentData().getInt(HUNT_KEY) - 1;
        Entity prey = player.serverLevel().getEntity(player.getPersistentData().getUUID(PREY_KEY));
        Vec3 way = prey == null ? Vec3.ZERO : prey.getBoundingBox().getCenter().subtract(player.getEyePosition());
        boolean there = prey == null || way.length() < 2.5 + prey.getBbWidth() / 2;
        player.getPersistentData().putInt(HUNT_KEY, there ? 0 : left);
        player.setDeltaMovement(there ? Vec3.ZERO : way.normalize().scale(Math.min(1.5, 0.3 + way.length() * 0.12)));
        player.hurtMarked = true;
        player.resetFallDistance();
        player.serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.4, 0.6, 0.4, 0.0);
    }
}
