// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.item;

import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.social.Stands;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** El detector de alarmas: apuntando a un cofre privado o a un soporte de armadura dice si al tocarlo va a sonar la alarma. */
public class AlarmDetectorItem extends Item {
    private static final double REACH = 8.0;
    private static final int PAUSE = 20;
    private static final Vector3f RED = new Vector3f(1.0F, 0.12F, 0.08F), GREEN = new Vector3f(0.15F, 1.0F, 0.35F);

    public AlarmDetectorItem() {
        super(new Item.Properties().durability(64).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer thief) {
            scan(thief, (ServerLevel) level, stack, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Antes que el bloque: con el detector en la mano un cofre se revisa, no se abre. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getPlayer() == null || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof Container)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer thief && !thief.getCooldowns().isOnCooldown(this)) {
            scan(thief, thief.serverLevel(), stack, context.getHand());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private static void scan(ServerPlayer player, ServerLevel level, ItemStack stack, InteractionHand hand) {
        Vec3 eye = player.getEyePosition(), far = eye.add(player.getLookAngle().scale(REACH));
        BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        EntityHitResult stand = ProjectileUtil.getEntityHitResult(level, player, eye, wall.getLocation(), player.getBoundingBox().inflate(REACH), what -> what instanceof ArmorStand);
        Boolean alarm = null;
        if (stand != null && stand.getEntity() instanceof ArmorStand kept && Stands.isLocked(kept)) {
            alarm = Stands.isAlarmed(kept);
        } else if (level.getBlockEntity(wall.getBlockPos()) instanceof PrivateChestBlockEntity chest) {
            alarm = chest.isSecret();
        }
        player.getCooldowns().addCooldown(stack.getItem(), PAUSE);
        if (alarm == null) {
            player.displayClientMessage(Component.translatable("pa.detector.nada").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        player.displayClientMessage(Component.translatable(alarm ? "pa.detector.alarma" : "pa.detector.limpio").withStyle(alarm ? ChatFormatting.RED : ChatFormatting.GREEN), true);
        Vec3 at = stand != null ? stand.getEntity().getBoundingBox().getCenter() : wall.getBlockPos().getCenter();
        level.sendParticles(player, new DustParticleOptions(alarm ? RED : GREEN, 1.0F), false, at.x, at.y, at.z, 16, 0.4, 0.5, 0.4, 0.0);
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.25F, alarm ? 0.6F : 1.8F);
        stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.tcorigenes.alarm_detector.desc").withStyle(ChatFormatting.GRAY));
    }
}
