// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.progression;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;
import com.tcorigenes.tcorigenes.ability.capability.PlayerAbilityLoadout;
import com.tcorigenes.tcorigenes.ability.capability.PlayerAbilityLoadoutProvider;
import com.tcorigenes.tcorigenes.attributes.OriginBonuses;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tcorigenes.tcorigenes.playerclass.capability.PlayerClassProvider;
import com.tcorigenes.tcorigenes.progression.network.SkillSyncPacket;
import com.tudominio.elementaldamage.ModAttributes;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Logica server-side del arbol propio: desbloquear nodos, aplicar sus bonos como modifiers
 * transitorios (se reaplican en login/respawn/cambio de clase via refresh), bonos fijos de
 * origen (raza) y de pacto, y sincronizar el estado al cliente para la pantalla.
 */
public final class SkillTreeManager {
    public static final String PACT_KEY = "tc_pact";
    /** Los nodos que ya compro pero todavia no durmio: no dan nada hasta que se despierte. */
    private static final String AWAKE = "pa_arbol_sin_dormir";

    /** Precio en XP del primer punto comprado; cada punto comprado suma PRICE_STEP al precio del siguiente. */
    public static final long PRICE_BASE = 100;
    public static final long PRICE_STEP = 10; // el arbol tiene el triple de nodos: el precio sube mas despacio para que el ultimo punto cueste parecido

    /** Precio en XP del proximo punto, dado cuantos puntos compro ya el jugador. */
    public static long pointPrice(int bought) {
        return PRICE_BASE + PRICE_STEP * (long) bought;
    }

    private record Fixed(String key, Supplier<Attribute> attribute, Operation op, double amount) {
        UUID id() {
            return UUID.nameUUIDFromBytes(("tcorigenes:fixed:" + key).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static Fixed raceBonus(Race race) {
        return switch (race) {
            case ANGEL -> new Fixed("raza_angel", () -> Attributes.ARMOR, Operation.ADDITION, 1.0);
            case DEMONIO -> new Fixed("raza_demonio", () -> Attributes.ATTACK_DAMAGE, Operation.ADDITION, 0.5);
            case DEVOTO -> new Fixed("raza_devoto", () -> Attributes.MAX_HEALTH, Operation.ADDITION, 2.0);
            case ENDER_WARRIOR -> new Fixed("raza_ender_warrior", () -> Attributes.MAX_HEALTH, Operation.ADDITION, 2.0);
            case HEREJE -> new Fixed("raza_hereje", () -> Attributes.MOVEMENT_SPEED, Operation.MULTIPLY_TOTAL, 0.05);
            case MALNACIDO -> new Fixed("raza_malnacido", () -> Attributes.ATTACK_SPEED, Operation.MULTIPLY_TOTAL, 0.05);
            case SIERVO_DE_LA_LUNA -> new Fixed("raza_siervo", () -> Attributes.ARMOR, Operation.ADDITION, 1.0);
            case HUMANO, STONE_GIANT, AUTOMATA, RATA -> null;
        };
    }

    private static final Fixed[] ALL_RACE_BONUSES;
    private static final Fixed PACT_BLOOD = new Fixed("pacto_sangre", SkillTreeManager::lifeSteal, Operation.ADDITION, 0.15);
    private static final Fixed PACT_STEEL = new Fixed("pacto_acero", () -> ModAttributes.CRIT_DAMAGE.get(), Operation.ADDITION, 0.20);

    static {
        Race[] races = Race.values();
        ALL_RACE_BONUSES = new Fixed[races.length];
        for (int i = 0; i < races.length; i++) {
            ALL_RACE_BONUSES[i] = raceBonus(races[i]);
        }
    }

    private SkillTreeManager() {
    }

    /** Vampirismo de Apothic Attributes; null si ese mod no esta. */
    private static Attribute lifeSteal() {
        return ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("attributeslib", "life_steal"));
    }

    private static CompoundTag kept(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        return kept;
    }

    private static boolean isWaiting(Player player, SkillNode node) {
        return kept(player).getCompound(AWAKE).contains(node.id());
    }

    private static void waits(Player player, SkillNode node) {
        CompoundTag waiting = kept(player).getCompound(AWAKE);
        waiting.putBoolean(node.id(), true);
        kept(player).put(AWAKE, waiting);
    }

    /** Durmio: lo que habia elegido empieza a valer. */
    public static void sleptOn(ServerPlayer player) {
        int fresh = kept(player).getCompound(AWAKE).size();
        if (fresh > 0) {
            kept(player).remove(AWAKE);
            refresh(player);
            player.sendSystemMessage(Component.translatable("pa.arbol.desperto", fresh).withStyle(ChatFormatting.GREEN));
        }
    }

    private static void warn(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("pa.arbol.al_dormir").withStyle(ChatFormatting.GOLD));
    }

    /** Reaplica todos los bonos del arbol/origen/pacto y manda el estado al cliente. */
    public static void refresh(ServerPlayer player) {
        grantAbilityOfUnlockedNodes(player);
        reapply(player);
        sync(player);
    }

