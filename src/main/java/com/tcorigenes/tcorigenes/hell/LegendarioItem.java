// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Lo que suelta cada guardian del Infierno: abre el camino al siguiente, sirve en cualquier dimension y no se pierde al morir (ver SoulboundItems). */
public class LegendarioItem extends Item {
    private final int lines;

    /** @param lines cuantas lineas de explicacion tiene en los textos (item.tcorigenes.X.1, .2...) */
    public LegendarioItem(int lines) {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.lines = lines;
    }

    /** A quien apunta el jugador, sin atravesar paredes. pad: cuanto se perdona la punteria. */
    @Nullable
    static LivingEntity aimed(Player player, double reach, double pad) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(reach));
        HitResult wall = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        LivingEntity best = null;
        double near = Double.MAX_VALUE;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand))) {
            AABB body = entity.getBoundingBox().inflate(pad);
            double distance = body.contains(from) ? 0.0 : body.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (distance < near) {
                near = distance;
                best = entity;
            }
        }
        return best;
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tcorigenes.legendary").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        for (int i = 1; i <= lines; i++) {
            tooltip.add(Component.translatable(getDescriptionId() + "." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
