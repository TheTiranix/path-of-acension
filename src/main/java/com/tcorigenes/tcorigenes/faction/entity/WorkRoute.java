// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Como llegar a una obra a la que no se llega caminando: ademas de caminar, cuenta como pasos poner un tablon para cruzar un hueco, subir sobre una columna
 * de tablones y abrir un bloque de la ciudad que tapa el paso. Es una busqueda A*, y se hace de a pocos lugares por tick (ver search).
 */
final class WorkRoute {
    /** Lo que hay que hacer para pasar a to: abrir dig, poner plank, y si es rise subir saltando sobre ese tablon. */
    record Step(BlockPos to, List<BlockPos> dig, BlockPos plank, boolean rise) {
        boolean isWalk() {
            return dig.isEmpty() && plank == null;
        }
    }

    private static final class Spot {
        private final BlockPos pos;
        private Spot from;
        private Step step;
        private double cost;
        private int digs;
        /** Ya puso o saco algo: de ahi en mas no baja de a mas de un escalon, que tiene que poder volver por donde vino. */
        private boolean worked;
        private boolean closed;

        private Spot(BlockPos pos) {
            this.pos = pos;
        }
    }

    private record Entry(Spot spot, double cost, double total) {
    }

    private static final int MOST_DIGS = 8;
    private static final int MARGIN = 26;
    private static final double PLANK = 2.0;
    private static final double DIG = 7.0;
    /** Cada bloque para arriba cuesta un paso y un tablon: contarlo de antemano evita que revise la ciudad entera antes de decidirse a subir. */
    private static final double UP = 2.6;

    private final FactionNpcEntity npc;
    private final BlockPos goal;
    private final double arm;
    private final boolean works;
    private final int most;
    private final Set<BlockPos> avoid;
    private final PathNavigationRegion region;
    private final BlockPos low;
    private final BlockPos high;
    private final Long2ObjectOpenHashMap<Spot> spots = new Long2ObjectOpenHashMap<>();
    private final PriorityQueue<Entry> open = new PriorityQueue<>((a, b) -> Double.compare(a.total, b.total));
    private int seen;
    private List<Step> found;

    /**
     * arm: a cuanto de los ojos tiene que quedar goal. works: puede poner y sacar bloques; si no, solo camina. worked: ya puso o saco algo para llegar a
     * start. most: cuantos lugares revisa antes de darse por vencido. avoid: donde ya probo y no pudo.
     */
    WorkRoute(FactionNpcEntity npc, BlockPos start, BlockPos goal, double arm, boolean works, boolean worked, int most, Set<BlockPos> avoid) {
        this.npc = npc;
        this.goal = goal;
        this.arm = arm;
        this.works = works;
        this.most = most;
        this.avoid = avoid;
        this.low = new BlockPos(Math.min(start.getX(), goal.getX()) - MARGIN, Math.min(start.getY(), goal.getY()) - 12, Math.min(start.getZ(), goal.getZ()) - MARGIN);
        this.high = new BlockPos(Math.max(start.getX(), goal.getX()) + MARGIN, Math.max(start.getY(), goal.getY()) + 12, Math.max(start.getZ(), goal.getZ()) + MARGIN);
        this.region = new PathNavigationRegion(npc.level(), low, high);
        Spot first = new Spot(start.immutable());
        first.worked = worked;
        spots.put(start.asLong(), first);
        open.add(new Entry(first, 0.0, guess(first.pos)));
    }

    /** El camino, vacio si ya esta ahi; null mientras no termino o si no hay forma (ver search). */
    List<Step> found() {
        return found;
    }

    /** Sigue buscando otro rato. true cuando termino, haya encontrado o no. */
    boolean search(int now) {
        for (int i = 0; i < now; i++) {
            Entry next = open.poll();
            if (next == null || seen > most) {
                return true;
            }
            Spot spot = next.spot;
            if (spot.closed || next.cost > spot.cost) {
                continue;
            }
            spot.closed = true;
            seen++;
            if (isGoal(spot.pos)) {
                found = new ArrayList<>();
                for (Spot s = spot; s.from != null; s = s.from) {
                    found.add(s.step);
                }
                Collections.reverse(found);
                return true;
            }
            expand(spot);
        }
        return false;
    }

    private boolean isGoal(BlockPos pos) {
        return !goal.equals(pos) && !goal.equals(pos.above()) && eyes(pos).distanceToSqr(Vec3.atCenterOf(goal)) < arm * arm;
    }

