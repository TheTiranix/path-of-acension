// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.Talent;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El arquero: apunta, tensa el arco y suelta, y entre tanto se corre de un lado al otro buscando angulo, se abre, se acerca o se aleja, siempre por donde hay piso (Footing). Si lo alcanzan, corre para
 * atras. El de una torre hace lo mismo sin dejar su puesto; el de vanilla camina hacia el blanco y se tiraria.
 */
class ShootFromPostGoal extends Goal {
    private static final int DRAW = 20;
    private static final float SPEED = 2.4F;
    /** Mas cerca que esto, corre; y la distancia comoda para tirar. */
    private static final double CAUGHT = 5.0, LEAST = 9.0, MOST = 20.0;
    /** Al que se le viene encima le clava la daga, si lleva una: desde cuan cerca, lo que tarda en bajar el brazo y lo que descansa. */
    private static final double STAB = 3.0;
    private static final int WINDUP = 8, RECOVER = 14;
    /** Cuanto se aparta de su puesto el de la torre. */
    private static final double POST = 2.6;
    private static final int TRIES = 12;
    /** Ticks sin verlo antes de ir a buscarlo. */
    private static final int LOST = 45;
    private final FactionNpcEntity archer;
    private int rest;
    private int step;
    private int side = 1;
    private int flee;
    private int breath;
    private int blind;
    /** Hacia donde va: MoveControl se olvida en cada tick, hay que repetirselo. */
    private Vec3 way;
    private float hurry;
    private boolean seeking;
    /** Ticks que faltan para que entre la puñalada; negativo, lo que lleva descansando. */
    private int stab;

    ShootFromPostGoal(FactionNpcEntity archer) {
        this.archer = archer;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return archer.isArcher() && archer.getTarget() != null && archer.getTarget().isAlive();
    }

    @Override
    public void start() {
        archer.getNavigation().stop();
        archer.setAggressive(true);
        step = archer.getRandom().nextInt(20);
        flee = 0;
        blind = 0;
        way = null;
        seeking = false;
    }

    @Override
    public void stop() {
        archer.setAggressive(false);
        archer.stopUsingItem();
        archer.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = archer.getTarget();
        if (target == null) {
            return;
        }
        breath--;
        if (stabs(target)) {
            return;
        }
        if (flee > 0) { // de espaldas y a la carrera: no tira
            if (--flee == 0 || archer.getNavigation().isDone()) {
                flee = 0;
                archer.getNavigation().stop();
            }
            return;
        }
        boolean sees = archer.getSensing().hasLineOfSight(target);
        blind = sees ? 0 : blind + 1;
        archer.getLookControl().setLookAt(target, 30.0F, 60.0F);
        if (!archer.isPassenger() && archer.onGround()) {
            if (archer.distanceToSqr(target) < CAUGHT * CAUGHT && breath <= 0 && run(target)) {
                return;
            }
            if (blind > LOST && !isPosted()) { // desde aca no hay por donde: va hacia el hasta que lo vea
                seeking = true;
                way = null;
                if (blind % 20 == 0 || archer.getNavigation().isDone()) {
                    archer.getNavigation().moveTo(target, 1.05);
                }
            } else if (--step <= 0) {
                step = move(target, sees) ? 16 + archer.getRandom().nextInt(26) : 10;
            }
        }
        if (sees && seeking) {
            seeking = false;
            step = 0;
            archer.getNavigation().stop();
        }
        if (way != null) {
            if (archer.position().distanceToSqr(way) < 0.16) {
                way = null;
            } else {
                archer.getMoveControl().setWantedPosition(way.x, way.y, way.z, hurry);
            }
        }
        if (archer.isCovering()) { // le viene una flecha: primero se tapa (Reflexes)
            return;
        }
        boolean covered = archer.isUsingItem() && archer.getUsedItemHand() == InteractionHand.OFF_HAND;
        if (!archer.isUsingItem() || covered) {
            if (--rest <= 0 && sees) {
                archer.stopUsingItem();
                archer.startUsingItem(InteractionHand.MAIN_HAND);
                archer.playSound(SoundEvents.CROSSBOW_LOADING_START, 0.9F, 1.3F); // se lo oye tensar
            } else if (rest > 6 && !covered && archer.getOffhandItem().getItem() instanceof ShieldItem) {
                archer.startUsingItem(InteractionHand.OFF_HAND); // entre tiro y tiro se cubre
            }
        } else if (sees && archer.getTicksUsingItem() >= DRAW / NpcRaces.haste(archer)) {
            archer.stopUsingItem();
            shoot(target);
            rest = 15 + archer.getRandom().nextInt(20);
        }
    }

