// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Fama de un jugador en cada reino, de -100 a 100. La comparten todas las aldeas de ese reino y no se pierde al morir. */
public final class Reputation {
    /** Con esta fama o menos, los guardias atacan apenas lo ven. */
    public static final int OUTLAW = -60;
    private static final int DISTRUST = 30;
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

    /** Como lo ven: a una rata humana le tienen desconfianza de entrada, aunque eso solo nunca alcanza para que la ataquen. */
    public static int get(Player player, Kingdom kingdom) {
        int earned = earned(player, kingdom);
        return earned > OUTLAW && RatRules.isRat(player) ? Math.max(earned - DISTRUST, OUTLAW + 1) : earned;
    }

    /** La que se gano con lo que hizo. */
    private static int earned(Player player, Kingdom kingdom) {
        return data(player).getInt(KEY + kingdom.id());
    }

    public static void add(ServerPlayer player, Kingdom kingdom, int amount) {
        int before = earned(player, kingdom);
        int after = Mth.clamp(before + amount, -100, 100);
        data(player).putInt(KEY + kingdom.id(), after);
        if (after != before && (Math.abs(amount) >= 5 || after / 10 != before / 10)) {
            player.displayClientMessage(Component.translatable("pa.fama.cambio", kingdom.getDisplayName(), after)
                    .withStyle(amount < 0 ? ChatFormatting.RED : ChatFormatting.GREEN), false);
        }
    }

    /** Los guardias se enteraron de un crimen. Si varios testigos cuentan el mismo, vale una sola vez. */
    static void report(ServerPlayer player, Kingdom kingdom, Crime crime, long when) {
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