    private Vec3 eyes(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + npc.getEyeHeight(), pos.getZ() + 0.5);
    }

    private double guess(BlockPos pos) {
        double up = goal.getY() - arm - pos.getY() - npc.getEyeHeight();
        double flat = Math.max(0.0, Math.hypot(goal.getX() - pos.getX(), goal.getZ() - pos.getZ()) - arm);
        return flat * 1.2 + (up > 0.0 ? up * UP : Math.max(0.0, pos.getY() - goal.getY() - arm) * 0.6);
    }

    private void expand(Spot at) {
        BlockPos c = at.pos;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockPos n = c.relative(way);
            // a la misma altura: caminando, o con un tablon si falta el piso
            reach(at, n, 1.0, true, false, n.above(), n);
            // un escalon para arriba
            if (isFloor(n)) {
                reach(at, n.above(), 1.6, false, false, c.above(2), n.above(2), n.above());
            }
            // para abajo
            for (int drop = 1; drop <= (at.worked ? 1 : 3) && isOpen(n.above()) && isOpen(n.below(drop - 1)); drop++) {
                BlockPos to = n.below(drop);
                if (isOpen(to) && isFloor(to.below())) {
                    reach(at, to, 1.0 + drop * 0.6, false, false, to);
                    break;
                }
            }
        }
        if (isLadder(c)) {
            reach(at, c.above(), 1.2, false, true, c.above(), c.above(2));
        } else if (works && region.getBlockState(c).canBeReplaced() && region.getFluidState(c).isEmpty()) {
            reach(at, c.above(), 1.2 + PLANK, false, true, c.above(2)); // una columna: el tablon va donde esta parado
        }
        if (isLadder(c.below())) {
            reach(at, c.below(), 1.0, false, true);
        }
    }

    /** Suma el paso a to si se puede: need tiene que quedar libre (abriendolo si es de la ciudad) y abajo tiene que haber piso, o se pone uno si bridge. */
    private void reach(Spot at, BlockPos to, double cost, boolean bridge, boolean vertical, BlockPos... need) {
        if (to.getX() <= low.getX() || to.getX() >= high.getX() || to.getY() <= low.getY() || to.getY() >= high.getY() || to.getZ() <= low.getZ() || to.getZ() >= high.getZ() || avoid.contains(to)) {
            return;
        }
        Spot spot = spots.get(to.asLong());
        if (spot != null && (spot.closed || spot.cost <= at.cost + cost)) {
            return;
        }
        List<BlockPos> dig = List.of();
        for (BlockPos pos : need) {
            if (!isOpen(pos)) {
                if (!works || at.digs + dig.size() >= MOST_DIGS || region.getBlockState(pos.above()).getBlock() instanceof FallingBlock || !Repairs.canOpen((ServerLevel) npc.level(), pos)) {
                    return;
                }
                dig = dig.isEmpty() ? new ArrayList<>(3) : dig;
                dig.add(pos.immutable());
                cost += DIG;
            } else if (isHarmful(pos)) {
                return;
            }
        }
        if (isLow(to) && !isOpen(to.above(2))) {
            return;
        }
        BlockPos plank = null;
        boolean rise = false;
        if (vertical) {
            rise = to.getY() > at.pos.getY() && !isLadder(at.pos);
            plank = rise ? at.pos : null;
        } else if (!isFloor(to.below()) && !isLow(to) && !isLadder(to)) {
            if (!bridge || !works || !region.getBlockState(to.below()).canBeReplaced() || to.below().equals(goal)) {
                return;
            }
            plank = to.below();
            cost += PLANK;
        }
        if (plank != null && plank.equals(goal)) {
            return;
        }
        if (!region.getFluidState(to).isEmpty()) {
            cost += 2.0;
        }
        cost += at.cost;
        if (spot == null) {
            spots.put(to.asLong(), spot = new Spot(to.immutable()));
        } else if (spot.cost <= cost) {
            return;
        }
        spot.from = at;
        spot.cost = cost;
        spot.digs = at.digs + dig.size();
        spot.worked = at.worked || plank != null || !dig.isEmpty();
        spot.step = new Step(spot.pos, dig, plank, rise);
        open.add(new Entry(spot, cost, cost + guess(to)));
    }

    /** Pasa el cuerpo: vacio, una puerta que se abre, una escalera de mano o la mitad de abajo de un escalon. */
    private boolean isOpen(BlockPos pos) {
        BlockState state = region.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.CLIMBABLE) || state.getBlock() instanceof DoorBlock && !state.is(Blocks.IRON_DOOR) || state.getBlock() instanceof FenceGateBlock
                || top(state, pos) <= 0.0 || isLow(pos);
    }

    /** Una losa o una alfombra: se camina con los pies en esa misma celda. */
    private boolean isLow(BlockPos pos) {
        double top = top(region.getBlockState(pos), pos);
        return top > 0.0 && top <= 0.6;
    }

    private boolean isFloor(BlockPos pos) {
        BlockState state = region.getBlockState(pos);
        double top = top(state, pos);
        return top > 0.8 && top <= 1.0 || state.is(BlockTags.CLIMBABLE);
    }

    private boolean isLadder(BlockPos pos) {
        return region.getBlockState(pos).is(BlockTags.CLIMBABLE);
    }

    private boolean isHarmful(BlockPos pos) {
        BlockState state = region.getBlockState(pos);
        return state.getFluidState().is(FluidTags.LAVA) || state.getBlock() instanceof BaseFireBlock || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.COBWEB);
    }

    private double top(BlockState state, BlockPos pos) {
        VoxelShape shape = state.getCollisionShape(region, pos);
        return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
    }
}
