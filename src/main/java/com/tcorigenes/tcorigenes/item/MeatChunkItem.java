// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import com.tcorigenes.tcorigenes.core.MeatChunks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Un trozo entero de carne de un animal: cual, va anotado. Se cuelga de un gancho de carnicero (block.HookedMeatBlock). */
public class MeatChunkItem extends Item {
    private static final String MOB = "Mob";

    public MeatChunkItem() {
        super(new Item.Properties());
    }

    public static ItemStack of(EntityType<?> type, int count) {
        ItemStack stack = new ItemStack(ModItems.MEAT_CHUNK.get(), count);
        stack.getOrCreateTag().putString(MOB, EntityType.getKey(type).toString());
        return stack;
    }

    /** El animal del que salio, o una vaca si no dice o ya no existe. */
    public static EntityType<?> mob(ItemStack stack) {
        EntityType<?> type = known(stack);
        return type == null ? EntityType.COW : type;
    }

    @Nullable
    private static EntityType<?> known(ItemStack stack) {
        ResourceLocation id = stack.hasTag() ? ResourceLocation.tryParse(stack.getTag().getString(MOB)) : null;
        return id != null && ForgeRegistries.ENTITY_TYPES.containsKey(id) ? ForgeRegistries.ENTITY_TYPES.getValue(id) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = known(stack);
        return type == null ? super.getName(stack) : Component.translatable(getDescriptionId() + ".of", type.getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".size" + MeatChunks.size(mob(stack))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
