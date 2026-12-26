// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Un sonido continuo del menu, que entra y se va de a poco. */
final class MenuLoop extends AbstractTickableSoundInstance {
    private final int fadeIn;
    private final float loudest;
    private final float fadeOut;
    private int age;
    boolean fadingOut;

    /** fadeIn: ticks hasta llegar a loudest; fadeOut: cuanto baja por tick cuando fadingOut. */
    MenuLoop(SoundEvent sound, int fadeIn, float loudest, float fadeOut) {
        super(sound, SoundSource.MASTER, RandomSource.create());
        this.fadeIn = fadeIn;
        this.loudest = loudest;
        this.fadeOut = fadeOut;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.001F;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.fadingOut) {
            this.volume -= this.fadeOut;
            if (this.volume <= 0.0F) {
                this.stop();
            }
        } else {
            this.volume = Math.min(1.0F, this.age / (float) this.fadeIn) * this.loudest;
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
