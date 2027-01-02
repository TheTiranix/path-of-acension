// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.world.entity.player.Player;
import com.tcorigenes.tcorigenes.compat.MagicBalance;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * El daño base de cada hechizo de Iron's Spellbooks, sin contar equipo, raza ni nivel: su descripcion solo decia el daño con el poder de quien la mira, y
 * varios no decian nada. Es lo que devuelve el propio hechizo cuando no lo lanza nadie.
 */
public final class SpellBaseDamage {
    private static final Set<String> DAMAGE = Set.of("damage", "base_damage", "impact_damage", "aoe_damage", "shatter_damage");
    /** Los que lastiman con lo que invocan y no dicen cuanto. */
    private static final Map<String, String> SUMMONS = Map.of("summon_vex", "summoned_vex", "raise_dead", "summoned_zombie");

    private SpellBaseDamage() {
    }

    public static List<MutableComponent> withBase(AbstractSpell spell, int level, LivingEntity caster) {
        List<MutableComponent> lines = new ArrayList<>(spell.getUniqueInfo(level, caster));
        MutableComponent base = line(spell, level);
        if (base != null) {
            lines.add(base.withStyle(ChatFormatting.GOLD));
            MutableComponent real = effective(spell, level, caster);
            if (real != null) {
                lines.add(real.withStyle(ChatFormatting.RED));
            }
        }
        costs(spell, level, caster, lines);
        return lines;
    }

    /** Cuanto tarda y cuanto mana gasta: lo del hechizo y lo que le sale a quien lo mira. */
    private static void costs(AbstractSpell spell, int level, @Nullable LivingEntity caster, List<MutableComponent> lines) {
        int time = spell.getCastTime(level), mana = spell.getManaCost(level);
        lines.add(Component.translatable("pa.hechizo.tiempo.base", seconds(time)).withStyle(ChatFormatting.GOLD));
        if (caster != null) {
            lines.add(Component.translatable("pa.hechizo.tiempo.efectivo", seconds(spell.getEffectiveCastTime(level, caster))).withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.translatable("pa.hechizo.mana.base", mana).withStyle(ChatFormatting.BLUE));
        if (caster instanceof Player player) {
            lines.add(Component.translatable("pa.hechizo.mana.efectivo", Math.round(mana * MagicBalance.manaMultiplier(player))).withStyle(ChatFormatting.AQUA));
        }
    }

    private static Component seconds(int ticks) {
        return ticks <= 0 ? Component.translatable("pa.hechizo.tiempo.nada") : Component.literal(String.format(Locale.ROOT, "%.1f s", ticks / 20.0));
    }

    /** Lo que saca de verdad a un enemigo sin armadura ni resistencias: con el poder de hechizos de quien lo lanza y todo lo de SpellMath. null si no lastima. */
    @Nullable
    private static MutableComponent effective(AbstractSpell spell, int level, @Nullable LivingEntity caster) {
        List<String> numbers = caster == null ? null : numbers(spell, level, caster);
        if (numbers == null || numbers.isEmpty()) {
            return null;
        }
        float factor = SpellFactors.of(spell.getSchoolType().getId().getPath());
        List<String> real = new ArrayList<>();
        for (String number : numbers) {
            boolean percent = number.endsWith("%"); // el porcentaje del daño del arma no pasa por aca
            try {
                real.add(percent ? number : String.format(Locale.ROOT, "%.1f", Double.parseDouble(number.replace(',', '.')) * factor));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return Component.translatable("pa.hechizo.efectivo", String.join(" / ", real));
    }

    /** null si el hechizo no puede contestar sin alguien que lo lance. */
    @Nullable
    private static List<String> numbers(AbstractSpell spell, int level, @Nullable LivingEntity caster) {
        List<String> numbers = new ArrayList<>();
        try {
            for (MutableComponent info : spell.getUniqueInfo(level, caster)) {
                if (info.getContents() instanceof TranslatableContents text && text.getArgs().length > 0) {
                    String key = text.getKey().substring(text.getKey().lastIndexOf('.') + 1);
                    if (DAMAGE.contains(key) || key.equals("percent_damage")) {
                        Object value = text.getArgs()[0];
                        numbers.add((value instanceof Component c ? c.getString() : value.toString()) + (key.equals("percent_damage") ? "%" : ""));
                    }
                }
            }
        } catch (RuntimeException e) {
            return null;
        }
        return numbers;
    }

    /** null si el hechizo no puede contestar sin alguien que lo lance. */
    @Nullable
    public static MutableComponent line(AbstractSpell spell, int level) {
        List<String> numbers = numbers(spell, level, null);
        if (numbers == null) {
            return null;
        }
        if (!numbers.isEmpty()) {
            return Component.translatable("pa.hechizo.base", String.join(" / ", numbers));
        }
        ResourceLocation id = spell.getSpellResource();
        String creature = SUMMONS.get(id.getPath());
        EntityType<?> type = creature == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id.getNamespace(), creature));
        return type == null ? Component.translatable("pa.hechizo.base.nada")
                : Component.translatable("pa.hechizo.base.criatura", String.valueOf(attack(type)));
    }

    @SuppressWarnings("unchecked")
    private static double attack(EntityType<?> type) {
        return DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getBaseValue(Attributes.ATTACK_DAMAGE);
    }
}
