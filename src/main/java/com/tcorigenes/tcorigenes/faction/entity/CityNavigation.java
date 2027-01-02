// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jetbrains.annotations.Nullable;

/**
 * Como la de vanilla, mas lo que hace falta en una ciudad: sube y baja por escaleras de mano, abre portones y tapas (y los cierra al pasar) y, para
 * perseguir a un jugador de lejos o por varios pisos, sigue el mapa de pasos de la ciudad en vez de buscar cada uno por su cuenta (ver Routes).
 */
class CityNavigation extends GroundPathNavigation {
    private static final double CLOSE = 10.0;
    private static final int SHUT = 40;
    /** Ticks con el proximo paso justo arriba o abajo y sin escalera de mano: no va a llegar, y mientras tanto gira sobre si mismo. */
    private static final int HOPELESS = 15;
    private final Map<BlockPos, Integer> opened = new HashMap<>();
    private int over;
    /** Hasta cuando no sube por escaleras de mano: se quedo colgado de una. Sin valor inicial: el buscador de caminos se arma antes que estos campos. */
    private int grounded;

    CityNavigation(FactionNpcEntity npc, Level level) {
        super(npc, level);
    }

    @Override
    protected PathFinder createPathFinder(int most) {
        nodeEvaluator = new Climber(() -> mob.tickCount < grounded);
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, most);
    }

    /** Suelta la escalera de mano y por un rato busca otro camino. */
    void letGo() {
        grounded = mob.tickCount + 200;
        stop();
    }

    boolean isLettingGo() {
        return mob.tickCount < grounded;
    }

    /** Un camino que no llega, o que termina justo en una escalera, lo dejaba colgado en el hueco: se corta donde todavia pisa. */
    @Nullable
    @Override
    protected Path createPath(Set<BlockPos> targets, int range, boolean above, int accuracy, float reach) {
        Path path = super.createPath(targets, range, above, accuracy, reach);
        while (path != null && path.getNodeCount() > 0 && isHanging(path.getEndNode())) {
            path.truncateNodes(path.getNodeCount() - 1);
        }
        return path == null || path.getNodeCount() == 0 ? null : path;
    }

    private boolean isHanging(Node node) {
        BlockPos at = node.asBlockPos();
        return level.getBlockState(at).is(BlockTags.CLIMBABLE) && level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty() || level.getBlockState(at).isAir() && level.getBlockState(at.below()).is(BlockTags.CLIMBABLE);
    }

    @Override
    protected boolean canUpdatePath() {
        return super.canUpdatePath() || mob.onClimbable();
    }

    @Override
    public Path createPath(Entity target, int accuracy) {
        if (!(target instanceof Player) || !(level instanceof ServerLevel server)) {
            return super.createPath(target, accuracy);
        }
        Path direct = mob.distanceToSqr(target) < CLOSE * CLOSE ? super.createPath(target, accuracy) : null;
        if (direct != null && direct.canReach()) {
            return direct;
        }
        Path route = Repairs.route(server, target, mob.blockPosition());
        return route != null && route.getNodeCount() > 1 ? route : direct != null ? direct : super.createPath(target, accuracy);
    }

    @Override
    public void tick() {
        super.tick();
        if (!opened.isEmpty()) {
            shut();
        }
        if (path != null && !path.isDone() && (mob.tickCount + mob.getId()) % 4 == 0) {
            int next = path.getNextNodeIndex();
            Node to = path.getNode(next);
            BlockPos feet = to.asBlockPos();
            over = feet.getX() == mob.getBlockX() && feet.getZ() == mob.getBlockZ() && Math.abs(feet.getY() - mob.getY()) >= 1.0 && mob.onGround() && !mob.onClimbable() ? over + 4 : 0;
            if (over > HOPELESS) {
                over = 0;
                stop();
                return;
            }
            boolean vertical = feet.getX() == mob.getBlockX() && feet.getZ() == mob.getBlockZ() && feet.getY() != mob.getBlockY() || mob.onClimbable();
            for (int dy = vertical ? -1 : 0; dy <= (vertical ? 2 : 1); dy++) {
                open(feet.above(dy), vertical);
            }
            if (vertical) {
                open(mob.blockPosition().above(2), true);
            }
        }
    }

    private void open(BlockPos pos, boolean vertical) {
        BlockState state = level.getBlockState(pos);
        if ((state.getBlock() instanceof FenceGateBlock || vertical && state.getBlock() instanceof TrapDoorBlock && !state.is(Blocks.IRON_TRAPDOOR))
                && !state.getValue(BlockStateProperties.OPEN)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, true), 10);
            level.playSound(null, pos, SoundEvents.FENCE_GATE_OPEN, mob.getSoundSource(), 0.6F, 0.9F);
            opened.put(pos.immutable(), mob.tickCount + SHUT);
        }
    }

    /** Lo que abrio lo cierra cuando ya paso. */
    private void shut() {
        for (Iterator<Map.Entry<BlockPos, Integer>> it = opened.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> door = it.next();
            if (mob.tickCount >= door.getValue() && door.getKey().distToCenterSqr(mob.position()) > 4.0 || mob.tickCount > door.getValue() + 200) {
                BlockState state = level.getBlockState(door.getKey());
                if (state.getBlock() instanceof FenceGateBlock || state.getBlock() instanceof TrapDoorBlock) {
                    level.setBlock(door.getKey(), state.setValue(BlockStateProperties.OPEN, false), 10);
                }
                it.remove();
            }
        }
    }

    /** Suma a los vecinos de cada celda la de arriba y la de abajo de una escalera de mano, y toma un porton cerrado como una puerta. */
    private static class Climber extends WalkNodeEvaluator {
        private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        private final BooleanSupplier grounded;

        private Climber(BooleanSupplier grounded) {
            this.grounded = grounded;
        }

        /** Un gigante tambien busca camino por las puertas: se agacha, o las rompe. */
        @Override
        public void prepare(PathNavigationRegion region, Mob mob) {
            super.prepare(region, mob);
            entityHeight = Math.min(entityHeight, 2);
        }

        @Override
        public Node getStart() {
            return mob.onClimbable() ? getStartNode(mob.blockPosition()) : super.getStart();
        }

        @Override
        public int getNeighbors(Node[] out, Node from) {
            int n = super.getNeighbors(out, from);
            if (n < out.length - 2) {
                n = add(out, n, !grounded.getAsBoolean() && isLadder(from.x, from.y, from.z) ? free(from.x, from.y + 1, from.z) : null);
                n = add(out, n, isLadder(from.x, from.y - 1, from.z) ? free(from.x, from.y - 1, from.z) : null);
            }
            return n;
        }

        private static int add(Node[] out, int n, Node node) {
            if (node != null && !node.closed) {
                out[n++] = node;
            }
            return n;
        }

        private boolean isLadder(int x, int y, int z) {
            return level.getBlockState(at.set(x, y, z)).is(BlockTags.CLIMBABLE);
        }

        private Node free(int x, int y, int z) {
            BlockState state = level.getBlockState(at.set(x, y, z));
            if (!state.is(BlockTags.CLIMBABLE) && !(state.getBlock() instanceof TrapDoorBlock) && !state.getCollisionShape(level, at).isEmpty()) {
                return null;
            }
            Node node = getNode(x, y, z);
            node.type = BlockPathTypes.WALKABLE;
            node.costMalus = Math.max(node.costMalus, 0.0F);
            return node;
        }

        @Override
        public BlockPathTypes getBlockPathType(BlockGetter blocks, int x, int y, int z) {
            BlockState state = blocks.getBlockState(at.set(x, y, z));
            return state.getBlock() instanceof FenceGateBlock && !state.getValue(BlockStateProperties.OPEN) ? BlockPathTypes.WALKABLE_DOOR : super.getBlockPathType(blocks, x, y, z);
        }
    }
}
