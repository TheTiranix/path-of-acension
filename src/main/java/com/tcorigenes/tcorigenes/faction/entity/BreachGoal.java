// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.block.PrivateChestBlock;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** El guardia que no tiene por donde llegar al que persigue, o al que encerraron, se abre paso con el pico, el hacha o la pala. El gigante tiene en cuenta su altura, y rompe el doble de rapido. */
class BreachGoal extends Goal {
    /** Marca la herramienta en la otra mano, por si el mundo se guarda a mitad de camino. */
    static final String TOOL = "pa_brecha";
    private static final double REACH = 4.5;
    private static final int LONGEST = 160;
    /** Consultas quieto antes de romper: van tick por medio, son dos segundos. */
    private static final int STILL = 20, GIANT_STILL = 7;
    private static final double NEAR = 20.0, CLIMB = 2.0;
    /** Mas duro que esto (obsidiana reforzada, piedra base) no lo intenta. */
    private static final float HARDEST = 60.0F;
    private final FactionNpcEntity npc;
    private BlockPos block;
    private ItemStack held = ItemStack.EMPTY;
    private int stuck;
    private Vec3 from = Vec3.ZERO;
    private int check;
    private int ticks;
    private int needed;

    BreachGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!npc.isGuard() || npc.isArcher() || npc.isPassenger() || !npc.onGround()) {
            return false;
        }
        LivingEntity target = npc.getTarget();
        if (target != null && !((target instanceof Player || npc.isSoldier() || npc.isHunting()) && npc.distanceToSqr(target) < NEAR * NEAR) && !isEnclosed()) {
            return false; // ni por un zombi del otro lado de la muralla, ni cruzando media ciudad en linea recta
        }
        if (target != null) {
            // no importa si tiene camino: contra una pared lo recalcula y nunca lo termina. Importa que hace rato que no avanza y no lo alcanza
            if (npc.position().distanceToSqr(from) > 2.0 || npc.distanceToSqr(target) < 6.0 && npc.getSensing().hasLineOfSight(target)) {
                stuck = 0;
                from = npc.position();
                return false;
            }
            if (++stuck < (tall() > 2 ? GIANT_STILL : STILL)) {
                return false;
            }
            if (target.getY() > npc.getY() + CLIMB && Footing.isFree(npc, npc.position().add(0.0, 1.1, 0.0))) {
                return false; // esta arriba y hay lugar: picar la base no sirve, sube con tablones (ParkourGoal)
            }
            block = towards(target);
        } else {
            stuck = 0;
            if (--check > 0) {
                return false;
            }
            check = 50;
            block = isEnclosed() ? wayOut() : null;
        }
        return block != null && ForgeEventFactory.getMobGriefingEvent(npc.level(), npc);
    }

    @Override
    public boolean canContinueToUse() {
        return block != null && npc.isAlive();
    }

    @Override
    public void start() {
        held = npc.getOffhandItem();
        begin();
    }

    private void begin() {
        BlockState state = npc.level().getBlockState(block);
        needed = Mth.clamp((int) (state.getDestroySpeed(npc.level(), block) * (tall() > 2 ? 7.0F : 14.0F)), 8, LONGEST);
        ticks = 0;
        ItemStack tool = new ItemStack(state.is(BlockTags.MINEABLE_WITH_AXE) ? Items.IRON_AXE : state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Items.IRON_SHOVEL : Items.IRON_PICKAXE);
        tool.getOrCreateTag().putBoolean(TOOL, true);
        npc.setItemSlot(EquipmentSlot.OFFHAND, tool);
        npc.getNavigation().stop();
    }

    @Override
    public void stop() {
        if (block != null) {
            npc.level().destroyBlockProgress(npc.getId(), block, -1);
        }
        npc.setItemSlot(EquipmentSlot.OFFHAND, held);
        block = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (block == null) {
            return;
        }
        npc.getLookControl().setLookAt(Vec3.atCenterOf(block));
        if (!isBreakable(block) || npc.getEyePosition().distanceToSqr(Vec3.atCenterOf(block)) > (REACH + 1.5) * (REACH + 1.5)) {
            next();
            return;
        }
        if (ticks % 6 == 0) {
            npc.swing(InteractionHand.OFF_HAND);
            BlockState state = npc.level().getBlockState(block);
            npc.level().playSound(null, block, state.getSoundType(npc.level(), block, npc).getHitSound(), npc.getSoundSource(), 0.6F, 0.8F);
        }
        npc.level().destroyBlockProgress(npc.getId(), block, ticks * 10 / needed);
        if (++ticks >= needed) {
            // lo del reino no suelta nada: lo reponen los constructores
            boolean own = npc.level() instanceof ServerLevel level && Repairs.isOwn(level, block);
            npc.level().destroyBlockProgress(npc.getId(), block, -1);
            npc.level().destroyBlock(block, !own, npc);
            next();
        }
    }

    /** Ya abrio ese: sigue con otro si todavia no puede pasar. */
    private void next() {
        LivingEntity target = npc.getTarget();
        npc.level().destroyBlockProgress(npc.getId(), block, -1);
        block = null;
        stuck = 0;
        if (target != null) {
            Path path = npc.getNavigation().createPath(target, 1);
            // alcanza con que el camino nuevo lo acerque
            if (path == null || !path.canReach() && (path.getEndNode() == null || path.getEndNode().asVec3().distanceTo(target.position()) > npc.distanceTo(target) - 2.0)) {
                block = towards(target);
            }
        } else if (isEnclosed()) {
            block = wayOut();
        }
        if (block != null) {
            begin();
        }
    }

    // ------------------------------------------------------------------ que bloque

    /** Cuantos bloques de alto ocupa. */
    private int tall() {
        return Mth.ceil(npc.getBbHeight() - 0.05F);
    }

    private boolean isBreakable(BlockPos pos) {
        BlockState state = npc.level().getBlockState(pos);
        float hard = state.getDestroySpeed(npc.level(), pos);
        return !state.getCollisionShape(npc.level(), pos).isEmpty() && hard >= 0.0F && hard <= HARDEST && !(state.getBlock() instanceof PrivateChestBlock);
    }

    /** El primero que le estorba yendo derecho hacia el blanco: a la altura de la cabeza y despues de los pies. */
    private BlockPos towards(LivingEntity target) {
        BlockPos feet = npc.blockPosition();
        double dx = target.getX() - npc.getX();
        double dy = target.getY() - npc.getY();
        double dz = target.getZ() - npc.getZ();
        Direction ahead = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        if (Math.hypot(dx, dz) > 1.2) {
            BlockPos front = feet.relative(ahead);
            // para subir hace falta lugar sobre la cabeza; para bajar, sacar el escalon de adelante
            List<BlockPos> order = new ArrayList<>();
            if (dy > 1.0) {
                order.add(feet.above(tall()));
            }
            for (int up = dy > 1.0 ? tall() : tall() - 1; up >= (dy > 1.0 ? 1 : dy < -1.0 ? -1 : 0); up--) {
                order.add(front.above(up));
            }
            for (BlockPos pos : order) {
                if (isBreakable(pos)) {
                    return pos;
                }
            }
        } else if (dy < -1.0 && isBreakable(feet.below())) {
            return feet.below();
        } else if (dy > 1.0 && isBreakable(feet.above(tall()))) {
            return feet.above(tall());
        }
        for (Vec3 from : new Vec3[] {npc.getEyePosition(), npc.position().add(0.0, 0.5, 0.0)}) {
            BlockHitResult hit = npc.level().clip(new ClipContext(from, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, npc));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceTo(from) < REACH && isBreakable(hit.getBlockPos())) {
                return hit.getBlockPos();
            }
        }
        return null;
    }

    private boolean isShut(BlockPos pos) {
        return !npc.level().getBlockState(pos).getCollisionShape(npc.level(), pos).isEmpty();
    }

    /** No puede dar un paso para ningun lado, ni subiendo un escalon. */
    private boolean isEnclosed() {
        BlockPos feet = npc.blockPosition();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = feet.relative(side);
            boolean level = true;
            boolean step = !isShut(feet.above(tall()));
            for (int up = 0; up < tall(); up++) {
                level &= !isShut(next.above(up));
                step &= !isShut(next.above(up + 1));
            }
            if (level || step) {
                return false;
            }
        }
        return true;
    }

    /** Primero lo que puso un forastero; si no hay, lo que sea. */
    private BlockPos wayOut() {
        BlockPos any = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int up = tall() - 1; up >= 0; up--) {
                BlockPos pos = npc.blockPosition().relative(side).above(up);
                if (isBreakable(pos)) {
                    if (npc.level() instanceof ServerLevel level && !Repairs.isOwn(level, pos)) {
                        return pos;
                    }
                    any = any == null ? pos : any;
                }
            }
        }
        return any;
    }
}
