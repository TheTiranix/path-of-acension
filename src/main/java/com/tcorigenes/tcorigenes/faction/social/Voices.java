// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Las voces de los habitantes: grabaciones de personas (de quien son, en THIRD_PARTY_NOTICES.md), con varias tomas para cada cosa en sounds.json. */
public enum Voices {
    TALK(0.5F),
    YES(0.8F),
    NO(0.8F),
    /** El guardia que para a alguien en la puerta. */
    HAIL(1.3F),
    /** Pide ayuda a los gritos. */
    SCREAM(1.2F);

    /** Lo que dura la voz mas larga: hasta entonces el mismo habitante no dice otra encima. */
    private static final int LENGTH = 24;

    private final float volume;

    Voices(float volume) {
        this.volume = volume;
    }

    public String sound(boolean female) {
        return "voice." + (female ? "her." : "him.") + name().toLowerCase(Locale.ROOT);
    }

    /** Cada uno tiene su tono, siempre el mismo. El grito tapa a las otras voces, pero no a otro grito. */
    public void from(FactionNpcEntity npc) {
        if (npc.tickCount < npc.voiceUntil && (this != SCREAM || npc.voice == SCREAM)) {
            return;
        }
        npc.voice = this;
        npc.voiceUntil = npc.tickCount + LENGTH;
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("tcorigenes", sound(npc.isFemale() || npc.isBaby())));
        npc.playSound(sound, volume, (npc.isBaby() ? 1.34F : 0.92F) + 0.16F * Math.floorMod(npc.getUUID().hashCode() >>> 5, 100) / 100.0F);
    }
}
