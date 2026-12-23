// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** El modelo y la tapa que se abre son los del cofre comun; cambia la textura (tools/gen_private_chest.py). */
public class PrivateChestRenderer extends ChestRenderer<PrivateChestBlockEntity> {
    private static final Material SECRET = new Material(Sheets.CHEST_SHEET, new ResourceLocation("tcorigenes", "entity/chest/secret_chest"));
    private static final Material TEXTURE = new Material(Sheets.CHEST_SHEET, new ResourceLocation("tcorigenes", "entity/chest/private_chest"));

    /** En la mano y en el inventario se dibuja el mismo cofre. */
    public static final IClientItemExtensions ITEM = new IClientItemExtensions() {
        private BlockEntityWithoutLevelRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) {
                Minecraft game = Minecraft.getInstance();
                renderer = new BlockEntityWithoutLevelRenderer(game.getBlockEntityRenderDispatcher(), game.getEntityModels()) {
                    private final PrivateChestBlockEntity chest = new PrivateChestBlockEntity(BlockPos.ZERO, ModBlocks.PRIVATE_CHEST.get().defaultBlockState());

                    @Override
                    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                        game.getBlockEntityRenderDispatcher().renderItem(chest, pose, buffers, light, overlay);
                    }
                };
            }
            return renderer;
        }
    };

    public PrivateChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Material getMaterial(PrivateChestBlockEntity chest, ChestType type) {
        return chest.isSecret() ? SECRET : TEXTURE;
    }
}
