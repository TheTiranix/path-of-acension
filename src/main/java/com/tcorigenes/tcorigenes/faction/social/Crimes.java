// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.KingdomEvents;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.realm.War;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Robar de un cofre privado, pegarle a alguien o matarlo. No lo sabe nadie mas que quien lo ve: se sorprende y, segun su caracter, encara al culpable o
 * corre a avisar. Si nadie llega a contarlo, no paso nada.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Crimes {
    private static final double FARTHEST = 40.0;
    /** El ultimo cofre privado que abrio cada uno. */
    private static final java.util.Map<java.util.UUID, PrivateChestBlockEntity> OPEN = new java.util.HashMap<>();

    private Crimes() {
    }

    /** Devuelve cuanta gente del reino lo vio. */
    private static int commit(ServerPlayer player, Kingdom kingdom, Crime crime, @org.jetbrains.annotations.Nullable FactionNpcEntity except) {
        if (player.isCreative() || player.isSpectator()) {
            return 0;
        }
        List<FactionNpcEntity> eyes = player.level().getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(FARTHEST),
                n -> n != except && n.getKingdom() == kingdom && n.isAlive() && !RacialAbilities.isServant(n) && sees(n, player));
        eyes.forEach(npc -> react(npc, player, crime));
        return eyes.size();
    }

    private static void react(FactionNpcEntity npc, ServerPlayer player, Crime crime) {
        if (!npc.mind().witness(player, crime)) {
            return;
        }
        ((ServerLevel) npc.level()).sendParticles(npc.mind().fights() ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.SPLASH,
                npc.getX(), npc.getEyeY() + 0.4, npc.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
        npc.playSound(npc.mind().fights() ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_HURT, 1.2F, npc.isFemale() ? 1.25F : 0.85F);
        String how = npc.isGuard() ? "guardia" : npc.mind().fights() ? "valiente" : "miedoso";
        player.displayClientMessage(Component.translatable("pa.crimen." + how, npc.getName()), true);
    }

    /** Lo tiene adelante, sin paredes en el medio. Agachado o invisible se lo ve desde menos lejos, como a los monstruos. */
    static boolean sees(FactionNpcEntity npc, ServerPlayer player) {
        Vec3 to = player.getEyePosition().subtract(npc.getEyePosition());
        double far = to.length();
        double sight = npc.getAttributeValue(Attributes.FOLLOW_RANGE) * player.getVisibilityPercent(npc);
        return far <= sight && (far < 2.5 || npc.getViewVector(1.0F).dot(to.normalize()) > 0.2) && npc.hasLineOfSight(player);
    }

    public static void theft(ServerPlayer player, PrivateChestBlockEntity chest) {
        OPEN.put(player.getUUID(), chest);
        Kingdom kingdom = Kingdom.byId(chest.getKingdom());
        if (kingdom != null) {
            commit(player, kingdom, Crime.THEFT, null);
            if (chest.isSecret()) {
                Alarm.ring(player, chest.getBlockPos(), kingdom);
            }
        }
    }

    /** Mientras tiene el cofre abierto lo puede ver cualquiera que pase. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !OPEN.isEmpty() && event.player instanceof ServerPlayer player && player.tickCount % 10 == 0) {
            PrivateChestBlockEntity chest = OPEN.get(player.getUUID());
            if (chest != null && player.containerMenu instanceof ChestMenu && chest.isOpenFor(player)) {
                theft(player, chest);
            } else if (chest != null) {
                OPEN.remove(player.getUUID());
            }
        }
    }

    @org.jetbrains.annotations.Nullable
    static PrivateChestBlockEntity opened(ServerPlayer player) {
        return OPEN.get(player.getUUID());
    }

    /** Se llevo algo que no es de un cofre. */
    static void steal(ServerPlayer player, Kingdom kingdom) {
        commit(player, kingdom, Crime.THEFT, null);
    }

    /** Un guardia le encontro algo robado, o no se dejo revisar: lo grita, y lo saben los que estan cerca. */
    static void caught(ServerPlayer player, FactionNpcEntity guard) {
        react(guard, player, Crime.THEFT);
        guard.mind().tell(guard);
    }

    /** Llevarselo roto tambien es robar. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getLevel().getBlockEntity(event.getPos()) instanceof PrivateChestBlockEntity chest) {
            theft(player, chest);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity victim && event.getSource().getEntity() instanceof ServerPlayer player && event.getAmount() < victim.getHealth()
                && !player.isCreative() && !RacialAbilities.isServant(victim) && victim.getTarget() != player) {
            react(victim, player, Crime.ASSAULT);
            if (!War.isFighting(victim)) { // en medio de una batalla no es un crimen: es elegir un lado
                commit(player, victim.getKingdom(), Crime.ASSAULT, victim);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Reputation.settle(player);
        }
        if (event.getEntity() instanceof FactionNpcEntity dead && !dead.level().isClientSide()) {
            dead.level().getEntitiesOfClass(FactionNpcEntity.class, dead.getBoundingBox().inflate(96.0), n -> n != dead).forEach(n -> n.mind().hearDeath(dead));
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getEntity() instanceof FactionNpcEntity soldier && War.isFighting(soldier)) {
            return;
        }
        if (event.getEntity() instanceof FactionNpcEntity victim && !RacialAbilities.isServant(victim)) {
            boolean secret = victim.mind().hasNews();
            if (commit(player, victim.getKingdom(), Crime.MURDER, victim) == 0 && !player.isCreative()) {
                player.displayClientMessage(Component.translatable(secret ? "pa.crimen.secreto" : "pa.crimen.nadie"), true);
            }
        } else if (KingdomEvents.isMonster(event.getEntity())) {
            // defender a la gente se agradece
            List<FactionNpcEntity> grateful = player.level().getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(20.0), n -> n.isAlive() && sees(n, player));
            grateful.forEach(n -> n.mind().addBond(player, 1));
            grateful.stream().map(FactionNpcEntity::getKingdom).distinct().forEach(k -> Reputation.add(player, k, 1));
        }
    }
}