    /** La daga de la otra mano; true mientras da el golpe. */
    private boolean stabs(LivingEntity target) {
        ItemStack blade = archer.getOffhandItem();
        double reach = STAB + target.getBbWidth() / 2.0;
        stab--;
        if (stab == 0 && archer.distanceToSqr(target) < reach * reach * 1.3) {
            double harm = archer.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (AttributeModifier its : blade.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
                harm += its.getOperation() == AttributeModifier.Operation.ADDITION ? its.getAmount() : 0.0;
            }
            target.hurt(archer.damageSources().mobAttack(archer), (float) harm);
        }
        if (stab > 0) {
            archer.getLookControl().setLookAt(target, 60.0F, 60.0F);
            return true;
        }
        if (stab > -RECOVER || blade.isEmpty() || blade.getItem() instanceof ShieldItem || archer.distanceToSqr(target) > reach * reach || !archer.getSensing().hasLineOfSight(target)) {
            return false;
        }
        flee = 0;
        way = null;
        archer.getNavigation().stop();
        archer.stopUsingItem();
        archer.swing(InteractionHand.OFF_HAND, true);
        stab = WINDUP;
        return true;
    }

    private boolean isPosted() {
        return archer.hasRestriction() && (!archer.isSoldier() || archer.isLookout());
    }

    /** Un paso para el costado, o hacia atras o adelante si esta muy cerca o muy lejos: de varios lugares, el que tenga mejor tiro. */
    private boolean move(LivingEntity target, boolean sees) {
        RandomSource random = archer.getRandom();
        if (sees && random.nextFloat() < 0.6F) { // si no lo ve sigue para el mismo lado, hasta que se abra el angulo
            side = -side;
        }
        double far = archer.distanceTo(target), towards = Math.atan2(target.getZ() - archer.getZ(), target.getX() - archer.getX());
        double wide = sees ? 3.2 : 6.0; // no lo ve: se abre mas
        Vec3 best = null;
        double most = sees ? 0.5 : -100.0;
        for (int i = 0; i < TRIES; i++) {
            double turn = far < LEAST ? 1.9 + random.nextDouble() * 0.9 : far > MOST ? 0.3 + random.nextDouble() * 0.7 : 1.1 + random.nextDouble() * 0.8;
            double angle = towards + turn * (i % 4 == 3 ? -side : side), length = 1.2 + random.nextDouble() * wide;
            Vec3 to = Footing.floor(archer, archer.getX() + Math.cos(angle) * length, archer.getY(), archer.getZ() + Math.sin(angle) * length, 1.0, 1.0);
            if (to == null || isPosted() && archer.getRestrictCenter().distToCenterSqr(to.x, archer.getRestrictCenter().getY() + 0.5, to.z) > POST * POST || !Footing.isWalkable(archer, to)) {
                continue;
            }
            double away = to.distanceTo(target.position()), score = (hasShot(to, target) ? 6.0 : 0.0) - Math.abs(away - Mth.clamp(away, LEAST, MOST)) * 0.6 + random.nextDouble();
            if (score > most) {
                most = score;
                best = to;
            }
        }
        if (best == null) {
            return false;
        }
        way = best;
        hurry = 0.95F;
        return true;
    }

    private boolean hasShot(Vec3 feet, LivingEntity target) {
        return archer.level().clip(new ClipContext(feet.add(0.0, archer.getEyeHeight(), 0.0), target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, archer)).getType() == HitResult.Type.MISS;
    }

    /** Lo alcanzaron: corre para el otro lado. Si no tiene adonde, tira a quemarropa. */
    private boolean run(LivingEntity target) {
        breath = 34; // si lo siguen alcanzando alterna: corre, tira, corre
        if (isPosted()) {
            Vec3 back = archer.position().subtract(target.position()).multiply(1.0, 0.0, 1.0).normalize().scale(2.2);
            Vec3 to = Footing.floor(archer, archer.getX() + back.x, archer.getY(), archer.getZ() + back.z, 0.6, 0.6);
            if (to == null || archer.getRestrictCenter().distToCenterSqr(to.x, archer.getRestrictCenter().getY() + 0.5, to.z) > POST * POST * 2.0 || !Footing.isWalkable(archer, to)) {
                return false;
            }
            way = to;
            hurry = 1.25F;
            return false;
        }
        Vec3 to = DefaultRandomPos.getPosAway(archer, 14, 6, target.position());
        if (to == null || to.distanceToSqr(target.position()) < archer.distanceToSqr(target) || !archer.getNavigation().moveTo(to.x, to.y, to.z, 1.3)) {
            return false;
        }
        archer.stopUsingItem();
        way = null;
        flee = 32 + archer.getRandom().nextInt(16);
        return true;
    }

    private void shoot(LivingEntity target) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(archer, new ItemStack(Items.ARROW), 1.0F);
        double dx = target.getX() - archer.getX();
        double dz = target.getZ() - archer.getZ();
        double far = dx * dx + dz * dz;
        // lo que cae la flecha en el camino crece con el cuadrado de la distancia
        double drop = far * 0.05 / (2 * SPEED * SPEED) * 1.15;
        // el nivel sube el daño de golpe del habitante: la flecha crece en la misma proporcion
        arrow.setBaseDamage(arrow.getBaseDamage() * archer.getAttributeValue(Attributes.ATTACK_DAMAGE) / archer.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        arrow.shoot(dx, target.getY(0.5) - arrow.getY() + drop, dz, SPEED, Talent.of(archer) == Talent.DIESTRO ? 1.5F : 3.0F);
        archer.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (archer.getRandom().nextFloat() * 0.4F + 0.8F));
        archer.level().addFreshEntity(arrow);
    }
}
