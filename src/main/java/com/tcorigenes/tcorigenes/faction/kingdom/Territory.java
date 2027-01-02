// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * De que reino es cada pedazo de tierra. Cada ciudad reclama lo que la rodea, mas lejos cuanto mas grande, y donde se tocan dos manda la que queda mas cerca
 * para su tamaño: ahi esta la frontera. Lejos de todas, y entre dos que estan en guerra, la tierra no es de nadie. Una avanzada que cambio de manos (ver War) se lleva con ella la tierra de alrededor.
 */
public final class Territory extends SavedData {
    private static final String NAME = "tcorigenes_territorios";
    /** Hasta donde llega lo de una ciudad si nadie se lo disputa, desde el centro, segun el tamaño. Hay una cada 2700 bloques: se tocan, y quedan claros. */
    private static final int[] REACH = {1100, 1700, 2400};
    static final int SIZES = REACH.length;
    /** Entre dos reinos en guerra queda una franja de nadie, de unos 160 bloques: hasta esta diferencia de fuerza no manda ninguno. */
    private static final double EVEN = 0.08;
    /** Lo que domina a su alrededor una avanzada tomada. */
    private static final int HOLD = 300;

    /** kingdom es null en tierra de nadie; ready es false si todavia no se sabe que ciudades hay cerca. */
    public record Claim(@Nullable Kingdom kingdom, boolean ready) {
    }

    private static final Claim UNKNOWN = new Claim(null, false);

    private final Map<BlockPos, Kingdom> taken = new HashMap<>();
    /** Las avanzadas que ya se pusieron al dia con el plano de hoy (KingdomPiece.mend). */
    private final Set<Long> mended = new HashSet<>();

    /** Cuando le llego el ultimo soldado nuevo a cada una (realm.Garrison). */
    private final Map<Long, Long> mustered = new HashMap<>();

    public static long mustered(ServerLevel level, Outposts.Outpost outpost) {
        return of(level).mustered.getOrDefault(outpost.center().asLong(), 0L);
    }

    public static void muster(ServerLevel level, Outposts.Outpost outpost, long when) {
        Territory all = of(level);
        all.mustered.put(outpost.center().asLong(), when);
        all.setDirty();
    }

    private static Territory of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> {
            Territory out = new Territory();
            for (Tag one : tag.getList("Taken", Tag.TAG_COMPOUND)) {
                Kingdom kingdom = Kingdom.byId(((CompoundTag) one).getString("Kingdom"));
                if (kingdom != null) {
                    out.taken.put(BlockPos.of(((CompoundTag) one).getLong("Pos")), kingdom);
                }
            }
            for (long pos : tag.getLongArray("Mended")) {
                out.mended.add(pos);
            }
            long[] mustered = tag.getLongArray("Mustered");
            for (int i = 0; i + 1 < mustered.length; i += 2) {
                out.mustered.put(mustered[i], mustered[i + 1]);
            }
            return out;
        }, Territory::new, NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        taken.forEach((pos, kingdom) -> {
            CompoundTag one = new CompoundTag();
            one.putLong("Pos", pos.asLong());
            one.putString("Kingdom", kingdom.id());
            list.add(one);
        });
        tag.put("Taken", list);
        tag.putLongArray("Mended", List.copyOf(mended));
        tag.putLongArray("Mustered", mustered.entrySet().stream().flatMap(one -> Stream.of(one.getKey(), one.getValue())).toList());
        return tag;
    }

    /** El dueño por cercania, sin contar las guerras. En la generacion (wait) espera a saberlo; en el hilo del juego, no. */
    static Claim natural(ServerLevel level, int x, int z, boolean wait) {
        List<KingdomPiece> cities = Atlas.cities(level, x, z, REACH[2], wait);
        if (cities == null) {
            return UNKNOWN;
        }
        Kingdom best = null;
        double most = 0.0;
        for (KingdomPiece city : cities) {
            double force = force(city, x, z);
            if (force > most) {
                most = force;
                best = city.kingdom();
            }
        }
        for (KingdomPiece city : cities) {
            if (best != null && best.isAtWar(city.kingdom()) && force(city, x, z) > Math.max(0.0, most - EVEN)) {
                return new Claim(null, true);
            }
        }
        return new Claim(best, true);
    }

    static int reach(int size) {
        return REACH[size];
    }

    static double force(KingdomPiece city, int x, int z) {
        return 1.0 - Math.hypot(x - city.center().getX(), z - city.center().getZ()) / REACH[city.size()];
    }

    /** El dueño de hoy. */
    public static Claim at(ServerLevel level, int x, int z) {
        BlockPos near = null;
        double least = HOLD;
        Map<BlockPos, Kingdom> taken = of(level).taken;
        for (BlockPos pos : taken.keySet()) {
            double far = Math.hypot(pos.getX() - x, pos.getZ() - z);
            if (far < least) {
                least = far;
                near = pos;
            }
        }
        return near != null ? new Claim(taken.get(near), true) : natural(level, x, z, false);
    }

    /** Quien tiene hoy esa avanzada. */
    public static Kingdom holder(ServerLevel level, Outposts.Outpost outpost) {
        return of(level).taken.getOrDefault(outpost.center(), outpost.owner());
    }

    /** Una sola vez por avanzada, cuando ya esta cargada. */
    public static void mend(ServerLevel level, Outposts.Outpost outpost) {
        Territory all = of(level);
        if (all.mended.add(~outpost.center().asLong())) { // el signo cambiado: la segunda vuelta de arreglos
            all.setDirty();
            KingdomPiece.mend(level, outpost, holder(level, outpost));
        }
    }

    public static void take(ServerLevel level, Outposts.Outpost outpost, Kingdom kingdom) {
        Territory all = of(level);
        if (kingdom == outpost.owner()) {
            all.taken.remove(outpost.center());
        } else {
            all.taken.put(outpost.center(), kingdom);
        }
        all.setDirty();
    }
}
