// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tudominio.elementaldamage.ModDamageTypes;
import com.tudominio.elementaldamage.PendingElementalHits;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Lo que la sobrecarga del Autómata le hace a los demas: temblar un segundo y medio, casi sin poder moverse, con una descarga cada tanto. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Electrocution {
    private static final int LASTS = 30, EVERY = 10;
    private static final float DAMAGE = 1.5F;
    /** Victima -> quien la electrocuto y cuanto le queda. */
    private static final Map<UUID, Shock> SHOCKED = new HashMap<>();

    private record Shock(Player by, int left) {
    }

    private Electrocution() {
    }

    public static void shock(Player by, LivingEntity target) {
        if (!target.level().isClientSide() && target.isAlive() && target != by) {
            SHOCKED.put(target.getUUID(), new Shock(by, LASTS));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LASTS, 4, false, false, false));
        }
    }

    /** Un arco que salta del cuerpo a un enemigo. */
    public static void arc(Player from, LivingEntity to) {
        if (!(from.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 a = from.position().add(0.0, from.getBbHeight() * 0.6, 0.0), b = to.position().add(0.0, to.getBbHeight() * 0.5, 0.0);
        int steps = (int) Math.ceil(a.distanceTo(b) * 5.0);
        for (int i = 1; i < steps; i++) {
            Vec3 at = a.lerp(b, i / (double) steps).add(from.getRandom().nextGaussian() * 0.12, from.getRandom().nextGaussian() * 0.12, from.getRandom().nextGaussian() * 0.12);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, to.getX(), to.getY(), to.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.25F, 1.8F);
        shock(from, to);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity target = event.getEntity();
        Shock shock = SHOCKED.isEmpty() || !(target.level() instanceof ServerLevel) ? null : SHOCKED.get(target.getUUID());
        if (shock == null) {
            return;
        }
        if (shock.left() <= 0 || !target.isAlive()) {
            SHOCKED.remove(target.getUUID());
            return;
        }
        SHOCKED.put(target.getUUID(), new Shock(shock.by(), shock.left() - 1));
        ServerLevel level = (ServerLevel) target.level();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 2, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.2);
        if (shock.left() % EVERY == 0) {
            PendingElementalHits.queue(target, shock.by(), ModDamageTypes.ELECTRIC, DAMAGE, level.getGameTime() + PendingElementalHits.SAFE_DELAY_TICKS);
        }
    }
}
