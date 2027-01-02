// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.ForgeRegistries;

/** En que orden van los atributos de un objeto: primero lo que protege, de lo que mas importa a lo que menos, despues el daño, despues las velocidades, los alcances, la magia y el resto. */
final class AttributeOrder {
    /** Un pedazo del nombre de cada atributo; el lugar en la lista es el orden. Gana el primero que coincide de CHECKS. */
    private static final List<String> ORDER = List.of(
            "generic.armor", "armor_toughness", "elementaldamage:physical_protection", "elementaldamage:magic_protection", "physical_toughness", "magic_toughness", "elementaldamage:plating", "physical_plating", "magic_plating", "percent_armor", "protection",
            "max_health", "absorption", "dodge", "resist", "reduction", "knockback_resistance", "heal", "regen_health", "stealth",
            "generic.attack_damage", "attack_damage", "damage", "crit_damage", "crit_chance", "crit", "armor_pierce", "armor_shred", "pierce", "shred", "bow_damage", "arrow_damage", "life_steal", "steal", "attack_knockback",
            "attack_speed", "draw_speed", "arrow_velocity", "movement_speed", "swim_speed", "flying_speed", "mining_speed", "speed", "jump",
            "entity_reach", "attack_range", "block_reach", "reach", "step_height",
            "spell_power", "power", "cast_time", "cooldown", "max_mana", "mana");
    /** Los que llevan en el nombre el pedazo de otro: se miran antes. */
    private static final List<String> CHECKS = List.of("knockback_resistance", "armor_toughness", "physical_toughness", "magic_toughness", "elementaldamage:physical_protection", "elementaldamage:magic_protection", "elementaldamage:plating",
            "physical_plating", "magic_plating", "percent_armor", "armor_pierce", "armor_shred", "generic.armor", "crit_damage", "crit_chance", "bow_damage", "arrow_damage", "generic.attack_damage", "attack_damage", "reduction", "mana", "spell_power", "resist");
    private static final int REST = ORDER.size(), HIT = ORDER.indexOf("generic.attack_damage");
    /** Los renglones del mod que siguen al daño. */
    private static final List<String> HITS = List.of("pa.stat.impact", "pa.stat.draw", "pa.msg.88aabf3bcb", "pa.msg.d1f3c7176e");
    private static final Map<String, Integer> RANKS = new HashMap<>();

    private record Entry(int rank, List<Component> lines) {
    }

    private AttributeOrder() {
    }

    private static int rankOf(String id) {
        for (List<String> names : List.of(CHECKS, ORDER)) {
            for (String name : names) {
                if (id.contains(name)) {
                    return ORDER.indexOf(name);
                }
            }
        }
        return REST;
    }

    /** El orden del atributo del que habla ese renglon; -1 si no habla de ninguno. */
    private static int rank(Component line) {
        if (RANKS.isEmpty()) {
            for (Map.Entry<net.minecraft.resources.ResourceKey<Attribute>, Attribute> its : ForgeRegistries.ATTRIBUTES.getEntries()) {
                RANKS.put(its.getValue().getDescriptionId(), rankOf(its.getKey().location().toString()));
            }
        }
        if (line.getContents() instanceof TranslatableContents text) {
            if (HITS.contains(text.getKey())) {
                return HIT;
            }
            Integer its = RANKS.get(text.getKey());
            if (its != null) {
                return its;
            }
            for (Object part : text.getArgs()) {
                int rank = part instanceof Component inner ? rank(inner) : -1;
                if (rank >= 0) {
                    return rank;
                }
            }
        }
        for (Component part : line.getSiblings()) {
            int rank = rank(part);
            if (rank >= 0) {
                return rank;
            }
        }
        return -1;
    }

    private static boolean isHeader(Component line) {
        return line.getContents() instanceof TranslatableContents text && (text.getKey().startsWith("item.modifiers.") || text.getKey().startsWith("curios.modifiers."));
    }

    /** Acomoda los renglones de cada bloque de atributos. Los que cuelgan de uno (lo que suma cada gema) se mueven con el; los de abajo de todo, que son otra cosa, se quedan ahi. */
    static void sort(List<Component> lines) {
        for (int i = 1; i < lines.size(); i++) {
            if (!isHeader(lines.get(i))) {
                continue;
            }
            List<Entry> entries = new ArrayList<>();
            List<Component> loose = new ArrayList<>();
            int at = i + 1;
            for (; at < lines.size() && !isHeader(lines.get(at)) && !lines.get(at).getString().isEmpty(); at++) {
                int rank = rank(lines.get(at));
                if (rank < 0) {
                    loose.add(lines.get(at));
                    continue;
                }
                if (!entries.isEmpty()) {
                    entries.get(entries.size() - 1).lines().addAll(loose);
                } else if (!loose.isEmpty()) {
                    entries.add(new Entry(-1, new ArrayList<>(loose)));
                }
                loose.clear();
                entries.add(new Entry(rank, new ArrayList<>(List.of(lines.get(at)))));
            }
            entries.sort(Comparator.comparingInt(Entry::rank));
            int to = i + 1;
            for (Entry entry : entries) {
                for (Component line : entry.lines()) {
                    lines.set(to++, line);
                }
            }
            for (Component line : loose) {
                lines.set(to++, line);
            }
            i = at - 1;
        }
    }
}
