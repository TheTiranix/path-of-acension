// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.gui.components.EditBox;
import com.tcorigenes.tcorigenes.ability.client.AbilityKeyBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.core.Bedtime;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.BedMenusPacket;
import com.tcorigenes.tcorigenes.networking.packet.BedPacket.Act;
import com.tcorigenes.tcorigenes.networking.packet.BedPacket;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tcorigenes.tcorigenes.progression.client.ClientSkillData;
import com.tcorigenes.tcorigenes.progression.client.SkillTreeScreen;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

/**
 * Acostarse y levantarse, en primera y en tercera persona. Se acuesta: se sienta en la cama, se recuesta y se le cierran los ojos. Se despierta: abre los ojos, mira para arriba, adelante y a los
 * costados, se sienta, a veces piensa algo en voz alta, y recien ahi se para. Todo es de este lado: para el servidor ya esta parado al lado de la cama. Con saltar o Escape se saltea.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class BedScene {
    private static final int WAKE = 132, UP = 30, THINKS = 46;
    /** De la cadera al cuello y al piso, y de la cama al centro del cuerpo acostado. */
    private static final double HIP = 0.70, TORSO = 0.70, THICK = 0.12, MATTRESS = 0.5625;

    private static final class Scene {
        final BedPacket packet;
        final int length;
        int time;

        Scene(BedPacket packet) {
            this.packet = packet;
            this.length = packet.act() == Act.LIE_DOWN ? Bedtime.LIE_DOWN : packet.act() == Act.GET_UP ? UP : WAKE + (packet.thought() >= 0 ? THINKS : 0);
        }
    }

    /** Como esta el cuerpo. lean: 0 derecho, 90 acostado boca arriba; turn: grados girado hacia el costado por el que se baja; side: cuanto se corrio hacia ese costado; stand: 0 en la cama, 1 parado. */
    private record Body(float lean, float turn, float side, float stand, float nod, float look, float eyes, float rub) {
    }

    private static final Map<Integer, Scene> SCENES = new HashMap<>();
    /** Las pantallas de la noche: todavia no llegaron, estan abiertas o ya se cerraron. */
    private static boolean menus;
    /** Esta noche no sueña nada, y no aparece ningun texto. */
    private static boolean dreamless;
    private static final float DREAMLESS = 0.4F;

    private BedScene() {
    }

    public static void receive(BedPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (packet.act() == Act.SKILLS) {
            askSkills();
        } else if (packet.act() == Act.CANCEL) {
            SCENES.remove(packet.player());
        } else {
            SCENES.put(packet.player(), new Scene(packet));
            if (mc.player != null && packet.player() == mc.player.getId()) {
                menus = packet.act() == Act.LIE_DOWN;
                dreamless = menus && mc.player.getRandom().nextFloat() < DREAMLESS;
                if (packet.act() != Act.LIE_DOWN) {
                    mc.player.setYRot(packet.head().getOpposite().toYRot());
                    mc.player.setXRot(0.0F);
                    mc.player.yRotO = mc.player.getYRot();
                    mc.player.xRotO = 0.0F;
                } else {
                    mc.player.playSound(SoundEvents.WOOL_PLACE, 0.7F, 0.8F);
                }
            }
        }
    }

    /** Ya puede empezar a soñar (Ethereal Dreamscape): termino de acostarse, no le queda ninguna pantalla abierta y no le toco una noche sin sueños. Lo llama DreamMixin. */
    public static boolean dreams(Player player) {
        return player.isSleeping() && !menus && !dreamless && mine() == null;
    }

    /** Se cerro la pantalla de guardado. */
    public static void afterSaving() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isSleeping() && menus) {
            mc.tell(BedScene::askSkills); // recien cuando termina de cerrarse la otra
        }
    }

    /** El arbol no se abre solo: le avisa con que tecla, y sigue durmiendose. */
    private static void askSkills() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isSleeping()) {
            return;
        }
        if (ClientSkillData.playerClass() != PlayerClass.NINGUNA) {
            mc.gui.setOverlayMessage(Component.translatable("pa.arbol.tecla", AbilityKeyBindings.OPEN_ABILITY_TREE.getTranslatedKeyMessage()), false);
        }
        skillsClosed();
    }

    /** La tecla del arbol, acostado: con la pantalla de la cama abierta el juego no la escucha. Si esta escribiendo en el chat, es una letra. */
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof InBedChatScreen && AbilityKeyBindings.OPEN_ABILITY_TREE.matches(event.getKeyCode(), event.getScanCode()) && ClientSkillData.playerClass() != PlayerClass.NINGUNA
                && event.getScreen().children().stream().noneMatch(part -> part instanceof EditBox box && !box.getValue().isEmpty())) {
            event.setCanceled(true);
            menus = true;
            Networking.sendToServer(new BedMenusPacket(true));
            SkillTreeScreen.openInBed();
        }
    }

    public static void skillsClosed() {
        if (menus) {
            menus = false;
            Networking.sendToServer(new BedMenusPacket(false));
        }
    }

    // ------------------------------------------------------------------ el cuerpo, tick a tick

    /** De 0 a 1 entre esos dos ticks, arrancando y frenando suave. */
    private static float ease(float t, float from, float to) {
        float x = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static Body body(Scene scene, float t) {
        float breath = Mth.sin(t * 0.11F) * 0.8F;
        if (scene.packet.act() == Act.LIE_DOWN) {
            float in = ease(t, 0, 9), back = ease(t, 12, 30);
            return new Body(90 * back, 90 * (1 - ease(t, 8, 20)), 1 - ease(t, 8, 20), 1 - in, 12 * (1 - in) + 20 * ease(t, 10, 18) * (1 - back), 0, 1 - ease(t, 30, 41), 0);
        }
        if (scene.packet.act() == Act.GET_UP) {
            float up = ease(t, 0, 11), out = ease(t, 9, 18), stand = ease(t, 18, 29);
            return new Body(90 * (1 - up), 90 * out, out, stand, 0, 0, 1, 0);
        }
        int extra = scene.length - WAKE;
        float blink = t < 8 ? 0.35F * ease(t, 2, 7) : t < 14 ? 0.35F * (1 - ease(t, 8, 12)) : ease(t, 14, 24);
        float raise = ease(t, 30, 44), left = ease(t, 46, 54) - ease(t, 58, 70) * 2 + ease(t, 74, 82), up = ease(t, 78, 94), out = ease(t, 104 + extra, 116 + extra), stand = ease(t, 116 + extra, 130 + extra);
        float rub = Mth.sin(Mth.PI * Mth.clamp((t - 92) / 16.0F, 0, 1));
        return new Body(90 * (1 - up) - 6 * raise * (1 - up), 90 * out, out, stand, 52 * raise * (1 - up) + 14 * up * (1 - out) + 10 * rub + breath, 58 * left, blink, rub);
    }

    private static boolean isLying(Scene scene) {
        return scene.packet.act() == Act.LIE_DOWN;
    }

    /** Hacia donde se baja: el costado de la cama donde aparecio parado. */
    private static Vec3 side(Scene scene, Vec3 feet) {
        Direction right = scene.packet.head().getClockWise();
        Vec3 off = feet.subtract(Vec3.atCenterOf(scene.packet.bed()));
        double dot = off.x * right.getStepX() + off.z * right.getStepZ();
        return new Vec3(right.getStepX(), 0, right.getStepZ()).scale(dot < 0 && !isLying(scene) ? -1 : 1);
    }

    /** La cadera en el mundo. feet: donde esta parado de verdad; size: el alto de su raza (RaceRenderEvents.height). La cabeza cae en la almohada mida lo que mida. */
    private static Vec3 hip(Scene scene, Body body, Vec3 feet, double size) {
        Vec3 head = new Vec3(scene.packet.head().getStepX(), 0, scene.packet.head().getStepZ());
        Vec3 onBed = Vec3.atBottomCenterOf(scene.packet.bed()).add(0, MATTRESS + THICK * size, 0).subtract(head.scale(1.20 * size - 0.78)).add(side(scene, feet).scale(0.36 * body.side));
        Vec3 up = isLying(scene) ? onBed.add(side(scene, feet).scale(0.55)).add(0, (HIP - THICK) * size - MATTRESS + 0.05, 0) : feet.add(0, HIP * size, 0);
        return onBed.lerp(up, body.stand);
    }

    /** Para donde mira el pecho, en grados de Minecraft. */
    private static float yaw(Scene scene, Body body, Vec3 feet) {
        Vec3 side = side(scene, feet);
        float base = scene.packet.head().getOpposite().toYRot(), out = (float) Math.toDegrees(Math.atan2(-side.x, side.z));
        return base + Mth.wrapDegrees(out - base) * body.turn / 90.0F;
    }

    @Nullable
    private static Scene mine() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? null : SCENES.get(player.getId());
    }

    // ------------------------------------------------------------------ dibujar

    private static Pose real;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRender(RenderPlayerEvent.Pre event) {
        Scene scene = SCENES.get(event.getEntity().getId());
        if (scene == null || real != null) {
            return;
        }
        AbstractClientPlayer player = (AbstractClientPlayer) event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            event.setCanceled(true); // dormido, el juego dibuja su cuerpo tambien en primera persona: se veria la cara por dentro
            return;
        }
        Vec3 feet = player.getPosition(event.getPartialTick());
        Body body = body(scene, scene.time + event.getPartialTick());
        double size = RaceRenderEvents.height(player);
        Vec3 hip = hip(scene, body, feet, size).subtract(feet);
        Vec3 head = new Vec3(scene.packet.head().getStepX(), 0, scene.packet.head().getStepZ());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hip.x, hip.y, hip.z);
        pose.mulPose(Axis.of(new Vector3f((float) head.z, 0, (float) -head.x)).rotationDegrees(body.lean));
        pose.translate(0, -HIP * size, 0);
        real = player.getPose();
        player.setPose(Pose.STANDING); // si no, el juego lo acuesta otra vez por su cuenta
        float yaw = yaw(scene, body, feet);
        player.yBodyRot = player.yBodyRotO = yaw;
        player.yHeadRot = player.yHeadRotO = yaw + body.look;
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        event.setCanceled(event.isCanceled() || mine() != null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRendered(RenderPlayerEvent.Post event) {
        if (real != null && SCENES.containsKey(event.getEntity().getId())) {
            event.getEntity().setPose(real);
            real = null;
            event.getPoseStack().popPose();
        }
    }

    /** Se lo esta acomodando ahora mismo: las animaciones de otros mods se frenan (compat.EmfCompat). */
    public static boolean isPosing(Player player) {
        return SCENES.containsKey(player.getId());
    }

    /** Las piernas siguen apoyadas en la cama mientras se inclina, y cuelgan cuando se sienta en el borde. Lo llama PlayerRacialPoseMixin; devuelve si lo acomodo. */
    public static boolean pose(LivingEntity player, PlayerModel<?> model) {
        Scene scene = SCENES.isEmpty() ? null : SCENES.get(player.getId());
        if (scene == null || real == null) {
            return false;
        }
        Body body = body(scene, scene.time + Minecraft.getInstance().getFrameTime());
        float legs = -(90.0F - body.lean) * Mth.DEG_TO_RAD * (1.0F - body.stand) * (1.0F - 0.12F * body.side), up = (90.0F - body.lean) / 90.0F * (1.0F - body.stand);
        set(model.rightLeg, legs, 0.06F * up, 0.0F);
        set(model.leftLeg, legs, -0.06F * up, 0.0F);
        set(model.rightArm, Mth.lerp(body.rub, 0.35F * up, -2.05F), Mth.lerp(body.rub, 0.0F, -0.62F), 0.12F + 0.14F * up);
        set(model.leftArm, 0.35F * up, 0.0F, -0.12F - 0.14F * up);
        model.body.xRot = 0.0F;
        model.head.xRot = body.nod * Mth.DEG_TO_RAD;
        model.head.yRot = body.look * Mth.DEG_TO_RAD;
        model.hat.copyFrom(model.head);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
        model.jacket.copyFrom(model.body);
        return true;
    }

    private static void set(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }

    // ------------------------------------------------------------------ la camara

    /** Donde estan los ojos; null si no hay escena o se mira de afuera. Lo llama BedCameraMixin. */
    @Nullable
    public static Vec3 eye(Entity viewer, float partialTick) {
        Scene scene = SCENES.isEmpty() ? null : SCENES.get(viewer.getId());
        if (scene == null || !(viewer instanceof LocalPlayer)) {
            return null;
        }
        Vec3 feet = viewer.getPosition(partialTick);
        Body body = body(scene, scene.time + partialTick);
        Vec3 head = new Vec3(scene.packet.head().getStepX(), 0, scene.packet.head().getStepZ());
        double size = RaceRenderEvents.height((LocalPlayer) viewer), lean = Math.toRadians(body.lean), neck = (TORSO + 0.16) * size;
        Vec3 eye = hip(scene, body, feet, size).add(head.scale(Math.sin(lean) * neck)).add(0, Math.cos(lean) * neck + 0.05 * Math.sin(lean), 0);
        return eye.lerp(viewer.getEyePosition(partialTick), body.stand * body.stand);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        Scene scene = mine();
        if (scene == null || Minecraft.getInstance().options.getCameraType() != CameraType.FIRST_PERSON) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        float partial = (float) event.getPartialTick(), t = scene.time + partial;
        Body body = body(scene, t);
        float yaw = yaw(scene, body, player.getPosition(partial)) + body.look, pitch = body.nod - body.lean;
        event.setYaw(Mth.rotLerp(isLying(scene) ? 0.0F : body.stand, yaw, player.getViewYRot(partial)));
        event.setPitch(Mth.clamp(Mth.lerp(body.stand, pitch, player.getViewXRot(partial)), -89.0F, 89.0F));
        event.setRoll(event.getRoll() + Mth.sin(t * 0.05F) * 0.7F * (1.0F - body.stand) + 4.0F * Mth.sin(Mth.PI * body.lean / 90.0F));
    }

    /** Los parpados. */
    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Scene scene = mine();
        if (scene == null) {
            return;
        }
        float t = scene.time + event.getPartialTick(), open = body(scene, t).eyes;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth(), h = event.getWindow().getGuiScaledHeight();
        if (open < 0.999F) {
            int lid = Math.round(h * 0.5F * (1.0F - open)), soft = Math.round(26.0F * Math.min(1.0F, open * 4.0F));
            g.fill(0, 0, w, lid, 0xFF000000);
            g.fill(0, h - lid, w, h, 0xFF000000);
            g.fillGradient(0, lid, w, lid + soft, 0xFF000000, 0x00000000);
            g.fillGradient(0, h - lid - soft, w, h - lid, 0x00000000, 0xFF000000);
            g.fill(0, 0, w, h, (int) (150.0F * (1.0F - open)) << 24);
        }
        if (scene.packet.thought() >= 0 && scene.packet.act() == Act.WAKE_UP) {
            float shown = Math.min(ease(t, 92, 100), 1.0F - ease(t, scene.length - 34, scene.length - 22));
            if (shown > 0.05F) {
                Component line = Component.literal("« ").append(Component.translatable("pa.despertar." + scene.packet.thought())).append(" »").withStyle(ChatFormatting.ITALIC);
                int alpha = (int) (shown * 255.0F) << 24, wide = Minecraft.getInstance().font.width(line), y = h * 3 / 4;
                g.fill(w / 2 - wide / 2 - 8, y - 6, w / 2 + wide / 2 + 8, y + 14, (int) (shown * 120.0F) << 24);
                g.drawCenteredString(Minecraft.getInstance().font, line, w / 2, y, alpha | 0xF2E6DA);
            }
        }
    }

    // ------------------------------------------------------------------ el tiempo y las teclas

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || SCENES.isEmpty() && !menus) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            SCENES.clear();
            menus = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        SCENES.entrySet().removeIf(entry -> {
            Scene scene = entry.getValue();
            Entity player = mc.level.getEntity(entry.getKey());
            scene.time++;
            // acostado se queda como lo dibuja el juego; si se levanto antes de terminar, llega otro aviso
            return player == null || !player.isAlive() || scene.time >= scene.length || !isLying(scene) && player.distanceToSqr(Vec3.atCenterOf(scene.packet.bed())) > 25.0;
        });
        Scene scene = mine();
        if (scene != null && scene.packet.act() == Act.WAKE_UP) {
            if (scene.time == 80 || scene.time == scene.length - 16) {
                mc.player.playSound(SoundEvents.WOOL_STEP, 0.6F, scene.time == 80 ? 0.7F : 0.9F);
            }
            if (scene.time > 6 && mc.screen == null && mc.options.keyJump.isDown()) {
                scene.time = Math.max(scene.time, scene.length - 16); // salteada
            }
        }
        if (!mc.player.isSleeping()) {
            menus = false;
        }
    }

    /** Mientras se levanta no camina, no pega ni usa nada. */
    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        Scene scene = mine();
        if (scene != null && !isLying(scene)) {
            event.getInput().forwardImpulse = 0.0F;
            event.getInput().leftImpulse = 0.0F;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (mine() != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /** El chat de la cama espera a que termine de acostarse. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        Scene scene = event.getNewScreen() instanceof InBedChatScreen ? mine() : null;
        if (scene != null && isLying(scene)) {
            event.setCanceled(true);
        }
    }
}
