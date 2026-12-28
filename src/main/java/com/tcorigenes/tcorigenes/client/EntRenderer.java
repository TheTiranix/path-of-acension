// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.ent.EntEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * El ent despierto, armado con los bloques del arbol que era: el tronco se arquea, la copa se sacude, del pie salen cuatro raices que caminan y de los costados dos brazos.
 * La cara se abre recien al final de la transformacion.
 */
public final class EntRenderer extends EntityRenderer<EntEntity> {
    private static final ResourceLocation FACE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/ent_face.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/ent_face_glow.png");

    /** Un bloque del arbol, desde el pie; faces: los lados que se ven. */
    private record Piece(int x, int y, int z, BlockState state, boolean log, List<Direction> faces) {
    }

    private record Tree(CompoundTag from, List<Piece> pieces, BlockState bark, int trunk, int bare) {
    }

    private final BlockRenderDispatcher blocks;
    private final Map<EntEntity, Tree> trees = new WeakHashMap<>();
    private final RandomSource random = RandomSource.create();

    public EntRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.9F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntEntity ent) {
        return FACE;
    }

    private Tree tree(EntEntity ent) {
        CompoundTag data = ent.tree();
        Tree known = trees.get(ent);
        if (known != null && known.from == data) {
            return known;
        }
        ListTag palette = data.getList("p", Tag.TAG_COMPOUND);
        int[] all = data.getIntArray("b");
        List<Piece> pieces = new ArrayList<>();
        Set<Long> taken = new HashSet<>();
        for (int i = 0; i < all.length; i += 4) {
            taken.add(key(all[i], all[i + 1], all[i + 2]));
        }
        BlockState bark = null;
        int trunk = 1;
        int bare = Integer.MAX_VALUE; // hasta donde el tronco esta sin hojas que lo tapen
        for (int i = 0; i < all.length; i += 4) {
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), palette.getCompound(all[i + 3]));
            boolean log = state.is(BlockTags.LOGS);
            if (log && bark == null) {
                bark = state;
            }
            if (log && all[i] == 0 && all[i + 2] == 0) {
                trunk = Math.max(trunk, all[i + 1] + 1);
            } else if (!log && Math.abs(all[i]) <= 1 && Math.abs(all[i + 2]) <= 1) {
                bare = Math.min(bare, all[i + 1]);
            }
            List<Direction> faces = new ArrayList<>();
            for (Direction side : Direction.values()) { // las caras que tocan otro bloque del arbol no se ven
                if (!taken.contains(key(all[i] + side.getStepX(), all[i + 1] + side.getStepY(), all[i + 2] + side.getStepZ()))) {
                    faces.add(side);
                }
            }
            if (!faces.isEmpty()) {
                pieces.add(new Piece(all[i], all[i + 1], all[i + 2], state, log, faces));
            }
        }
        Tree made = new Tree(data, pieces, bark, trunk, Math.min(bare, trunk));
        trees.put(ent, made);
        return made;
    }

    private static long key(int x, int y, int z) {
        return (x + 64L) << 40 | (y + 64L) << 20 | z + 64L;
    }

    /** De 0 a 1 entre esos dos ticks de la transformacion, suave. */
    private static float phase(float awake, float from, float to) {
        float t = Mth.clamp((awake - from) / (to - from), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void render(EntEntity ent, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        Tree tree = ent.isAsleep() ? null : tree(ent);
        if (tree == null || tree.bark == null) {
            return;
        }
        float awake = ent.awakeTicks() + partial, time = ent.tickCount + partial;
        float shake = phase(awake, 0, 6) * (1.0F - phase(awake, 30, 46)), rise = phase(awake, 14, 44), arms = phase(awake, 26, 52), face = phase(awake, 46, 54);
        float roar = phase(awake, 48, 53) * (1.0F - phase(awake, 60, EntEntity.WAKE));
        float walk = ent.walkAnimation.position(partial) * 0.55F, stride = Math.min(1.0F, ent.walkAnimation.speed(partial) * 1.6F) * rise;
        float swing = ent.swingTicks() < 0 ? -1.0F : (ent.swingTicks() + partial) / EntEntity.SWING;
        float lift = swing < 0 ? 0.0F : phase(swing, 0, 0.5F) * (1.0F - phase(swing, 0.52F, 0.62F)), slam = swing < 0 ? 0.0F : phase(swing, 0.52F, 0.62F) * (1.0F - phase(swing, 0.75F, 1.0F));
        float fall = ent.deathTime > 0 ? Mth.clamp((ent.deathTime + partial) / EntEntity.FALL, 0.0F, 1.0F) : 0.0F;
        int overlay = OverlayTexture.pack(0.0F, ent.hurtTime > 0 && ent.deathTime == 0);

        pose.pushPose();
        float turn = Mth.rotLerp(partial, ent.yBodyRotO, ent.yBodyRot) * rise; // el arbol estaba derecho: gira mientras se arranca
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        if (fall > 0.0F) { // cae para adelante, cada vez mas rapido, y rebota una vez
            float drop = fall * fall * fall, bounce = fall > 0.85F ? (float) Math.sin((fall - 0.85F) / 0.15F * Math.PI) * 5.0F : 0.0F;
            pose.mulPose(Axis.XP.rotationDegrees(88.0F * Math.min(1.0F, drop * 1.5F) - bounce));
        }
        pose.translate(Mth.sin(time * 2.9F) * 0.05F * shake, 0.0F, Mth.cos(time * 3.7F) * 0.05F * shake);
        roots(pose, buffer, tree, light, overlay, rise, walk, stride, ent);
        // el tronco y la copa: cada piso se inclina un poco mas que el de abajo
        float up = 0.75F * rise + Math.abs(Mth.sin(walk)) * 0.10F * stride;
        float nod = 1.5F * Mth.sin(time * 0.05F) * rise + 3.0F * stride + 9.0F * slam - 7.0F * lift - 10.0F * roar, side = 2.2F * Mth.sin(walk) * stride + 1.2F * Mth.sin(time * 0.037F) * rise + 3.0F * Mth.sin(time * 1.1F) * shake;
        for (Piece piece : tree.pieces) {
            float high = piece.y / (float) Math.max(1, tree.trunk), late = piece.log ? 0.0F : 1.0F;
            pose.pushPose();
            pose.translate(0.0F, up, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(nod * high));
            pose.mulPose(Axis.ZP.rotationDegrees(side * high));
            if (late > 0.0F) { // las hojas llegan tarde a cada movimiento
                float rustle = (0.03F + 0.05F * stride + 0.10F * (slam + roar) + 0.09F * shake) * (0.5F + 0.5F * rise + shake);
                pose.translate(Mth.sin(time * 0.31F + piece.x * 1.7F + piece.y) * rustle, Mth.sin(time * 0.27F + piece.z * 2.1F) * rustle, Mth.cos(time * 0.29F + piece.z * 1.3F + piece.y) * rustle);
            }
            pose.translate(piece.x - 0.5F, piece.y, piece.z - 0.5F);
            block(pose, buffer, piece, ent, light, overlay);
            pose.popPose();
        }
        // los brazos salen de lo alto del tronco y la cara va a la altura de los ojos de quien lo mira
        float shoulder = Math.min(tree.trunk - 1.2F, 2.9F);
        pose.translate(0.0F, up, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(nod * 0.55F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 0.55F));
        for (int hand = -1; hand <= 1; hand += 2) {
            float reach = hand > 0 ? lift : lift * 0.35F, down = hand > 0 ? slam : slam * 0.3F;
            arm(pose, buffer, tree.bark, light, overlay, arms, hand, shoulder, Mth.cos(walk * 1.0F + (hand > 0 ? 0.0F : Mth.PI)) * 24.0F * stride - 150.0F * reach - 62.0F * down - 35.0F * roar, 10.0F + 26.0F * roar + 3.0F * Mth.sin(time * 0.06F + hand), time);
        }
        if (face > 0.0F) {
            face(pose, buffer, light, overlay, face, roar, Math.min(shoulder, tree.bare + 0.05F), tree.bark, ent);
        }
        pose.popPose();
        super.render(ent, yaw, partial, pose, buffer, light);
    }

    private void block(PoseStack pose, MultiBufferSource buffer, Piece piece, EntEntity ent, int light, int overlay) {
        BakedModel model = blocks.getBlockModel(piece.state);
        int tint = Minecraft.getInstance().getBlockColors().getColor(piece.state, ent.level(), ent.blockPosition(), 0);
        float r = tint == -1 ? 1.0F : (tint >> 16 & 255) / 255.0F, g = tint == -1 ? 1.0F : (tint >> 8 & 255) / 255.0F, b = tint == -1 ? 1.0F : (tint & 255) / 255.0F;
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        for (Direction side : piece.faces) {
            quads(pose, out, model.getQuads(piece.state, side, seeded()), r, g, b, light, overlay);
        }
        quads(pose, out, model.getQuads(piece.state, null, seeded()), r, g, b, light, overlay);
    }

    private RandomSource seeded() {
        random.setSeed(42L);
        return random;
    }

    private static void quads(PoseStack pose, VertexConsumer out, List<BakedQuad> quads, float r, float g, float b, int light, int overlay) {
        for (BakedQuad quad : quads) {
            boolean tinted = quad.isTinted();
            out.putBulkData(pose.last(), quad, tinted ? r : 1.0F, tinted ? g : 1.0F, tinted ? b : 1.0F, light, overlay);
        }
    }

    /** Un pedazo de madera de ese grosor y ese largo, desde donde esta el lapiz para arriba. */
    private void beam(PoseStack pose, MultiBufferSource buffer, BlockState bark, float thick, float length, int light, int overlay) {
        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        BakedModel model = blocks.getBlockModel(bark);
        pose.pushPose();
        pose.scale(thick, length, thick);
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Direction side : Direction.values()) {
            quads(pose, out, model.getQuads(bark, side, seeded()), 1.0F, 1.0F, 1.0F, light, overlay);
        }
        pose.popPose();
    }

    /** Cuatro raices en cruz, cada una con su rodilla: pisan de a dos. */
    private void roots(PoseStack pose, MultiBufferSource buffer, Tree tree, int light, int overlay, float rise, float walk, float stride, EntEntity ent) {
        if (rise <= 0.0F) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            float step = Mth.sin(walk + (i % 2 == 0 ? 0.0F : Mth.PI)) * stride, up = Math.max(0.0F, Mth.cos(walk + (i % 2 == 0 ? 0.0F : Mth.PI))) * stride;
            pose.pushPose();
            pose.translate(0.0F, 0.95F * rise + 0.12F * up, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(45.0F + 90.0F * i));
            pose.translate(0.0F, 0.0F, 0.22F);
            pose.mulPose(Axis.XP.rotationDegrees(118.0F - 20.0F * step - 16.0F * up)); // sale para afuera y apenas para abajo
            beam(pose, buffer, tree.bark, 0.36F, 0.72F * rise, light, overlay);
            pose.translate(0.0F, 0.66F * rise, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(46.0F + 14.0F * up));
            beam(pose, buffer, tree.bark, 0.27F, 0.82F * rise, light, overlay);
            pose.popPose();
        }
    }

    /** Un brazo de dos tramos con tres dedos. */
    private void arm(PoseStack pose, MultiBufferSource buffer, BlockState bark, int light, int overlay, float grown, int hand, float high, float swing, float open, float time) {
        if (grown <= 0.0F) {
            return;
        }
        pose.pushPose();
        pose.translate(0.42F * hand, high, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(swing));
        pose.mulPose(Axis.ZP.rotationDegrees(-hand * (180.0F - 28.0F - open)));
        beam(pose, buffer, bark, 0.34F, 1.25F * grown, light, overlay);
        pose.translate(0.0F, 1.18F * grown, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(34.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-hand * 18.0F));
        beam(pose, buffer, bark, 0.26F, 1.20F * grown, light, overlay);
        pose.translate(0.0F, 1.12F * grown, 0.0F);
        for (int i = -1; i <= 1; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(26.0F * i));
            pose.mulPose(Axis.XP.rotationDegrees(22.0F + 6.0F * Mth.sin(time * 0.1F + i)));
            beam(pose, buffer, bark, 0.11F, 0.62F * grown, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Los ojos hundidos, las cejas de corteza en V y una boca partida que al rugir se estira. */
    private void face(PoseStack pose, MultiBufferSource buffer, int light, int overlay, float open, float roar, float shoulder, BlockState bark, EntEntity ent) {
        float base = Math.max(0.1F, shoulder - 1.75F), tall = 1.55F * (0.25F + 0.75F * open) + 0.35F * roar;
        pose.pushPose();
        pose.translate(0.0F, base - 0.2F * roar, 0.505F);
        quad(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(FACE)), tall, light, overlay, 255);
        pose.translate(0.0F, 0.0F, 0.004F);
        int flicker = (int) (215 + 40 * Mth.sin((ent.tickCount) * 0.7F));
        quad(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), tall, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (int) (flicker * open));
        for (int side = -1; side <= 1; side += 2) { // las cejas
            pose.pushPose();
            pose.translate(0.44F * side, tall * 0.90F, 0.02F);
            pose.mulPose(Axis.ZP.rotationDegrees(side * (90.0F + 24.0F * open)));
            beam(pose, buffer, bark, 0.15F, 0.46F, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void quad(PoseStack pose, VertexConsumer out, float tall, int light, int overlay, int alpha) {
        Matrix4f at = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        float[][] corners = {{-0.5F, 0.0F, 0.0F, 1.0F}, {0.5F, 0.0F, 1.0F, 1.0F}, {0.5F, tall, 1.0F, 0.0F}, {-0.5F, tall, 0.0F, 0.0F}};
        for (float[] c : corners) {
            out.vertex(at, c[0], c[1], 0.0F).color(255, 255, 255, alpha).uv(c[2], c[3]).overlayCoords(overlay).uv2(light).normal(normal, 0.0F, 0.0F, 1.0F).endVertex();
        }
    }
}
