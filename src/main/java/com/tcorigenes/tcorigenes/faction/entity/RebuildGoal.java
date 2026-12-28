// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Los constructores reponen lo que le rompen a la ciudad, un bloque atras de otro y con el brazo mas corto que el de un jugador. Van caminando; donde el
 * camino se corta piensan otro (ver WorkRoute) con tablones, columnas y pasos abiertos, y al irse vuelven por donde vinieron desarmando todo lo que
 * pusieron y cerrando lo que abrieron. Lo que llevan encima se acaba: lo buscan en el deposito.
 */
class RebuildGoal extends Goal {
    private static final double SEARCH = 160.0;
    /** Los de cerca van primero: cada uno mira cada vez mas lejos mientras quede trabajo sin tomar. */
    private static final double FIRST_LOOK = 16.0;
    /** Desde los ojos hasta el medio del bloque. */
    private static final double ARM = 3.6;
    /** Subido a un andamio sigue con lo que haya hasta esta distancia antes de desarmarlo. */
    private static final double SITE = 9.0;
    private static final double SITE_TALL = 6.0;
    private static final int PACE = 14;
    /** Bloques que carga por viaje, y lo que tarda en juntarlos. */
    private static final int LOAD = 24;
    private static final int GATHER = 60;
    /** Desde aca sigue el mapa de pasos de la ciudad. */
    private static final double FAR = 8.0;
    /** A esta distancia deja de seguir el mapa, que solo conoce lo que se camina, y piensa el camino entero con andamios. */
    private static final double PLAN = 30.0;
    /** Mas lejos que esto no arma un andamio: que lo haga otro. */
    private static final double FARTHEST = 64.0;
    /** Cuantos lugares revisa para pensar el camino: en total, desde arriba de un andamio, y por tick. */
    private static final int THINK = 14000;
    private static final int THINK_UP = 2500;
    private static final int THINK_TICK = 160;
    private static final int GIVE_UP = 300;
    private static final int UNDO = 40;
    private static final int LOST = 40;
    /** Caminatas seguidas sin acercarse: la ciudad puede obligar a rodear una cuadra, no mas. */
    private static final int MOST_STUCK = 4;

    /** Un tablon que puso o un bloque que saco. stand: donde se para para deshacerlo; at: cuantos lugares llevaba recorridos. */
    private record Work(BlockPos pos, boolean plank, BlockPos stand, int at) {
    }

    private final FactionNpcEntity npc;
    private final Deque<Work> works = new ArrayDeque<>();
    /** Por donde vino desde la primera obra: vuelve por ahi. */
    private final List<BlockPos> trail = new ArrayList<>();
    private final Deque<WorkRoute.Step> steps = new ArrayDeque<>();
    /** Donde algo no salio como pensaba. */
    private final Set<BlockPos> avoid = new HashSet<>();
    private WorkRoute search;
    /** Cuantos de los proximos pasos esta haciendo de una sola caminata. */
    private int leg;
    /** Cuanto lleva sin poder seguir el recorrido. */
    private int lost;
    private boolean leaving;
    private BlockPos job;
    private BlockPos rising;
    private BlockPos store;
    private int load = LOAD;
    private int rest;
    private int pause;
    /** Ticks que lleva con lo que esta haciendo ahora. */
    private int trying;
    /** Caminatas hacia la obra (-1: ya no sirve caminar), lo mas cerca que estuvo y cuantas seguidas no lo acercaron. */
    private int walks;
    private double closest;
    /** Ya penso un camino para esta obra desde lejos. */
    private boolean thought;
    private int stuck;
    private double look = FIRST_LOOK;

    RebuildGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return npc.job() == Job.BUILDER && !npc.isPassenger() && npc.getTarget() == null && npc.mind().leader() == null && !npc.mind().hasNews() && !npc.mind().isSurprised()
                && !Repairs.isEmbattled(npc, npc.blockPosition()) && (job == null || !Repairs.isEmbattled(npc, job));
    }

    private boolean isUnfinished() {
        return !works.isEmpty() || store != null;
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
        job = look > FIRST_LOOK ? Repairs.claim(npc, look, SEARCH, false) : null;
        return job != null;
    }

    @Override
    public boolean canContinueToUse() {
        return (job != null || pause > 0 || isUnfinished()) && isFree(); // con pause todavia no miro que sigue
    }

    @Override
    public void start() {
        pause = 0;
        rising = null;
        avoid.clear();
        begin();
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        if (job != null) {
            Repairs.release(npc, job);
            job = null;
        }
        forgetWay();
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** Arranca de cero con otra cosa. */
    private void begin() {
        trying = 0;
        walks = 0;
        stuck = 0;
        closest = Double.MAX_VALUE;
        thought = false;
        forgetWay();
    }

    private void forgetWay() {
        steps.clear();
        search = null;
        leg = 0;
    }

    @Override
    public void tick() {
        if (rising != null) {
            rise();
        } else if (--pause <= 0) {
            if (!steps.isEmpty()) {
                follow();
            } else if (search != null) {
                think();
            } else if (leaving) {
                undo();
            } else if (store != null) {
                fetch();
            } else if (job != null || next()) {
                build();
            }
        }
    }

    /** Lo que sigue: lo que alcanza desde ahi, lo de esa obra, desarmar lo que puso, y recien entonces otra obra. */
    private boolean next() {
        begin();
        job = load > 0 ? Repairs.claim(npc, ARM, SEARCH, true) : null;
        if (job == null && !works.isEmpty()) {
            job = load > 0 ? Repairs.claim(npc, SITE, SITE_TALL, false) : null;
            leaving = job == null;
        } else if (job == null && load <= 0) {
            store = Repairs.depot((ServerLevel) npc.level(), npc.blockPosition());
        } else if (job == null) {
            avoid.clear();
            job = Repairs.claim(npc, SEARCH, SEARCH, false);
        }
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
        } else if (!works.isEmpty()) {
            plan(job, ARM, true, THINK_UP); // ya esta arriba de algo: caminando no se va a ningun lado
        } else if (!thought && Math.hypot(job.getX() - npc.getX(), job.getZ() - npc.getZ()) < PLAN || !walkTowards(job)) {
            if (job.distToCenterSqr(npc.position()) < FARTHEST * FARTHEST) {
                thought = true;
                plan(job, ARM, true, THINK);
            } else {
                noWay();
            }
        }
    }

    /**
     * Caminando, de a tramos: por el mapa de la ciudad mientras se pueda y al final buscando el camino. false cuando ya no se acerca mas asi: cada uno de los
     * dos puede mandarlo para un lado distinto, y seguir probando era quedarse yendo y viniendo en el mismo lugar.
     */
    private boolean walkTowards(BlockPos pos) {
        if (!npc.getNavigation().isDone()) {
            return ++trying < GIVE_UP * 4;
        }
        trying = 0;
        double far = Math.sqrt(pos.distToCenterSqr(npc.position()));
        stuck = far < closest - 1.0 ? 0 : stuck + 1;
        closest = Math.min(closest, far);
        if (stuck > MOST_STUCK || walks < 0) {
            walks = -1;
            return false;
        }
        walks++;
        Path path = pos.distToCenterSqr(npc.position()) > FAR * FAR ? Repairs.route((ServerLevel) npc.level(), npc.getUUID(), pos, npc.blockPosition()) : null;
        if (path == null || path.getNodeCount() < 2) {
            path = npc.getNavigation().createPath(pos, 2);
        }
        return path != null && npc.getNavigation().moveTo(path, 1.05);
    }

    // ------------------------------------------------------------------ andamios

    private void plan(BlockPos goal, double arm, boolean build, int most) {
        npc.getNavigation().stop();
        BlockPos here = npc.blockPosition();
        if (works.isEmpty()) {
            trail.clear();
        }
        if (trail.isEmpty() || !trail.get(trail.size() - 1).equals(here)) {
            trail.add(here);
        }
        search = new WorkRoute(npc, here, goal, arm, build, !works.isEmpty(), most, avoid);
    }

    /** Se queda mirando la obra mientras piensa. */
    private void think() {
        lookAt(store != null ? store : job);
        if (search.search(THINK_TICK)) {
            List<WorkRoute.Step> found = search.found();
            search = null;
            if (found == null) {
                noWay();
            } else {
                steps.addAll(found);
                trying = 0;
                if (store == null) {
                    Repairs.keep(npc, job);
                }
            }
        }
    }

    /** No hay forma: desde un andamio, bajar y probar desde el piso; desde el piso, que lo intente alguien dentro de un rato. */
    private void noWay() {
        forgetWay();
        if (store != null) {
            arrive();
        } else if (works.isEmpty() && walks >= 0) {
            npc.getNavigation().stop(); // pensarlo de lejos no alcanzo: se acerca todo lo que pueda y prueba de nuevo
        } else if (works.isEmpty()) {
            Repairs.giveUp(npc, job);
            job = null;
        } else {
            Repairs.release(npc, job);
            job = null;
            leaving = true;
        }
    }

    /** El proximo paso: primero abre lo que tapa, despues pone el tablon, y pasa. */
    private void follow() {
        WorkRoute.Step step = steps.peek();
        BlockPos here = trail.get(trail.size() - 1);
        if (++trying > 60 + leg * 15) {
            stumble(step);
            return;
        }
        if (!step.isWalk()) {
            if (!isAt(here)) {
                if (isUnder(here)) {
                    stumble(step);
                } else {
                    moveTo(here);
                }
                return;
            }
            npc.getNavigation().stop();
            for (BlockPos pos : step.dig()) {
                if (!isOpen(pos)) {
                    lookAt(pos);
                    if (Repairs.open(npc, pos)) {
                        npc.swing(InteractionHand.MAIN_HAND);
                        works.push(new Work(pos, false, here, trail.size()));
                        trying = 0;
                        pause = PACE * 2;
                    } else {
                        stumble(step);
                    }
                    return;
                }
            }
            if (step.rise()) {
                jump(here);
                return;
            }
            if (step.plank() != null && npc.level().getBlockState(step.plank()).canBeReplaced()) {
                lookAt(step.plank());
                npc.swing(InteractionHand.MAIN_HAND);
                if (!Repairs.scaffold(npc, step.plank())) {
                    stumble(step);
                    return;
                }
                works.push(new Work(step.plank(), true, here, trail.size()));
                pause = 6;
            }
            steps.poll();
            steps.addFirst(new WorkRoute.Step(step.to(), List.of(), null, false));
            leg = 0;
            trying = 0;
            return;
        }
        List<BlockPos> walk = steps.stream().takeWhile(WorkRoute.Step::isWalk).map(WorkRoute.Step::to).toList();
        if (leg == 0) {
            leg = walk.size();
            lost = 0;
            npc.getNavigation().moveTo(path(walk), 1.0);
        }
        BlockPos last = walk.get(leg - 1);
        if (isAt(last)) {
            for (; leg > 0; leg--) {
                trail.add(steps.poll().to());
            }
            trying = 0;
        } else if (npc.getNavigation().isDone()) {
            if (isUnder(last) || lost > LOST) {
                stumble(step);
            } else if (last.distToCenterSqr(npc.position()) < 4.0) {
                lost++;
                moveTo(last);
            } else { // se corto en el medio: retoma desde el lugar del recorrido que tiene mas cerca
                lost += 12;
                int near = 0;
                for (int i = 1; i < leg; i++) {
                    near = walk.get(i).distToCenterSqr(npc.position()) < walk.get(near).distToCenterSqr(npc.position()) ? i : near;
                }
                npc.getNavigation().moveTo(path(walk.subList(near, leg)), 1.0);
            }
        }
    }

    /** Algo no estaba como pensaba (se cruzo alguien, otro puso un bloque): piensa de nuevo desde donde quedo. */
    private void stumble(WorkRoute.Step step) {
        avoid.add(step.to());
        forgetWay();
        trying = 0;
        if (avoid.size() > 6) {
            avoid.clear();
            noWay();
        } else if (store == null && job != null) {
            plan(job, ARM, true, works.isEmpty() ? THINK : THINK_UP);
        }
    }

    private static Path path(List<BlockPos> places) {
        List<Node> nodes = new ArrayList<>();
        for (BlockPos pos : places) {
            Node node = new Node(pos.getX(), pos.getY(), pos.getZ());
            node.type = BlockPathTypes.WALKABLE;
            nodes.add(node);
        }
        return new Path(nodes, places.get(places.size() - 1), true);
    }

    private boolean isAt(BlockPos pos) {
        return Math.abs(npc.getX() - pos.getX() - 0.5) < 0.35 && Math.abs(npc.getZ() - pos.getZ() - 0.5) < 0.35 && Math.abs(npc.getY() - pos.getY()) < 0.8;
    }

    /** En la misma columna pero a otra altura: mandarlo ahi lo deja girando sobre si mismo. */
    private boolean isUnder(BlockPos pos) {
        return npc.onGround() && Math.abs(npc.getX() - pos.getX() - 0.5) < 0.5 && Math.abs(npc.getZ() - pos.getZ() - 0.5) < 0.5 && Math.abs(npc.getY() - pos.getY()) >= 0.8;
    }

    private void moveTo(BlockPos pos) {
        npc.getMoveControl().setWantedPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.8);
    }

    private boolean isOpen(BlockPos pos) {
        return npc.level().getBlockState(pos).getCollisionShape(npc.level(), pos).isEmpty();
    }

    private void jump(BlockPos feet) {
        rising = feet;
        trying = 0;
        npc.setPos(feet.getX() + 0.5, npc.getY(), feet.getZ() + 0.5);
        npc.setDeltaMovement(0.0, 0.44, 0.0);
        npc.hasImpulse = true;
    }

    /** En el aire: cuando los pies pasan el bloque de abajo, lo pone. */
    private void rise() {
        npc.setDeltaMovement(0.0, npc.getDeltaMovement().y, 0.0);
        if (npc.getY() >= rising.getY() + 1.0 && npc.getDeltaMovement().y < 0.12) {
            if (Repairs.scaffold(npc, rising)) {
                npc.swing(InteractionHand.MAIN_HAND);
                works.push(new Work(rising, true, rising.above(), trail.size()));
                trail.add(rising.above());
                steps.poll();
                trying = 0;
                pause = 8;
            } else {
                stumble(steps.peek());
            }
            rising = null;
        } else if (++trying > 25) {
            rising = null;
            stumble(steps.peek());
        }
    }

    /** Deshace lo ultimo que hizo, parado donde estaba al hacerlo: saca el tablon o cierra el paso. */
    private void undo() {
        Work last = works.peek();
        if (last == null) {
            leaving = false;
            trail.clear();
            begin();
            return;
        }
        if (last.plank() && !Repairs.isScaffold((ServerLevel) npc.level(), last.pos())) {
            finish(last); // ya se cayo o lo saco otro
            return;
        }
        lookAt(last.pos());
        // si no puede volver a donde estaba, lo hace desde donde quedo mientras le alcance el brazo
        if (isAt(last.stand()) || last.plank() && last.pos().above().equals(npc.blockPosition()) || (trying > UNDO || isUnder(last.stand())) && reaches(last.pos())) {
            npc.getNavigation().stop();
            npc.swing(InteractionHand.MAIN_HAND);
            if (last.plank()) {
                Repairs.dismantle((ServerLevel) npc.level(), last.pos());
            } else {
                Repairs.fix(npc, last.pos()); // si ya lo cerro otro o hay alguien parado, queda anotado para despues
            }
            pause = last.plank() ? 9 : PACE;
            finish(last);
        } else if (++trying > UNDO + (trail.size() - last.at()) * 8) { // lo sacaron de ahi: el tablon se cae solo y el paso lo cierra otro
            if (!last.plank()) {
                Repairs.release(npc, last.pos());
            }
            finish(last);
        } else if (trying == 1 && last.at() <= trail.size()) {
            List<BlockPos> back = new ArrayList<>(trail.subList(trail.get(last.at() - 1).equals(last.stand()) ? last.at() - 1 : last.at(), trail.size()));
            Collections.reverse(back);
            if (!back.isEmpty()) {
                npc.getNavigation().moveTo(path(back), 1.0);
            }
        } else if (npc.getNavigation().isDone()) {
            if (isUnder(last.stand())) {
                trying += 10; // esta arriba o abajo: caminando no llega
            } else if (last.stand().distToCenterSqr(npc.position()) < 4.0) {
                moveTo(last.stand());
            } else if (trying % 40 == 0) {
                npc.getNavigation().moveTo(last.stand().getX() + 0.5, last.stand().getY(), last.stand().getZ() + 0.5, 1.0);
            }
        }
    }

    private void finish(Work last) {
        works.pop();
        trying = 0;
        while (trail.size() > last.at()) {
            trail.remove(trail.size() - 1);
        }
    }

    // ------------------------------------------------------------------ el deposito

    private void fetch() {
        lookAt(store);
        double far = store.distToCenterSqr(npc.position());
        if (far < 9.0) {
            arrive();
        } else if (!walkTowards(store)) {
            if (far < 64.0 || !avoid.isEmpty()) { // esta lleno de barriles: alcanza con estar en la sala
                arrive();
            } else {
                avoid.add(store); // un solo intento
                plan(store, 4.0, false, THINK);
            }
        }
    }

    /** Llena la bolsa. */
    private void arrive() {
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
        avoid.clear();
        begin();
        pause = GATHER;
    }

    private void lookAt(BlockPos pos) {
        npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40.0F, 60.0F);
    }
}
