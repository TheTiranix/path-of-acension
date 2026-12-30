// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * El favor de un jugador en cada reino, de -10000 a 10000. Lo comparten todas las aldeas de ese reino y no se pierde al morir. Va aparte del favor de los dioses
 * (favor.FavorManager), pero lo que pasa con uno se siente un poco en el otro.
 */
public final class Reputation {
    public static final int MOST = 10000;
    /** Con esto o menos le desconfian: ni lo curan ni lo ayudan. */
    public static final int DISTRUST = -50;
    /** Con esto o menos, los guardias atacan apenas lo ven. */
    public static final int OUTLAW = -100;
    /** Con esto o mas lo tratan de amigo. */
    public static final int FRIEND = 100;
    /** Una rata humana arranca en el punto de la desconfianza. */
    private static final int RAT = -50;
    /** Cuanto de lo que cambia con un reino cambia con su dios, y al reves. */
    private static final float ECHO = 0.2F;
    /** Un crimen baja el favor recien cuando se enteran tantos en tan poco tiempo. */
    private static final int WITNESSES = 3, SOON = 1200;
    private static final Map<String, Map<UUID, Long>> KNOWN = new HashMap<>();
    private static final String KEY = "pa_rep_";
    private static final String DEATH = "pa_ultima_muerte";

    private Reputation() {
    }

    private static CompoundTag data(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Como lo ven: a una rata humana le desconfian de entrada. */
    public static int get(Player player, Kingdom kingdom) {
        return Mth.clamp(earned(player, kingdom) + (RatRules.isRat(player) ? RAT : 0), -MOST, MOST);
    }

    /** Lo que pesa en el trato, de -100 a 100: para abajo se nota enseguida; para arriba cada vez cuesta mas. */
    public static int weight(Player player, Kingdom kingdom) {
        int fame = get(player, kingdom);
        return fame < 0 ? Math.max(-100, fame / 2) : (int) Math.sqrt(fame);
    }

    /** La que se gano con lo que hizo. */
    private static int earned(Player player, Kingdom kingdom) {
        return data(player).getInt(KEY + kingdom.id());
    }

    public static void add(ServerPlayer player, Kingdom kingdom, int amount) {
        change(player, kingdom, amount);
        if (kingdom.faction != null) {
            FavorManager.echo(player, Deity.valueOf(kingdom.faction.name()), amount * ECHO);
        }
    }

    /** El favor de un dios cambio: sus reinos lo notan un poco. */
    public static void echo(ServerPlayer player, Deity deity, int amount) {
        for (Kingdom kingdom : Kingdom.values()) {
            if (kingdom.faction != null && kingdom.faction.name().equals(deity.name())) {
                String key = KEY + kingdom.id() + "_eco";
                float total = data(player).getFloat(key) + amount * ECHO;
                data(player).putFloat(key, total - (int) total); // lo que no llega a uno se junta
                change(player, kingdom, (int) total);
            }
        }
    }

    private static void change(ServerPlayer player, Kingdom kingdom, int amount) {
        int before = earned(player, kingdom);
        int after = Mth.clamp(before + amount, -MOST, MOST);
        data(player).putInt(KEY + kingdom.id(), after);
        if (after != before && (Math.abs(amount) >= 5 || after / 10 != before / 10)) {
            player.displayClientMessage(Component.translatable("pa.fama.cambio", kingdom.getDisplayName(), get(player, kingdom))
                    .withStyle(amount < 0 ? ChatFormatting.RED : ChatFormatting.GREEN), false);
        }
    }

    /** Uno del reino se entero de un crimen, porque lo vio o porque se lo contaron. Con tres en menos de un minuto baja el favor; si varios cuentan el mismo, una sola vez. */
    static void learned(ServerPlayer player, FactionNpcEntity npc, Crime crime, long when) {
        long now = npc.level().getGameTime();
        Map<UUID, Long> who = KNOWN.computeIfAbsent(player.getUUID() + npc.getKingdom().id() + crime, k -> new HashMap<>());
        who.values().removeIf(at -> now - at > SOON || at > now);
        who.put(npc.getUUID(), now);
        if (who.size() >= WITNESSES) {
            who.clear();
            report(player, npc.getKingdom(), crime, when);
        }
    }

    private static void report(ServerPlayer player, Kingdom kingdom, Crime crime, long when) {
        String key = KEY + kingdom.id() + "_" + crime.ordinal();
        long last = data(player).getLong(key);
        if (last == 0 || when > last + Mind.SAME_CRIME) {
            data(player).putLong(key, when);
            add(player, kingdom, crime.reputation);
        }
    }

    /** El que muere ya pago lo que hizo hasta ese momento: lo recuerdan, pero dejan de cazarlo. */
    static void settle(ServerPlayer player) {
        data(player).putLong(DEATH, player.level().getGameTime());
    }

    static long lastDeath(Player player) {
        return data(player).getLong(DEATH);
    }
}
