// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.compat.jei.KnowledgeFilter;
import com.tcorigenes.tcorigenes.knowledge.Tomes;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Lo que este jugador sabe hacer, como lo cuenta el servidor (knowledge.Knowledge). */
@Mod.EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class ClientKnowledge {
    private static final Set<Item> LEARNED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<Item> SEEN = Collections.newSetFromMap(new IdentityHashMap<>());
    private static Set<Item> made;
    private static boolean creative, changed;

    private ClientKnowledge() {
    }

    public static void receive(boolean reset, List<Item> learned, List<Item> seen) {
        if (reset) {
            LEARNED.clear();
            SEEN.clear();
        }
        LEARNED.addAll(learned);
        SEEN.addAll(seen);
        changed = true;
        AnalyzeKey.learned(reset ? List.of() : learned);
    }

    /** JEI arranco de nuevo y muestra todo otra vez. */
    public static void refresh() {
        changed = true;
    }

    public static boolean knows(Item item) {
        return creative || Tomes.teaching(item) == null || LEARNED.contains(item);
    }

    /** Lo tuvo alguna vez en la mano. */
    public static boolean hasSeen(Item item) {
        return SEEN.contains(item);
    }

    /** Si aparece en los buscadores: lo que sabe hacer, y de lo que no se hace (minerales, lo que sueltan las criaturas) lo que ya tuvo en la mano. */
    public static boolean shows(Item item) {
        return creative || (Tomes.teaching(item) != null ? LEARNED.contains(item) : SEEN.contains(item) || made().contains(item));
    }

    /** Todo lo que sale de alguna receta. */
    private static Set<Item> made() {
        Level level = Minecraft.getInstance().level;
        if (made == null && level != null) {
            Set<Item> all = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
                try {
                    all.add(recipe.getResultItem(level.registryAccess()).getItem());
                } catch (RuntimeException e) {
                    continue; // recetas especiales que no saben decir su resultado sin contexto
                }
            }
            made = all;
        }
        return made == null ? Set.of() : made;
    }

    @SubscribeEvent
    public static void onRecipes(RecipesUpdatedEvent event) {
        made = null;
        changed = true;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        LEARNED.clear();
        SEEN.clear();
        made = null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null) {
            return;
        }
        if (creative != mc.player.isCreative()) {
            creative = mc.player.isCreative();
            changed = true;
        }
        // de a uno por segundo como mucho: rehacer la lista de JEI cuesta
        if (changed && mc.player.tickCount % 20 == 0 && ModList.get().isLoaded("jei") && KnowledgeFilter.apply()) {
            changed = false;
        }
    }
}
