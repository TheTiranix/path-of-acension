// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Los constructores reponen lo que le rompen a la ciudad, un bloque atras de otro y con el brazo mas corto que el de un jugador. Van caminando; si no llegan,
 * hacen una columna de tablones o abren un paso, y al irse desarman la columna y cierran lo que rompieron. Lo que llevan encima se acaba: lo buscan en el deposito.
 */
class RebuildGoal extends Goal {
    private static final double SEARCH = 160.0;
    /** Los de cerca van primero: cada uno mira cada vez mas lejos mientras quede trabajo sin tomar. */
    private static final double FIRST_LOOK = 16.0;
    /** Desde los ojos hasta el medio del bloque. */
    private static final double ARM = 3.6;
    /** Hasta donde sigue con lo de esa obra antes de cerrar el paso que abrio. */
    private static final double SITE = 9.0;
    private static final int PACE = 14;
    /** Bloques que carga por viaje, y lo que tarda en juntarlos. */
    private static final int LOAD = 24;
    private static final int GATHER = 60;
    private static final int TALLEST = 40;
    private static final int MOST_BREACHES = 8;
    /** Rompe para pasar solo si la obra esta ahi nomas; de mas lejos no vale la pena. */
    private static final double DIG = 7.0;
    /** Desde aca sigue el mapa de pasos de la ciudad. */
    private static final double FAR = 16.0;
    /** Sin acercarse en este tiempo, prueba de otra forma; y en este otro, lo deja para mas tarde. */
    private static final int STUCK = 30;
    private static final int GIVE_UP = 300;

    /** Un bloque que saco para pasar, y desde donde. */
    private record Breach(BlockPos pos, BlockPos from) {
    }

    private final FactionNpcEntity npc;
    private final Deque<BlockPos> pillar = new ArrayDeque<>();
    private final Deque<Breach> breaches = new ArrayDeque<>();
    private BlockPos job;
    private BlockPos rising;
    private BlockPos store;
    private int load = LOAD;
    private int rest;
    private int pause;
    private int trying;
    /** Lo mas cerca que estuvo de la obra: mientras se siga acercando no pierde la paciencia. */
    private double closest;
    /** Lo que lleva caminando para cerrar un paso. */
    private int walked;
    private double look = FIRST_LOOK;

    RebuildGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return npc.job() == Job.BUILDER && !npc.isPassenger() && npc.getTarget() == null && npc.mind().leader() == null && !npc.mind().hasNews() && !npc.mind().isSurprised();
    }

    private boolean isUnfinished() {
        return !pillar.isEmpty() || !breaches.isEmpty() || store != null;
    }

    @Override
    public boolean canUse() {
        if (--rest > 0 || !isFree()) {
            return false;
        }
        rest = 10;
        if (isUnfinished()) {
            return true;
        }
        look = Repairs.hasWork(npc) ? Math.min(SEARCH, look + 16.0) : FIRST_LOOK;
        job = look > FIRST_LOOK ? Repairs.claim(npc, look, false) : null;
        return job != null;
    }

    @Override
    public boolean canContinueToUse() {
        return (job != null || pause > 0 || isUnfinished()) && isFree(); // con pause todavia no miro que sigue
    }

    @Override
    public void start() {
        trying = 0;
        closest = Double.MAX_VALUE;
        pause = 0;
        rising = null;
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        if (job != null) {
            Repairs.release(npc, job);
            job = null;
        }
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (rising != null) {
            rise();
        } else if (--pause <= 0) {
            if (store != null) {
                fetch();
            } else if (job != null || next()) {
                build();
            }
        }
    }

    /** Lo que sigue: lo que alcanza desde ahi, lo de esa obra, bajar, cerrar el paso, y recien entonces otra obra. */
    private boolean next() {
        trying = 0;
        closest = Double.MAX_VALUE;
        job = load > 0 ? Repairs.claim(npc, ARM, true) : null;
        if (job != null) {
            return true;
        }
        if (!pillar.isEmpty()) {
            climbDown();
            return false;
        }
        if (load <= 0) {
            store = Repairs.depot((ServerLevel) npc.level(), npc.blockPosition());
            return false;
        }
        if (!breaches.isEmpty()) {
            job = Repairs.claim(npc, SITE, false);
            if (job == null) {
                close();
            }
            return job != null;
        }
        job = Repairs.claim(npc, SEARCH, false);
        return job != null;
    }

    private boolean reaches(BlockPos pos) {
        return npc.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) < ARM * ARM;
    }

    private void build() {
        lookAt(job);
        if (reaches(job)) {
            npc.getNavigation().stop();
            npc.swing(InteractionHand.MAIN_HAND);
            Repairs.fix(npc, job);
            job = null;
            load--;
            pause = PACE + npc.getRandom().nextInt(8);
        } else if (!pillar.isEmpty() && (Math.abs(job.getX() - npc.getBlockX()) > 2 || Math.abs(job.getZ() - npc.getBlockZ()) > 2 || job.getY() < npc.getY())) {
            Repairs.release(npc, job);
            job = null;
        } else if (!pillar.isEmpty()) {
            startRising();
        } else {
            approach();
        }
    }

    /** Caminando si se puede; si el camino termina antes, una columna o un paso. */
    private void approach() {
        double far = Math.sqrt(job.distToCenterSqr(npc.position()));
        if (far < closest - 1.0) {
            closest = far;
            trying %= 20;
        }
        trying++;
        walkTo(job, 2);
        if (trying > GIVE_UP) {
            leave();
        } else if (trying > STUCK && npc.getNavigation().isDone() && npc.onGround()) {
            double dx = job.getX() + 0.5 - npc.getX();
            double dz = job.getZ() + 0.5 - npc.getZ();
            if (Math.abs(dx) < 2.6 && Math.abs(dz) < 2.6 && job.getY() > npc.getY() + 1.0) {
                startRising();
            } else if (Math.hypot(dx, dz) < DIG) {
                breach(Direction.getNearest(dx, 0.0, dz));
            } else if (trying % 40 == 0) { // el camino se corta lejos: da un rodeo y busca de nuevo desde ahi
                Vec3 around = DefaultRandomPos.getPosTowards(npc, 12, 5, Vec3.atCenterOf(job), Math.PI / 2);
                if (around != null) {
                    npc.getNavigation().moveTo(around.x, around.y, around.z, 1.05);
                }
            }
        }
    }

    /** De lejos, por el mapa de la ciudad y de a tramos; de cerca, buscando el camino. */
    private void walkTo(BlockPos pos, int accuracy) {
        if (npc.getNavigation().isDone() && trying % 20 == 1) {
            Path path = pos.distToCenterSqr(npc.position()) > FAR * FAR ? Repairs.route((ServerLevel) npc.level(), npc.getUUID(), pos, npc.blockPosition()) : null;
            npc.getNavigation().moveTo(path != null && path.getNodeCount() > 1 ? path : npc.getNavigation().createPath(pos, accuracy), 1.05);
        }
    }

    /** No hay forma: que lo intente alguien dentro de un rato. */
    private void leave() {
        Repairs.giveUp(npc, job);
        job = null;
    }

    private boolean isOpen(BlockPos pos) {
        return npc.level().getBlockState(pos).getCollisionShape(npc.level(), pos).isEmpty();
    }

    /** Saca lo que le tapa el paso para ese lado, si es de la ciudad, y avanza un lugar. */
    private void breach(Direction way) {
        BlockPos from = npc.blockPosition();
        BlockPos front = from.relative(way);
        for (BlockPos pos : new BlockPos[] {front.above(), front}) {
            if (!isOpen(pos)) {
                if (breaches.size() >= MOST_BREACHES || !Repairs.open(npc, pos)) {
                    leave();
                } else {
                    npc.swing(InteractionHand.MAIN_HAND);
                    breaches.push(new Breach(pos, from));
                    pause = PACE * 2;
                }
                return;
            }
        }
        npc.getMoveControl().setWantedPosition(front.getX() + 0.5, front.getY(), front.getZ() + 0.5, 1.0);
        pause = 8;
    }

    /** Cierra lo ultimo que abrio, parado donde estaba cuando lo rompio. */
    private void close() {
        Breach last = breaches.peek();
        lookAt(last.pos());
        if (last.from().distToCenterSqr(npc.position()) < 2.0) {
            walked = 0;
            npc.getNavigation().stop();
            npc.swing(InteractionHand.MAIN_HAND);
            Repairs.fix(npc, last.pos()); // si ya lo cerro otro o hay alguien parado, queda anotado para despues
            breaches.pop();
            pause = PACE;
            return;
        }
        npc.getNavigation().moveTo(last.from().getX() + 0.5, last.from().getY(), last.from().getZ() + 0.5, 1.0);
        walked += 10;
        pause = 10;
        if (walked > GIVE_UP) {
            Repairs.release(npc, last.pos());
            breaches.pop();
            walked = 0;
        }
    }

    private void startRising() {
        BlockPos feet = npc.blockPosition();
        if (pillar.size() >= TALLEST) {
            leave();
        } else if (!isOpen(feet.above(2))) {
            if (breaches.size() < MOST_BREACHES && Repairs.open(npc, feet.above(2))) {
                breaches.push(new Breach(feet.above(2), feet));
                pause = PACE * 2;
            } else {
                leave();
            }
        } else {
            npc.getNavigation().stop();
            rising = feet;
            trying = 0;
            npc.setPos(feet.getX() + 0.5, npc.getY(), feet.getZ() + 0.5);
            npc.setDeltaMovement(0.0, 0.44, 0.0);
            npc.hasImpulse = true;
        }
    }

    /** En el aire: cuando los pies pasan el bloque de abajo, lo pone. */
    private void rise() {
        npc.setDeltaMovement(0.0, npc.getDeltaMovement().y, 0.0);
        if (npc.getY() >= rising.getY() + 1.0 && npc.getDeltaMovement().y < 0.12) {
            if (Repairs.scaffold(npc, rising)) {
                npc.swing(InteractionHand.MAIN_HAND);
                pillar.push(rising);
            }
            rising = null;
            pause = 8;
        } else if (++trying > 25) {
            rising = null;
            if (job != null) {
                leave();
            }
        }
    }

    /** Se baja sacando el tablon que tiene abajo, de a uno. */
    private void climbDown() {
        BlockPos top = pillar.pop();
        lookAt(top);
        npc.swing(InteractionHand.MAIN_HAND);
        Repairs.dismantle((ServerLevel) npc.level(), top);
        pause = 9;
    }

    /** Al deposito, a llenar la bolsa. */
    private void fetch() {
        trying++;
        lookAt(store);
        double far = store.distToCenterSqr(npc.position());
        if (far < 9.0 || far < 64.0 && trying > STUCK && npc.getNavigation().isDone() || trying > GIVE_UP * 4) { // el deposito esta lleno de barriles: alcanza con estar en la sala
            npc.getNavigation().stop();
            for (BlockPos pos : BlockPos.betweenClosed(store.offset(-4, -1, -4), store.offset(4, 2, 4))) {
                if (npc.level().getBlockEntity(pos) instanceof Container) {
                    lookAt(pos);
                    npc.level().playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6F, 0.9F);
                    break;
                }
            }
            npc.swing(InteractionHand.MAIN_HAND);
            load = LOAD;
            store = null;
            pause = GATHER;
        } else {
            walkTo(store, 1);
        }
    }

    private void lookAt(BlockPos pos) {
        npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40.0F, 60.0F);
    }
}
