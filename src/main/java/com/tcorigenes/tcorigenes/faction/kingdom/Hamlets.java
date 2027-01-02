// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Las aldeas sometidas: al lado de algunas ciudades, aldeanos comunes que trabajan para el reino (ver social.Serfs). Como las avanzadas, salen solo de la semilla y de donde esta la ciudad. */
public final class Hamlets {
    private static final int CHANCE = 40;
    /** Lugar entre la ciudad y el cerco de la aldea, y hasta donde se busca uno parejo. */
    private static final int GAP = 14;
    private static final int FAR = 110;
    private static final int TRIES = 10;
    private static final Map<LevelAccessor, Map<BlockPos, Optional<Outposts.Outpost>>> LEVELS = new IdentityHashMap<>();

    private Hamlets() {
    }

    static void forget(LevelAccessor level) {
        synchronized (LEVELS) {
            LEVELS.remove(level);
        }
    }

    /** Las que hay a menos de reach bloques. Calcula el lugar si hace falta: para la generacion. */
    public static List<Outposts.Outpost> near(ServerLevel level, int x, int z, int reach) {
        List<Outposts.Outpost> out = new ArrayList<>();
        if (!Atlas.hasGroundCities(level)) {
            return out;
        }
        Map<BlockPos, Optional<Outposts.Outpost>> known;
        synchronized (LEVELS) {
            known = LEVELS.computeIfAbsent(level, l -> new ConcurrentHashMap<>());
        }
        for (KingdomPiece city : Atlas.near(level, x, z, reach + FAR, true)) {
            known.computeIfAbsent(city.hub(), hub -> Optional.ofNullable(find(level, city)))
                    .filter(h -> Math.hypot(h.center().getX() - x, h.center().getZ() - z) <= reach).ifPresent(out::add);
        }
        return out;
    }

    @Nullable
    private static Outposts.Outpost find(ServerLevel level, KingdomPiece city) {
        Random random = new Random(level.getSeed() ^ city.hub().asLong() * 0x5DEECE66DL ^ 0x51E4F0L);
        if (random.nextInt(100) >= CHANCE || !city.isGround()) {
            return null;
        }
        long seed = random.nextLong();
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < TRIES; i++) {
            double a = turn + i * Math.PI * 2 / TRIES;
            int far = city.radius() / 2;
            BlockPos at;
            do {
                far += 6;
                at = city.hub().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
            } while (isBeside(city, at));
            if (far > city.radius() + FAR - 10 || Atlas.near(level, at.getX(), at.getZ(), HamletPlan.RADIUS + GAP, true).stream().anyMatch(other -> !other.hub().equals(city.hub()))) {
                continue;
            }
            Integer floor = Outposts.floor(level, at.getX(), at.getZ());
            if (floor != null) {
                return new Outposts.Outpost(new BlockPos(at.getX(), floor, at.getZ()), city.kingdom(), city.kingdom(), seed);
            }
        }
        return null;
    }

    private static boolean isBeside(KingdomPiece city, BlockPos at) {
        for (int part = 0; part <= 4; part++) {
            if (city.has(part) && (part == 0 ? city : city.part(part)).isWithin(at, HamletPlan.RADIUS + GAP)) {
                return true;
            }
        }
        return false;
    }
}
