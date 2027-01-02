// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La durabilidad del mod, en lugar de la de Minecraft: se ve siempre, tambien con el objeto nuevo. La barra la llama DurabilityBarMixin. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class DurabilityView {
    private static final int FRAME = 0xFF1A0608, EMPTY = 0xFF3A1216;
    /** De roto a nuevo: rojo, naranja, amarillo y verde. */
    private static final int[] SHADES = {0xC8161C, 0xEC7A1C, 0xEBD424, 0x48C83C};

    private DurabilityView() {
    }

    private static float left(ItemStack stack) {
        return Mth.clamp(1.0F - (float) stack.getDamageValue() / stack.getMaxDamage(), 0.0F, 1.0F);
    }

    private static int shade(float left) {
        float at = left * (SHADES.length - 1);
        int from = Math.min((int) at, SHADES.length - 2);
        int a = SHADES[from], b = SHADES[from + 1], color = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            color = color << 8 | (int) Mth.lerp(at - from, a >> shift & 0xFF, b >> shift & 0xFF);
        }
        return color;
    }

    public static void bar(GuiGraphics graphics, ItemStack stack, int x, int y) {
        float left = left(stack);
        int wide = Math.max(left > 0.0F ? 1 : 0, Math.round(12 * left));
        graphics.fill(RenderType.guiOverlay(), x + 1, y + 13, x + 15, y + 16, FRAME);
        graphics.fill(RenderType.guiOverlay(), x + 2, y + 14, x + 14, y + 15, EMPTY);
        graphics.fill(RenderType.guiOverlay(), x + 2, y + 14, x + 2 + wide, y + 15, shade(left));
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.isDamageableItem()) {
            return;
        }
        event.getToolTip().removeIf(line -> line.getContents() instanceof TranslatableContents text && (text.getKey().equals("item.durability") || text.getKey().equals("tooltip.mekanismtools.hp")));
        event.getToolTip().add(Component.translatable("pa.stat.durability", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage())
                .withStyle(Style.EMPTY.withColor(shade(left(stack)) & 0xFFFFFF)));
    }
}
