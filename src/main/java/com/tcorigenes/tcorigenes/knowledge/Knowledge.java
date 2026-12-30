// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import net.minecraft.world.level.Level;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.function.Predicate;
import java.util.Arrays;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.KnowledgePacket;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Lo que sabe hacer cada jugador. Se aprende analizando el objeto (client.AnalyzeKey) o leyendo un tomo entero (item.TomeItem); en creativo se sabe todo. */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class Knowledge {
    private static final String KEY = "pa_saberes", LEARNED = "objetos", READ = "tomos", SEEN = "vistos", MIGRATED = "al_dia";
    /** Lo que tarda en analizarse un objeto. El servidor perdona unos ticks de demora. */
    public static final int STUDY = 40;
    private static final int LAG = 8;
    private static final int FAMILIAR = 2;

    private static final class Mind {
        final Set<Item> learned = Collections.newSetFromMap(new IdentityHashMap<>());
        final Set<Item> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Item studying = Items.AIR;
        long since, warned;
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();

    private Knowledge() {
    }

    // ------------------------------------------------------------------ guardado

    private static CompoundTag saved(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag tag = persisted.getCompound(KEY);
        persisted.put(KEY, tag);
        return tag;
    }

    private static void append(Player player, String list, Collection<String> names) {
        CompoundTag tag = saved(player);
        ListTag all = tag.getList(list, Tag.TAG_STRING);
        names.forEach(name -> all.add(StringTag.valueOf(name)));
        tag.put(list, all);
    }

    private static List<String> names(Collection<Item> items) {
        return items.stream().map(item -> ForgeRegistries.ITEMS.getKey(item).toString()).toList();
    }

    private static Mind mind(ServerPlayer player) {
        return MINDS.computeIfAbsent(player.getUUID(), id -> {
            Mind mind = new Mind();
            CompoundTag tag = saved(player);
            read(tag, LEARNED, mind.learned);
            read(tag, SEEN, mind.seen);
            // los tomos se guardan por su nombre: si una version nueva les agrega recetas, el que ya los leyo tambien las sabe
            tag.getList(READ, Tag.TAG_STRING).forEach(tome -> mind.learned.addAll(Tomes.taughtBy(tome.getAsString())));
            return mind;
        });
    }

    private static void read(CompoundTag tag, String list, Set<Item> into) {
        for (Tag name : tag.getList(list, Tag.TAG_STRING)) {
            Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(name.getAsString()));
            if (item != null && item != Items.AIR) {
                into.add(item);
            }
        }
    }

    // ------------------------------------------------------------------ preguntas

    public static boolean knows(ServerPlayer player, Item item) {
        // las maquinas de otros mods hacen recetas con un jugador falso: a esas no se les pide que sepan
        return player.isCreative() || player instanceof FakePlayer || Tomes.teaching(item) == null || mind(player).learned.contains(item);
    }

    private static ItemStack resultOf(Recipe<?> recipe, RegistryAccess access) {
        try {
            return recipe.getResultItem(access);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY; // recetas especiales que no saben decir su resultado sin contexto
        }
    }

    public static boolean knows(ServerPlayer player, Recipe<?> recipe) {
        return knows(player, resultOf(recipe, player.level().registryAccess()).getItem());
    }

    /** Lo mismo, pero en una mesa: si no lo sabe se lo dice, para que no parezca que la receta esta rota. */
    public static boolean mayCraft(ServerPlayer player, Item item) {
        if (knows(player, item)) {
            return true;
        }
        Mind mind = mind(player);
        long now = player.level().getGameTime();
        if (now - mind.warned > 40 || now < mind.warned) {
            mind.warned = now;
            player.displayClientMessage(Component.translatable("pa.saber.no", new ItemStack(item).getHoverName()).withStyle(ChatFormatting.RED), true);
        }
        return false;
    }

    public static boolean mayCraft(ServerPlayer player, Recipe<?> recipe) {
        return mayCraft(player, resultOf(recipe, player.level().registryAccess()).getItem());
    }

    public static boolean hasRead(ServerPlayer player, String tome) {
        return saved(player).getList(READ, Tag.TAG_STRING).contains(StringTag.valueOf(tome));
    }

    /** Con la tecla solo se entiende lo que esta hecho de cosas conocidas: todos los materiales, o mas de dos. Lo demas, en la mesa de investigacion. */
    public static boolean canStudy(Level level, Predicate<Item> known, Item item) {
        List<Ingredient> parts = Ingredients.distinct(level, item);
        long familiar = parts.stream().filter(part -> Arrays.stream(part.getItems()).anyMatch(option -> known.test(option.getItem()))).count();
        return !parts.isEmpty() && (familiar == parts.size() || familiar > FAMILIAR);
    }

    // ------------------------------------------------------------------ aprender

    /** Aprende eso y devuelve cuantas cosas eran nuevas. */
    private static int learn(ServerPlayer player, Collection<Item> items, boolean save) {
        Mind mind = mind(player);
        List<Item> fresh = items.stream().filter(mind.learned::add).toList();
        if (fresh.isEmpty()) {
            return 0;
        }
        if (save) {
            append(player, LEARNED, names(fresh));
        }
        Networking.sendToPlayer(player, new KnowledgePacket(false, fresh, List.of()));
        Set<Item> now = new HashSet<>(fresh);
        RegistryAccess access = player.level().registryAccess();
        player.awardRecipes(player.server.getRecipeManager().getRecipes().stream().filter(recipe -> now.contains(resultOf(recipe, access).getItem())).toList());
        return fresh.size();
    }

    public static void learnAll(ServerPlayer player) {
        learn(player, Tomes.subjects(), true);
    }

    public static void readTome(ServerPlayer player, String tome, Component title) {
        if (hasRead(player, tome)) {
            return;
        }
        append(player, READ, List.of(tome));
        int fresh = learn(player, Tomes.taughtBy(tome), false);
        player.sendSystemMessage(Component.translatable("pa.saber.tomo", title, fresh).withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.3F);
    }

    /** El jugador empezo o termino de mirar el objeto de esa casilla. */
    public static void study(ServerPlayer player, int slot, boolean done) {
        if (slot < 0 || slot >= player.containerMenu.slots.size() || player.isSpectator()) {
            return;
        }
        Item item = player.containerMenu.getSlot(slot).getItem().getItem();
        Mind mind = mind(player);
        long now = player.level().getGameTime();
        if (!done) {
            mind.studying = item;
            mind.since = now;
            return;
        }
        if (item == Items.AIR || item != mind.studying || now - mind.since < STUDY - LAG || Tomes.teaching(item) == null || !canStudy(player.level(), mind.seen::contains, item)) {
            return;
        }
        mind.studying = Items.AIR;
        research(player, item);
    }

    /** Lo aprende del todo, con sus colores. */
    public static void research(ServerPlayer player, Item item) {
        if (learn(player, Tomes.family(item), true) > 0) {
            player.displayClientMessage(Component.translatable("pa.saber.aprendido", new ItemStack(item).getHoverName()).withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag tag = saved(player); // con marca propia: antes de este evento otro mod pudo preguntar si sabe algo, y eso ya crea la etiqueta
        boolean first = !tag.getBoolean(MIGRATED);
        tag.putBoolean(MIGRATED, true);
        MINDS.remove(player.getUUID());
        Mind mind = mind(player);
        if (first) { // el que ya venia jugando no se olvida de lo que hizo, uso o junto
            ServerStatsCounter stats = player.getStats();
            Set<Item> known = new HashSet<>();
            List<Item> seen = new ArrayList<>();
            for (Item item : ForgeRegistries.ITEMS) {
                boolean had = stats.getValue(Stats.ITEM_PICKED_UP, item) > 0 || stats.getValue(Stats.ITEM_USED, item) > 0 || stats.getValue(Stats.ITEM_CRAFTED, item) > 0;
                if (had && Tomes.teaching(item) != null) {
                    known.addAll(Tomes.family(item));
                }
                if (had) {
                    seen.add(item);
                }
            }
            mind.learned.addAll(known);
            mind.seen.addAll(seen);
            append(player, LEARNED, names(known));
            append(player, SEEN, names(seen));
        }
        // el libro de recetas de vanilla tampoco muestra lo que no sabe
        player.resetRecipes(player.server.getRecipeManager().getRecipes().stream().filter(recipe -> player.getRecipeBook().contains(recipe) && !knows(player, recipe)).toList());
        Networking.sendToPlayer(player, new KnowledgePacket(true, List.copyOf(mind.learned), List.copyOf(mind.seen)));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MINDS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        MINDS.clear();
    }

    /** Lo que tuvo alguna vez en el inventario aparece en los buscadores aunque no se pueda hacer. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.tickCount % 20 != 0 || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Mind mind = mind(player);
        List<Item> fresh = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            Item item = player.getInventory().getItem(i).getItem();
            if (item != Items.AIR && mind.seen.add(item)) {
                fresh.add(item);
            }
        }
        if (!fresh.isEmpty()) {
            append(player, SEEN, names(fresh));
            Networking.sendToPlayer(player, new KnowledgePacket(false, List.of(), fresh));
        }
    }
}
