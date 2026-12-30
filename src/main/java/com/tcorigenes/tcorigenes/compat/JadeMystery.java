// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import com.tcorigenes.tcorigenes.client.ClientBestiary;
import net.minecraft.world.entity.LivingEntity;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** El cartel de Jade tampoco dice nada de un mob desconocido (ver client.ClientBestiary). */
@WailaPlugin
public final class JadeMystery implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.addTooltipCollectedCallback((tooltip, accessor) -> {
            if (accessor instanceof EntityAccessor seen && seen.getEntity() instanceof LivingEntity mob && ClientBestiary.hides(mob)) {
                tooltip.clear();
                tooltip.add(ClientBestiary.mystery(mob));
            }
        });
    }
}
