// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Las voces de los habitantes: gente de otros mods del pack (los comerciantes de Iron's Spells y la reina de las valquirias del Aether), nada de aldeanos. Si
 * falta el mod, se quedan callados.
 */
public enum Voices {
    TALK("irons_spellbooks:entity.generic.trader.yes", 0.95F, "aether:entity.valkyrie_queen.interact", 1.10F, 0.5F),
    YES("irons_spellbooks:entity.generic.trader.yes", 1.05F, "aether:entity.valkyrie_queen.interact", 1.22F, 0.8F),
    NO("irons_spellbooks:entity.generic.trader.no", 0.95F, "irons_spellbooks:entity.generic.trader.no", 1.45F, 0.8F),
    /** El guardia que para a alguien en la puerta. */
    HAIL("valoria:mob.haunted_merchant.no", 0.95F, "aether:entity.valkyrie_queen.interact", 0.95F, 1.3F),
    /** Pide ayuda a los gritos. */
    SCREAM("agony:entity.scream_drown", 1.0F, "agony:entity.scream_drown", 1.35F, 1.2F);

    private final ResourceLocation him;
    private final ResourceLocation her;
    private final float hisPitch;
    private final float herPitch;
    private final float volume;

    Voices(String him, float hisPitch, String her, float herPitch, float volume) {
        this.him = new ResourceLocation(him);
        this.hisPitch = hisPitch;
        this.her = new ResourceLocation(her);
        this.herPitch = herPitch;
        this.volume = volume;
    }

    /** Lo que dura una voz: hasta entonces el mismo habitante no dice otra encima. */
    private static final int LENGTH = 12;

    /** Cada uno tiene su tono, siempre el mismo. El grito es lo unico que tapa a otra voz. */
    public void from(FactionNpcEntity npc) {
        if (npc.tickCount < npc.voiceUntil && this != SCREAM) {
            return;
        }
        npc.voiceUntil = npc.tickCount + LENGTH;
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(npc.isFemale() ? her : him);
        if (sound != null) {
            npc.playSound(sound, volume, (npc.isFemale() ? herPitch : hisPitch) * (0.92F + 0.16F * Math.floorMod(npc.getUUID().hashCode() >>> 5, 100) / 100.0F));
        }
    }
}
