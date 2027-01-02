// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.realm;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.faction.kingdom.Outposts.Outpost;
import com.tcorigenes.tcorigenes.faction.kingdom.Territory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** La vida de una avanzada entre batalla y batalla: de a poco le llegan guardias y medicos hasta su numero, y los que hay van reponiendo lo que se rompio. Todo se llama una vez por segundo (ver War). */
final class Garrison {
    /** Cada cuanto llega uno nuevo; los medicos, apenas termina la pelea. */
    private static final int ARRIVAL = 900, MEDIC = 240;
    private static final int LEAST = 14, MOST = 22, MEDICS = 3;
    private static final double AROUND = 30.0, UNSEEN = 48.0, WORK = 40.0, ARM = 5.5;
    /** Entre un bloque repuesto y el siguiente, cuanto se espera al que va, y cada cuanto se revisa si falta algo. */
    private static final int PACE = 70, PATIENCE = 200, ROUND = 1200;

    private static final Map<BlockPos, Garrison> ALL = new HashMap<>();

    private final Deque<Map.Entry<BlockPos, BlockState>> missing = new ArrayDeque<>();
    private long look;
    private long next;
    private long since;
    private UUID worker;

    private Garrison() {
    }

    static void clear() {
        ALL.clear();
    }

    /** Cuantos tienen que ser, siempre los mismos para la misma avanzada. */
    private static int strength(Outpost outpost) {
        return LEAST + (int) Math.floorMod(outpost.seed() >>> 9, (long) (MOST - LEAST + 1));
    }

    private static int medics(Outpost outpost) {
        return 1 + (int) Math.floorMod(outpost.seed() >>> 21, (long) MEDICS);
    }

    /** Termino una pelea: los medicos salen para alla y ya mismo se fijan en los destrozos. */
    static void aftermath(ServerLevel level, Outpost outpost) {
        Territory.muster(level, outpost, level.getGameTime() - ARRIVAL + MEDIC);
        ALL.remove(outpost.center());
    }

    static void tick(ServerLevel level, Outpost outpost) {
        Kingdom holder = Territory.holder(level, outpost);
        List<FactionNpcEntity> all = level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(outpost.center()).inflate(AROUND * 2, 24.0, AROUND * 2), n -> n.isAlive() && n.isSoldier() && !n.isRoaming() && n.getKingdom() == holder);
        for (FactionNpcEntity one : all) {
            if (one.orders() != null && one.getTarget() == null && outpost.center().closerToCenterThan(one.position(), 12.0)) {
                one.stopFighting(); // llego: desde aca va solo a su puesto
            }
        }
        recruit(level, outpost, holder, all);
        ALL.computeIfAbsent(outpost.center(), at -> new Garrison()).repair(level, outpost, holder, all);
    }

    // ------------------------------------------------------------------ los que llegan

    private static void recruit(ServerLevel level, Outpost outpost, Kingdom holder, List<FactionNpcEntity> all) {
        long now = level.getGameTime();
        long last = Territory.mustered(level, outpost);
        if (last == 0 || last > now) {
            Territory.muster(level, outpost, now);
            return;
        }
        if (now - last < ARRIVAL) {
            return;
        }
        long medics = all.stream().filter(n -> n.job() == Job.HEALER).count();
        long guards = all.size() - medics;
        boolean away = !level.hasNearbyAlivePlayer(outpost.center().getX(), outpost.center().getY(), outpost.center().getZ(), UNSEEN);
        // si no habia nadie mirando, los de todo ese tiempo ya estan adentro
        int due = away ? (int) Math.min(MOST, (now - last) / ARRIVAL) : 1;
        Territory.muster(level, outpost, now);
        for (int i = 0; i < due; i++) {
            boolean medic = medics < medics(outpost);
            if (!medic && guards >= strength(outpost)) {
                return;
            }
            FactionNpcEntity one = arrive(level, outpost, holder, all, medic, away);
            if (one == null) {
                return;
            }
            all.add(one);
            if (medic) {
                medics++;
            } else {
                guards++;
            }
        }
    }

    private static FactionNpcEntity arrive(ServerLevel level, Outpost outpost, Kingdom holder, List<FactionNpcEntity> all, boolean medic, boolean inside) {
        BlockPos center = outpost.center();
        List<Map.Entry<BlockPos, Job>> posts = new ArrayList<>(KingdomPiece.posts(outpost));
        posts.removeIf(post -> post.getValue() == Job.HEALER || all.stream().anyMatch(n -> n.hasRestriction() && n.getRestrictCenter().equals(post.getKey())));
        Collections.shuffle(posts, new java.util.Random(level.getGameTime()));
        Map.Entry<BlockPos, Job> post = medic || posts.isEmpty() ? null : posts.get(0);
        BlockPos from = inside ? center : War.approach(level, center, holder);
        if (from == null) {
            return null;
        }
        FactionNpcEntity one = War.enlist(level, holder, medic ? Job.HEALER : post != null ? post.getValue() : Job.GUARD, from, inside ? 10 : 5, false);
        if (one != null) {
            one.setHome(post != null ? post.getKey() : center);
            if (inside && post != null) {
                one.teleportTo(post.getKey().getX() + 0.5, post.getKey().getY(), post.getKey().getZ() + 0.5);
            } else if (!inside) {
                one.fightAt(center, KingdomPiece.gates(outpost), true); // viene caminando y entra por el porton
            }
        }
        return one;
    }

    // ------------------------------------------------------------------ arreglar

    private void repair(ServerLevel level, Outpost outpost, Kingdom holder, List<FactionNpcEntity> all) {
        long now = level.getGameTime();
        if (missing.isEmpty()) {
            if (now >= look) {
                look = now + ROUND;
                missing.addAll(KingdomPiece.broken(level, outpost, holder));
            }
            return;
        }
        if (now < next) {
            return;
        }
        BlockPos at = missing.peek().getKey();
        BlockState wanted = missing.peek().getValue();
        FactionNpcEntity one = worker != null && level.getEntity(worker) instanceof FactionNpcEntity npc ? npc : null;
        if (one == null || !isIdle(one)) {
            one = all.stream().filter(Garrison::isIdle).filter(n -> n.distanceToSqr(at.getCenter()) < WORK * WORK).min(Comparator.comparingDouble(n -> n.distanceToSqr(at.getCenter()))).orElse(null);
            if (one == null) {
                next = now + 200; // todos ocupados
                return;
            }
            worker = one.getUUID();
            since = now;
        }
        boolean near = one.getEyePosition().distanceToSqr(at.getCenter()) < ARM * ARM;
        if (!near && now - since < PATIENCE) {
            one.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.9);
            one.getLookControl().setLookAt(at.getCenter());
            return;
        }
        missing.poll();
        worker = null;
        since = now;
        next = now + PACE;
        if (!level.getBlockState(at).canBeReplaced() || !wanted.canSurvive(level, at) || !level.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty()) {
            return; // lo de ahora no se puede: aparece de nuevo en la proxima ronda
        }
        one.getLookControl().setLookAt(at.getCenter());
        one.swing(InteractionHand.MAIN_HAND);
        level.setBlock(at, wanted, Block.UPDATE_ALL);
        level.playSound(null, at, wanted.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.9F, 0.9F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wanted), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
    }

    private static boolean isIdle(FactionNpcEntity one) {
        return one.isAlive() && one.getTarget() == null && one.orders() == null && one.job() != Job.HEALER && !one.isSleeping() && !one.isArcher() && !one.isPassenger();
    }
}
