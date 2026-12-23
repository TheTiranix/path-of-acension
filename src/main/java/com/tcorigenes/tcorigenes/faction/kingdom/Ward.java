// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El hechizo que ata a las ciudades: de adentro no se teletransporta nadie. Lo consulta WardMixin en el jugador mismo, porque casi ningun mod avisa cuando
 * teletransporta. Pasan los comandos, los puntos de guardado, los mapas de administrador, las diligencias y los altares del Cielo y del Infierno.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Ward {
    /** Un salto mas corto que esto no es escaparse: bajarse de una montura tambien mueve al jugador asi. */
    private static final double SHORT = 5.0;
    private static final String[] ALLOWED = {"net.minecraft.commands.", "com.mojang.brigadier.", "com.tcorigenes.tcorigenes.checkpoint.", "com.tcorigenes.tcorigenes.heaven.",
            "com.tcorigenes.tcorigenes.hell.", "dev.ftb.mods.", "JourneyManager", "net.minecraft.server.players."};

    /** Hechizos y aparatos que cambian de dimension. Los portales de bloque quedan: el que llego por uno tiene que poder volver. */
    private static final String[] SPELLS = {"io.redspace.ironsspellbooks.", "com.hollingsworth.arsnouveau.", "mekanism."};

    private Ward() {
    }

    /** Los que si avisan (la perla de ender, Mekanism): cancelado aca no gastan ni lastiman. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && holds(player, event.getTargetX(), event.getTargetY(), event.getTargetZ(), false)) {
            event.setCanceled(true);
        }
    }

    public static boolean holdsDimension(ServerPlayer player) {
        return isCalledBy(SPELLS) && holds(player, 0.0, 0.0, 0.0, true);
    }

    public static boolean holds(ServerPlayer player, double x, double y, double z, boolean away) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive() || player.connection == null || !away && player.distanceToSqr(x, y, z) < SHORT * SHORT
                || !Repairs.isNear(player.serverLevel(), player.blockPosition(), 0)) {
            return false;
        }
        if (isCalledBy(ALLOWED)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("pa.hechizo.ata").withStyle(ChatFormatting.DARK_PURPLE), true);
        player.serverLevel().sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(0.5), player.getZ(), 30, 0.5, 0.8, 0.5, 0.05);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    private static boolean isCalledBy(String[] names) {
        return StackWalker.getInstance().walk(calls -> calls.anyMatch(call -> {
            for (String name : names) {
                if (call.getClassName().contains(name)) {
                    return true;
                }
            }
            return false;
        }));
    }
}