    /** El nodo raiz da la habilidad de la clase: si ya estaba desbloqueado de antes (cuando la daba la piedra clave), se la da. */
    private static void grantAbilityOfUnlockedNodes(Player player) {
        PlayerClass cls = currentClass(player);
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).ifPresent(loadout -> {
            for (SkillNode node : SkillTree.forClass(cls)) {
                if (node.abilityId() != null && loadout.isUnlocked(node.storageKey()) && !isWaiting(player, node)) {
                    loadout.unlockAbility(node.abilityId());
                }
            }
        });
    }

    private static void reapply(Player player) {
        for (SkillNode node : SkillTree.all()) {
            remove(player, node.attribute().get(), node.modifierId());
        }
        for (Fixed fixed : ALL_RACE_BONUSES) {
            if (fixed != null) {
                remove(player, fixed.attribute().get(), fixed.id());
            }
        }
        remove(player, PACT_BLOOD.attribute().get(), PACT_BLOOD.id());
        remove(player, PACT_STEEL.attribute().get(), PACT_STEEL.id());

        Race race = player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).map(info -> info.getRace()).orElse(null);
        Fixed raceFixed = race == null ? null : raceBonus(race);
        OriginBonuses.clear(player, "racepassive");
        if (raceFixed != null) {
            if (raceFixed.op() == Operation.MULTIPLY_TOTAL) {
                OriginBonuses.add(player, "racepassive", raceFixed.attribute().get(), raceFixed.amount());
            } else {
                add(player, raceFixed.attribute().get(), raceFixed.id(), "Origen", raceFixed.amount(), raceFixed.op());
            }
        }
        OriginBonuses.apply(player);
        String pact = player.getPersistentData().getString(PACT_KEY);
        if (pact.equals("sangre")) {
            add(player, PACT_BLOOD.attribute().get(), PACT_BLOOD.id(), "Pacto de sangre", PACT_BLOOD.amount(), PACT_BLOOD.op());
        } else if (pact.equals("acero")) {
            add(player, PACT_STEEL.attribute().get(), PACT_STEEL.id(), "Dogma de acero", PACT_STEEL.amount(), PACT_STEEL.op());
        }

        PlayerClass cls = currentClass(player);
        Set<String> unlocked = unlockedNodes(player);
        for (SkillNode node : SkillTree.all()) {
            if (node.playerClass() == cls && unlocked.contains(node.storageKey()) && !isWaiting(player, node)) {
                add(player, node.attribute().get(), node.modifierId(), "Arbol: " + node.title(), node.amount(), node.operation());
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void remove(Player player, Attribute attribute, UUID id) {
        if (attribute == null) {
            return;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void add(Player player, Attribute attribute, UUID id, String name, double amount, Operation op) {
        if (attribute == null) {
            return;
        }
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.getModifier(id) == null) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, op));
        }
    }

    private static PlayerClass currentClass(Player player) {
        return player.getCapability(PlayerClassProvider.PLAYER_CLASS_CAPABILITY)
                .map(data -> data.getPlayerClass()).orElse(PlayerClass.NINGUNA);
    }

