// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Los animales que montan los habitantes. Solos se los puede amansar con buen pulso (SkillCheckScreen), pero son de alguien: intentarlo ya es robar. Si sale mal, corcovea. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Taming {
    private static final String OWNED = "pa_montura";
    private static final double ARM = 6.0;
    private static final int ROUNDS = 3;
    private static final Map<UUID, Mob> TRYING = new HashMap<>();

    private Taming() {
    }

    public static void own(Mob animal, Kingdom kingdom) {
        animal.getPersistentData().putString(OWNED, kingdom.id());
    }

    public static boolean isOwned(Mob animal) {
        return animal.getPersistentData().contains(OWNED);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTouch(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !(event.getTarget() instanceof Mob animal) || !isOwned(animal) || animal.isVehicle()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        Kingdom kingdom = Kingdom.byId(animal.getPersistentData().getString(OWNED));
        if (player.isCreative() || kingdom == null) {
            tame(player, animal);
        } else if (TRYING.putIfAbsent(player.getUUID(), animal) == null) {
            Networking.sendToPlayer(player, new SkillCheckPacket(Alarm.steadiness(player), RatRules.isRat(player) ? ROUNDS - 1 : ROUNDS, true));
            Crimes.steal(player, kingdom);
        }
    }

    /** Termino la prueba; false si no estaba amansando nada. */
    public static boolean answer(ServerPlayer player, boolean won) {
        Mob animal = TRYING.remove(player.getUUID());
        if (animal == null) {
            return false;
        }
        if (!animal.isAlive() || animal.isVehicle() || !isOwned(animal) || player.distanceTo(animal) > ARM) {
            return true;
        }
        if (won) {
            tame(player, animal);
            return true;
        }
        Vec3 away = player.position().subtract(animal.position()).normalize();
        player.push(away.x * 0.7, 0.35, away.z * 0.7);
        player.hurtMarked = true;
        player.hurt(player.damageSources().mobAttack(animal), 3.0F);
        animal.playAmbientSound();
        animal.getNavigation().moveTo(animal.getX() - away.x * 10.0, animal.getY(), animal.getZ() - away.z * 10.0, 1.5);
        player.serverLevel().sendParticles(ParticleTypes.ANGRY_VILLAGER, animal.getX(), animal.getEyeY(), animal.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
        player.displayClientMessage(Component.translatable("pa.montura.corcovea", animal.getName()).withStyle(ChatFormatting.RED), true);
        return true;
    }

    private static void tame(ServerPlayer player, Mob animal) {
        animal.getPersistentData().remove(OWNED);
        animal.clearRestriction();
        if (animal instanceof AbstractHorse horse) {
            horse.tameWithName(player);
        } else if (animal instanceof TamableAnimal pet) {
            pet.tame(player);
        }
        player.serverLevel().sendParticles(ParticleTypes.HEART, animal.getX(), animal.getEyeY(), animal.getZ(), 7, 0.4, 0.3, 0.4, 0.0);
        player.level().playSound(null, animal.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5F, 1.4F);
        player.displayClientMessage(Component.translatable("pa.montura.tuya", animal.getName()).withStyle(ChatFormatting.GREEN), true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRYING.remove(event.getEntity().getUUID());
    }
}
