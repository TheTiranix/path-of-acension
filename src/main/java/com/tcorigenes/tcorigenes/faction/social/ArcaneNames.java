// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import com.tcorigenes.tcorigenes.item.CompendiumItem;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * El nombre arcano: el que los dioses le ponen a cada uno en el ritual de su nacimiento. Quien lo sabe lo puede llamar por el, y a un Siervo de la Luna le alcanza con eso
 * para quedarselo. Nadie lo dice hasta que confia mucho: cuanto, depende de como es. El que lo escucha lo guarda de memoria hasta anotarlo en su compendio (CompendiumItem).
 */
public final class ArcaneNames {
    /** Desde cuanto vinculo se le puede preguntar; los mas desconfiados piden casi todo. */
    static final int ASKS = 500;
    private static final String HEARD = "pa_nombres_arcanos";
    private static final Map<Personality, Integer> SHY = Map.of(Personality.AMABLE, 0, Personality.CURIOSO, 60, Personality.BROMISTA, 130, Personality.CODICIOSO, 220, Personality.TIMIDO, 300,
            Personality.GRUNON, 380);
    /** Cada dios nombra a su manera: principios y finales. */
    private static final String[][][] SOUNDS = {
            {{"Ael", "Ser", "Lum", "Cael", "Ori"}, {"ithiel", "aphon", "uriel", "imar", "edon"}}, {{"Vor", "Kra", "Azh", "Mol", "Gar"}, {"gothar", "zirak", "uun", "drath", "mekh"}},
            {{"Phy", "Lio", "Tha", "Eru", "Syl"}, {"llion", "thaea", "mireth", "onas", "dyne"}}, {{"Nys", "Sel", "Umb", "Ith", "Mor"}, {"thea", "aris", "wyn", "ulune", "essar"}},
            {{"Bri", "Fae", "Oak", "Ver", "Ash"}, {"anwe", "driel", "orren", "iseth", "ulwen"}}, {{"Xu", "Ny", "Zha", "Qel", "Oth"}, {"thoth", "ligra", "ruun", "qesh", "vhal"}},
            {{"Kro", "Eon", "Tik", "Hal", "Ren"}, {"nath", "oris", "umar", "achel", "ivon"}}};

    private ArcaneNames() {
    }

    private static int god(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1, PATER_2 -> 0;
            case DEIROS_1, DEIROS_2 -> 1;
            case FILIS -> 2;
            case LUNA -> 3;
            case MEIDRIS_1, MEIDRIS_2 -> 4;
            case NYTHROS_1, NYTHROS_2 -> 5;
            default -> 6;
        };
    }

    /** Siempre el mismo para la misma persona. */
    public static String of(FactionNpcEntity npc) {
        Random random = new Random(npc.getUUID().getMostSignificantBits() * 31 ^ npc.getUUID().getLeastSignificantBits() ^ 0x4152434EL);
        String[][] sounds = SOUNDS[god(npc.getKingdom())];
        String first = part(sounds, random), second = part(sounds, random);
        while (second.equals(first)) {
            second = part(sounds, random);
        }
        return first + "-" + second;
    }

    private static String part(String[][] sounds, Random random) {
        return sounds[0][random.nextInt(sounds[0].length)] + sounds[1][random.nextInt(sounds[1].length)];
    }

    /** El vinculo con el que recien lo dice: entre 500 y 1000. */
    static int trust(FactionNpcEntity npc) {
        return Math.min(1000, ASKS + SHY.get(npc.mind().personality()) + Math.floorMod(npc.getUUID().hashCode() >>> 7, 120));
    }

    private static CompoundTag entry(FactionNpcEntity npc) {
        CompoundTag entry = new CompoundTag();
        entry.putUUID("Id", npc.getUUID());
        entry.putString("Nombre", npc.getName().getString());
        entry.putString("Arcano", of(npc));
        entry.putString("Reino", npc.getKingdom().id());
        return entry;
    }

    /** Se lo acaba de decir. */
    static void hear(ServerPlayer player, FactionNpcEntity npc) {
        ListTag heard = HeavenGate.persisted(player).getList(HEARD, Tag.TAG_COMPOUND);
        if (heard.stream().noneMatch(tag -> ((CompoundTag) tag).getUUID("Id").equals(npc.getUUID()))) {
            heard.add(entry(npc));
            HeavenGate.persisted(player).put(HEARD, heard);
        }
    }

    /** Los que sabe y todavia no anoto: se los lleva el que los pide. */
    public static ListTag takeHeard(ServerPlayer player) {
        ListTag heard = HeavenGate.persisted(player).getList(HEARD, Tag.TAG_COMPOUND);
        HeavenGate.persisted(player).remove(HEARD);
        return heard;
    }

    /** Si lleva encima un compendio con el nombre de ese. */
    public static boolean isWritten(Player player, UUID who) {
        for (ItemStack stack : player.getInventory().items) {
            if (CompendiumItem.has(stack, who)) {
                return true;
            }
        }
        return CompendiumItem.has(player.getOffhandItem(), who);
    }
}
