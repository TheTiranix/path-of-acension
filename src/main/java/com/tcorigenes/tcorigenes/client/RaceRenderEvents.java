// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.world.entity.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.event.EnderWarriorSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Registra RaceFeaturesLayer en los dos renderers de skin de jugador (default/slim), y escala
 * visualmente al Ender Warrior (+0.5 bloques, mas alto que ancho) y al Malnacido (cabeza/brazo
 * mas grandes) en Pre/Post. Todo esto es SOLO visual: en 1.20.1 no existe el atributo
 * generic.scale de jugador (llego en 1.20.5+), asi que el hitbox real sigue siendo el tamaño
 * vanilla. Es un compromiso consciente (mismo que se hablo antes de riesgo/beneficio).
 *
 * El Malnacido tiene una vuelta de rosca: PlayerModel tiene capas EXTERIORES separadas del skin
 * (hat para la cabeza, rightSleeve para el brazo, ver PlayerModel#setupAnim) que NO son hijas de
 * head/rightArm sino ModelPart propias. El primer intento (esconder head/rightArm y redibujar
 * aparte) se rompio justamente por esto: la capa exterior seguia dibujandose en su posicion vieja
 * mientras el reemplazo se dibujaba en la nueva, superpuestos. La forma correcta y mucho mas
 * simple es escalar head+hat y rightArm+rightSleeve juntos aca en Pre (ModelPart.render() ya
 * aplica xScale/yScale/zScale solo con setearlos, ver ModelPart#translateAndRotate) y resetear en
 * Post -- sin esconder ni redibujar nada.
 */
public final class RaceRenderEvents {
    // No uniforme a proposito: "mas alto, mas alargado que ancho" (no solo "mas grande en general").
    private static final float ENDER_WARRIOR_HEIGHT_SCALE = 1.28F;
    private static final float ENDER_WARRIOR_WIDTH_SCALE = 1.05F;
    // Cabeza "un poco" mas grande; brazo derecho claramente mas grande que el izquierdo (que queda normal).
    private static final float MALNACIDO_HEAD_SCALE = 1.15F;
    private static final float MALNACIDO_ARM_SCALE = 1.5F;
    private static final float RAT_HEAD_SCALE = 1.18F;
    private static final float RAT_WIDTH_SCALE = 0.448F;
    /** A que altura tiene los ojos un humano parado. */
    private static final float EYES = 1.62F;

    private RaceRenderEvents() {
    }

    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skinName : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skinName);
            if (renderer != null) {
                renderer.addLayer(new RaceFeaturesLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new GiantBlockLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        Race race = ClientRaceData.get(player.getUUID());
        if (race == Race.ENDER_WARRIOR) {
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(ENDER_WARRIOR_WIDTH_SCALE, ENDER_WARRIOR_HEIGHT_SCALE, ENDER_WARRIOR_WIDTH_SCALE);
        } else if (race == Race.RATA) { // petisa y flaca, con la cabeza grande
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(RAT_WIDTH_SCALE, EnderWarriorSize.RAT_SCALE, RAT_WIDTH_SCALE);
            setScale(event.getRenderer().getModel().head, RAT_HEAD_SCALE);
            setScale(event.getRenderer().getModel().hat, RAT_HEAD_SCALE);
            RatPose.limbs(event.getRenderer().getModel(), true);
        } else if (race == Race.STONE_GIANT) {
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(1.25F, 1.25F, 1.25F);
        } else if (race == Race.AUTOMATA) {
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(1.22F, 1.22F, 1.22F);
        }
        if (player.getPose() == Pose.SLEEPING && isScaled(race) && player.getBedOrientation() != null) {
            // el juego corre al que duerme el alto de sus ojos, pero aca ya esta todo achicado o agrandado: faltaba o sobraba la diferencia y la cabeza no caia en la almohada
            float missing = EYES - player.getEyeHeight(Pose.STANDING);
            event.getPoseStack().translate(-player.getBedOrientation().getStepX() * missing, 0.0F, -player.getBedOrientation().getStepZ() * missing);
        }
        // El Malnacido se dibuja en RaceFeaturesLayer (ver renderMalnacido).
    }

    /** Vista en primera persona: el brazo derecho del Malnacido tambien se ve deforme. */
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (ClientRaceData.get(player.getUUID()) == Race.RATA) {
            event.setCanceled(true);
            ratArm(player, event.getArm() == HumanoidArm.RIGHT, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            return;
        }
        if (event.getArm() == HumanoidArm.RIGHT && ClientRaceData.get(player.getUUID()) == Race.MALNACIDO
                && !ClientRaceData.isPurified(player.getUUID())) {
            PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) Minecraft.getInstance()
                    .getEntityRenderDispatcher().getRenderer(player)).getModel();
            setScale(model.rightArm, MALNACIDO_ARM_SCALE);
            setScale(model.rightSleeve, MALNACIDO_ARM_SCALE);
            armScaled = true;
        }
    }

    /** El brazo en primera persona: finito y con la pata en la punta. Es lo mismo que hace el juego con el suyo. */
    private static void ratArm(AbstractClientPlayer player, boolean right, PoseStack pose, MultiBufferSource buffers, int light) {
        PlayerModel<AbstractClientPlayer> model = ((PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player)).getModel();
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.setAllVisible(true);
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        arm.resetPose();
        arm.zRot = right ? 0.1F : -0.1F; // como queda el del juego en reposo
        RatPose.limbs(model, true);
        sleeve.copyFrom(arm);
        arm.render(pose, buffers.getBuffer(RenderType.entitySolid(player.getSkinTextureLocation())), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(pose, buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation())), light, OverlayTexture.NO_OVERLAY);
        RatPose.paw(arm, right ? "mano_der" : "mano_izq", right ? -1.0F : 1.0F, 10.0F, false, pose, buffers, light);
        RatPose.limbs(model, false);
    }

    /** El renderer de jugador es compartido con los demas jugadores: hay que devolver la escala al terminar el frame. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && armScaled) {
            armScaled = false;
            var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            for (String skin : new String[] {"default", "slim"}) {
                if (dispatcher.getSkinMap().get(skin) instanceof PlayerRenderer renderer) {
                    setScale(renderer.getModel().rightArm, 1.0F);
                    setScale(renderer.getModel().rightSleeve, 1.0F);
                }
            }
        }
    }

    /** Escala (o restaura) cabeza y brazo derecho del Malnacido. Ver RaceFeaturesLayer#renderMalnacido. */
    public static void setMalnacidoScale(PlayerModel<AbstractClientPlayer> model, boolean deformed) {
        setScale(model.head, deformed ? MALNACIDO_HEAD_SCALE : 1.0F);
        setScale(model.hat, deformed ? MALNACIDO_HEAD_SCALE : 1.0F);
        setScale(model.rightArm, deformed ? MALNACIDO_ARM_SCALE : 1.0F);
        setScale(model.rightSleeve, deformed ? MALNACIDO_ARM_SCALE : 1.0F);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        Race race = ClientRaceData.get(player.getUUID());
        if (race == Race.RATA) {
            setScale(event.getRenderer().getModel().head, 1.0F);
            setScale(event.getRenderer().getModel().hat, 1.0F);
            RatPose.limbs(event.getRenderer().getModel(), false);
        }
        if (isScaled(race)) {
            event.getPoseStack().popPose();
        }
    }

    private static boolean isScaled(Race race) {
        return race == Race.ENDER_WARRIOR || race == Race.STONE_GIANT || race == Race.AUTOMATA || race == Race.RATA;
    }

    /** Cuanto mas alto o mas bajo que un humano se dibuja. */
    public static float height(Player player) {
        return switch (ClientRaceData.get(player.getUUID())) {
            case ENDER_WARRIOR -> ENDER_WARRIOR_HEIGHT_SCALE;
            case RATA -> EnderWarriorSize.RAT_SCALE;
            case STONE_GIANT -> 1.25F;
            case AUTOMATA -> 1.22F;
            default -> 1.0F;
        };
    }

    private static boolean armScaled = false;

    /**
     * Lo que lleva en la mano una rata va del tamaño de siempre y no del suyo (ver RatHandMixin). Ella esta achatada, y girado con el brazo eso lo deformaria: se le devuelven los ejes derechos y
     * el mismo largo a los tres. Se mide contra el tamaño que ya tenia, que en el inventario es otro.
     */
    public static void ratHand(PoseStack pose) {
        Matrix4f at = pose.last().pose();
        float size = (float) Math.cbrt(Math.abs(at.determinant3x3()) / (RAT_WIDTH_SCALE * EnderWarriorSize.RAT_SCALE * RAT_WIDTH_SCALE * RatPose.LIMB * RatPose.LIMB));
        Vector3f up = at.getColumn(1, new Vector3f()).normalize(), side = at.getColumn(0, new Vector3f());
        side.sub(new Vector3f(up).mul(side.dot(up))).normalize();
        Vector3f front = new Vector3f(side).cross(up);
        if (front.dot(at.getColumn(2, new Vector3f())) < 0.0F) {
            front.negate();
        }
        pose.last().normal().set(side, up, front);
        at.setColumn(0, new Vector4f(side.mul(size), 0.0F)).setColumn(1, new Vector4f(up.mul(size), 0.0F)).setColumn(2, new Vector4f(front.mul(size), 0.0F));
    }

    private static void setScale(ModelPart part, float scale) {
        part.xScale = scale;
        part.yScale = scale;
        part.zScale = scale;
    }
}
