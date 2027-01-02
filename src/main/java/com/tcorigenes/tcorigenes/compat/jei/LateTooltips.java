// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat.jei;

import com.tcorigenes.tcorigenes.client.AnalyzeKey;
import java.util.ArrayDeque;
import java.util.Deque;
import mezz.jei.core.search.PrefixedSearchable;
import mezz.jei.gui.ingredients.IListElement;
import mezz.jei.gui.ingredients.IListElementInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** La parte del buscador de JEI que mira las descripciones, unos milisegundos por tick: se completa en un par de minutos. El nombre se puede buscar desde el principio. */
public final class LateTooltips {
    private static final long BUDGET = 3_000_000L;
    private static final Deque<IListElementInfo<?>> LEFT = new ArrayDeque<>();
    private static PrefixedSearchable<IListElementInfo<?>, IListElement<?>> index;

    static {
        MinecraftForge.EVENT_BUS.addListener(LateTooltips::onTick);
    }

    private LateTooltips() {
    }

    /** JEI arma un buscador nuevo cada vez que arranca: lo que faltaba del anterior ya no sirve. */
    public static void queue(PrefixedSearchable<IListElementInfo<?>, IListElement<?>> into, IListElementInfo<?> item) {
        if (index != into) {
            index = into;
            LEFT.clear();
        }
        LEFT.add(item);
    }

    private static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || LEFT.isEmpty() || mc.screen instanceof ReceivingLevelScreen) {
            return;
        }
        if (mc.level == null) {
            LEFT.clear();
            index = null;
            return;
        }
        long until = System.nanoTime() + BUDGET;
        AnalyzeKey.quiet = true;
        try {
            while (!LEFT.isEmpty() && System.nanoTime() < until) {
                IListElementInfo<?> info = LEFT.poll();
                for (String text : index.getStrings(info)) {
                    index.getSearchStorage().put(text, info.getElement());
                }
            }
        } finally {
            AnalyzeKey.quiet = false;
        }
    }
}
