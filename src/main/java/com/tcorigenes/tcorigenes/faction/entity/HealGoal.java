// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.entity;

import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import net.minecraft.core.BlockPos;
import java.util.List;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * El medico corre hasta el mas malherido de los suyos y lo cura: si ya no pelea lo atiende un rato, de cerca, hasta dejarlo sano; si esta peleando le tira
 * una pocion. El frasco que vuela es solo la imagen: una pocion arrojadiza de verdad tambien curaria al enemigo.
 */
class HealGoal extends Goal {
    private static final double SEARCH = 28.0, THROW = 9.0, GIVE = 2.6;
    /** Los catres que atiende cada uno: los que estan a menos de esto de su puesto. */
    static final double WARD = 22.0;
    private static final double CITY = 130.0, SEEN = 32.0;
    /** Cada cuanto se fija si su puesto sigue sirviendo. */
    private static final int ROUND = 600;
    /** Entre una pocion y la siguiente. */
    private static final int REST = 28;
    /** Ticks que insiste en llegar hasta uno. */
    private static final int GIVE_UP = 90;
    private final FactionNpcEntity npc;
    private FactionNpcEntity patient;
    private int look;
    private int rest;
    /** Ticks que le faltan al frasco para llegar, o -1. */
    private int flying = -1;
    /** Al que no pudo llegar, y hasta cuando no vuelve a intentarlo. */
    private FactionNpcEntity unreachable;
    private int until;
    private int trying;
    /** Ticks que lleva atendiendo al que tiene al lado. */
    private int treating;
    private int round;

    HealGoal(FactionNpcEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** En combate no espera a que esten graves. */
    private static boolean isHurt(FactionNpcEntity other) {
        // al que ya le dio una y no esta grave lo deja para despues: primero los demas
        float most = other.hasEffect(MobEffects.REGENERATION) ? 0.5F : other.getTarget() != null ? 0.85F : 0.95F;
        return other.isAlive() && other.getHealth() < other.getMaxHealth() * most;
    }

    private FactionNpcEntity worst() {
        return npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(SEARCH, 10.0, SEARCH), o -> (o == npc || o.isAlliedTo(npc)) && isHurt(o) && (o.bed() == null || o.isSleeping() || o.getTarget() != null) && (o != unreachable || npc.tickCount > until))
                .stream().min(Comparator.comparingDouble(o -> o.getHealth() / o.getMaxHealth() + o.distanceTo(npc) / 60.0)).orElse(null);
    }

    @Override
    public boolean canUse() {
        if (--look > 0 || npc.job() != Job.HEALER || npc.isPassenger() || npc.mind().isSurprised()) {
            return false;
        }
        look = 8;
        if (npc.tickCount >= round) {
            round = npc.tickCount + ROUND;
            attend();
        }
        patient = worst();
        return patient != null;
    }

