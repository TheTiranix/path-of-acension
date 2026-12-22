// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.tcorigenes.tcorigenes.hell.ColmilloItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Trepar con el Colmillo de Cerbero: mas rapido que una escalera, y pasando los salientes. El movimiento del jugador lo decide su propio juego. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ClimbControl {
    private static final double CLIMB = 0.32;

    private ClimbControl() {
    }

    /** Viene pasando un saliente por abajo: cuando se termina hay que subir hasta el borde. */
    private static boolean passing;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof LocalPlayer player)) {
            return;
        }
        boolean clings = ColmilloItem.clings(player);
        Vec3 speed = player.getDeltaMovement();
        if (clings && player.input.up && !player.input.jumping && ColmilloItem.roof(player)) { // con el salto apretado, en cambio, se anda por el techo a gusto
            Vec3 out = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(-0.24);
            player.setDeltaMovement(out.x, 0.06, out.z);
            passing = true;
        } else if (passing) {
            passing = false;
            if (player.input.up) {
                player.setDeltaMovement(0.0, 0.5, 0.0);
            }
        } else if (clings && speed.y > 0.05 && speed.y < CLIMB) {
            player.setDeltaMovement(speed.x, CLIMB, speed.z);
        }
    }
}
