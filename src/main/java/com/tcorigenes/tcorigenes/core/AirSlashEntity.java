// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tudominio.elementaldamage.ElementalDamageSource;
import com.tudominio.elementaldamage.ModDamageTypes;
import com.tudominio.elementaldamage.PendingElementalHits;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * La rafaga de viento, el efecto del daño elemental de aire: un corte que sale de la punta del arma, va derecho (sin caida) a donde apunta el que pego, atraviesa a todos los que encuentra y
 * lo frenan los bloques. Sale con cada golpe de un arma que haga daño de aire, aunque no toque a nadie. Hace 2 de daño por cada 10 de daño de aire (nunca menos de 1) y no empuja a nadie.
 */
public class AirSlashEntity extends Projectile {
    private static final float SHARE = 0.2F, LEAST = 1.0F;
    private static final double SPEED = 1.15;
    private static final int LIFE = 24;
    /** Mas lejos que esto el golpe fue de un proyectil: el corte sigue de largo desde el que lo recibio. */
    private static final double MELEE = 7.0;
    private static final double AIM = 40.0;
    /** true mientras lastima: no empuja (Events). */
    private static boolean cutting;

    private final Set<LivingEntity> cut = new HashSet<>();
    private LivingEntity first;
    private float damage;

    public AirSlashEntity(EntityType<? extends AirSlashEntity> type, Level level) {
        super(type, level);
    }

    /** Lo que tarda el arma en llegar adelante desde que empieza el golpe, y cuanto despues el daño de ese mismo golpe ya no hace otro corte. */
    private static final int UPSWING = 4, SAME_BLOW = 20;
    private static final Map<UUID, Long> SWINGS = new HashMap<>();

    /** Cuanto hace del ultimo que salio con un golpe; si el reloj fue para atras, es otro mundo. */
    private static long since(Player player) {
        long since = player.level().getGameTime() - SWINGS.getOrDefault(player.getUUID(), -1000L);
        return since < 0 ? 1000L : since;
    }

    /** Un jugador dio un golpe con el arma cargada, le pegue a alguien o no. */
    public static void swing(ServerPlayer player) {
        float air = WeaponElemental.airDamage(player);
        if (air > 0.0F && player.isAlive() && !player.isSpectator() && since(player) > UPSWING) {
            SWINGS.put(player.getUUID(), player.level().getGameTime());
            player.server.tell(new TickTask(player.server.getTickCount() + UPSWING, () -> {
                if (player.isAlive()) {
                    throwFrom(player, null, player.getLookAngle(), Math.max(LEAST, air * SHARE));
                }
            }));
        }
    }

    /** Un golpe de aire de attacker a target. Los que caen en el mismo tick (un barrido) hacen un solo corte, el del golpe mas fuerte. */
    public static void slash(LivingEntity attacker, LivingEntity target, float airDamage) {
        Level level = attacker.level();
        if (attacker instanceof ServerPlayer player && player.distanceTo(target) < MELEE && since(player) < SAME_BLOW) {
            return; // ya salio con el golpe
        }
        float damage = Math.max(LEAST, airDamage * SHARE);
        List<AirSlashEntity> same = level.getEntitiesOfClass(AirSlashEntity.class, attacker.getBoundingBox().inflate(4.0), s -> s.getOwner() == attacker && s.tickCount == 0);
        if (!same.isEmpty()) {
            same.get(0).damage = Math.max(same.get(0).damage, damage);
            return;
        }
        throwFrom(attacker, target, attacker instanceof Player ? attacker.getLookAngle() : target.getBoundingBox().getCenter().subtract(attacker.getEyePosition()).normalize(), damage);
    }

    private static void throwFrom(LivingEntity attacker, @Nullable LivingEntity target, Vec3 look, float damage) {
        Level level = attacker.level();
        Vec3 eye = attacker.getEyePosition();
        Vec3 aim = level.clip(new ClipContext(eye, eye.add(look.scale(AIM)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker)).getLocation();
        Vec3 from;
        Vec3 way;
        if (target == null || attacker.distanceTo(target) < MELEE) {
            Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
            from = eye.add(side.scale(0.3)).add(look.scale(1.1)).add(0.0, -0.3, 0.0);
            way = aim.distanceToSqr(eye) > 9.0 ? aim.subtract(from) : look; // apuntando a algo pegado, torcia para el costado
        } else {
            from = target.getBoundingBox().getCenter();
            way = from.subtract(eye);
        }
        AirSlashEntity slash = new AirSlashEntity(ModEntityTypes.AIR_SLASH.get(), level);
        slash.setOwner(attacker);
        slash.first = target;
        slash.damage = damage;
        slash.setPos(from);
        slash.setDeltaMovement(way.normalize().scale(SPEED));
        slash.setYRot((float) Math.toDegrees(Math.atan2(way.x, way.z)));
        slash.setXRot((float) Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        level.addFreshEntity(slash);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.7F);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        HitResult wall = level().clip(new ClipContext(from, from.add(getDeltaMovement()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 to = wall.getLocation();
        if (!level().isClientSide()) {
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), this::canCut)) {
                AABB body = target.getBoundingBox().inflate(0.6, 0.3, 0.6);
                if ((body.contains(from) || body.clip(from, to).isPresent()) && cut.add(target)) {
                    cut(target);
                }
            }
        }
        if (level() instanceof ServerLevel server && tickCount % 2 == 0) {
            server.sendParticles(ParticleTypes.CLOUD, to.x, to.y, to.z, 3, 0.5, 0.25, 0.5, 0.02);
        }
        setPos(to);
        if (wall.getType() != HitResult.Type.MISS || tickCount >= LIFE) {
            discard();
        }
    }

    /** A los habitantes que no pelean contra el dueño no los toca: iba a caer sobre cualquiera que pasara por atras. */
    private boolean canCut(LivingEntity target) {
        return target != getOwner() && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target) && !(target instanceof ArmorStand)
                && getOwner() != null && !getOwner().isAlliedTo(target) && !target.isAlliedTo(getOwner())
                && (target == first || !(target instanceof FactionNpcEntity npc) || npc.getTarget() == getOwner());
    }

    private void cut(LivingEntity target) {
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0; // acaba de recibir el golpe que hizo el corte
        cutting = true;
        PendingElementalHits.suppressEffect = true; // un corte no hace otro corte
        try {
            ElementalDamageSource.hurt(target, ModDamageTypes.AIR, getOwner(), damage);
        } finally {
            cutting = false;
            PendingElementalHits.suppressEffect = false;
            target.invulnerableTime = invulnerable;
        }
    }

    @EventBusSubscriber(modid = "tcorigenes")
    public static final class Push {
        private Push() {
        }

        @SubscribeEvent
        public static void onKnockBack(LivingKnockBackEvent event) {
            if (cutting) {
                event.setCanceled(true);
            }
        }
    }
}
