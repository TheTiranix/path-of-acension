// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.Talent;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlockEntity;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Agarrar una ballesta pesada que este libre y tirar con ella. El que tiene su puesto al lado la usa siempre; los demas guardias, solo si no tienen como
 * llegar a pie al que persiguen. Un arquero le apunta adonde va a estar el blanco; el resto, adonde lo ve.
 */
class ManCrossbowGoal extends Goal {
    private static final double SPEED = 4.2;
    private static final double OWN = 4.0;
    private static final double FAR = 16.0;
    private final FactionNpcEntity npc;
    private HeavyCrossbowBlockEntity crossbow;
    private int check;
    private int lost;
    private int hold;

    ManCrossbowGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = npc.getTarget();
        if (target == null || !npc.isGuard() || npc.job() == Job.MAGE || npc.isPassenger() || --check > 0) {
            return false;
        }
        check = 8;
        boolean own = npc.isArcher();
        if (!own && (npc.distanceTo(target) < 7.0 || npc.level() instanceof ServerLevel level && Repairs.route(level, target, npc.blockPosition()) != null && target.onGround())) {
            return false;
        }
        crossbow = HeavyCrossbowBlockEntity.find(npc, target, own ? OWN : FAR);
        return crossbow != null;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = npc.getTarget();
        return target != null && target.isAlive() && !crossbow.isRemoved() && (crossbow.isFree() || crossbow.isHeldBy(npc)) && lost < 50 && (npc.isArcher() || npc.distanceTo(target) > 4.0);
    }

    @Override
    public void start() {
        lost = 0;
        hold = 10;
        npc.setAggressive(true);
    }

    @Override
    public void stop() {
        crossbow.release(npc);
        npc.setAggressive(false);
        npc.getNavigation().stop();
        crossbow = null;
        check = 20;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = npc.getTarget();
        if (target == null || crossbow == null) {
            return;
        }
        Vec3 pivot = crossbow.pivot();
        Vec3 way = lead(target, pivot);
        Vec3 behind = pivot.subtract(new Vec3(way.x, 0.0, way.z).normalize().scale(1.25));
        if (npc.distanceToSqr(pivot.x, npc.getY(), pivot.z) > 2.6 * 2.6) {
            if (npc.tickCount % 10 == 0) {
                npc.getNavigation().moveTo(behind.x, crossbow.getBlockPos().getY(), behind.z, 1.1);
            }
            lost++;
            return;
        }
        if (!crossbow.isHeldBy(npc)) {
            crossbow.take(npc);
        }
        if (npc.tickCount % 10 == 0 && npc.distanceToSqr(behind.x, npc.getY(), behind.z) > 0.5) {
            npc.getNavigation().moveTo(behind.x, crossbow.getBlockPos().getY(), behind.z, 0.7);
        }
        npc.getLookControl().setLookAt(target, 30.0F, 60.0F);
        boolean sees = crossbow.sees(target);
        lost = sees ? 0 : lost + 1;
        boolean aimed = crossbow.aim(way, npc.isArcher() ? 9.0F : 5.0F);
        // un momento de puntería antes de soltar: se ve venir
        hold = aimed && sees && crossbow.isReady() ? hold - 1 : 10;
        if (hold <= 0) {
            hold = 10;
            double boost = npc.getAttributeValue(Attributes.ATTACK_DAMAGE) / npc.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
            crossbow.fire(npc, way.normalize(), !npc.isArcher() ? 3.0F : Talent.of(npc) == Talent.DIESTRO ? 0.15F : 0.35F, boost);
        }
    }

    private Vec3 lead(LivingEntity target, Vec3 pivot) {
        Vec3 at = new Vec3(target.getX(), target.getY(0.6), target.getZ());
        double time = at.distanceTo(pivot) / SPEED;
        if (npc.isArcher()) {
            Vec3 pace = new Vec3(target.getX() - target.xOld, target.onGround() ? 0.0 : target.getY() - target.yOld, target.getZ() - target.zOld);
            at = at.add(pace.scale(time + 1.0));
        }
        return at.add(0.0, 0.025 * time * time, 0.0).subtract(pivot.add(0.0, 0.2, 0.0)); // lo que cae en el camino
    }
}
