// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.checkpoint;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.block.PlayerRespawnBlock;
import com.tcorigenes.tcorigenes.core.Bedtime;
import com.tcorigenes.tcorigenes.core.SleepDebt;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.OpenCheckpointScreenPacket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Sistema de "puntos de guardado": el respawn ya no depende de la ultima cama en la que dormiste (eso se
 * ignora a proposito, ver README), sino de una lista COMPARTIDA de camas que los jugadores colocaron.
 * <p>
 * El punto se crea cuando el jugador SE DUERME DE VERDAD en la cama (no al colocarla): asi no se puede
 * generar puntos de guardado a lo loco solo llevando camas encima, hace falta que sea de noche/tormenta
 * y sin monstruos cerca, como cualquier cama vanilla. Las camas anteriores DEL MISMO JUGADOR siguen siendo
 * validas durante 1 dia entero (24000 ticks) mas: recien despues de eso dejan de estar en la lista. Romper
 * la cama de un punto de guardado lo invalida al toque. Todo el mundo puede reaparecer/ser revivido en
 * CUALQUIER punto activo de la lista (no solo el propio), eligiendolo con {@code /respawnpoint}.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class CheckpointManager {
    /** Espera de una cama nueva, desde que se la toca por primera vez: 10 minutos. */
    private static final long NEW_BED_WAIT_TICKS = 12000;
    /** La primera cama de cada jugador, por unica vez: 2 minutos. */
    private static final long FIRST_BED_WAIT_TICKS = 2400;
    /** Cooldown entre saves de cama (pedido de alejandr0): 10 minutos. Como solo se guarda durmiendo y al dormir se pasa la noche, en la practica es "hay que esperar a la siguiente". */
    private static final long SAVE_COOLDOWN_TICKS = 12000;
    private static final String PREFERRED_KEY = "tc_preferred_checkpoint";

    /** Quien esta durmiendo AHORA MISMO (segun el ultimo tick chequeado), para detectar el momento
     *  exacto en que empieza a dormir (isSleeping() pasa de false a true) sin duplicar el punto de
     *  guardado en cada tick mientras sigue dormido. */
    private static final Set<UUID> SLEEPING_NOW = new HashSet<>();

    /** Quienes estan eligiendo que save cargar: el mundo sigue corriendo atras y lo van a perder igual, asi que hasta que se cargue nada los lastima. */
    private static final Set<UUID> LOADING = new HashSet<>();

    private CheckpointManager() {
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (LOADING.contains(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    /** No se cargo ningun save (no eligio, o fallo): se queda en este mundo, y ahi si lo lastiman. */
    public static void staysHere(ServerPlayer player) {
        LOADING.remove(player.getUUID());
    }

    /** Mismo motivo que WorldRestoreManager#onServerStarting: SLEEPING_NOW es estatico y sobrevive
     *  a que el server se frene (el juego sigue vivo). Sin este reset, un jugador que quedara
     *  marcado "durmiendo" justo cuando el mundo anterior se cerro podria no generar su primer
     *  punto de guardado nuevo hasta despertarse y volver a dormir una segunda vez. */
    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        SLEEPING_NOW.clear();
        LOADING.clear();
    }

    /** Cooperativo: alcanza con UN jugador durmiendo para pasar la noche (y guardar). */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        event.getServer().getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE)
                .set(0, event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        boolean sleepingNow = player.isSleeping();
        boolean wasSleeping = SLEEPING_NOW.contains(player.getUUID());
        if (sleepingNow && !wasSleeping) {
            SLEEPING_NOW.add(player.getUUID());
            if (!SleepDebt.isFainted(player)) {
                Bedtime.lieDown(player); // cuando termina de acostarse, abre la pantalla
            }
        } else if (!sleepingNow && wasSleeping) {
            SLEEPING_NOW.remove(player.getUUID());
        }
    }

    /** Devuelve si la abrio. La abre ANTES de crear nada (ver README/pedido): recien si el jugador elige
     *  "guardar aca" se crea el punto y arranca la copia del mundo (ChooseCheckpointPacket). */
    public static boolean openCheckpointScreen(ServerPlayer player) {
        if (player.getServer() != null && player.getSleepingPos().isPresent()
                && !isSaveBed(player, player.getSleepingPos().get())) {
            player.displayClientMessage(Component.translatable("pa.msg.69a3cef623")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        long wait = player.getServer() == null ? 0 : player.getSleepingPos().map(bed -> newBedWait(player, bed)).orElse(0L);
        if (wait > 0) { // en una cama nueva todavia no se puede guardar: que duerma y listo
            player.displayClientMessage(Component.translatable("pa.msg.6f210f3e3a", describeTicks(wait)).withStyle(ChatFormatting.RED), true);
            return false;
        }
        sendCheckpointScreen(player, false);
        return true;
    }

    /** Al entrar al mundo (singleplayer), si hay saves de cama se ofrece cargarlos; sin saves de
     *  cama no aparece nada y el mundo entra y se guarda normal. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null
                || !player.getServer().isSingleplayer()) {
            return;
        }
        MinecraftServer server = player.getServer();
        boolean fallen = server.isSingleplayerOwner(player.getGameProfile()) && (player.isDeadOrDying() || PlayerReviveBridge.isDown(player));
        if (fallen) {
            // Cuando cae el grupo entero el mundo se cierra con el jugador muerto. Si entra muerto, la pantalla de muerte tapa la de elegir save y al segundo
            // cuenta otra vez como grupo caido (WorldRestoreManager) y vuelve al menu: un bucle sin salida.
            PlayerReviveBridge.clear(player);
            player.deathTime = 0;
            player.setHealth(player.getMaxHealth());
        }
        CheckpointSavedData data = CheckpointSavedData.get(server);
        if (CheckpointSnapshotter.initialPath(server) == null) {
            // Primera vez que se entra al mundo con el mod: save inicial automatico, al que se vuelve
            // si el grupo cae antes de guardar en ninguna cama.
            if (data.initialId == null) {
                data.initialId = UUID.randomUUID();
                data.setDirty();
            }
            CheckpointSnapshotter.takeSnapshotAsync(server, data.initialId);
        }
        if (WorldRestoreManager.consumeSkipNextLoadScreen(server)) {
            player.sendSystemMessage(Component.translatable("pa.msg.0b34a60545").withStyle(ChatFormatting.GOLD));
        } else if (!active(server).isEmpty()) {
            sendCheckpointScreen(player, true);
            return;
        } else {
            player.sendSystemMessage(Component.translatable("pa.msg.d18417f369").withStyle(ChatFormatting.GOLD));
        }
        if (fallen) { // sigue en este mundo: reaparece como en cualquier muerte, no donde cayo
            server.tell(new TickTask(server.getTickCount(), () -> teleportToCheckpoint(player, pickFor(player))));
        }
    }

    private static void sendCheckpointScreen(ServerPlayer player, boolean loadMode) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        if (loadMode) {
            LOADING.add(player.getUUID());
        }
        UUID preferred = preferredIdFor(player);
        List<OpenCheckpointScreenPacket.CheckpointEntry> entries = new ArrayList<>();
        for (Checkpoint checkpoint : active(server)) {
            String ownerName = server.getPlayerList().getPlayers().stream()
                    .filter(p -> p.getUUID().equals(checkpoint.owner)).findFirst()
                    .map(p -> p.getName().getString())
                    .orElseGet(() -> checkpoint.owner.toString().substring(0, 8));
            entries.add(new OpenCheckpointScreenPacket.CheckpointEntry(
                    checkpoint.id, ownerName, checkpoint.dimension.location().toString(), checkpoint.pos,
                    checkpoint.id.equals(preferred), checkpoint.number(), checkpoint.day()));
        }
        Networking.sendToPlayer(player,
                new OpenCheckpointScreenPacket(entries, loadMode));
    }

    /** El id preferido guardado del jugador (aunque ya no este activo); null si nunca eligio ninguno. */
    private static UUID preferredIdFor(ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return persisted.hasUUID(PREFERRED_KEY) ? persisted.getUUID(PREFERRED_KEY) : null;
    }

    private static String bedKey(ResourceKey<Level> dimension, BlockPos pos) {
        return dimension.location() + "|" + pos.asLong();
    }

    /** La misma para las dos mitades: la de los pies. */
    private static String bedKey(Level level, BlockPos pos, BlockState bed) {
        boolean head = bed.hasProperty(BedBlock.PART) && bed.hasProperty(BedBlock.FACING) && bed.getValue(BedBlock.PART) == BedPart.HEAD;
        return bedKey(level.dimension(), head ? pos.relative(bed.getValue(BedBlock.FACING).getOpposite()) : pos);
    }

    /** Colocar una cama no cambia nada todavia (pedido de alejandr0): solo se anota de quien es. */
    @SubscribeEvent
    public static void onBedPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getPlacedBlock().is(BlockTags.BEDS)
                || player.getServer() == null) {
            return;
        }
        CheckpointSavedData data = CheckpointSavedData.get(player.getServer());
        data.newBeds.put(bedKey(player.level(), event.getPos(), event.getPlacedBlock()), player.getUUID());
        data.setDirty();
    }

    /** El primer click derecho en una cama que coloco: pasa a ser su punto de guardado, la anterior deja de serlo y empieza la espera para guardar en ella. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBedUsed(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) {
            return;
        }
        BlockState state = player.level().getBlockState(event.getPos());
        if (!state.is(BlockTags.BEDS)) {
            return;
        }
        CheckpointSavedData data = CheckpointSavedData.get(player.getServer());
        String key = bedKey(player.level(), event.getPos(), state);
        if (!data.newBeds.remove(key, player.getUUID())) {
            return;
        }
        String previous = data.saveBed.put(player.getUUID(), key);
        data.bedPlacedAt.put(key, player.level().getGameTime() - (previous == null ? NEW_BED_WAIT_TICKS - FIRST_BED_WAIT_TICKS : 0));
        data.setDirty();
        player.displayClientMessage(Component.translatable(previous != null ? "pa.m.newbed_replace" : "pa.m.newbed_first")
                .withStyle(ChatFormatting.GOLD), false);
    }

    /** Cuantos ticks faltan para poder guardar en esa cama, si es nueva. */
    private static long newBedWait(ServerPlayer player, BlockPos bedPos) {
        String prefix = player.level().dimension().location() + "|";
        long now = player.level().getGameTime(), wait = 0;
        for (var entry : CheckpointSavedData.get(player.getServer()).bedPlacedAt.entrySet()) {
            if (entry.getKey().startsWith(prefix) && BlockPos.of(Long.parseLong(entry.getKey().substring(prefix.length()))).distManhattan(bedPos) <= 1) {
                wait = Math.max(wait, NEW_BED_WAIT_TICKS - (now - entry.getValue()));
            }
        }
        return wait;
    }

    /** Solo la ultima cama que colocaste (y tocaste) sirve para guardar; sin ninguna registrada (camas de antes del cambio), cualquiera. */
    private static boolean isSaveBed(ServerPlayer player, BlockPos bedPos) {
        String key = CheckpointSavedData.get(player.getServer()).saveBed.get(player.getUUID());
        if (key == null) {
            return true;
        }
        String prefix = player.level().dimension().location() + "|";
        if (!key.startsWith(prefix)) {
            return false;
        }
        return BlockPos.of(Long.parseLong(key.substring(prefix.length()))).distManhattan(bedPos) <= 1;
    }

    /** Crea un save de cama nuevo, o si replaceId != null SOBRESCRIBE ese. Respeta el cooldown de 10 minutos
     *  entre saves y los 10 minutos de una cama nueva. */
    public static void createCheckpoint(ServerPlayer player, BlockPos bedPos, UUID replaceId) {
        createCheckpoint(player, bedPos, replaceId, false);
    }

    /** Jugadores a los que /forcesave les abrio la pantalla: su proxima eleccion guarda donde estan parados, sin cama ni esperas. */
    private static final Set<UUID> FORCED_SAVE = new HashSet<>();

    /** Pedido de alejandr0: comando para abrir la interfaz de guardado pasando todas las restricciones (cama, espera de
     *  10 minutos entre saves y de 10 en una cama nueva). */
    public static void openForcedSaveScreen(ServerPlayer player) {
        FORCED_SAVE.add(player.getUUID());
        sendCheckpointScreen(player, false);
    }

    /** true (y consume la marca) si la proxima eleccion de este jugador es un guardado forzado. */
    public static boolean consumeForcedSave(ServerPlayer player) {
        return FORCED_SAVE.remove(player.getUUID());
    }

    public static void createCheckpoint(ServerPlayer player, BlockPos bedPos, UUID replaceId, boolean force) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        CheckpointSavedData data = CheckpointSavedData.get(server);
        long now = server.overworld().getGameTime();
        if (!force && data.lastSaveTick != Long.MIN_VALUE && now - data.lastSaveTick < SAVE_COOLDOWN_TICKS) {
            player.displayClientMessage(Component.translatable("pa.msg.33d9d9cfa9")
                    .withStyle(ChatFormatting.RED), false);
            return;
        }
        long wait = force ? 0 : newBedWait(player, bedPos);
        if (wait > 0) {
            player.displayClientMessage(Component.translatable("pa.msg.6f210f3e3a", describeTicks(wait)).withStyle(ChatFormatting.RED), false);
            return;
        }
        if (replaceId != null) {
            data.checkpoints.removeIf(c -> c.id.equals(replaceId));
            CheckpointSnapshotter.deleteSnapshot(server, replaceId);
        }
        Checkpoint created = new Checkpoint(UUID.randomUUID(), player.getUUID(), player.level().dimension(),
                bedPos.immutable(), now);
        created.number = data.nextNumber++;
        created.day = server.overworld().getDayTime() / 24000L + 1L;
        data.checkpoints.add(created);
        data.lastSaveTick = now;
        data.setDirty();
        CheckpointSnapshotter.takeSnapshotAsync(server, created.id);
        setPreferred(player, created.id); // el que acabas de crear pasa a ser tu preferido
        player.displayClientMessage(Component.translatable(replaceId != null ? "pa.m.save_overwritten" : "pa.m.save_new").withStyle(ChatFormatting.GOLD), false);
    }

    private static String describeTicks(long ticks) {
        long seconds = ticks / 20;
        return (seconds / 60) + " min " + (seconds % 60) + " s";
    }

    @SubscribeEvent
    public static void onRespawnBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getPlacedBlock().is(ModBlocks.PLAYER_RESPAWN_BLOCK.get())) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        if (!hasActiveNear(server, player.level().dimension(), event.getPos(),
                PlayerRespawnBlock.MAX_RANGE_TO_CHECKPOINT)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("pa.msg.ec90370c1e").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    public static void onBedBroken(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getState().is(BlockTags.BEDS)) {
            return;
        }
        MinecraftServer server = level.getServer();
        CheckpointSavedData data = CheckpointSavedData.get(server);
        if (data.newBeds.remove(bedKey(level, event.getPos(), event.getState())) != null) {
            data.setDirty();
        }
        List<Checkpoint> removed = new ArrayList<>();
        data.checkpoints.removeIf(checkpoint -> {
            boolean match = checkpoint.dimension.equals(level.dimension()) && checkpoint.pos.equals(event.getPos());
            if (match) {
                removed.add(checkpoint);
            }
            return match;
        });
        if (!removed.isEmpty()) {
            data.setDirty();
            removed.forEach(checkpoint -> CheckpointSnapshotter.deleteSnapshot(server, checkpoint.id));
        }
    }

    /** Cada 5 minutos: saca de la lista (y borra su copia del mundo) los puntos que ya vencieron del
     *  todo, para no acumular snapshots viejos para siempre. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || server.getTickCount() % (20 * 60 * 5) != 0) {
            return;
        }
        CheckpointSavedData data = CheckpointSavedData.get(server);
        long now = server.overworld().getGameTime();
        List<Checkpoint> expired = new ArrayList<>();
        data.checkpoints.removeIf(checkpoint -> {
            boolean expiredNow = !checkpoint.isActive(now);
            if (expiredNow) {
                expired.add(checkpoint);
            }
            return expiredNow;
        });
        if (!expired.isEmpty()) {
            data.setDirty();
            expired.forEach(checkpoint -> CheckpointSnapshotter.deleteSnapshot(server, checkpoint.id));
        }
    }

    /** Sin espera ni fantasma: cualquier respawn "de verdad" (desangrado del todo, te rendiste, o
     *  PlayerRevive no esta instalado) va al punto de guardado, no al spawn del mundo. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            teleportToCheckpoint(player, pickFor(player));
        }
    }

    /** Cuanto se perderia al volver a entrar: lo jugado desde el ultimo save. 0 si no hay ninguno, que el mundo sigue donde quedo. */
    public static long unsavedTicks(MinecraftServer server) {
        return active(server).isEmpty() ? 0 : server.overworld().getGameTime() - CheckpointSavedData.get(server).lastSaveTick;
    }

    /** Todos los puntos activos ahora mismo, mas nuevo primero. */
    public static List<Checkpoint> active(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        List<Checkpoint> list = new ArrayList<>();
        for (Checkpoint checkpoint : CheckpointSavedData.get(server).checkpoints) {
            if (checkpoint.isActive(now)) {
                list.add(checkpoint);
            }
        }
        list.sort(Comparator.comparingLong((Checkpoint c) -> c.placedAtTick).reversed());
        return list;
    }

    /** True si hay al menos un punto de guardado activo a `range` bloques de `pos` en esa dimension. */
    public static boolean hasActiveNear(MinecraftServer server, ResourceKey<Level> dimension,
                                        BlockPos pos, double range) {
        for (Checkpoint checkpoint : active(server)) {
            if (checkpoint.dimension.equals(dimension) && Math.sqrt(checkpoint.pos.distSqr(pos)) <= range) {
                return true;
            }
        }
        return false;
    }

    public static void setPreferred(Player player, UUID checkpointId) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putUUID(PREFERRED_KEY, checkpointId);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** El punto preferido del jugador si sigue activo; si no, el mas nuevo de todos; null si no hay ninguno. */
    public static Checkpoint pickFor(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return null;
        }
        List<Checkpoint> activeList = active(server);
        if (activeList.isEmpty()) {
            return null;
        }

        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.hasUUID(PREFERRED_KEY)) {
            UUID preferred = persisted.getUUID(PREFERRED_KEY);
            for (Checkpoint checkpoint : activeList) {
                if (checkpoint.id.equals(preferred)) {
                    return checkpoint;
                }
            }
        }
        return activeList.get(0);
    }

    /** Aparece/revive al jugador en el punto de guardado, sano y en modo supervivencia. Si no hay ninguno,
     *  se usa el spawn del mundo (ultimo recurso, no deberia pasar si ya se coloco alguna cama). */
    public static void teleportToCheckpoint(ServerPlayer player, Checkpoint checkpoint) {
        ServerLevel level;
        BlockPos pos;
        if (checkpoint != null) {
            level = player.getServer().getLevel(checkpoint.dimension);
            pos = checkpoint.pos.above();
            if (level == null) {
                level = player.serverLevel();
                pos = level.getSharedSpawnPos();
            }
        } else {
            level = player.getServer().overworld();
            pos = level.getSharedSpawnPos();
        }
        if (player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
            player.setGameMode(GameType.SURVIVAL);
        }
        player.teleportTo(level, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.clearFire();
        player.removeAllEffects();
    }
}
