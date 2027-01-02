// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Los aldeanos sometidos por un reino (kingdom.Hamlets): no comercian y los guardias los castigan. Sin guardias cerca por un rato quedan libres. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Serfs {
    /** En el aldeano: el reino que lo tiene, y cuantas veces seguidas miro y no habia nadie vigilando. */
    private static final String KEY = "pa_siervo", ALONE = "pa_sin_guardia";
    private static final int EVERY = 100, FREED = 6, LINES = 6;
    private static final double WATCH = 44.0, WHIP = 9.0;

    private Serfs() {
    }

    public static void bind(Villager villager, String kingdom) {
        villager.getPersistentData().putString(KEY, kingdom);
    }

    public static boolean isSerf(Villager villager) {
        return villager.getPersistentData().contains(KEY);
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof Villager serf && !event.getLevel().isClientSide() && isSerf(serf)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                serf.setUnhappyCounter(40);
                serf.playSound(SoundEvents.VILLAGER_NO, 1.0F, serf.getVoicePitch());
                Kingdom kingdom = Kingdom.byId(serf.getPersistentData().getString(KEY));
                event.getEntity().displayClientMessage(Component.translatable("pa.siervo.habla." + serf.getRandom().nextInt(LINES), kingdom == null ? "?" : kingdom.getDisplayName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager serf) || (serf.tickCount + serf.getId()) % EVERY != 0 || !(serf.level() instanceof ServerLevel level) || !isSerf(serf)) {
            return;
        }
        String kingdom = serf.getPersistentData().getString(KEY);
        List<FactionNpcEntity> guards = level.getEntitiesOfClass(FactionNpcEntity.class, serf.getBoundingBox().inflate(WATCH, 24.0, WATCH), n -> n.isAlive() && n.isGuard() && n.getKingdom().id().equals(kingdom));
        if (guards.isEmpty()) {
            int alone = level.hasNearbyAlivePlayer(serf.getX(), serf.getY(), serf.getZ(), WATCH) ? serf.getPersistentData().getInt(ALONE) + 1 : 0;
            serf.getPersistentData().putInt(ALONE, alone);
            if (alone >= FREED) {
                free(level, serf);
            }
            return;
        }
        serf.getPersistentData().remove(ALONE);
        if (serf.getRandom().nextInt(5) == 0) {
            guards.stream().filter(n -> n.getTarget() == null && !n.isArcher() && n.distanceTo(serf) < WHIP && n.hasLineOfSight(serf)).min(Comparator.comparingDouble(serf::distanceToSqr)).ifPresent(guard -> {
                guard.getLookControl().setLookAt(serf);
                guard.swing(InteractionHand.MAIN_HAND);
                level.playSound(null, serf.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.7F, 1.8F);
                level.broadcastDamageEvent(serf, serf.damageSources().mobAttack(guard)); // el golpe se ve y se oye, pero no lo matan: lo necesitan trabajando
            });
        }
    }

    private static void free(ServerLevel level, Villager first) {
        for (Villager serf : level.getEntitiesOfClass(Villager.class, first.getBoundingBox().inflate(WATCH, 24.0, WATCH), Serfs::isSerf)) {
            serf.getPersistentData().remove(KEY);
            serf.getPersistentData().remove(ALONE);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, serf.getX(), serf.getY(1.0), serf.getZ(), 12, 0.4, 0.5, 0.4, 0.0);
            serf.playSound(SoundEvents.VILLAGER_CELEBRATE, 1.0F, serf.getVoicePitch());
        }
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, first.getBoundingBox().inflate(WATCH))) {
            player.displayClientMessage(Component.translatable("pa.siervo.libres").withStyle(ChatFormatting.GREEN), false);
            player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 24000)); // les hacen precio
        }
    }
}
