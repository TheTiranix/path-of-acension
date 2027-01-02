// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.siege.Element;
import com.tcorigenes.tcorigenes.faction.siege.SpellBoltEntity;
import com.tudominio.elementaldamage.ElementalDamageSource;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** El mago pelea de lejos: se mantiene a distancia, tira la magia de su reino y cada tanto marca el suelo bajo el enemigo, que revienta un segundo despues. */
class CastGoal extends Goal {
    private static final float BOLT = 6.0F;
    private static final float BURST = 9.0F;
    private static final int FUSE = 26;
    private static final double RADIUS = 2.4;
    private static final double CLOSE = 10.0;
    private final FactionNpcEntity mage;
    private int rest = 20;
    private int charge;
    private int casts;
    private Vec3 mark;
    private int fuse;

    CastGoal(FactionNpcEntity mage) {
        this.mage = mage;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mage.job() == Job.MAGE && mage.getTarget() != null && mage.getTarget().isAlive();
    }

    @Override
    public void start() {
        mage.setAggressive(true);
    }

    @Override
    public void stop() {
        mage.setAggressive(false);
        mage.getNavigation().stop();
        charge = 0;
        mark = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mage.getTarget();
        if (target == null) {
            return;
        }
        Element element = Element.of(mage.getKingdom());
        burn(element);
        mage.getLookControl().setLookAt(target, 40.0F, 60.0F);
        boolean sees = mage.getSensing().hasLineOfSight(target);
        move(target, sees);
        if (charge > 0) {
            Vec3 hand = mage.getEyePosition().add(mage.getLookAngle().scale(0.6));
            ((ServerLevel) mage.level()).sendParticles(element.particle, hand.x, hand.y - 0.2, hand.z, 2, 0.12, 0.12, 0.12, 0.01);
            if (--charge == 0 && sees) {
                cast(target, element);
            }
        } else if (--rest <= 0 && sees && mage.distanceTo(target) < 26.0) {
            charge = 12;
            rest = (int) ((38 + mage.getRandom().nextInt(24)) / NpcRaces.haste(mage));
        }
    }

    private void move(LivingEntity target, boolean sees) {
        double far = mage.distanceTo(target);
        if (mage.tickCount % 10 != 0) {
            return;
        }
        if (far < CLOSE) { // no deja que se le acerquen: recula tirando
            Vec3 away = DefaultRandomPos.getPosAway(mage, 12, 5, target.position());
            if (away != null && away.distanceToSqr(target.position()) > far * far) {
                mage.getNavigation().moveTo(away.x, away.y, away.z, far < 6.0 ? 1.35 : 1.15);
            }
        } else if (far > 19.0 || !sees) {
            mage.getNavigation().moveTo(target, 1.0);
        } else if (mage.tickCount % 30 == 0 || mage.getNavigation().isDone()) { // a distancia no se queda quieto: se corre de costado
            double turn = Math.atan2(mage.getZ() - target.getZ(), mage.getX() - target.getX()) + (mage.getRandom().nextBoolean() ? 0.35 : -0.35);
            Vec3 to = Footing.floor(mage, target.getX() + Math.cos(turn) * 13.0, mage.getY(), target.getZ() + Math.sin(turn) * 13.0, 1.5, 2.5);
            if (to != null) {
                mage.getNavigation().moveTo(to.x, to.y, to.z, 0.95);
            }
        }
    }

    private float power() {
        return (float) (mage.getAttributeValue(Attributes.ATTACK_DAMAGE) / mage.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
    }

    private void cast(LivingEntity target, Element element) {
        mage.swing(InteractionHand.MAIN_HAND);
        if (++casts % 3 == 0 && mark == null && target.onGround()) {
            mark = target.position();
            fuse = FUSE;
            mage.level().playSound(null, target.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, mage.getSoundSource(), 0.8F, 1.5F);
            return;
        }
        SpellBoltEntity bolt = new SpellBoltEntity(mage.level(), mage, element, BOLT * power());
        Vec3 way = new Vec3(target.getX(), target.getY(0.55), target.getZ()).subtract(bolt.position());
        bolt.shoot(way.x, way.y, way.z, 1.25F, 2.0F);
        mage.level().addFreshEntity(bolt);
        mage.playSound(element.sound, 1.0F, 0.8F);
    }

    /** El circulo en el suelo avisa donde va a reventar: quedarse quieto es lo que lastima. */
    private void burn(Element element) {
        if (mark == null) {
            return;
        }
        ServerLevel level = (ServerLevel) mage.level();
        if (fuse % 3 == 0) {
            for (int i = 0; i < 14; i++) {
                double turn = i * Math.PI / 7.0 + fuse * 0.1;
                level.sendParticles(element.particle, mark.x + Math.cos(turn) * RADIUS, mark.y + 0.1, mark.z + Math.sin(turn) * RADIUS, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        if (--fuse <= 0) {
            level.sendParticles(element.particle, mark.x, mark.y + 0.6, mark.z, 60, RADIUS * 0.4, 0.6, RADIUS * 0.4, 0.12);
            level.playSound(null, mark.x, mark.y, mark.z, element.sound, mage.getSoundSource(), 1.6F, 0.6F);
            for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, new AABB(mark, mark).inflate(RADIUS, 2.0, RADIUS),
                    e -> (e == mage.getTarget() || e instanceof Enemy) && !mage.isAlliedTo(e) && e.distanceToSqr(mark) < RADIUS * RADIUS + 1.0)) {
                if (ElementalDamageSource.hurt(hit, element.damage, mage, BURST * power())) {
                    element.touch(hit);
                }
            }
            mark = null;
        }
    }
}