    private static Set<String> unlockedNodes(Player player) {
        return player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY)
                .map(loadout -> new HashSet<>(loadout.getUnlockedAbilityIds())).orElseGet(HashSet::new);
    }

    public static void sync(ServerPlayer player) {
        var loadout = player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).resolve();
        int points = loadout.map(PlayerAbilityLoadout.IPlayerAbilityLoadout::getSkillPoints).orElse(0);
        long xp = loadout.map(PlayerAbilityLoadout.IPlayerAbilityLoadout::getSkillXp).orElse(0L);
        int bought = loadout.map(PlayerAbilityLoadout.IPlayerAbilityLoadout::getPointsBought).orElse(0);
        Networking.sendToPlayer(player, new SkillSyncPacket(points, xp, bought, currentClass(player).name(), unlockedNodes(player)));
    }

    /** Suma (o resta, con negativo) XP del arbol. Solo la usa el comando /skillxp. */
    public static void addXp(ServerPlayer player, long amount) {
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY)
                .ifPresent(loadout -> loadout.setSkillXp(loadout.getSkillXp() + amount));
        sync(player);
    }

    /** Canjea XP por 1 punto de habilidad al precio actual (sube con cada punto comprado). */
    public static void buyPoint(ServerPlayer player) {
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).ifPresent(loadout -> {
            long price = pointPrice(loadout.getPointsBought());
            if (loadout.getSkillXp() < price) {
                player.displayClientMessage(Component.translatable("pa.msg.eae9eff3da", price, loadout.getSkillXp()), true);
                return;
            }
            loadout.setSkillXp(loadout.getSkillXp() - price);
            loadout.setPointsBought(loadout.getPointsBought() + 1);
            loadout.setSkillPoints(loadout.getSkillPoints() + 1);
            player.displayClientMessage(Component.translatable("pa.msg.45cb1c2c70", price, pointPrice(loadout.getPointsBought())), true);
        });
        sync(player);
    }

    /**
     * Borra todos los nodos desbloqueados (y las habilidades que daban las piedras clave) y devuelve los puntos
     * gastados. Devuelve cuantos puntos se recuperaron.
     */
    public static int resetAll(ServerPlayer player) {
        int[] refunded = {0};
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).ifPresent(loadout -> {
            Set<String> unlocked = loadout.getUnlockedAbilityIds();
            for (String id : new HashSet<>(unlocked)) {
                if (!id.startsWith(SkillTree.NODE_PREFIX)) {
                    continue;
                }
                SkillNode node = SkillTree.get(id.substring(SkillTree.NODE_PREFIX.length()));
                if (node != null) {
                    refunded[0] += node.cost();
                    if (node.abilityId() != null) {
                        unlocked.remove(node.abilityId());
                        if (node.abilityId().equals(loadout.getEquippedAbilityId())) {
                            loadout.setEquippedAbilityId(null);
                        }
                    }
                }
                unlocked.remove(id);
            }
            loadout.setSkillPoints(loadout.getSkillPoints() + refunded[0]);
            kept(player).remove(AWAKE);
        });
        refresh(player);
        return refunded[0];
    }

    public static void addPoints(ServerPlayer player, int amount) {
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY)
                .ifPresent(loadout -> loadout.setSkillPoints(Math.max(0, loadout.getSkillPoints() + amount)));
        sync(player);
    }

    /** Disponible = clase correcta, no desbloqueado, y (es raiz o algun padre ya desbloqueado). */
    public static boolean isAvailable(SkillNode node, PlayerClass cls, Set<String> unlocked) {
        if (node.playerClass() != cls || unlocked.contains(node.storageKey())) {
            return false;
        }
        if (node.parents().isEmpty()) {
            return true;
        }
        for (String parent : node.parents()) {
            SkillNode parentNode = SkillTree.get(parent);
            if (parentNode != null && unlocked.contains(parentNode.storageKey())) {
                return true;
            }
        }
        return false;
    }

    public static void tryUnlock(ServerPlayer player, String nodeId) {
        SkillNode node = SkillTree.get(nodeId);
        if (node == null) {
            return;
        }
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).ifPresent(loadout -> {
            if (!isAvailable(node, currentClass(player), loadout.getUnlockedAbilityIds())) {
                player.displayClientMessage(Component.translatable("pa.msg.a0f4e87ea1"), true);
                return;
            }
            if (loadout.getSkillPoints() < node.cost()) {
                player.displayClientMessage(Component.translatable("pa.msg.a927af2749", node.cost()), true);
                return;
            }
            loadout.setSkillPoints(loadout.getSkillPoints() - node.cost());
            loadout.unlockAbility(node.storageKey());
            waits(player, node);
            player.displayClientMessage(Component.translatable("pa.msg.1071f377bf", node.title()), true);
            warn(player);
        });
        refresh(player);
    }

    /**
     * Desbloquea VARIOS nodos de una sola vez (pedido de alejandr0: antes habia que confirmar de a uno,
     * muy molesto). Los procesa EN EL ORDEN que llegan, gastando puntos a medida que avanza: un nodo que
     * depende de OTRO de la misma tanda ya cuenta como disponible si ese otro se proceso antes en la
     * MISMA lista (no hace falta mandarlos en orden estricto: se reintenta varias pasadas). Los que no
     * llegan a estar disponibles o no alcanza el punto se saltean, no cortan el resto.
     */
    public static void tryUnlockBatch(ServerPlayer player, List<String> nodeIds) {
        player.getCapability(PlayerAbilityLoadoutProvider.ABILITY_LOADOUT_CAPABILITY).ifPresent(loadout -> {
            PlayerClass cls = currentClass(player);
            Set<String> unlocked = loadout.getUnlockedAbilityIds();
            List<String> pending = new ArrayList<>(new LinkedHashSet<>(nodeIds));
            int applied = 0;
            boolean progressed = true;
            while (!pending.isEmpty() && progressed) {
                progressed = false;
                for (Iterator<String> it = pending.iterator(); it.hasNext(); ) {
                    SkillNode node = SkillTree.get(it.next());
                    if (node == null || !isAvailable(node, cls, unlocked) || loadout.getSkillPoints() < node.cost()) {
                        continue; // puede volverse disponible en una pasada siguiente (depende de otro de la tanda)
                    }
                    loadout.setSkillPoints(loadout.getSkillPoints() - node.cost());
                    loadout.unlockAbility(node.storageKey());
                    waits(player, node);
                    it.remove();
                    applied++;
                    progressed = true;
                }
            }
            if (applied > 0) {
                player.displayClientMessage(Component.translatable("pa.msg.d48455ccb8", applied), true);
                warn(player);
            }
            if (!pending.isEmpty()) {
                player.displayClientMessage(Component.translatable("pa.msg.f3d48c6c04", pending.size()), true);
            }
        });
        refresh(player);
    }
}
