// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability.client;

import com.tcorigenes.tcorigenes.ability.AbilityRegistry;
import com.tcorigenes.tcorigenes.ability.PlayerAbility;
import com.tcorigenes.tcorigenes.ability.network.ActivateRacialAbilityPacket;
import com.tcorigenes.tcorigenes.client.HudOverrides;
import com.tcorigenes.tcorigenes.client.HudSheet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** La ultima habilidad usada, mientras se recarga: un casillero al costado de la barra rapida, del lado contrario al de la otra mano, con lo que falta. La de la raza no va: la muestra el rombo (client.HudOverrides). */
public class AbilityHudOverlay implements IGuiOverlay {
    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        String abilityId = ClientAbilityCooldowns.getLastAbilityId();
        if (abilityId == null) {
            return;
        }
        PlayerAbility ability = AbilityRegistry.get(abilityId);
        if (ability == null) {
            return;
        }

        int remainingMillis = ClientAbilityCooldowns.getRemainingMillis(abilityId);
        Player player = Minecraft.getInstance().player;
        if (remainingMillis <= 0 || player == null || ActivateRacialAbilityPacket.RACE_ABILITIES.containsValue(abilityId)) {
            return;
        }
        int x = HudOverrides.asideX(player, screenWidth / 2, false), y = HudOverrides.hotbarY(screenHeight);
        HudSheet.slot(guiGraphics, x, y);
        guiGraphics.blit(ability.icon(), x + 3, y + 3, 0, 0, 16, 16, 16, 16);
        guiGraphics.fill(x + 3, y + 3, x + 19, y + 3 + Math.round(16 * Math.min(1.0F, remainingMillis / (ability.cooldownTicks() * 50.0F))), 0xA0000000);
        String seconds = String.valueOf(remainingMillis / 1000 + 1);
        HudSheet.number(guiGraphics, seconds, x + 11 - HudSheet.width(seconds) / 2, y + 7, 0xFFFFFF);
    }
}
