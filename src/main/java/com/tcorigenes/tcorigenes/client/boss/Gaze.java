// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.boss;

import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

/**
 * La mirada de los dioses, encima de la animacion que les toque: los que tienen cuerpo de persona giran la cabeza hacia el que miran y, si lo tienen cerca y abajo, se agachan;
 * las formas verdaderas le clavan todos los ojos, siempre.
 */
final class Gaze {
    /** Hasta cuanto baja y sube la mirada, y cuanto gira la cabeza sin el cuerpo, en grados. */
    private static final float DOWN = 74.0F, UP = -35.0F, ASIDE = 60.0F;
    /** Desde que inclinacion empieza a agacharse y con cual ya esta agachado del todo. */
    private static final float STRAIGHT = 14.0F, LOW = 52.0F;
    private static final int DEIROS_EYES = 16, NYTHROS_EYES = 59, SOULS = 11;

    /** Los huesos son de todos los dioses del mismo modelo, y el que la animacion no toca se queda como lo dejamos: se anota que se le sumo para sacarselo la proxima vez. */
    private record Mark(float value, float added) {
    }

    private static final Map<CoreGeoBone, Mark[]> MARKS = new IdentityHashMap<>();

    private Gaze() {
    }

    static void apply(GodBossEntity god, AnimationProcessor<GodBossEntity> bones, float partialTick) {
        follow(god, partialTick);
        float down = god.gaze[0], left = god.gaze[1], bow = god.gaze[2];
        switch (god.look()) {
            case "pater_final" -> {
                for (String side : new String[] {"iris_der", "iris_izq"}) {
                    slide(bones, side, left / ASIDE * 7.0F, -down / DOWN * 3.2F);
                }
            }
            case "deiros_final" -> {
                slide(bones, "iris", left / ASIDE * 6.0F, -down / DOWN * 5.0F);
                for (int i = 0; i < DEIROS_EYES; i++) {
                    turn(bones, "ojito" + i, down * 0.3F, left * 0.4F);
                }
            }
            case "nythros_final" -> {
                for (int i = 0; i < NYTHROS_EYES; i++) {
                    turn(bones, "ojo_" + i, Mth.clamp(down * 0.45F, -28.0F, 28.0F), left * 0.5F);
                }
            }
            case "luna_final" -> turn(bones, "cabeza", down * 0.6F, left * 0.6F);
            case "meidris_final" -> {
                turn(bones, "torso", down * 0.12F, 0.0F);
                turn(bones, "cabeza", down * 0.5F, left * 0.6F);
            }
            case "filis_final" -> {
                turn(bones, "cabeza", down * 0.55F, left * 0.6F);
                turn(bones, "cara_der", down * 0.3F, 16.0F + left * 0.4F); // las de los costados tuercen el cuello para mirar tambien
                turn(bones, "cara_izq", down * 0.3F, -16.0F + left * 0.4F);
                turn(bones, "honda", down * 0.1F, left * 0.4F);
                for (int i = 0; i < SOULS; i++) {
                    turn(bones, "alma" + i + "c", down * 0.15F, left * 0.5F);
                }
            }
            default -> { // con cuerpo de persona
                turn(bones, "torso", down * 0.26F * bow, 0.0F);
                turn(bones, "pecho", down * 0.22F * bow, left * 0.2F);
                turn(bones, "cabeza", down * (0.72F - 0.28F * bow), left * 0.8F);
                crouch(bones, bow);
            }
        }
    }

    /** Lleva la mirada de a poco hacia donde tiene que estar: a la misma velocidad con cualquier cantidad de cuadros por segundo. */
    private static void follow(GodBossEntity god, float partialTick) {
        float now = god.tickCount + partialTick, step = 1.0F - (float) Math.exp(-Mth.clamp(now - god.gaze[3], 0.0F, 10.0F) * 0.22F);
        god.gaze[3] = now;
        Entity prey = god.watched();
        float down = 0.0F, left = 0.0F, bow = 0.0F;
        if (prey != null && god.isAlive()) {
            Vec3 way = prey.getEyePosition(partialTick).subtract(god.getPosition(partialTick).add(0.0, god.getBbHeight() * 0.88, 0.0));
            down = Mth.clamp((float) Math.toDegrees(Math.atan2(-way.y, way.horizontalDistance())), UP, DOWN);
            float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0F;
            left = Mth.clamp(-Mth.wrapDegrees(yaw - Mth.rotLerp(partialTick, god.yRotO, god.getYRot())), -ASIDE, ASIDE);
            bow = god.bows() && !god.last() ? Mth.clamp((down - STRAIGHT) / (LOW - STRAIGHT), 0.0F, 1.0F) : 0.0F;
        }
        god.gaze[0] += (down - god.gaze[0]) * step;
        god.gaze[1] += (left - god.gaze[1]) * step;
        god.gaze[2] += (bow - god.gaze[2]) * step;
    }

    /** Dobla las rodillas el que las tiene; al de tunica se le hunde el ruedo. */
    private static void crouch(AnimationProcessor<GodBossEntity> bones, float bow) {
        boolean legs = bones.getBone("muslo_der") != null;
        CoreGeoBone root = bones.getBone("raiz");
        if (root != null) {
            root.setPosY(add(root, 4, root.getPosY(), root.getInitialSnapshot().getOffsetY(), (legs ? -10.0F : -5.0F) * bow));
        }
        if (legs) {
            for (String side : new String[] {"_der", "_izq"}) {
                turn(bones, "muslo" + side, -30.0F * bow, 0.0F);
                turn(bones, "pierna" + side, 60.0F * bow, 0.0F);
                turn(bones, "pie" + side, -30.0F * bow, 0.0F);
            }
        }
    }

    /** Inclina un hueso hacia abajo y hacia su izquierda, en grados. */
    private static void turn(AnimationProcessor<GodBossEntity> bones, String name, float down, float left) {
        CoreGeoBone bone = bones.getBone(name);
        if (bone != null) {
            bone.setRotX(add(bone, 0, bone.getRotX(), bone.getInitialSnapshot().getRotX(), -down * Mth.DEG_TO_RAD));
            bone.setRotY(add(bone, 1, bone.getRotY(), bone.getInitialSnapshot().getRotY(), left * Mth.DEG_TO_RAD));
        }
    }

    /** Corre una pupila sobre el ojo, en pixeles del modelo. */
    private static void slide(AnimationProcessor<GodBossEntity> bones, String name, float left, float up) {
        CoreGeoBone bone = bones.getBone(name);
        if (bone != null) {
            bone.setPosX(add(bone, 2, bone.getPosX(), bone.getInitialSnapshot().getOffsetX(), left));
            bone.setPosY(add(bone, 3, bone.getPosY(), bone.getInitialSnapshot().getOffsetY(), up));
        }
    }

    private static float add(CoreGeoBone bone, int channel, float value, float rest, float more) {
        Mark[] marks = MARKS.computeIfAbsent(bone, b -> new Mark[5]);
        Mark last = marks[channel];
        float own = value; // lo que puso la animacion
        if (last != null && value == last.value) { // no lo toco ninguna: sigue lo que dejamos, y vuelve de a poco a su reposo
            own = Mth.lerp(0.2F, value - last.added, rest);
        }
        marks[channel] = new Mark(own + more, more);
        return own + more;
    }
}
