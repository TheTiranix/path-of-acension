// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.compat.SanityCompat;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.MadnessPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * La cordura en cero: el cuerpo deja de obedecer. Tiembla, da golpes y pasos solo (client.Mad), no puede comer ni tomar; a los cinco minutos se golpea y a los diez no
 * aguanta mas. Se corta apenas recupera algo de cordura. La forma verdadera de un dios la deja en cero con solo estar cerca.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Madness {
    private static final String KEY = "pa_locura";
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "madness"));
    private static final float GONE = 0.005F, BACK = 0.03F;
    private static final int STRIKES = 20 * 60 * 5, ENDS = 20 * 60 * 10, RAISED = 34;
    private static final double DREAD = 96.0;
    private static final float BLOW = 0.06F;

    /** La etapa que ya sabe cada cliente, y el hambre y la sed con las que entro: sin comer no suben. */
    private static final Map<UUID, Integer> STAGES = new HashMap<>();
    private static final Map<UUID, int[]> NEEDS = new HashMap<>();

    private Madness() {
    }

    /** 0: cuerdo; 1: no obedece; 2: se golpea; 3: los ultimos segundos. */
    public static int stage(Player player) {
        return STAGES.getOrDefault(player.getUUID(), 0);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        boolean immune = player.isCreative() || player.isSpectator();
        if (!immune && player.tickCount % 10 == 0 && GodBossEntity.isTrueFormNear(player, DREAD)) {
            SanityCompat.add(player, -2.0F);
        }
        int lost = player.getPersistentData().getInt(KEY);
        float sanity = immune ? 1.0F : SanityCompat.get(player);
        if (sanity < 0.0F || sanity > (lost > 0 ? BACK : GONE)) {
            if (lost > 0 || stage(player) > 0) {
                player.getPersistentData().remove(KEY);
                NEEDS.remove(player.getUUID());
                tell(player, 0);
            }
            return;
        }
        player.getPersistentData().putInt(KEY, ++lost);
        fast(player);
        int stage = lost >= ENDS ? 3 : lost >= STRIKES ? 2 : 1;
        if (stage != stage(player)) {
            tell(player, stage);
            player.displayClientMessage(Component.translatable("pa.locura." + stage).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
            player.playNotifySound(SoundEvents.WARDEN_NEARBY_CLOSEST, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        if (stage == 2 && player.getRandom().nextInt(150) == 0) {
            player.swing(InteractionHand.MAIN_HAND, true);
            player.hurt(source(player), player.getMaxHealth() * BLOW);
        } else if (stage == 3) {
            end(player, lost - ENDS);
        }
    }

    private static DamageSource source(ServerPlayer player) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE));
    }

    private static void end(ServerPlayer player, int time) {
        if (time == 0) {
            drawBest(player);
        } else if (time >= RAISED) {
            player.swing(InteractionHand.MAIN_HAND, true);
            DamageSource source = source(player);
            player.invulnerableTime = 0;
            player.hurt(source, Float.MAX_VALUE);
            if (player.isAlive()) { // algo lo freno
                player.setHealth(0.0F);
                player.die(source);
            }
        }
    }

    /** Saca el arma que mas pega de todas las que lleva. */
    private static void drawBest(ServerPlayer player) {
        Inventory bag = player.getInventory();
        int best = bag.selected;
        for (int slot = 0; slot < bag.items.size(); slot++) {
            best = attack(bag.items.get(slot)) > attack(bag.items.get(best)) ? slot : best;
        }
        if (Inventory.isHotbarSlot(best)) {
            bag.selected = best;
            player.connection.send(new ClientboundSetCarriedItemPacket(best));
        } else {
            ItemStack held = bag.items.get(bag.selected);
            bag.items.set(bag.selected, bag.items.get(best));
            bag.items.set(best, held);
        }
    }

    private static double attack(ItemStack stack) {
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).stream()
                .filter(modifier -> modifier.getOperation() == AttributeModifier.Operation.ADDITION).mapToDouble(AttributeModifier::getAmount).sum();
    }

    /** No le entra nada: si el hambre o la sed suben por algun otro lado, vuelven a donde estaban. */
    private static void fast(ServerPlayer player) {
        int[] needs = NEEDS.computeIfAbsent(player.getUUID(), id -> new int[] {20, 20});
        needs[0] = Math.min(needs[0], player.getFoodData().getFoodLevel());
        player.getFoodData().setFoodLevel(needs[0]);
        needs[1] = TanCompat.capThirst(player, needs[1]);
    }

    private static void tell(ServerPlayer player, int stage) {
        if (stage == 0) {
            STAGES.remove(player.getUUID());
        } else {
            STAGES.put(player.getUUID(), stage);
        }
        Networking.sendToTrackingAndSelf(player, new MadnessPacket(player.getId(), stage));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(LivingEntityUseItemEvent.Start event) {
        UseAnim use = event.getItem().getUseAnimation();
        if (event.getEntity() instanceof ServerPlayer player && stage(player) > 0 && (use == UseAnim.EAT || use == UseAnim.DRINK)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("pa.locura.boca").withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player seen && stage(seen) > 0 && event.getEntity() instanceof ServerPlayer watcher) {
            Networking.sendToPlayer(watcher, new MadnessPacket(seen.getId(), stage(seen)));
        }
    }

    /** El que vuelve de eso no puede arrancar otra vez en cero. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            float sanity = SanityCompat.get(player);
            if (sanity >= 0.0F && sanity <= BACK) {
                SanityCompat.add(player, 0.6F);
            }
            NEEDS.remove(player.getUUID());
            tell(player, 0);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STAGES.remove(event.getEntity().getUUID());
        NEEDS.remove(event.getEntity().getUUID());
    }
}
