// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.faction.social.Voices;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Los sonidos del Infierno y del Cielo (tools/gen_dimension_sounds.py). Los de fondo los ponen los biomas. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "tcorigenes");
    public static final RegistryObject<SoundEvent> SOUL_MOAN = add("soul.moan");
    public static final RegistryObject<SoundEvent> SOUL_SOB = add("soul.sob");
    public static final RegistryObject<SoundEvent> SOUL_HURT = add("soul.hurt");
    public static final RegistryObject<SoundEvent> SOUL_FREE = add("soul.free");
    public static final RegistryObject<SoundEvent> DEMON_IDLE = add("demon.idle");
    public static final RegistryObject<SoundEvent> DEMON_HURT = add("demon.hurt");
    public static final RegistryObject<SoundEvent> DEMON_DEATH = add("demon.death");
    public static final RegistryObject<SoundEvent> DEMON_WHIP = add("demon.whip");
    public static final RegistryObject<SoundEvent> IMP_LAUGH = add("imp.laugh");
    public static final RegistryObject<SoundEvent> YAWN = add("yawn");
    public static final RegistryObject<SoundEvent> RAT_EAT = add("rat.eat");

    static {
        for (String bed : List.of("hell.loop", "hell.flesh.loop", "hell.frost.loop", "hell.fire.loop", "hell.additions", "heaven.loop", "heaven.ruins.loop", "heaven.additions",
                "tidal.loop", "tidal.additions", "synthetic.loop", "synthetic.additions", "moon.loop", "ashen.loop", "ashen.additions")) {
            add(bed);
        }
        for (Voices voice : Voices.values()) {
            add(voice.sound(false));
            add(voice.sound(true));
        }
    }

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> add(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("tcorigenes", name)));
    }
}
