// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;

/**
 * El golpe del Decaying Zombie: la animacion que trae mueve los brazos cuatro grados y no se ve. Levanta los dos brazos y los descarga cuando entra el golpe (diez ticks despues, ver golpes.json), como el zombi
 * comun pero avisando.
 */
public final class ZombieSlam {
    private static final float RAISED = 7.0F, LANDS = 10.0F, DONE = 18.0F;
    private static final float UP = 118.0F * Mth.DEG_TO_RAD, DOWN = -0.22F;
    private static final Map<Mob, Integer> STARTS = new WeakHashMap<>();

    private ZombieSlam() {
    }

    /** Despues de la animacion del modelo. */
    public static void pose(Mob mob, CoreGeoModel<?> model, float partialTick) {
        Integer start = STARTS.get(mob);
        if (mob.swinging && (start == null || mob.tickCount - start > DONE || mob.tickCount < start)) {
            start = mob.tickCount;
            STARTS.put(mob, start);
        }
        float time = start == null ? DONE : mob.tickCount - start + partialTick;
        if (time < 0.0F || time >= DONE) {
            return;
        }
        float raise = time < RAISED ? smooth(time / RAISED) : time < LANDS ? Mth.lerp((time - RAISED) / (LANDS - RAISED), 1.0F, DOWN) : DOWN * (1.0F - smooth((time - LANDS) / (DONE - LANDS)));
        for (String arm : new String[] {"right_arm", "left_arm"}) {
            CoreGeoBone bone = model.getAnimationProcessor().getBone(arm);
            if (bone != null) {
                bone.setRotX(bone.getRotX() + UP * raise);
            }
        }
        CoreGeoBone body = model.getAnimationProcessor().getBone("body_main");
        if (body != null) {
            body.setRotX(body.getRotX() + 0.16F * raise); // se echa para atras y cae con el golpe
        }
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
