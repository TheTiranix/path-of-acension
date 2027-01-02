// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import com.tcorigenes.tcorigenes.item.ModItems;
import com.tcorigenes.tcorigenes.item.TomeItem;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetNbtFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * En que cofres aparecen los libros de recetas: solo donde tienen sentido, por el nombre del cofre o por lo que lo rodea (RoomCondition). Una biblioteca guarda de todo,
 * sobre todo magia, y es donde mas hay; una herreria, los de metales; una cocina, los de carne. Ninguno es de un nivel mas alto que el del lugar.
 */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class TomeLoot {
    /** En una sala de otro tema sale la tercera parte (RoomCondition.ROOM). */
    private static final float LIBRARY = 0.13F;
    /** En una biblioteca, cuanto mas sale un libro de magia que uno de otra cosa. */
    private static final int MAGIC = 6;
    private static final Set<String> ARCANE = Set.of("arcana", "abismo", "celestial");
    private static final Map<String, Pattern> THEMES = Map.ofEntries(
            Map.entry(RoomCondition.LIBRARY, Pattern.compile("librar|bookshelf|scribe|tome_tower|enchant|arcane|magic_treasure|licowitch_tower")),
            Map.entry("metalurgia", Pattern.compile("smith|forge|armor|armour|weapon|barrack")),
            Map.entry("mecanica", Pattern.compile("mineshaft|mines/|workshop|engine|factory|synthetic|chests/luna")),
            Map.entry("ingenieria", Pattern.compile("workshop|engine|factory|synthetic|chests/luna")),
            Map.entry("ferrocarril", Pattern.compile("mineshaft|mines/|train|station")),
            Map.entry("botanica", Pattern.compile("garden|farm|green|herb|shepherd|crop")),
            Map.entry("construccion", Pattern.compile("mason|carpent|build")),
            Map.entry("viajero", Pattern.compile("carto|map|ship|outpost|fisher|campsite")),
            Map.entry("caza", Pattern.compile("fletch|hunt|tann|campsite|cabin")),
            Map.entry("carne", Pattern.compile("butcher|kitchen|food|pub")),
            Map.entry("abismo", Pattern.compile("ancient_city|abyss|sculk|tidal")));
    private static final Pattern HARD = Pattern.compile("end_city|ancient|heaven|hell|ashen|tidal|luna|synthetic|celest|licowitch|secret|nythros|valoria|aether"),
            MIDDLE = Pattern.compile("stronghold|nether|bastion|fortress|twilight|blood|kayra|keep|palace|tower|catacomb|private|mansion|kingdom"),
            EASY = Pattern.compile("village|igloo|shipwreck|outpost|campsite|pub|spawn");

    private TomeLoot() {
    }

    /** Lo lejos que hay que ir para llegar a ese cofre, de 0 a 3: la misma escala que el nivel de los tomos. */
    private static int level(String name) {
        return HARD.matcher(name).find() ? 3 : MIDDLE.matcher(name).find() ? 2 : EASY.matcher(name).find() ? 0 : 1;
    }

    @SubscribeEvent
    public static void onLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        String path = name.getPath();
        boolean city = name.getNamespace().equals("tcorigenes") && path.startsWith("chests/kingdom");
        if (!path.startsWith("chest") && !path.startsWith("library/") || path.contains("additional_") || city && (path.endsWith("kingdom_gem") || path.endsWith("kingdom_relic"))) {
            return; // lo que se suma adentro de otra tabla saldria dos veces
        }
        Set<String> named = new HashSet<>();
        THEMES.forEach((theme, pattern) -> {
            if (!city && pattern.matcher(path).find()) {
                named.add(theme);
            }
        });
        int level = level(name.toString());
        LootPool.Builder pool = LootPool.lootPool().name("tcorigenes:tomos").when(LootItemRandomChanceCondition.randomChance(LIBRARY)).when(() -> new RoomCondition("", named));
        for (int i = 0; i < Tomes.IDS.size(); i++) {
            Tomes.Tome tome = Tomes.get(Tomes.IDS.get(i));
            if (tome == null || tome.nivel() > level) {
                continue;
            }
            String theme = Tomes.IDS.get(i).replaceAll("_\\d$", "");
            int weight = (tome.nivel() == level ? 3 : 2) * (ARCANE.contains(theme) ? MAGIC : 1);
            for (int volume = 1; volume <= Tomes.VOLUMES; volume++) {
                pool.add(LootItem.lootTableItem(ModItems.TOMES.get(i).get()).setWeight(weight).when(() -> new RoomCondition(theme, named))
                        .apply(SetNbtFunction.setTag(TomeItem.volumeTag(volume))));
            }
        }
        event.getTable().addPool(pool.build());
    }
}
