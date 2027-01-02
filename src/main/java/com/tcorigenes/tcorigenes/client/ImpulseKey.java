// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.networking.packet.SwingPacket;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import com.tcorigenes.tcorigenes.networking.packet.ElectrifyPacket;
import com.tcorigenes.tcorigenes.core.AutomataBattery;
import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.tcorigenes.tcorigenes.core.ImpulsedStrike;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.ImpulsedStrikePacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La tecla del golpe impulsado: lo marca (ver core.ImpulsedStrike), aprieta el ataque por el jugador y lo tira hacia adelante. Mantenida, repite. Mientras dura, la inercia no lo deja doblar. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ImpulseKey {
    private static final double GROUND = 0.62, AIR = 0.38, HOP = 0.10;
    /** Cuanto puede doblar por tick la marcha (grados), y cuantos ticks mas pesa la inercia despues del golpe. */
    private static final double TURN = 2.5;
    private static final int CARRY = 8;
    /** Para donde venia yendo, y cuanto le queda de inercia. */
    private static Vec3 heading;
    private static int carry;
    private static final int WATER_PAUSE = 20;
    /** Hasta que tick del jugador la F no vuelve a tocar el agua. */
    private static int waterPause;
    private static boolean wasHitting;
    private static float lastCharge;

    private ImpulseKey() {
    }

    /** Al principio del tick: el ataque se resuelve en este mismo. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.phase == TickEvent.Phase.START && player != null) {
            // cada golpe, tambien los que salen con el boton mantenido: cuando sale, la carga del arma vuelve a cero
            boolean hitting = mc.screen == null && mc.options.keyAttack.isDown();
            float charge = player.getAttackStrengthScale(0.0F);
            if (hitting && (!wasHitting || charge < lastCharge - 0.2F)) {
                Networking.sendToServer(new SwingPacket(charge < lastCharge - 0.2F || lastCharge >= 1.0F));
            }
            wasHitting = hitting;
            lastCharge = charge;
        }
        if (event.phase != TickEvent.Phase.START || player == null || !AbilityKeyBindings.IMPULSED_STRIKE.isDown() || mc.screen != null || player.isSpectator() || player.isUsingItem()
                || player.isPassenger() || player.getAttackStrengthScale(0.0F) < 1.0F || ImpulsedStrike.isStriking(player) || !ImpulsedStrike.isReady(player)) {
            return;
        }
        BlockPos water = electrifiable(player);
        if (water != null) {
            if (waterPause <= player.tickCount || waterPause > player.tickCount + WATER_PAUSE) {
                waterPause = player.tickCount + WATER_PAUSE;
                player.swing(InteractionHand.MAIN_HAND);
                Networking.sendToServer(new ElectrifyPacket(water));
            }
            return;
        }
        ImpulsedStrike.start(player);
        Effort.impulse();
        Networking.sendToServer(new ImpulsedStrikePacket());
        Networking.sendToServer(new SwingPacket(true));
        KeyMapping.click(mc.options.keyAttack.getKey());
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(player.onGround() ? GROUND : AIR);
        player.push(ahead.x, player.onGround() ? HOP : 0.0, ahead.z);
        heading = ahead.normalize();
    }

    /** El agua que esta mirando de cerca un Autómata, o null. La misma tecla la electroniza o se la hace tomar (core.AutomataBattery). */
    private static BlockPos electrifiable(LocalPlayer player) {
        if (!AutomataBattery.isAutomata(player) || player.isUnderWater()) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(4.5)), ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        return hit.getType() == HitResult.Type.BLOCK && player.level().getFluidState(hit.getBlockPos()).isSourceOfType(Fluids.WATER) ? hit.getBlockPos() : null;
    }

    /** Despues de moverse: la velocidad no puede torcer mas que un poco por tick, aunque gire la vista o apriete para el costado. */
    @SubscribeEvent
    public static void onMoved(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof LocalPlayer player) || heading == null) {
            return;
        }
        carry = ImpulsedStrike.isStriking(player) ? CARRY : carry - 1;
        Vec3 speed = player.getDeltaMovement();
        double pace = speed.horizontalDistance();
        if (carry <= 0 || pace < 0.03) {
            heading = null;
            return;
        }
        double angle = Math.atan2(speed.z, speed.x), was = Math.atan2(heading.z, heading.x);
        double turn = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(angle - was))), most = Math.toRadians(TURN);
        double now = was + Mth.clamp(turn, -most, most);
        heading = new Vec3(Math.cos(now), 0.0, Math.sin(now));
        if (Math.abs(turn) > most) {
            player.setDeltaMovement(heading.x * pace, speed.y, heading.z * pace);
        }
    }
}
