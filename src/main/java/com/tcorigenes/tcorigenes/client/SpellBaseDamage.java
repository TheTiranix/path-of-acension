// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.ArrayList;
import java.util.List;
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
        }
        return lines;
    }

    /** null si el hechizo no puede contestar sin alguien que lo lance. */
    @Nullable
    public static MutableComponent line(AbstractSpell spell, int level) {
        List<String> numbers = new ArrayList<>();
        try {
            for (MutableComponent info : spell.getUniqueInfo(level, null)) {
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
