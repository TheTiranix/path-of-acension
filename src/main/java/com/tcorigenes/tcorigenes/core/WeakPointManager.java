// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tudominio.elementaldamage.ElementalDamageIndicator;
import com.tudominio.elementaldamage.ModDamageTypes;
import com.tudominio.elementaldamage.PendingElementalHits;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Puntos debiles marcados sobre enemigos, visibles solo para quien los puede golpear (un
 * marcador WeakPointEntity: carga ignea roja pegada al cuerpo).
 * - Hereje (Expertiz anatomica): un punto cada 10s en el enemigo cercano (con prioridad a un jefe);
 *   dura 3s; cualquier golpe (cuerpo a cuerpo, proyectil, magia) hace +45% de daño y +5% de daño real,
 *   y tambien el daño ELEMENTAL de ese mismo golpe (llega diferido, ver PendingElementalHits).
 * - Arquero (habilidad Ojo de Halcon): marca a todos los enemigos en 30 bloques por 20s; solo los
 *   proyectiles que los golpean hacen +40% de daño y +15% de daño real (un Hereje suma +15% / +5%).
 *   Fallar 3 flechazos (pegarle a un enemigo marcado sin acertar el punto) durante esos 20s cancela
 *   la habilidad de una (ver ARCHER_MISS_LIMIT).
 * El "daño real" ignora armadura: se resta directo de la vida (nunca mata solo, deja minimo 0.5).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class WeakPointManager {
    private static final int HEREJE_TICKS = 60;
    private static final int ARCHER_TICKS = 400;
    private static final double HEREJE_RANGE = 16.0;
    private static final double BOSS_RANGE = 32.0;
    private static final double ARCHER_RANGE = 30.0;
    private static final int ARCHER_MISS_LIMIT = 3;
    /** El daño elemental de un golpe llega SAFE_DELAY_TICKS despues: se le da un margen extra. */
    private static final int ELEMENTAL_WINDOW = PendingElementalHits.SAFE_DELAY_TICKS + 3;

    private static final class Mark {
        final UUID owner;
        final LivingEntity target;
        final boolean archer;
        final WeakPointEntity marker;
        long expiresAt;
        /** Hereje: tick en que el golpe acerto (-1 = todavia no). Sigue valiendo para su elemental diferido. */
        long consumedAt = -1;
        /** Arquero: ultimo tick en que un proyectil acerto el punto. */
        long lastProjectileHit = -1000;
        /** Ultimo tick en que se avisó que se erró el punto (para no repetir el aviso en cada golpe). */
        long lastMissHint = -1000;

        Mark(UUID owner, LivingEntity target, boolean archer, WeakPointEntity marker, long expiresAt) {
            this.owner = owner;
            this.target = target;
            this.archer = archer;
            this.marker = marker;
            this.expiresAt = expiresAt;
        }
    }

    private static final Map<Integer, List<Mark>> MARKS = new ConcurrentHashMap<>();
    /** Flechazos errados durante la habilidad de Arquero activa (se reinicia en cada activacion). */
    private static final Map<UUID, Integer> ARCHER_MISSES = new ConcurrentHashMap<>();
    /** Ultimo tick en que un golpe recibio el bono del punto debil (critico), por id de victima: lo usa el cartel de daño para decir "critico". */
    private static final Map<Integer, Long> CRIT_AT = new ConcurrentHashMap<>();

    /** Un golpe a un punto debil que todavia no paso por la armadura. */
    private record Landed(long at, float extra, boolean physical) {
    }

    private static final Map<Integer, Landed> LANDED = new ConcurrentHashMap<>();

    /** true si el daño que se esta procesando AHORA (este tick) es un golpe critico de punto debil. */
    public static boolean isCriticalNow(LivingEntity target) {
        Long at = CRIT_AT.get(target.getId());
        return at != null && target.level().getGameTime() - at <= 1;
    }

    private WeakPointManager() {
    }

    private static boolean isBoss(LivingEntity entity) {
        if (WeakPointAnchor.isCorpse(entity)) {
            return false; // un cadaver (dragon muerto) no tiene punto debil
        }
        var type = entity.getType();
        // los dragones de Ice and Fire sin dueño cuentan como jefes (no son Enemy ni estan en el tag de jefes, por eso nunca tenian punto debil)
        boolean wildDragon = WeakPointAnchor.isDragon(entity) && !(entity instanceof TamableAnimal tame && tame.isTame());
        return type.is(Tags.EntityTypes.BOSSES) || type == EntityType.WARDEN || wildDragon;
    }

    private static void add(ServerPlayer owner, LivingEntity target, int ticks, boolean archer) {
        long expires = owner.level().getGameTime() + ticks;
        List<Mark> list = MARKS.computeIfAbsent(target.getId(), id -> new ArrayList<>());
        list.removeIf(mark -> {
            boolean same = mark.owner.equals(owner.getUUID()) && mark.archer == archer;
            if (same) {
                discard(mark);
            }
            return same;
        });
        WeakPointEntity marker = ModEntityTypes.WEAK_POINT.get().create(owner.level());
        if (marker != null) {
            marker.bind(owner.getUUID(), target, ticks);
            owner.level().addFreshEntity(marker);
        }
        list.add(new Mark(owner.getUUID(), target, archer, marker, expires));
    }

    private static void discard(Mark mark) {
        if (mark.marker != null && !mark.marker.isRemoved()) {
            mark.marker.discard();
        }
    }

    /** Vale como enemigo: cualquier Enemy (incluye muchos mobs de mods) o un jefe. */
    private static boolean isEnemy(LivingEntity e) {
        return e.isAlive() && !WeakPointAnchor.isCorpse(e) && (e instanceof Enemy || isBoss(e));
    }

    /** Hereje: un unico punto activo; si hay un jefe cerca se marca ese, si no el enemigo mas cercano. */
    public static void markForHereje(ServerPlayer player) {
        clearOwner(player.getUUID(), false);
        List<LivingEntity> bosses = player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.blockPosition()).inflate(BOSS_RANGE), e -> e.isAlive() && isBoss(e));
        List<LivingEntity> pool = bosses.isEmpty() ? player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.blockPosition()).inflate(HEREJE_RANGE), WeakPointManager::isEnemy) : bosses;
        pool.stream().min((a, b) -> Double.compare(a.distanceTo(player), b.distanceTo(player)))
                .ifPresent(target -> add(player, target, HEREJE_TICKS, false));
    }

    /** Arquero: marca a todos los enemigos cercanos por 20 segundos y reinicia el contador de fallos. */
    public static int markForArcher(ServerPlayer player) {
        ARCHER_MISSES.put(player.getUUID(), 0);
        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.blockPosition()).inflate(ARCHER_RANGE), WeakPointManager::isEnemy);
        targets.forEach(target -> add(player, target, ARCHER_TICKS, true));
        return targets.size();
    }

    /** Un flechazo del Arquero que no acerto el punto: al tercero, se cancela la habilidad entera. */
    private static void registerArcherMiss(ServerPlayer attacker) {
        if (!ARCHER_MISSES.containsKey(attacker.getUUID())) {
            return; // la habilidad no esta activa (nunca se llamo markForArcher): no cuenta nada
        }
        int misses = ARCHER_MISSES.merge(attacker.getUUID(), 1, Integer::sum);
        if (misses >= ARCHER_MISS_LIMIT) {
            ARCHER_MISSES.remove(attacker.getUUID());
            clearOwner(attacker.getUUID(), true);
            attacker.displayClientMessage(Component.translatable("pa.msg.fe64193ec8", ARCHER_MISS_LIMIT)
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    private static void clearOwner(UUID owner, boolean archer) {
        for (List<Mark> list : MARKS.values()) {
            list.removeIf(mark -> {
                boolean same = mark.owner.equals(owner) && mark.archer == archer;
                if (same) {
                    discard(mark);
                }
                return same;
            });
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 4 != 0) {
            return;
        }
        Iterator<Map.Entry<Integer, List<Mark>>> it = MARKS.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            entry.getValue().removeIf(mark -> {
                boolean expired = !mark.target.isAlive() || mark.target.isRemoved() || WeakPointAnchor.isCorpse(mark.target)
                        || mark.target.level().getGameTime() > mark.expiresAt;
                if (expired) {
                    discard(mark);
                }
                return expired;
            });
            if (entry.getValue().isEmpty()) {
                it.remove();
            }
        }
    }

    /** Radio de acierto por hitbox (respaldo cuando el modelo no se pudo leer): crece con el tamaño del mob. */
    public static double fallbackAimRadius(LivingEntity target) {
        if (WeakPointAnchor.isDragon(target)) {
            return 1.1; // la cabeza/panza de un dragon es grande
        }
        return Math.min(1.4, 0.45 + 0.1 * target.getBbHeight());
    }

    /**
     * El bono solo vale si se APUNTA al punto debil (el marcador sobre el modelo): en cuerpo a cuerpo, si la mira pasa a menos del radio del punto, como lo ve el jugador en su
     * pantalla; con proyectiles, si su trayectoria en el impacto pasa por el punto, con algo mas de margen cuanto mas rapido va el mob.
     * Sin marcador vivo se usa el punto/radio de la hitbox.
     */
    private static boolean aimedAtPoint(ServerPlayer attacker, Mark mark, DamageSource source) {
        LivingEntity target = mark.target;
        boolean hasMarker = mark.marker != null && !mark.marker.isRemoved();
        Vec3 point = hasMarker ? mark.marker.getAimPoint(target) : WeakPointAnchor.of(target, true);
        double radius = hasMarker ? mark.marker.getAimRadius(target) : fallbackAimRadius(target);
        var direct = source.getDirectEntity();
        if (direct instanceof Projectile projectile) {
            Vec3 motion = projectile.getDeltaMovement();
            Vec3 from = projectile.position().subtract(motion);
            Vec3 to = projectile.position().add(motion.scale(0.3));
            double pace = Math.hypot(target.getX() - target.xo, target.getZ() - target.zo);
            return distanceToSegment(point, from, to) <= radius + Math.min(0.35, pace);
        }
        if (hasMarker && mark.marker.isAimedAt()) {
            return true;
        }
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getViewVector(1.0F);
        double t = Math.max(0.0, point.subtract(eye).dot(look));
        return point.distanceTo(eye.add(look.scale(t))) <= radius;
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        double t = len2 < 1.0E-7 ? 0.0 : Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / len2));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** Se llama en HIGH para que el multiplicador se aplique antes que el resto de los modificadores de daño. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        List<Mark> list = MARKS.get(event.getEntity().getId());
        if (list == null) {
            return;
        }
        boolean isHereje = attacker.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY)
                .map(info -> info.getRace() == Race.HEREJE).orElse(false);
        boolean projectile = event.getSource().getDirectEntity() instanceof Projectile;
        var key = event.getSource().typeHolder().unwrapKey().orElse(null);
        boolean elemental = key != null && ModDamageTypes.ALL.contains(key);
        long now = attacker.level().getGameTime();
        float base = event.getAmount();
        float multiplier = 1.0F;
        float trueFraction = 0.0F;
        boolean landed = false;

        for (Mark mark : list) {
            if (!mark.owner.equals(attacker.getUUID()) || now > mark.expiresAt) {
                continue;
            }
            if (!mark.archer) {
                if (mark.consumedAt < 0 && !elemental && !aimedAtPoint(attacker, mark, event.getSource())) {
                    if (now - mark.lastMissHint > 15) {
                        mark.lastMissHint = now;
                        attacker.displayClientMessage(Component.translatable("pa.msg.805c29a495").withStyle(ChatFormatting.DARK_RED), true);
                    }
                } else if (mark.consumedAt < 0 && !elemental) {
                    // Primer golpe: acierta el punto, desaparece el marcador, la ventana queda abierta
                    // para el daño elemental de este mismo golpe (llega diferido).
                    multiplier += 0.45F;
                    trueFraction += 0.05F;
                    discard(mark);
                    mark.consumedAt = now;
                    mark.expiresAt = now + ELEMENTAL_WINDOW;
                    landed = true;
                } else if (mark.consumedAt >= 0 && elemental && now - mark.consumedAt <= ELEMENTAL_WINDOW) {
                    multiplier += 0.45F;
                    trueFraction += 0.05F;
                }
            } else if (projectile && !elemental) {
                if (aimedAtPoint(attacker, mark, event.getSource())) {
                    mark.lastProjectileHit = now;
                    multiplier += 0.40F + (isHereje ? 0.15F : 0.0F);
                    trueFraction += 0.15F + (isHereje ? 0.05F : 0.0F);
                    landed = true;
                } else {
                    registerArcherMiss(attacker);
                }
            } else if (elemental && now - mark.lastProjectileHit <= ELEMENTAL_WINDOW) {
                multiplier += 0.40F + (isHereje ? 0.15F : 0.0F);
                trueFraction += 0.15F + (isHereje ? 0.05F : 0.0F);
            }
        }
        if (landed) {
            // Golpe pesado y "humedo" (carne): confirma al jugador que acerto el punto debil. Solo lo oye el.
            attacker.playNotifySound(SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.3F, 0.6F);
            attacker.playNotifySound(SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2F, 0.5F);
            attacker.playNotifySound(SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.75F);
        }
        if (multiplier > 1.0F) {
            event.setAmount(base * multiplier);
            LivingEntity target = event.getEntity();
            CRIT_AT.put(target.getId(), now);
            LANDED.put(target.getId(), new Landed(now, base * trueFraction, !elemental));
        }
    }

    /** El mismo golpe, ya descontadas la armadura y las resistencias: se le suma el daño real, que no las mira. Primero de todos, para que los numeros lo cuenten. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTrueDamage(LivingDamageEvent event) {
        Landed hit = LANDED.get(event.getEntity().getId());
        if (hit != null && hit.at == event.getEntity().level().getGameTime()) {
            event.setAmount(event.getAmount() + hit.extra);
        }
    }

    /** pedido de alejandr0: el daño de un punto critico dice "Daño crítico" (los elementales dicen "Hielo crítico", etc.). Ultimo de todos: es lo que baja de verdad. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(LivingDamageEvent event) {
        Landed hit = LANDED.remove(event.getEntity().getId());
        if (hit != null && hit.physical && hit.at == event.getEntity().level().getGameTime() && event.getAmount() > 0.0F) {
            ElementalDamageIndicator.showCritical(event.getEntity(), event.getAmount());
        }
    }
}
