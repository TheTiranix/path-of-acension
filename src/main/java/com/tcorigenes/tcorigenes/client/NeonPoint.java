// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.NeonPointPacket;
import com.tcorigenes.tcorigenes.networking.packet.NeonStrikePacket;
import com.tcorigenes.tcorigenes.realm.NeonBlock;
import com.tcorigenes.tcorigenes.realm.NeonMining;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** El punto encendido del neon que se esta minando, y los golpes: uno por clic, aunque se deje apretado. Ver realm.NeonMining. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class NeonPoint {
    private static final int SIDES = 20;
    private static NeonPointPacket now = NeonPointPacket.NONE;
    private static long since;
    private static boolean armed = true;

    private NeonPoint() {
    }

    public static void set(NeonPointPacket packet) {
        now = packet;
        since = Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.END) {
            armed |= !mc.options.keyAttack.isDown();
            if (mc.level == null) {
                now = NeonPointPacket.NONE;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (!NeonMining.applies(mc.player, state)) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(armed);
        if (!armed) {
            return;
        }
        armed = false;
        if (NeonMining.hasPick(mc.player, state)) {
            Networking.sendToServer(new NeonStrikePacket(hit.getBlockPos(), hit.getLocation()));
        } else {
            mc.gui.setOverlayMessage(Component.translatable("pa.neon.pico"), false);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || now.done() < 0 || mc.level == null
                || !(mc.level.getBlockState(now.pos()).getBlock() instanceof NeonBlock neon)) {
            return;
        }
        float time = mc.level.getGameTime() - since + event.getPartialTick(), grow = Mth.clamp(time / 4.0F, 0.0F, 1.0F), beat = 0.5F + 0.5F * Mth.sin(time * 0.55F);
        Vec3 camera = event.getCamera().getPosition(), out = Vec3.atLowerCornerOf(now.face().getNormal()), at = now.point().add(out.scale(0.006)).subtract(camera);
        Vec3 right = now.face().getAxis() == Direction.Axis.Y ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0), up = out.cross(right);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        Vector3f color = neon.color();
        disc(light, matrix, at, right, up, 0.0F, 0.11F * grow, color, 1.0F, 0.9F);
        disc(light, matrix, at, right, up, 0.0F, 0.055F * grow, new Vector3f(1.0F, 1.0F, 1.0F), 1.0F, 0.6F);
        float ring = 0.13F + 0.07F * beat + 0.25F * (1.0F - grow);
        disc(light, matrix, at, right, up, ring, ring + 0.022F, color, 0.9F, 0.9F);
        buffers.endBatch(RenderType.lightning());
    }

    /** Un disco, o un aro si from no es cero, visto de los dos lados. */
    private static void disc(VertexConsumer light, Matrix4f matrix, Vec3 at, Vec3 right, Vec3 up, float from, float to, Vector3f color, float inner, float outer) {
        for (int i = 0; i < SIDES; i++) {
            float a = i * Mth.TWO_PI / SIDES, b = (i + 1) * Mth.TWO_PI / SIDES;
            Vec3 in1 = spot(at, right, up, a, from), in2 = spot(at, right, up, b, from), out1 = spot(at, right, up, a, to), out2 = spot(at, right, up, b, to);
            for (Vec3[] quad : new Vec3[][] {{in1, out1, out2, in2}, {in2, out2, out1, in1}}) {
                for (Vec3 corner : quad) {
                    float alpha = corner == in1 || corner == in2 ? inner : outer;
                    light.vertex(matrix, (float) corner.x, (float) corner.y, (float) corner.z).color(color.x, color.y, color.z, alpha).endVertex();
                }
            }
        }
    }

    private static Vec3 spot(Vec3 at, Vec3 right, Vec3 up, float angle, float far) {
        return at.add(right.scale(Mth.cos(angle) * far)).add(up.scale(Mth.sin(angle) * far));
    }
}
