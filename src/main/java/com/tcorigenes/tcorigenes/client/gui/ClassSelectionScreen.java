// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.client.ClientRaceData;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.ChooseClassPacket;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Elegir clase; aparece justo despues de elegir raza. No se cierra con ESC: hay que elegir.
 *  El Autómata no puede ser Ritualista Arcano (tiene prohibido usar magia), asi que ni se muestra. */
public class ClassSelectionScreen extends OriginSelectionScreen<PlayerClass> {
    public ClassSelectionScreen() {
        this(ownRace());
    }

    public ClassSelectionScreen(Race race) {
        super(Component.translatable("pa.msg.bc10b05221"), options(race));
    }

    private static Race ownRace() {
        var player = Minecraft.getInstance().player;
        return player == null ? Race.HUMANO : ClientRaceData.get(player.getUUID());
    }

    private static List<PlayerClass> options(Race race) {
        boolean automata = race == Race.AUTOMATA;
        return Arrays.stream(PlayerClass.values())
                .filter(c -> c != PlayerClass.NINGUNA && !(automata && c == PlayerClass.RITUALISTA_ARCANO))
                .toList();
    }

    @Override
    protected Component nameOf(PlayerClass playerClass) {
        return Component.literal(playerClass.getDisplayName());
    }

    @Override
    protected ResourceLocation iconOf(PlayerClass playerClass) {
        return OriginInfo.icon(playerClass);
    }

    @Override
    protected String taglineOf(PlayerClass playerClass) {
        return OriginInfo.tagline(playerClass);
    }

    @Override
    protected List<Component> linesOf(PlayerClass playerClass) {
        return OriginInfo.lines(playerClass);
    }

    @Override
    protected void choose(PlayerClass playerClass) {
        Networking.sendToServer(new ChooseClassPacket(playerClass));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