    /** Los puestos de los medicos de su reino que hay alrededor, sin contar el suyo. */
    static List<BlockPos> posts(FactionNpcEntity npc, double reach) {
        return npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(reach), o -> o != npc && o.job() == Job.HEALER && o.hasRestriction() && o.isAlliedTo(npc))
                .stream().map(FactionNpcEntity::getRestrictCenter).toList();
    }

    /** Si no tiene catres cerca se muda a una enfermeria sin medico. Si nadie lo ve no hace falta que camine. */
    private void attend() {
        if (!npc.hasRestriction() || npc.getTarget() != null) {
            return;
        }
        ServerLevel level = (ServerLevel) npc.level();
        List<BlockPos> others = posts(npc, CITY);
        BlockPos post = npc.getRestrictCenter();
        if (Repairs.bed(level, post, WARD, true, b -> true) == null) {
            post = Repairs.bed(level, post, CITY, true, b -> others.stream().noneMatch(o -> o.closerThan(b, WARD)));
            if (post == null) {
                return;
            }
            npc.setHome(post);
        }
        if (!npc.isSleeping() && !post.closerThan(npc.blockPosition(), WARD) && !level.hasNearbyAlivePlayer(npc.getX(), npc.getY(), npc.getZ(), SEEN) && !level.hasNearbyAlivePlayer(post.getX(), post.getY(), post.getZ(), SEEN)) {
            npc.teleportTo(post.getX() + 0.5, post.getY() + 0.6, post.getZ() + 0.5);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return patient != null && (flying >= 0 || isHurt(patient)) && patient.distanceToSqr(npc) < SEARCH * SEARCH * 2.0;
    }

    @Override
    public void start() {
        rest = Math.min(rest, 5);
        trying = 0;
        npc.useDoors(true);
    }

    @Override
    public void stop() {
        patient = null;
        flying = -1;
        treating = 0;
        npc.setTreating(false);
        npc.getNavigation().stop();
        npc.useDoors(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (patient == null) {
            return;
        }
        npc.getLookControl().setLookAt(patient, 40.0F, 40.0F);
        rest--;
        if (flying >= 0) {
            if (flying-- == 0) {
                cure();
            }
            return;
        }
        double far = Math.sqrt(patient.distanceToSqr(npc));
        boolean calm = patient.getTarget() == null;
        // a los que pelean se les tira desde lejos; a los demas se les acerca
        boolean near = patient == npc || far < GIVE || !calm && far < THROW && npc.hasLineOfSight(patient);
        if (!near || !calm) {
            treating = 0;
            npc.setTreating(false);
        }
        if (!near) {
            if (++trying > GIVE_UP) {
                unreachable = patient;
                until = npc.tickCount + 200;
                patient = worst();
                trying = 0;
                return;
            }
            if (npc.tickCount % 10 == 0 || npc.getNavigation().isDone()) {
                npc.getNavigation().moveTo(patient, 1.4);
            }
            return;
        }
        npc.getNavigation().stop();
        trying = 0;
        if (calm) {
            treat();
            return;
        }
        if (rest > 0) {
            return;
        }
        rest = REST;
        npc.swing(InteractionHand.MAIN_HAND);
        ItemStack bottle = new ItemStack(Items.SPLASH_POTION);
        bottle.getOrCreateTag().putInt("CustomPotionColor", 0xF8246B);
        ThrownPotion flask = new ThrownPotion(npc.level(), npc);
        flask.setItem(bottle);
        double dx = patient.getX() - npc.getX();
        double dz = patient.getZ() - npc.getZ();
        flask.shoot(dx, patient.getEyeY() - 1.1 - flask.getY() + far * 0.2, dz, 0.75F, 1.0F);
        npc.level().addFreshEntity(flask);
        npc.level().playSound(null, npc.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.NEUTRAL, 0.8F, 0.9F);
        flying = (int) (far * 1.3);
    }

    /** De tres a cinco segundos, segun lo mal que este; al terminar queda sano. */
    private void treat() {
        npc.setTreating(true);
        if (!patient.isSleeping()) {
            patient.getNavigation().stop();
        }
        ServerLevel level = (ServerLevel) npc.level();
        if (treating % 14 == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, patient.getX(), patient.getY() + 0.5, patient.getZ(), 4, 0.35, 0.3, 0.35, 0.0);
            level.playSound(null, patient.blockPosition(), treating % 28 == 0 ? SoundEvents.WOOL_PLACE : SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.6F, 1.1F);
        }
        if (++treating >= 60 + 40 * (1.0F - patient.getHealth() / patient.getMaxHealth())) {
            treating = 0;
            npc.setTreating(false);
            patient.setHealth(patient.getMaxHealth());
            level.sendParticles(ParticleTypes.HEART, patient.getX(), patient.getY() + 1.0, patient.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
            patient = worst();
        }
    }

    private void cure() {
        patient.heal(4.0F + patient.getMaxHealth() * 0.25F);
        patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        if (npc.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, patient.getX(), patient.getY(1.1), patient.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
        }
        patient = worst();
    }
}
