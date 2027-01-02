// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.tcorigenes.tcorigenes.knowledge.Ingredients;
import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.StudyPacket;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Analizar: con el inventario abierto, mantener la tecla sobre un objeto que no se sabe hacer. Al terminar se ve con que esta hecho. */
@Mod.EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class AnalyzeKey {
    private static final int SHOWN = 20 * 20;
    private static Item item;
    private static int slot, progress, wait;
    private static Item last;
    private static List<Component> parts = List.of();
    private static long until;
    private static Item asked;
    private static long askedAt;
    private static boolean able;
    /** Mientras JEI anota descripciones para su buscador (LateTooltips). */
    public static boolean quiet;

    private AnalyzeKey() {
    }

    static void learned(List<Item> fresh) {
        Minecraft mc = Minecraft.getInstance();
        if (item != null && fresh.contains(item) && mc.level != null) {
            last = item;
            parts = Ingredients.of(mc.level, item);
            until = mc.level.getGameTime() + SHOWN;
            item = null;
            progress = 0;
        }
    }

    /** Se acuerda de la ultima respuesta: la descripcion la pide en cada cuadro. */
    private static boolean canStudy(Item wanted) {
        long now = Minecraft.getInstance().level.getGameTime();
        if (wanted != asked || now - askedAt > 20 || now < askedAt) {
            asked = wanted;
            askedAt = now;
            able = Knowledge.canStudy(Minecraft.getInstance().level, ClientKnowledge::hasSeen, wanted);
        }
        return able;
    }

    private static boolean held() {
        InputConstants.Key key = AbilityKeyBindings.ANALYZE.getKey();
        return key.getType() == InputConstants.Type.KEYSYM && key.getValue() > 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Slot under = mc.player != null && mc.screen instanceof AbstractContainerScreen<?> screen && !(screen.getFocused() instanceof EditBox) && held() ? screen.getSlotUnderMouse() : null;
        if (under == null || !under.hasItem() || ClientKnowledge.knows(under.getItem().getItem()) || under.index >= mc.player.containerMenu.slots.size() || !canStudy(under.getItem().getItem())) {
            item = null;
            progress = 0;
            return;
        }
        if (under.getItem().getItem() != item || under.index != slot) {
            item = under.getItem().getItem();
            slot = under.index;
            progress = 0;
            wait = 0;
            Networking.sendToServer(new StudyPacket(slot, false));
        }
        if (progress < Knowledge.STUDY) {
            if (++progress % 8 == 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F + progress * 0.012F, 0.6F));
            }
        } else if (wait-- <= 0) { // el servidor contesta con lo aprendido; si se perdio, se pide de nuevo
            wait = 20;
            Networking.sendToServer(new StudyPacket(slot, true));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() == null || mc.level == null || quiet || mc.screen == null || mc.screen instanceof ReceivingLevelScreen) {
            return; // sin una pantalla abierta la pide JEI, que al entrar al mundo anota la descripcion de todo: mirar las recetas de cada objeto le sumaba diez segundos
        }
        Item shown = event.getItemStack().getItem();
        if (shown == last && mc.level.getGameTime() < until) {
            event.getToolTip().add(Component.translatable("pa.saber.hecho").withStyle(ChatFormatting.GOLD));
            event.getToolTip().addAll(parts);
        } else if (Tomes.teaching(shown) != null && !ClientKnowledge.knows(shown)) {
            KeyMapping key = AbilityKeyBindings.ANALYZE;
            if (shown == item) {
                int full = Math.min(20, progress * 20 / Knowledge.STUDY);
                event.getToolTip().add(Component.translatable("pa.saber.analizando").withStyle(ChatFormatting.AQUA).append(Component.literal(" " + "|".repeat(full)).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal("|".repeat(20 - full)).withStyle(ChatFormatting.DARK_GRAY)));
            } else if (!canStudy(shown)) {
                event.getToolTip().add(Component.translatable("pa.saber.a_la_mesa").withStyle(ChatFormatting.DARK_AQUA));
            } else {
                event.getToolTip().add(Component.translatable("pa.saber.analizar", key.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
    }
}
