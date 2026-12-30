// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import net.minecraft.nbt.CompoundTag;
import com.tcorigenes.tcorigenes.client.gui.TomeScreen;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/** Un libro que enseña recetas a quien lo lee hasta la ultima hoja. No se gasta: se puede prestar. Cada tomo son cinco (Tomes.VOLUMES): el numero va en los datos del objeto. */
public final class TomeItem extends Item {
    private static final String VOLUME = "tomo";
    private final String id;

    public TomeItem(String id) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
        this.id = id;
    }

    /** Que libro del tomo es, de 1 a 5; 0 en los de antes, que lo traen todo. */
    public static int volume(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, Math.min(Tomes.VOLUMES, stack.getTag().getInt(VOLUME))) : 0;
    }

    public static CompoundTag volumeTag(int volume) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(VOLUME, volume);
        return tag;
    }

    public ItemStack stack(int volume) {
        ItemStack stack = new ItemStack(this);
        stack.setTag(volumeTag(volume));
        return stack;
    }

    /** El nombre con que se guarda que lo leyo (Knowledge). */
    public String id(ItemStack stack) {
        return Tomes.name(id, volume(stack));
    }

    @Override
    public Component getName(ItemStack stack) {
        int volume = volume(stack);
        return volume == 0 ? super.getName(stack) : Component.translatable("pa.saber.libro", super.getName(stack), volume, Tomes.VOLUMES);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TomeScreen.open(id, volume(stack), hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("pa.tomo." + id + ".autor").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("pa.saber.enseña", Tomes.taughtBy(id(stack)).size()).withStyle(ChatFormatting.GOLD));
    }
}
