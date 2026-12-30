// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.compat.CuriosCompat;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Lo que lastima en Ashen Realm: que la tormenta te estrelle contra algo, el calor y mirar al sol. El empujon lo da cada jugador en client.AshenWind. */
@EventBusSubscriber(modid = "tcorigenes")
public final class AshenHazards {
    private static final TagKey<Item> LENSES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("tcorigenes", "sun_lenses"));
    /** Las manchas en la vista duran esto por cada tick que se ve borroso (SunGlare). */
    public static final int SCAR = 20;
    /** Medios segundos que lleva mirando al sol, en los datos del jugador. */
    private static final String GAZE = "pa_sun_gaze";
    /** De cada jugador: donde estaba, a que velocidad venia y hasta que tick cuenta como llevado por el viento. */
    private static final Map<UUID, double[]> FLIGHT = new HashMap<>();

    private AshenHazards() {
    }

    /** Lentes o parecidos, puestos o en cualquier ranura de Curios: un casco comun no tapa los ojos. */
    public static boolean hasLenses(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(LENSES) || CuriosCompat.isEquipped(player, stack -> stack.is(LENSES));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) {
            return;
        }
        if (player.tickCount % 20 == 0 && TanCompat.isLoaded() && !player.isCreative() && !player.isSpectator()) {
            TanCompat.freeze(player);
        }
        if (player.level().dimension() != AshenWeather.ASHEN || player.isCreative() || player.isSpectator() || !player.isAlive()) {
            FLIGHT.remove(player.getUUID());
            return;
        }
        slam(player);
        if (player.tickCount % 10 == 0) {
            sun(player);
        }
        if (player.tickCount % 20 == 0 && TanCompat.isLoaded()) {
            TanCompat.desert(player);
        }
    }

    /** Venia volando con el viento y lo freno un bloque: le saca vida segun la velocidad que traia. */
    private static void slam(Player player) {
        double[] f = FLIGHT.get(player.getUUID());
        if (f == null) {
            FLIGHT.put(player.getUUID(), new double[] {player.getX(), player.getZ(), 0, 0, 0});
            return;
        }
        double vx = player.getX() - f[0], vz = player.getZ() - f[1], was = Math.hypot(f[2], f[3]), now = Math.hypot(vx, vz);
        f[0] = player.getX();
        f[1] = player.getZ();
        if (AshenWeather.push(player) > 0.3) {
            f[4] = player.tickCount + 30;
        }
        if (now > 3.0) { // un teletransporte
            f[2] = f[3] = 0;
            return;
        }
        if (was > 0.36 && now < was * 0.4) {
            AABB ahead = player.getBoundingBox().move(f[2] / was * 0.3, 0.1, f[3] / was * 0.3);
            if (player.level().noCollision(player, ahead)) {
                return; // solo se atraso un paquete: sigue en viaje
            }
            if (player.tickCount < f[4]) {
                player.hurt(player.damageSources().flyIntoWall(), player.getMaxHealth() * (float) Mth.clamp((was - 0.30) * 0.75, 0.05, 0.45));
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BIG_FALL, SoundSource.PLAYERS, 1.0F, 0.9F);
            }
        }
        f[2] = vx;
        f[3] = vz;
    }

    /** Mirar al sol: a los dos segundos empieza a quemar la vista, y cuanto mas se insiste mas tarda en irse. */
    private static void sun(Player player) {
        CompoundTag data = player.getPersistentData();
        int time = data.getInt(GAZE);
        boolean looking = AshenWeather.gaze(player, hasLenses(player)) > 0;
        if (!looking && time == 0) {
            return;
        }
        time = looking ? Math.min(40, time + 1) : time - 1;
        data.putInt(GAZE, time);
        if (looking && time >= 4) {
            player.addEffect(new MobEffectInstance(ModEffects.BURNT_SIGHT.get(), Math.min(1800, time * 60) * SCAR, Math.min(2, time / 8), false, false, true));
            if (time >= 20) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false, false));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FLIGHT.remove(event.getEntity().getUUID());
    }
}
