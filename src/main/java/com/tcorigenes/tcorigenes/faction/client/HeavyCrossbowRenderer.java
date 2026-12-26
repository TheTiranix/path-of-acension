// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlock;
import com.tcorigenes.tcorigenes.faction.siege.HeavyCrossbowBlockEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.HeavyCrossbowPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La base es el modelo del bloque; aca se dibuja la parte que gira, cargada o sin cargar (Blockbench: tools/block_models/heavy_crossbow.bbmodel). */
public class HeavyCrossbowRenderer implements BlockEntityRenderer<HeavyCrossbowBlockEntity> {
    public HeavyCrossbowRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation model(HeavyCrossbowBlock.Tier tier, boolean ready) {
        return new ResourceLocation("tcorigenes", "block/heavy_crossbow/" + tier.id() + (ready ? "_loaded" : "_empty"));
    }

    @Override
    public void render(HeavyCrossbowBlockEntity crossbow, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(crossbow.getBlockState().getBlock() instanceof HeavyCrossbowBlock block)) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        BakedModel top = game.getModelManager().getModel(model(block.tier, crossbow.isReady()));
        pose.pushPose();
        pose.translate(0.5, HeavyCrossbowBlockEntity.PIVOT, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - crossbow.yaw(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(-crossbow.pitch(partial)));
        pose.translate(-0.5, -HeavyCrossbowBlockEntity.PIVOT, -0.5);
        game.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), crossbow.getBlockState(), top, 1.0F, 1.0F, 1.0F, light, overlay);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Models {
        private Models() {
        }

        @SubscribeEvent
        public static void register(ModelEvent.RegisterAdditional event) {
            for (HeavyCrossbowBlock.Tier tier : HeavyCrossbowBlock.Tier.values()) {
                event.register(model(tier, true));
                event.register(model(tier, false));
            }
        }
    }

    /** Con una agarrada, los clics son para ella. */
    @EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
    public static final class Trigger {
        private static HeavyCrossbowBlockEntity held;
        private static int wait;

        private Trigger() {
        }

        /**
         * El click de ataque se lo saca al teclado antes que nadie: Better Combat pega con el arma de la mano sin avisar (no pasa por InteractionKeyMappingTriggered).
         * Con una ballesta de mano tampoco se pega, pero si se pueden romper bloques.
         */
        @SubscribeEvent
        public static void beforeKeys(TickEvent.ClientTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.START || mc.player == null || mc.screen != null || held == null && (!(mc.player.getMainHandItem().getItem() instanceof CrossbowItem)
                    || mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK)) {
                return;
            }
            boolean clicked = false;
            while (mc.options.keyAttack.consumeClick()) {
                clicked = true;
            }
            if (held != null) {
                mc.options.keyAttack.setDown(false);
                if (clicked) {
                    shoot();
                }
            }
        }

        private static void shoot() {
            if (wait <= 0 && held.isReady()) {
                wait = 5;
                Networking.sendToServer(new HeavyCrossbowPacket(held.getBlockPos()));
            }
        }

        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent event) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (event.phase != TickEvent.Phase.END || player == null) {
                return;
            }
            wait--;
            if (held != null && (held.isRemoved() || held.userId() != player.getId())) {
                held = null;
            }
            if (held == null && player.tickCount % 2 == 0) {
                for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-3, -2, -3), player.blockPosition().offset(3, 2, 3))) {
                    if (player.level().getBlockState(pos).getBlock() instanceof HeavyCrossbowBlock && player.level().getBlockEntity(pos) instanceof HeavyCrossbowBlockEntity near
                            && near.userId() == player.getId()) {
                        held = near;
                        wait = 5;
                        break;
                    }
                }
            }
        }

        /** El que la tiene agarrada queda clavado atras de ella; agachandose la suelta. */
        @SubscribeEvent
        public static void onMove(MovementInputUpdateEvent event) {
            if (held != null) {
                Input input = event.getInput();
                input.forwardImpulse = 0.0F;
                input.leftImpulse = 0.0F;
                input.up = false;
                input.down = false;
                input.left = false;
                input.right = false;
                input.jumping = false;
            }
        }

        @SubscribeEvent
        public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
            if (held == null || !event.isAttack() && !event.isUseItem()) {
                return;
            }
            event.setCanceled(true);
            event.setSwingHand(false);
            shoot();
        }
    }
}
