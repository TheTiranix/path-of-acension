// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import com.tcorigenes.tcorigenes.core.capability.event.EnderWarriorSize;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.faction.social.ArcaneNames;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.CompendiumPacket;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** El compendio de nombres arcanos: clic derecho anota los que se acaban de escuchar (ArcaneNames) y, si no hay ninguno nuevo, se abre a leer. Solo lo entiende un Siervo de la Luna. */
public class CompendiumItem extends Item {
    private static final String NAMES = "Nombres";

    public CompendiumItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    private static ListTag names(ItemStack stack) {
        return stack.getTag() == null ? new ListTag() : stack.getTag().getList(NAMES, Tag.TAG_COMPOUND);
    }

    public static boolean has(ItemStack stack, UUID who) {
        return stack.getItem() instanceof CompendiumItem && names(stack).stream().anyMatch(tag -> ((CompoundTag) tag).getUUID("Id").equals(who));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer reader) {
            if (EnderWarriorSize.raceOf(reader) != Race.SIERVO_DE_LA_LUNA) {
                reader.displayClientMessage(Component.translatable("pa.compendio.ajeno").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            write(reader, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void write(ServerPlayer player, ItemStack stack) {
        ListTag names = names(stack);
        int before = names.size();
        for (Tag tag : ArcaneNames.takeHeard(player)) {
            if (!has(stack, ((CompoundTag) tag).getUUID("Id"))) {
                names.add(tag);
                stack.getOrCreateTag().put(NAMES, names);
                player.sendSystemMessage(Component.translatable("pa.compendio.anotado", ((CompoundTag) tag).getString("Arcano"), ((CompoundTag) tag).getString("Nombre"))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        if (names.size() > before) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.9F, 0.7F);
            return;
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 0.8F);
        Networking.sendToPlayer(player, new CompendiumPacket(names));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("pa.compendio.cuantos", names(stack).size()).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(Component.translatable("pa.compendio.uso").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !names(stack).isEmpty();
    }
}
