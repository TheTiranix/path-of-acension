// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.Talent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;

/** Lo que hace en una pelea ademas de pegar: levantar el escudo entre golpe y golpe y, si le sale, correrse de costado cuando le van a pegar. */
final class Reflexes {
    private static final double SWORD = 4.6;
    private static final int SEES = 58;
    private final FactionNpcEntity npc;
    private int guard;
    private int rest;
    private int dodge;
    private int broken;
    /** Cuanto le queda cubriendose de una flecha y para que lado mira. */
    private int cover;
    private float from;
    /** El que le viene tirando flechas, y cuando fue la ultima. */
    private LivingEntity shooter;
    private int shotAt;

    Reflexes(FactionNpcEntity npc) {
        this.npc = npc;
    }

    void tick() {
        dodge--;
        broken--;
        cover--;
        if (npc.isGuard() && broken <= 0 && (npc.isSoldier() || npc.getTarget() != null) && (npc.tickCount + npc.getId()) % 3 == 0) {
            cover();
        }
        if (cover > 0) { // tapandose de una flecha: sigue corriendo, pero con la cara y el escudo hacia ella
            npc.setYHeadRot(from);
            return;
        }
        LivingEntity target = npc.getTarget();
        boolean shield = npc.getOffhandItem().getItem() instanceof ShieldItem;
        boolean raised = npc.isUsingItem() && npc.getUsedItemHand() == InteractionHand.OFF_HAND;
        if (target == null || !target.isAlive()) {
            if (raised) {
                npc.stopUsingItem();
            }
            return;
        }
        if (shield && !npc.isArcher()) { // el arquero lo levanta mientras no tensa (ShootFromPostGoal)
            shield(target, raised);
        }
        if (dodge <= 0 && npc.tickCount % 3 == 0 && npc.onGround() && !npc.isPassenger() && !npc.isArcher() && isAimedAt(target)) {
            dodge = 14;
            if (npc.getRandom().nextFloat() < Talent.of(npc).dodge) {
                sidestep(target);
            }
        }
    }

    /** De las flechas que le vienen de frente ve algo mas de la mitad, con tiempo de levantar el escudo (tarda cinco ticks en servir). */
    private void cover() {
        for (Projectile arrow : npc.level().getEntitiesOfClass(Projectile.class, npc.getBoundingBox().inflate(22.0, 14.0, 22.0))) {
            Vec3 way = arrow.getDeltaMovement();
            Vec3 to = npc.getEyePosition().subtract(arrow.position());
            if (way.lengthSqr() < 0.5 || way.normalize().dot(to.normalize()) < 0.96 || arrow.getOwner() != null && npc.isAlliedTo(arrow.getOwner())) {
                continue;
            }
            if (arrow.getOwner() instanceof LivingEntity owner) {
                shooter = owner;
                shotAt = npc.tickCount;
            }
            if (npc.getOffhandItem().getItem() instanceof ShieldItem && Math.floorMod(arrow.getUUID().hashCode() ^ npc.getId() * 31, 100) < SEES) {
                from = (float) Math.toDegrees(Math.atan2(way.x, -way.z)); // hacia de donde viene
                cover = 5 + (int) (to.length() / way.length());
                if (npc.isUsingItem() && npc.getUsedItemHand() == InteractionHand.MAIN_HAND) {
                    npc.stopUsingItem(); // suelta el arco a medio tensar
                }
                if (!npc.isUsingItem()) {
                    npc.startUsingItem(InteractionHand.OFF_HAND);
                    guard = cover;
                }
                return;
            }
            // sin escudo se corre: el mago casi siempre, el arquero de vez en cuando
            if (dodge <= 0 && npc.onGround() && !npc.isPassenger() && to.length() < way.length() * 9.0 && arrow.getOwner() instanceof LivingEntity owner
                    && Math.floorMod(arrow.getUUID().hashCode() ^ npc.getId() * 17, 100) < (npc.job() == Job.MAGE ? 75 : npc.isArcher() ? 35 : 0)) {
                sidestep(owner);
                return;
            }
        }
    }

    /** El que le esta tirando flechas ahora mismo, o null. */
    LivingEntity shooter() {
        return shooter != null && shooter.isAlive() && npc.tickCount - shotAt < 12 ? shooter : null;
    }

    boolean isCovering() {
        return cover > 0;
    }

    private void shield(LivingEntity target, boolean raised) {
        double far = npc.distanceTo(target);
        if (raised) {
            if (--guard <= 0 || far < 2.4 && guard < 10 && !target.swinging) {
                npc.stopUsingItem();
                rest = 14 + npc.getRandom().nextInt(16);
            }
        } else if (--rest <= 0 && broken <= 0 && !npc.isUsingItem() && !npc.swinging && far < 18.0 && npc.getSensing().hasLineOfSight(target)) {
            npc.startUsingItem(InteractionHand.OFF_HAND);
            guard = far < 4.0 ? 12 + npc.getRandom().nextInt(8) : 25 + npc.getRandom().nextInt(25);
        }
    }

    /** Un hachazo le baja el escudo por un rato, como a un jugador. */
    void shatter() {
        broken = 100;
        npc.stopUsingItem();
        npc.playSound(SoundEvents.SHIELD_BREAK, 0.9F, 0.9F);
    }

    /** Lo tiene cerca, mirandolo, y esta por pegar o pegando. */
    private boolean isAimedAt(LivingEntity target) {
        Vec3 to = npc.getEyePosition().subtract(target.getEyePosition());
        return to.lengthSqr() < SWORD * SWORD && target.getViewVector(1.0F).dot(to.normalize()) > 0.85
                && (target.swinging || target instanceof Player player && player.getAttackStrengthScale(0.0F) > 0.9F);
    }

    private void sidestep(LivingEntity target) {
        Vec3 away = npc.position().subtract(target.position()).multiply(1.0, 0.0, 1.0).normalize();
        int first = npc.getRandom().nextBoolean() ? 1 : -1;
        for (int side : new int[] {first, -first}) {
            Vec3 way = new Vec3(-away.z * side, 0.0, away.x * side).add(away.scale(0.25)).normalize();
            Vec3 to = npc.position().add(way.scale(1.8));
            if (npc.level().noCollision(npc, npc.getBoundingBox().move(way.scale(1.6)))
                    && !npc.level().getBlockState(BlockPos.containing(to.x, to.y - 0.5, to.z)).getCollisionShape(npc.level(), BlockPos.containing(to.x, to.y - 0.5, to.z)).isEmpty()) {
                npc.setDeltaMovement(way.x * 0.62, 0.14, way.z * 0.62);
                npc.hasImpulse = true;
                dodge = 45 + npc.getRandom().nextInt(40);
                ((ServerLevel) npc.level()).sendParticles(ParticleTypes.POOF, npc.getX(), npc.getY() + 0.1, npc.getZ(), 4, 0.15, 0.02, 0.15, 0.02);
                npc.playSound(SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.7F, 1.5F);
                return;
            }
        }
    }
}
