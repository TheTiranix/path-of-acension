// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ForgeHooksClient;

/** Elige el modelo segun reino y figura (hombre, mujer o guardia) y la variante de piel y pelo segun el UUID. */
public class FactionNpcRenderer extends MobRenderer<FactionNpcEntity, FactionNpcModel> {
    private record Outfit(FactionNpcModel model, Map<Character, List<ResourceLocation>> looks) {
    }

    /** [reino][0 hombre, 1 mujer, 2 guardia, 3 nene, 4 nena] */
    private final Outfit[][] outfits;

    public FactionNpcRenderer(EntityRendererProvider.Context context) {
        super(context, null, 0.5F);
        // horneado aparte y no con bakeLayer: los packs que cambian al jugador (EMF) lo tocarian
        HumanoidModel<FactionNpcEntity> body = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot());
        Map<String, Outfit> baked = new HashMap<>();
        NpcModels.all().forEach((name, entry) -> baked.put(name, new Outfit(new FactionNpcModel(context.bakeLayer(entry.layer()), body), entry.looks())));
        outfits = new Outfit[Kingdom.values().length][];
        for (Kingdom kingdom : Kingdom.values()) {
            outfits[kingdom.ordinal()] = new Outfit[]{baked.get(kingdom.id() + "_m"), baked.get(kingdom.id() + "_f"), baked.get(kingdom.id() + "_g"), baked.get(kingdom.id() + "_k"), baked.get(kingdom.id() + "_n")};
        }
        this.model = outfits[0][0].model;
        addLayer(new NpcArmorLayer(this, body, context.getModelManager()));
        addLayer(new JobLayer(this));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** Solo al apuntarle, que lo muestra MobLevelDisplay, y al hablarle, que esta en la ventana. Los nombres eran un quinto de lo que costaba dibujar una plaza. */
    @Override
    protected boolean shouldShowName(FactionNpcEntity npc) {
        return false;
    }

    @Override
    protected void renderNameTag(FactionNpcEntity npc, Component text, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!NpcNames.isDark(npc)) {
            super.renderNameTag(npc, text, pose, buffers, light);
        } else if (ForgeHooksClient.isNameplateInRenderDistance(npc, entityRenderDispatcher.distanceToSqr(npc))) {
            Font font = getFont();
            pose.pushPose();
            pose.translate(0.0F, npc.getNameTagOffsetY(), 0.0F);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.scale(-0.025F, -0.025F, 0.025F);
            font.drawInBatch8xOutline(text.getVisualOrderText(), -font.width(text) / 2.0F, 0.0F, 0xFFFFFF, 0xE8E8E8, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private Outfit outfit(FactionNpcEntity npc) {
        return outfits[npc.getKingdom().ordinal()][npc.isBaby() ? npc.isFemale() ? 4 : 3 : npc.isGuard() ? 2 : npc.isFemale() ? 1 : 0];
    }

    @Override
    public void render(FactionNpcEntity npc, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        this.model = outfit(npc).model;
        super.render(npc, yaw, partialTick, pose, buffers, light);
        Bubbles.draw(npc, partialTick, pose, buffers);
    }

    @Override
    public ResourceLocation getTextureLocation(FactionNpcEntity npc) {
        Map<Character, List<ResourceLocation>> looks = outfit(npc).looks;
        List<ResourceLocation> options = looks.getOrDefault(npc.getPeople().letter, looks.get('h'));
        return options.get(Math.floorMod(npc.getUUID().hashCode(), options.size()));
    }

    @Override
    protected void scale(FactionNpcEntity npc, PoseStack pose, float partialTick) {
        if (npc.isBaby()) { // de los mas chicos a los que ya pegaron el estiron
            float grown = 0.82F + (npc.getUUID().hashCode() >>> 8 & 7) * 0.026F;
            pose.scale(grown, grown, grown);
            return;
        }
        float size = switch (npc.getPeople()) {
            case GIANT -> Mth.lerp(npc.stoop(partialTick), 1.28F, 1.02F);
            case ANGEL, ELF -> 0.98F;
            default -> 0.94F;
        };
        size *= (npc.isFemale() && !npc.isGuard() ? 0.95F : 1.0F) + ((npc.getUUID().hashCode() >>> 8 & 7) - 3.5F) * 0.008F;
        pose.scale(size, size, size);
    }
}
