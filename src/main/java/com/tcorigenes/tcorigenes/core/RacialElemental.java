// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.ability.AutomataOverload;
import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.core.capability.event.ModEvents;
import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.favor.Deity;
import com.tudominio.elementaldamage.ModDamageTypes;
import com.tudominio.elementaldamage.PendingElementalHits;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Daño elemental propio de cada raza, en relacion al DAÑO TOTAL del golpe (lo que pega el arma en
 * mano, sea cuerpo a cuerpo, proyectil o magia). Hay dos formas:
 * - "X% mas de daño elemental": se SUMA un golpe elemental aparte por X% del total (Demonio-fuego,
 *   Angel-luz, Siervo-lunar de noche a la luna, Autómata-aire y ademas electrico).
 * - "X% se transforma en daño elemental": se RESTA X% al golpe normal y se convierte en un golpe
 *   elemental aparte (Ender Warrior 5% ender, Gigante Rocoso 10% tierra).
 * El golpe elemental sale diferido (PendingElementalHits), como cualquier otro daño elemental.
 * Los golpes que ya son elementales no generan otro (evita la recursion).
 */
public final class RacialElemental {
    private RacialElemental() {
    }

    public static void apply(LivingHurtEvent event, LivingEntity attacker) {
        float total = event.getAmount();
        if (total <= 0.0F || attacker.level().isClientSide()) {
            return;
        }
        Race race = attacker instanceof FactionNpcEntity npc ? NpcRaces.of(npc)
                : attacker.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).map(info -> info.getRace()).orElse(Race.HUMANO);
        LivingEntity target = event.getEntity();
        switch (race) {
            case DEMONIO -> extra(target, attacker, ModDamageTypes.FIRE_ELEMENTAL, total * 0.10F);
            case ANGEL -> extra(target, attacker, ModDamageTypes.LIGHT, total * 0.10F);
            case SIERVO_DE_LA_LUNA -> {
                if (attacker instanceof Player player && ModEvents.isMoonExposed(player)) {
                    extra(target, attacker, ModDamageTypes.LUNAR, total * 0.10F);
                }
            }
            case ENDER_WARRIOR -> convert(event, target, attacker, ModDamageTypes.ENDER_ELEMENTAL, 0.05F);
            case RATA -> convert(event, target, attacker, ModDamageTypes.NATURAL, 0.20F);
            case STONE_GIANT -> convert(event, target, attacker, ModDamageTypes.EARTH, 0.10F);
            case AUTOMATA -> { // el segundo espera al primero: juntos, vanilla descarta el mas chico
                float each = total * 0.10F * (attacker instanceof Player player ? AutomataOverload.elementMultiplier(player) : 1.0F);
                extra(target, attacker, ModDamageTypes.AIR, each);
                PendingElementalHits.queue(target, attacker, ModDamageTypes.ELECTRIC, each, target.level().getGameTime() + PendingElementalHits.SAFE_DELAY_TICKS * 2);
            }
            default -> {
            }
        }
    }

    private static final float GOD_MAIN = 0.30F;
    private static final float GOD_SECOND = 0.10F;

    /** Los dioses: el 30% de su daño sale como su elemento principal y otro 10% como el secundario (Deity). El segundo espera al primero: juntos, vanilla descarta el mas chico. */
    public static void applyGod(LivingHurtEvent event, GodBossEntity god) {
        Deity deity = god.deity();
        LivingEntity target = event.getEntity();
        float total = event.getAmount();
        if (deity.main == null || deity.second == null || total <= 0.0F) {
            return;
        }
        event.setAmount(total * (1.0F - GOD_MAIN - GOD_SECOND));
        long now = target.level().getGameTime();
        PendingElementalHits.queue(target, god, deity.main, beforeDifficulty(target, total * GOD_MAIN), now + PendingElementalHits.SAFE_DELAY_TICKS);
        PendingElementalHits.queue(target, god, deity.second, beforeDifficulty(target, total * GOD_SECOND), now + PendingElementalHits.SAFE_DELAY_TICKS * 2);
    }

    /** El golpe ya trae la dificultad aplicada y el elemental vuelve a pasar por Player#hurt: se la saca para que no cuente dos veces. */
    private static float beforeDifficulty(LivingEntity target, float amount) {
        if (!(target instanceof Player)) {
            return amount;
        }
        return switch (target.level().getDifficulty()) {
            case EASY -> Math.max(amount, (amount - 1.0F) * 2.0F);
            case HARD -> amount / 1.5F;
            default -> amount;
        };
    }

    private static void extra(LivingEntity target, LivingEntity attacker, ResourceKey<DamageType> element, float amount) {
        PendingElementalHits.queue(target, attacker, element, amount,
                target.level().getGameTime() + PendingElementalHits.SAFE_DELAY_TICKS);
    }

    private static void convert(LivingHurtEvent event, LivingEntity target, LivingEntity attacker, ResourceKey<DamageType> element, float fraction) {
        float total = event.getAmount();
        event.setAmount(total * (1.0F - fraction));
        extra(target, attacker, element, total * fraction);
    }
}
