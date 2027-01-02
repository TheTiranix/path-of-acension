// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.progression.client;

import com.tcorigenes.tcorigenes.attributes.OriginBonuses;
import com.tcorigenes.tcorigenes.compat.CuriosCompat;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.event.EnderWarriorSize;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tcorigenes.tcorigenes.progression.SkillNode;
import com.tcorigenes.tcorigenes.progression.SkillTree;
import com.tcorigenes.tcorigenes.weapon.ArmorFormula;
import com.tcorigenes.tcorigenes.weapon.Defense;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** De donde sale cada numero del panel de stats: el item, el efecto o el nodo del arbol que lo suma, y lo que ademas frena daño sin ser un atributo. */
final class StatSources {
    private static final DecimalFormat FORMAT = new DecimalFormat("0.##");
    private static final ResourceLocation SPELL_RESIST = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "spell_resist");

    /** Una linea: el item (con su tooltip de siempre) o el efecto de donde viene, cuanto suma y como se llama. */
    record Source(ItemStack item, @Nullable MobEffect effect, String amount, Component name, boolean good) {
    }

    /** Algo que frena daño aparte de los puntos: cut es la parte que frena, de 0 a 1. */
    record Cut(Source source, double cut) {
    }

    private StatSources() {
    }

    static String percent(double part) {
        return FORMAT.format(part * 100.0) + "%";
    }

    static String number(double value, boolean percent) {
        return percent ? percent(value) : FORMAT.format(value);
    }

    private static String signed(AttributeModifier modifier, boolean percent) {
        double amount = modifier.getAmount();
        return (amount >= 0.0 ? "+" : "") + switch (modifier.getOperation()) {
            case ADDITION -> number(amount, percent);
            case MULTIPLY_BASE -> percent(amount) + " " + I18n.get("pa.porcentual.sec");
            case MULTIPLY_TOTAL -> percent(amount) + " " + I18n.get("pa.porcentual.prim");
        };
    }

    /** Todos los modificadores de un atributo, cada uno con su origen. */
    static List<Source> of(Player player, AttributeInstance instance, boolean percent) {
        List<Source> sources = new ArrayList<>();
        for (AttributeModifier.Operation operation : AttributeModifier.Operation.values()) {
            for (AttributeModifier modifier : instance.getModifiers(operation)) {
                sources.add(origin(player, instance.getAttribute(), modifier, signed(modifier, percent)));
            }
        }
        return sources;
    }

    /** Los tres pasos de la cuenta: la base con lo que suma puntos, los porcentuales secundarios sumados entre si, y los primarios, que se aplican uno sobre otro al final. */
    static double[] steps(AttributeInstance instance) {
        double flat = instance.getBaseValue(), second = 0.0, first = 1.0;
        for (AttributeModifier modifier : instance.getModifiers()) {
            switch (modifier.getOperation()) {
                case ADDITION -> flat += modifier.getAmount();
                case MULTIPLY_BASE -> second += modifier.getAmount();
                case MULTIPLY_TOTAL -> first *= 1.0 + modifier.getAmount();
            }
        }
        return new double[] {flat, second, first - 1.0};
    }

    private static Source origin(Player player, Attribute attribute, AttributeModifier modifier, String amount) {
        boolean good = modifier.getAmount() >= 0.0;
        ItemStack worn = worn(player, attribute, modifier);
        if (!worn.isEmpty()) {
            return new Source(worn, null, amount, worn.getHoverName(), good);
        }
        for (MobEffectInstance active : player.getActiveEffects()) {
            AttributeModifier its = active.getEffect().getAttributeModifiers().get(attribute);
            if (its != null && its.getId().equals(modifier.getId())) {
                return new Source(ItemStack.EMPTY, active.getEffect(), amount, active.getEffect().getDisplayName(), good);
            }
        }
        for (SkillNode node : SkillTree.all()) {
            if (node.modifierId().equals(modifier.getId())) {
                return new Source(new ItemStack(node.icon().get()), null, amount, Component.translatable("pa.stats.de.arbol", node.title()), good);
            }
        }
        if (modifier.getId().equals(OriginBonuses.idOf(attribute))) {
            return new Source(ItemStack.EMPTY, null, amount, Component.translatable("pa.stats.de.origen"), good);
        }
        // los nombres no viajan a los que juegan en un servidor
        return new Source(ItemStack.EMPTY, null, amount, modifier.getName().startsWith("Unknown synced") ? Component.translatable("pa.stats.de.otro") : Component.literal(modifier.getName()), good);
    }

    /** El item puesto que trae ese modificador; por el identificador, y si no hay ninguno, el que suma lo mismo. */
    private static ItemStack worn(Player player, Attribute attribute, AttributeModifier modifier) {
        ItemStack[] found = {ItemStack.EMPTY, ItemStack.EMPTY};
        BiConsumer<ItemStack, AttributeModifier> check = (stack, its) -> {
            if (its.getId().equals(modifier.getId())) {
                found[0] = stack;
            } else if (its.getOperation() == modifier.getOperation() && Math.abs(its.getAmount() - modifier.getAmount()) < 1.0E-6) {
                found[1] = stack;
            }
        };
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                stack.getAttributeModifiers(slot).get(attribute).forEach(its -> check.accept(stack, its));
            }
        }
        CuriosCompat.modifiers(player, attribute, check);
        return found[0].isEmpty() ? found[1] : found[0];
    }

    /** Lo que frena ademas de la proteccion: encantamientos, efectos, clase y raza. magic: tambien lo que solo sirve contra hechizos. */
    static List<Cut> cuts(Player player, boolean magic) {
        List<Cut> cuts = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            int level = slot.isArmor() ? EnchantmentHelper.getTagEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, stack) : 0;
            if (level > 0) {
                cuts.add(cut(stack, null, Enchantments.ALL_DAMAGE_PROTECTION.getFullname(level), 1.0 - ArmorFormula.enchanted(level)));
            }
        }
        MobEffectInstance resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance != null) {
            cuts.add(cut(ItemStack.EMPTY, MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_RESISTANCE.getDisplayName(), Math.min(1.0, 0.2 * (resistance.getAmplifier() + 1))));
        }
        if (ClientSkillData.playerClass() == PlayerClass.ESCUDERO) {
            cuts.add(cut(new ItemStack(Items.SHIELD), null, Component.literal(PlayerClass.ESCUDERO.getDisplayName()), 0.20));
        }
        if (EnderWarriorSize.raceOf(player) == Race.STONE_GIANT) {
            cuts.add(cut(new ItemStack(Items.STONE), null, Component.literal(Race.STONE_GIANT.getDisplayName()), 0.05));
        }
        double resist = magic ? Defense.value(player, ForgeRegistries.ATTRIBUTES.getValue(SPELL_RESIST)) - 1.0 : 0.0;
        if (resist > 0.0) { // Iron's la frena cerca del 100 %
            cuts.add(cut(ItemStack.EMPTY, null, Component.translatable("attribute.irons_spellbooks.spell_resist"), resist <= 0.75 ? resist : 1.0 - 1.0 / (16.0 * (resist - 0.5))));
        }
        return cuts;
    }

    private static Cut cut(ItemStack item, @Nullable MobEffect effect, Component name, double part) {
        return new Cut(new Source(item, effect, "-" + percent(part), name, true), part);
    }

    /** La parte del daño que dejan pasar todos juntos. Los encantamientos de las cuatro piezas se suman entre si; lo demas se multiplica. */
    static double left(Player player, List<Cut> cuts) {
        int level = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            level += slot.isArmor() ? EnchantmentHelper.getTagEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, player.getItemBySlot(slot)) : 0;
        }
        double left = ArmorFormula.enchanted(level);
        for (Cut cut : cuts) {
            left *= cut.source().item().getItem() instanceof ArmorItem ? 1.0 : 1.0 - cut.cut();
        }
        return left;
    }
}
