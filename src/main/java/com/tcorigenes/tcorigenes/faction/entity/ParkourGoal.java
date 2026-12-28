// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * El que pelea y no tiene por donde llegar a su enemigo: primero busca un salto exacto que lo acerque (Footing.leap), de un techo a otro o por arriba de un hueco. Si no hay ninguno, y tampoco pudo
 * abrirse paso (BreachGoal), se arma el camino con tablones: hacia arriba, o por sobre el vacio. Los tablones se caen solos despues (Repairs).
 */
class ParkourGoal extends Goal {
    /** Consultas sin avanzar (van tick por medio) antes de saltar y antes de poner tablones. */
    private static final int STILL = 10, DESPERATE = 40;
    private static final double NEAR = 26.0;
    private static final int WIDE = 4, DEEP = 5, PLANKS = 14;
    private final FactionNpcEntity npc;
    /** Donde ya cayo en esta persecucion: para no ir y volver entre dos lugares. */
    private final LongOpenHashSet used = new LongOpenHashSet();
    private Vec3 from = Vec3.ZERO;
    private int stuck;
    private Vec3 leap;
    private int air;
    private int planks;
    private int pause;
    private double base;
    /** El tablon siguiente, al cruzar: MoveControl se olvida en cada tick. */
    private Vec3 next;
    private boolean done;

    ParkourGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = npc.getTarget();
        if (target == null || !target.isAlive()) {
            stuck = 0;
            used.clear();
            return false;
        }
        if (!npc.isGuard() || npc.isArcher() || npc.isPassenger() || !npc.onGround() || npc.onClimbable() || !(npc.isSoldier() || npc.isHunting() || target instanceof Player)
                || npc.distanceToSqr(target) > NEAR * NEAR) {
            return false;
        }
        if (npc.position().distanceToSqr(from) > 2.2 || npc.distanceToSqr(target) < 6.0 && npc.getSensing().hasLineOfSight(target)) {
            stuck = 0;
            from = npc.position();
            return false;
        }
        stuck++;
        if (stuck % STILL == 0) {
            leap = find(target);
        }
        return leap != null || stuck >= DESPERATE && stuck % STILL == 0 && ForgeEventFactory.getMobGriefingEvent(npc.level(), npc);
    }

    /** El salto que mas lo acerca. */
    private Vec3 find(LivingEntity target) {
        Vec3 me = npc.position();
        double now = far(me, target), most = 1.0;
        Vec3 best = null;
        BlockPos to = null;
        for (int dx = -WIDE; dx <= WIDE; dx++) {
            for (int dz = -WIDE; dz <= WIDE; dz++) {
                if (dx * dx + dz * dz < 2) {
                    continue;
                }
                double x = Mth.floor(me.x) + dx + 0.5, z = Mth.floor(me.z) + dz + 0.5;
                for (double y = me.y; y > me.y - DEEP; y -= 2.0) {
                    Vec3 land = Footing.floor(npc, x, y, z, 1.05, 2.0);
                    double gain = land == null ? 0.0 : now - far(land, target);
                    if (gain <= most || used.contains(BlockPos.containing(land).asLong())) {
                        continue;
                    }
                    Vec3 push = Footing.leap(npc, land);
                    if (push != null) {
                        most = gain;
                        best = push;
                        to = BlockPos.containing(land);
                    }
                }
            }
        }
        if (to != null) {
            used.add(to.asLong());
        }
        return best;
    }

    /** Un desnivel pesa mas que la distancia: es lo que no se arregla caminando. */
    private static double far(Vec3 at, LivingEntity target) {
        return Math.hypot(at.x - target.getX(), at.z - target.getZ()) + 1.7 * Math.abs(at.y - target.getY());
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        planks = 0;
        pause = 0;
        next = null;
        done = false;
        if (leap != null) {
            jump();
        }
    }

    private void jump() {
        npc.setDeltaMovement(leap);
        npc.setOnGround(false); // si no, el primer tick lo frena como si siguiera en el piso
        npc.hasImpulse = true;
        npc.setYRot((float) Math.toDegrees(Math.atan2(-leap.x, leap.z)));
        npc.yBodyRot = npc.getYRot();
        leap = null;
        air = 2;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && npc.getTarget() != null && npc.getTarget().isAlive() && !npc.isInWater();
    }

    @Override
    public void stop() {
        leap = null;
        air = 0;
        stuck = 0;
        from = npc.position();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = npc.getTarget();
        if (target == null) {
            return;
        }
        npc.getLookControl().setLookAt(target);
        if (air > 0) {
            done = ++air > 45 || air > 4 && npc.onGround();
            npc.fallDistance = Math.min(npc.fallDistance, 3.0F);
            return;
        }
        if (planks >= PLANKS || !npc.onGround() && base == 0.0) {
            done = planks >= PLANKS;
            return;
        }
        if (target.getY() > npc.getY() + 1.2 || base != 0.0) {
            rise(target);
        } else {
            bridge(target);
        }
    }

    /** Salta y pone un tablon abajo. */
    private void rise(LivingEntity target) {
        if (base == 0.0) {
            if (pause-- > 0) {
                return;
            }
            leap = planks > 0 ? find(target) : null; // desde aca arriba capaz que ya llega
            if (leap != null) {
                jump();
                return;
            }
            if (!Footing.isFree(npc, npc.position().add(0.0, 1.1, 0.0))) {
                done = true; // hay techo: lo rompe BreachGoal
                return;
            }
            base = npc.getY() + 0.001;
            Vec3 middle = Vec3.atBottomCenterOf(npc.blockPosition());
            npc.setDeltaMovement((middle.x - npc.getX()) * 0.2, 0.42, (middle.z - npc.getZ()) * 0.2);
            npc.hasImpulse = true;
        } else if (npc.getY() >= base + 1.0) {
            place(BlockPos.containing(npc.getX(), base, npc.getZ()));
            base = 0.0;
            pause = 5;
        } else if (npc.onGround() && npc.getDeltaMovement().y <= 0.0) {
            base = 0.0;
            pause = 3;
        }
    }

    private void bridge(LivingEntity target) {
        if (next != null) {
            npc.getMoveControl().setWantedPosition(next.x, next.y, next.z, 0.9);
        }
        if (pause-- > 0) {
            return;
        }
        pause = 7;
        double dx = target.getX() - npc.getX(), dz = target.getZ() - npc.getZ();
        Direction way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        BlockPos ahead = npc.blockPosition().relative(way), under = ahead.below();
        if (npc.level().getBlockState(under).getCollisionShape(npc.level(), under).isEmpty() && !place(under) || !Footing.isFree(npc, Vec3.atBottomCenterOf(ahead)) || Math.hypot(dx, dz) < 1.5) {
            done = true;
            return;
        }
        next = Vec3.atBottomCenterOf(ahead);
        done = planks > 0 && npc.level().getBlockState(under.relative(way)).isFaceSturdy(npc.level(), under.relative(way), Direction.UP); // llego al otro lado
    }

    private boolean place(BlockPos pos) {
        planks++;
        npc.swing(InteractionHand.MAIN_HAND);
        return Repairs.scaffold(npc, pos);
    }
}
