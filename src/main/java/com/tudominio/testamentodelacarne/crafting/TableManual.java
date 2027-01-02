// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.items.ItemHandlerHelper;

/** El librito que viene con las mesas de nivel 3 y 4 al fabricarlas: que estructura piden, con la lista de materiales y el plano de cada capa (TableRig). */
@EventBusSubscriber(modid = "testamentodelacarne")
public final class TableManual {
    private TableManual() {
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        TableRig rig = event.getCrafting().is(ModCrafting.TIER3_TABLE_ITEM.get()) ? TableRig.TIER3 : event.getCrafting().is(ModCrafting.TIER4_TABLE_ITEM.get()) ? TableRig.TIER4 : null;
        if (rig != null) {
            ItemHandlerHelper.giveItemToPlayer(event.getEntity(), of(rig));
            event.getEntity().sendSystemMessage(Component.translatable("pa.rig.given", name(rig).withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.YELLOW));
        }
    }

    private static MutableComponent name(TableRig rig) {
        return Component.translatable("pa.rig.book." + rig.id);
    }

    public static ItemStack of(TableRig rig) {
        ListTag pages = new ListTag();
        add(pages, name(rig).withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_PURPLE).append("\n\n").append(Component.translatable("pa.rig.intro." + rig.id).withStyle(style -> style.withBold(false).withColor(ChatFormatting.BLACK))));
        MutableComponent list = Component.translatable("pa.rig.materials").withStyle(ChatFormatting.DARK_PURPLE).append("\n");
        rig.materials().forEach((part, count) -> list.append("\n").append(Component.literal("■ ").withStyle(style -> style.withColor(part.color())))
                .append(Component.literal(count + " ").append(part.block().getName()).withStyle(ChatFormatting.BLACK)));
        add(pages, list);
        for (int i = 0; i < rig.layers.length; i++) {
            MutableComponent plan = Component.translatable(i == 0 ? "pa.rig.floor" : "pa.rig.layer", i + 1).withStyle(ChatFormatting.DARK_PURPLE).append("\n");
            for (String row : rig.layers[i]) {
                plan.append("\n");
                for (char letter : row.toCharArray()) {
                    TableRig.Part part = TableRig.part(letter);
                    plan.append(Component.literal("■").withStyle(style -> style.withColor(part != null ? part.color() : letter == 'T' ? 0xE0B020 : 0xE4D8C0)));
                }
            }
            add(pages, plan);
        }
        add(pages, Component.translatable("pa.rig.tips"));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.put("pages", pages);
        tag.putString("title", rig.id);
        tag.putString("author", "?");
        tag.putBoolean("resolved", true);
        book.setHoverName(name(rig).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD)));
        return book;
    }

    private static void add(ListTag pages, Component page) {
        pages.add(StringTag.valueOf(Component.Serializer.toJson(page)));
    }
}
