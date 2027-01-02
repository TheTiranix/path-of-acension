// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.client.Minecraft;
import com.tudominio.elementaldamage.ModAttributes;
import com.tcorigenes.tcorigenes.compat.EndersoulGlove;
import com.tcorigenes.tcorigenes.core.Tr;
import com.tcorigenes.tcorigenes.weapon.ArmorSetBonus;
import com.tcorigenes.tcorigenes.weapon.SetSpellPower;
import com.tcorigenes.tcorigenes.weapon.WeaponBalance;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Muestra en el tooltip TODAS las stats que agrega el pack a armas y armaduras (daño elemental fijo, ciclos de
 * golpes, dos manos, bonus de set), para que sean visibles aunque el mod original no las muestre.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class WeaponStatTooltip {
    private WeaponStatTooltip() {
    }

    public static String elementName(ResourceKey<DamageType> element) {
        if (element == null) {
            return Tr.s("Normal");
        }
        return switch (element.location().getPath()) {
            case "light" -> Tr.s("Luz");
            case "fire_elemental" -> Tr.s("Fuego");
            case "water_elemental" -> Tr.s("Agua");
            case "lunar" -> Tr.s("Lunar");
            case "ender_elemental" -> Tr.s("Ender");
            case "ice" -> Tr.s("Hielo");
            case "earth" -> Tr.s("Tierra");
            case "air" -> Tr.s("Aire");
            case "electric" -> Tr.s("Eléctrico");
            case "natural" -> Tr.s("Natural");
            default -> element.location().getPath();
        };
    }

    public static ChatFormatting elementColor(ResourceKey<DamageType> element) {
        if (element == null) {
            return ChatFormatting.WHITE;
        }
        return switch (element.location().getPath()) {
            case "light" -> ChatFormatting.YELLOW;
            case "fire_elemental" -> ChatFormatting.RED;
            case "water_elemental" -> ChatFormatting.AQUA;
            case "lunar" -> ChatFormatting.DARK_PURPLE;
            case "ender_elemental" -> ChatFormatting.LIGHT_PURPLE;
            case "ice" -> ChatFormatting.BLUE;
            case "earth" -> ChatFormatting.GOLD;
            case "air" -> ChatFormatting.WHITE;
            case "electric" -> ChatFormatting.DARK_AQUA;
            case "natural" -> ChatFormatting.GREEN;
            default -> ChatFormatting.GRAY;
        };
    }

    /**
     * Lineas propias del pack, para meter DENTRO del bloque de atributos ("When in Main Hand:", "When on Body:"...) con el
     * mismo estilo que el resto (pedido de alejandr0: nada suelto en la descripcion). Vacio si el item no tiene nada.
     */
    public static List<Component> linesFor(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return lines;
        }
        if (id.equals(EndersoulGlove.ITEM_ID)) {
            return lines;
        }
        WeaponBalance.Spec spec = WeaponBalance.spec(id);
        if (spec != null) {
            if (spec.note != null) {
                lines.add(statLine("pa.stat.note", Tr.s(spec.note)));
            }
            if (spec.cycle != null && !spec.cycle.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (ResourceKey<DamageType> slot : spec.cycle) {
                    sb.append(sb.length() == 0 ? "" : " → ").append(elementName(slot));
                }
                lines.add(statLine(spec.perProjectile ? "pa.stat.cycle_swirl" : spec.ranged ? "pa.stat.cycle_impacts" : "pa.stat.cycle_hits", sb.toString()));
            }
        }
        if (stack.getItem() instanceof ArmorItem && id.toString().startsWith(SetSpellPower.OBSIDIAN)) {
            lines.add(statLine("pa.stat.set_less", (int) Math.round(SetSpellPower.OBSIDIAN_RESIST * 100.0), Tr.s("Lunar")));
        }
        // el bonus de set completo es solo de la armadura, no de las armas ni herramientas de la misma linea
        for (ArmorSetBonus.SetBonus bonus : ArmorSetBonus.SETS) {
            if (stack.getItem() instanceof ArmorItem && id.toString().startsWith(bonus.prefix())) {
                if (bonus.share() > 0.0) {
                    lines.add(statLine("pa.stat.set_share", (int) Math.round(bonus.share() * 100.0), elementName(bonus.element())));
                    lines.add(statLine("pa.stat.set_resist", (int) Math.round(SetSpellPower.RUBY_RESIST * 100.0), elementName(bonus.element())));
                    continue;
                }
                if (bonus.amount() > 0.0) {
                    lines.add(statLine("pa.stat.set", (int) Math.round(bonus.amount()), elementName(bonus.element())));
                }
                if (bonus.boost() > 0.0) {
                    lines.add(statLine("pa.stat.set_boost", (int) Math.round(bonus.boost() * 100.0), elementName(bonus.element())));
                }
            }
        }
        return lines;
    }

    /**
     * Lineas de daño que van JUSTO despues del daño normal (antes del alcance y demas): el daño por impacto de los arcos, cada daño elemental
     * fijo con el color de su elemento, y el "Daño total" en rojo (normal + elementales) para no tener que sumar a mano.
     */
    public static List<Component> damageLines(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return lines;
        }
        if (id.equals(EndersoulGlove.ITEM_ID)) {
            lines.add(elementLine(EndersoulGlove.ENDER_DAMAGE, "Ender", ChatFormatting.LIGHT_PURPLE));
            return lines;
        }
        WeaponBalance.Spec spec = WeaponBalance.spec(id);
        float impact = spec != null && spec.ranged && spec.damage != null ? spec.damage.floatValue() : usualImpact(stack.getItem());
        if (impact > 0.0F) {
            lines.add(statLine("pa.stat.impact", trim(impact)));
        }
        float draw = drawTime(stack);
        if (draw > 0.0F) {
            lines.add(statLine("pa.stat.draw", String.format(Locale.ROOT, "%.2f", draw)));
        }
        if (spec == null) {
            return lines;
        }
        for (WeaponBalance.Extra extra : spec.extras) {
            lines.add(elementLine(extra.amount(), elementName(extra.element()), elementColor(extra.element())));
        }
        if (!spec.ranged && spec.extrasTotal() > 0.0F) {
            double normal = 0.0;
            for (var modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                    .get(Attributes.ATTACK_DAMAGE)) {
                if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                    normal += modifier.getAmount();
                }
            }
            if (normal > 0.0) {
                normal += 1.0; // el daño base del jugador: el total real de un golpe cargado
                lines.add(Component.translatable("pa.msg.d1f3c7176e", trim((float) (normal + spec.extrasTotal()))).withStyle(ChatFormatting.RED));
            }
        }
        return lines;
    }

    /** Lo que pega, con la carga completa, lo que dispara un arma que no tiene numero propio en WeaponBalance: una flecha comun, o el tridente. */
    private static float usualImpact(Item item) {
        return item instanceof BowItem || item instanceof CrossbowItem ? 9.0F : item instanceof TridentItem ? 8.0F : 0.0F;
    }

    /** Segundos hasta la carga completa, con la velocidad de carga que tiene el jugador (DrawSpeedHandler); 0 si no se tensa. */
    private static float drawTime(ItemStack stack) {
        int ticks = stack.getItem() instanceof BowItem ? BowItem.MAX_DRAW_DURATION : stack.getItem() instanceof CrossbowItem ? CrossbowItem.getChargeDuration(stack) : stack.getItem() instanceof TridentItem ? TridentItem.THROW_THRESHOLD_TIME : 0;
        Player player = Minecraft.getInstance().player;
        AttributeInstance speed = player == null || stack.getItem() instanceof TridentItem ? null : player.getAttribute(ModAttributes.DRAW_SPEED.get());
        return ticks / 20.0F / (float) Math.max(0.1, 1.0 + (speed == null ? 0.0 : speed.getValue()));
    }

    private static Component elementLine(float amount, String elementName, ChatFormatting color) {
        return Component.translatable("pa.msg.88aabf3bcb", trim(amount), elementName).withStyle(color);
    }

    private static boolean isAttackDamageLine(Component line) {
        if (line.getContents() instanceof TranslatableContents translatable) {
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component inner && inner.getContents() instanceof TranslatableContents t2
                        && t2.getKey().equals("attribute.name.generic.attack_damage")) {
                    return true;
                }
            }
        }
        for (Component sibling : line.getSiblings()) {
            if (isAttackDamageLine(sibling)) {
                return true;
            }
        }
        return false;
    }

    private static Component statLine(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.BLUE);
    }

    /** Clave del encabezado del bloque de atributos donde van las lineas ("item.modifiers.mainhand", ".chest"...). */
    private static String headerKey(ItemStack stack, ResourceLocation id) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return "item.modifiers." + armor.getEquipmentSlot().getName();
        }
        return "item.modifiers.mainhand";
    }

    private static String trim(float v) {
        return v == (long) v ? Long.toString((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        List<Component> lines = linesFor(event.getItemStack());
        List<Component> damage = damageLines(event.getItemStack());
        if (lines.isEmpty() && damage.isEmpty()) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        boolean glove = id != null && id.equals(EndersoulGlove.ITEM_ID);
        String key = glove ? "item.modifiers.hand" : headerKey(event.getItemStack(), id);
        List<Component> tooltip = event.getToolTip();
        int header = -1;
        for (int i = 1; i < tooltip.size(); i++) {
            if (tooltip.get(i).getContents() instanceof TranslatableContents translatable
                    && translatable.getKey().equals(key)) {
                header = i;
                break;
            }
        }
        if (header < 0) {
            // el item no trae ese bloque: se crea uno (con linea en blanco arriba, como el de vanilla) al final
            tooltip.add(Component.empty());
            tooltip.add(glove ? Component.translatable("pa.msg.e77925344c").withStyle(ChatFormatting.GRAY)
                    : Component.translatable(key).withStyle(ChatFormatting.GRAY));
            tooltip.addAll(damage);
            tooltip.addAll(lines);
            return;
        }
        // los daños elementales y el total van justo despues del daño normal (si el item no lo muestra, al principio del bloque)
        int damageAt = header + 1;
        for (int i = header + 1; i < tooltip.size() && !tooltip.get(i).getString().isEmpty(); i++) {
            if (isAttackDamageLine(tooltip.get(i))) {
                damageAt = i + 1;
                break;
            }
        }
        tooltip.addAll(damageAt, damage);
        header += 0;
        int end = header + 1 + damage.size();
        while (end < tooltip.size() && !tooltip.get(end).getString().isEmpty()
                && (tooltip.get(end).getString().startsWith(" ") || tooltip.get(end).getString().startsWith("+")
                || tooltip.get(end).getString().startsWith("-") || tooltip.get(end).getString().startsWith("\u00a7"))) {
            end++;
        }
        tooltip.addAll(end, lines);
    }
}
