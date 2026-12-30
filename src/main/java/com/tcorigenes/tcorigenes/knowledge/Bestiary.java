// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.BestiaryPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Que mobs conoce cada jugador. De los demas, el nombre es un signo de pregunta (client.ClientBestiary). Se conocen pegandoles, tocandolos o muriendo en sus manos; que
 * peguen ellos no alcanza. Se guarda por clase de mob: conocido uno, conocidos todos.
 */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class Bestiary {
    private static final String KEY = "pa_bestiario";
    /** Los de vanilla los conoce cualquiera, menos estos. */
    private static final Set<EntityType<?>> LEGENDS = Set.of(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN, EntityType.ELDER_GUARDIAN);

    private Bestiary() {
    }

    /** Si hay algo que averiguar de el. La gente de los reinos no entra. */
    public static boolean isStrange(Entity entity) {
        return entity instanceof Mob && !(entity instanceof FactionNpcEntity) && isStrange(entity.getType());
    }

    private static boolean isStrange(EntityType<?> type) {
        return LEGENDS.contains(type) || !"minecraft".equals(ForgeRegistries.ENTITY_TYPES.getKey(type).getNamespace());
    }

    private static ListTag known(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        ListTag known = kept.getList(KEY, Tag.TAG_STRING);
        kept.put(KEY, known);
        return known;
    }

    private static void meet(Entity who, Entity mob) {
        if (who instanceof ServerPlayer player && mob != null && isStrange(mob)) {
            learn(player, List.of(mob.getType()));
        }
    }

    private static int learn(ServerPlayer player, Iterable<EntityType<?>> types) {
        ListTag known = known(player);
        List<EntityType<?>> fresh = new ArrayList<>();
        for (EntityType<?> type : types) {
            StringTag name = StringTag.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type).toString());
            if (!known.contains(name)) {
                known.add(name);
                fresh.add(type);
            }
        }
        if (!fresh.isEmpty()) {
            Networking.sendToPlayer(player, new BestiaryPacket(false, fresh));
        }
        return fresh.size();
    }

    /** Todos, para probar. */
    public static int learnAll(ServerPlayer player) {
        return learn(player, ForgeRegistries.ENTITY_TYPES.getValues().stream().filter(Bestiary::isStrange).toList());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        meet(event.getSource().getEntity(), event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTouch(PlayerInteractEvent.EntityInteract event) {
        meet(event.getEntity(), event.getTarget());
    }

    /** Aunque se la cancelen: con PlayerRevive, caer es quedar tirado esperando ayuda. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        meet(event.getEntity(), event.getSource().getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<EntityType<?>> known = new ArrayList<>();
            known(player).forEach(name -> EntityType.byString(name.getAsString()).ifPresent(known::add));
            Networking.sendToPlayer(player, new BestiaryPacket(true, known));
        }
    }
}
