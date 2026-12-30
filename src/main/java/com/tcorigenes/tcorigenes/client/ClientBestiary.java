// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.knowledge.Bestiary;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Los mobs que este jugador ya conoce, como lo cuenta el servidor, y como se nombra a los otros. */
@Mod.EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ClientBestiary {
    private static final Set<EntityType<?>> KNOWN = new HashSet<>();
    /** Desde cuanta vida pasa a cada color; del tercero en adelante lleva calaveras. */
    private static final float[] DANGER = {40.0F, 100.0F, 300.0F, 1000.0F};
    private static final ChatFormatting[] COLORS = {ChatFormatting.GRAY, ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.RED, ChatFormatting.DARK_RED};

    private ClientBestiary() {
    }

    public static void receive(boolean reset, List<EntityType<?>> known) {
        if (reset) {
            KNOWN.clear();
        }
        KNOWN.addAll(known);
    }

    /** Si no se puede decir nada de el. En creativo se sabe todo, y de lo que es suyo tambien. */
    public static boolean hides(LivingEntity mob) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !player.isCreative() && !player.isSpectator() && Bestiary.isStrange(mob) && !KNOWN.contains(mob.getType())
                && !(mob instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()));
    }

    /** El signo de pregunta, mas grave cuanto mas aguanta. */
    public static Component mystery(LivingEntity mob) {
        int danger = 0;
        while (danger < DANGER.length && mob.getMaxHealth() >= DANGER[danger]) {
            danger++;
        }
        String skulls = "\u2620".repeat(Math.max(0, danger - 1));
        return Component.literal(skulls.isEmpty() ? "?" : skulls + " ? " + skulls).withStyle(COLORS[danger]);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        KNOWN.clear();
    }
}
