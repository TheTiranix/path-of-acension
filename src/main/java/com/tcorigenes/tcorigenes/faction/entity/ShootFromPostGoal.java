// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.Talent;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/** Arquero de una torre: no deja su puesto; apunta, tensa el arco y suelta. El de vanilla camina hacia el blanco y se tiraria de la torre. */
class ShootFromPostGoal extends Goal {
    private static final int DRAW = 20;
    private static final float SPEED = 2.4F;
    private final FactionNpcEntity archer;
    private int rest;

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
    }

    @Override
    public void stop() {
        archer.setAggressive(false);
        archer.stopUsingItem();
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
        archer.getLookControl().setLookAt(target, 30.0F, 60.0F);
        boolean sees = archer.getSensing().hasLineOfSight(target);
        boolean covered = archer.isUsingItem() && archer.getUsedItemHand() == InteractionHand.OFF_HAND;
        if (!archer.isUsingItem() || covered) {
            if (--rest <= 0 && sees) {
                archer.stopUsingItem();
                archer.startUsingItem(InteractionHand.MAIN_HAND);
            } else if (rest > 6 && !covered && archer.getOffhandItem().getItem() instanceof ShieldItem) {
                archer.startUsingItem(InteractionHand.OFF_HAND); // entre tiro y tiro se cubre
            }
        } else if (sees && archer.getTicksUsingItem() >= DRAW / NpcRaces.haste(archer)) {
            archer.stopUsingItem();
            shoot(target);
            rest = 15 + archer.getRandom().nextInt(20);
        }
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
