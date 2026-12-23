// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** El grito del mod Agony: en vez de al quemarse, cuando un golpe (con lo elemental que venga atras) saca de una un quinto de la vida o mas. */
@EventBusSubscriber(modid = "tcorigenes")
public final class AgonyScream {
    private static final ResourceLocation SCREAM = new ResourceLocation("agony", "entity.scream_burn");
    /** Donde ese mod anota desde cuando puede volver a gritar. */
    private static final String NEXT = "AgonyNextScreamTick";
    private static final int EVERY = 60;
    private static final float SHARE = 0.2F;
    /** El golpe y lo elemental llegan por separado: se cuentan juntos los de estos ticks. */
    private static final int WINDOW = 3;

    private record Blow(float health, long at) {
    }

    private static final Map<Player, Blow> BLOWS = new WeakHashMap<>();

    private AgonyScream() {
    }

    /** Antes que Agony: con esto cree que recien grito. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            player.getPersistentData().putLong(NEXT, now + 1);
        }
        if (event.getSource().getEntity() != null && event.getSource().getEntity() != player) {
            Blow last = BLOWS.get(player);
            if (last == null || now - last.at >= WINDOW) {
                BLOWS.put(player, new Blow(player.getHealth(), now));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Blow blow = event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer ? BLOWS.get(event.player) : null;
        if (blow == null) {
            return;
        }
        Player player = event.player;
        long now = player.level().getGameTime();
        SoundEvent scream = ForgeRegistries.SOUND_EVENTS.getValue(SCREAM);
        if (blow.health - player.getHealth() >= player.getMaxHealth() * SHARE) {
            BLOWS.remove(player);
            if (scream != null && now >= player.getPersistentData().getLong("pa_grito")) {
                player.getPersistentData().putLong("pa_grito", now + EVERY);
                player.level().playSound(null, player.blockPosition(), scream, SoundSource.PLAYERS, 1.0F, 0.85F + player.getRandom().nextFloat() * 0.3F);
            }
        } else if (now - blow.at >= WINDOW) {
            BLOWS.remove(player);
        }
    }
}
