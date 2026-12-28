// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.hell.HellShape;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Lo que mata en la Luna: la falta de aire y las lluvias de meteoritos. */
@EventBusSubscriber(modid = "tcorigenes")
public final class MoonHazards {
    public static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", "luna"));
    private static final ResourceKey<DamageType> NO_AIR = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "hypoxia"));
    /** Segundos sin aire, en los datos del jugador. */
    private static final String AIRLESS = "pa_moon_airless";
    /** A los cuantos segundos en la Luna empieza la hipoxia, empieza a bajar la vida, y mata. */
    private static final int FAINT = 180, DRAIN = 300, DEAD = 420;

    /** Una lluvia cada diez minutos, en algun momento de ellos; dura de 45 a 75 segundos. */
    private static final int PERIOD = 12000;
    private static long forced = Long.MIN_VALUE;

    private MoonHazards() {
    }

    // ---------------------------------------------------------------- sin aire

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (player.level().dimension() != MOON || player.isCreative() || player.isSpectator() || !player.isAlive()) {
            if (data.contains(AIRLESS)) {
                data.remove(AIRLESS);
                player.removeEffect(ModEffects.HYPOXIA.get());
            }
            return;
        }
        int time = data.getInt(AIRLESS) + 1;
        data.putInt(AIRLESS, time);
        if (time < FAINT) {
            return;
        }
        if (!player.hasEffect(ModEffects.HYPOXIA.get()) && time < DEAD) { // lo que le queda al icono es lo que le queda de vida
            player.addEffect(new MobEffectInstance(ModEffects.HYPOXIA.get(), (DEAD - time) * 20 + 20, 0, false, false, true));
        }
        if ((time - FAINT) % 40 == 5) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 180, 0, false, false, false));
        }
        if (time >= DRAIN) {
            DamageSource source = new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(NO_AIR));
            if (time >= DEAD) {
                data.putInt(AIRLESS, DRAIN); // si un totem lo salva, le quedan otros dos minutos
                player.removeEffect(ModEffects.HYPOXIA.get());
                player.hurt(source, Float.MAX_VALUE);
            } else {
                player.hurt(source, player.getMaxHealth() / (DEAD - DRAIN));
            }
        }
    }

    // ---------------------------------------------------------------- meteoritos

    /** La hace empezar ya (/luna meteoritos). */
    public static void force(ServerLevel level) {
        forced = level.getGameTime() + 1;
    }

    /** Cuando empezo la lluvia que esta cayendo, o -1. Sale de la hora y de la semilla: no hay nada que guardar. */
    private static long started(ServerLevel level) {
        long now = level.getGameTime();
        if (now >= forced && now - forced < 1200) {
            return forced;
        }
        int s = HellShape.hash((int) (now / PERIOD), Realm.seed + 77, 5);
        long from = now / PERIOD * PERIOD + (long) (HellShape.rand(s, 1) * (PERIOD - 1500));
        return now >= from && now < from + 900 + 600 * HellShape.rand(s, 2) ? from : -1;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != MOON || level.players().isEmpty()) {
            return;
        }
        long from = started(level), now = level.getGameTime();
        RandomSource random = level.random;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            if (from == now) {
                player.displayClientMessage(Component.translatable("pa.msg.moon.meteors").withStyle(ChatFormatting.GOLD), true);
                player.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 0.8F, 0.5F);
            }
            if (from >= 0 && now - from > 60 && random.nextInt(4) == 0) {
                boolean aimed = random.nextInt(16) == 0; // la mayoria cae alrededor; alguno, casi encima
                fall(level, player, aimed ? 5 : 52, aimed ? 0 : 6, from);
            } else if (from < 0 && random.nextInt(1400) == 0) {
                fall(level, player, 130, 60, now); // cada tanto, uno suelto a lo lejos
            }
        }
    }

    /** Uno que pega a entre near y far bloques del jugador. Los de una misma lluvia vienen todos del mismo lado. */
    private static void fall(ServerLevel level, ServerPlayer player, int far, int near, long shower) {
        RandomSource random = level.random;
        double a = random.nextDouble() * Mth.TWO_PI, d = near + (far - near) * Math.sqrt(random.nextDouble());
        int x = Mth.floor(player.getX() + player.getDeltaMovement().x * 40 + d * Math.cos(a)), z = Mth.floor(player.getZ() + player.getDeltaMovement().z * 40 + d * Math.sin(a));
        if (!level.isLoaded(new BlockPos(x, 64, z))) {
            return;
        }
        Vec3 to = new Vec3(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5);
        double side = HellShape.rand((int) (shower / 20), 3) * Mth.TWO_PI + 0.15 * random.nextGaussian();
        double luck = random.nextDouble(), more = random.nextDouble();
        // casi todos chicos; uno de cada quince, mediano; uno de cada ochenta, gigante, que revienta mas que una TNT
        float size = (float) (luck < 0.0125 ? 5.0 + 2.0 * more : luck < 0.08 ? 2.4 + 1.0 * more : 0.6 + 1.0 * more * more);
        MeteorEntity.drop(level, to.add(70 * Math.cos(side), 105, 70 * Math.sin(side)), to, 1.9 + 0.5 * random.nextDouble(), size);
    }
}
