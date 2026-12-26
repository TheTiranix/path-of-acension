// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Cuanto dura el dia en cada dimension (pedido de alejandr0). El dia sigue teniendo 24000 pasos, que es con lo que cuentan el juego, /time y los demas mods: lo que
 * cambia es cada cuantos ticks se da uno. En vanilla todas las dimensiones leen la hora del Overworld; aca cada una lleva la suya (OwnClockMixin), porque si no
 * alargar una las alargaria a todas. El Aether ya traia su propio reloj y no se toca.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class DayClock extends SavedData {
    /** Ticks de un dia del Overworld: 40 minutos. */
    public static final long DAY = 48000;
    private static final String NAME = "tcorigenes_clock";

    /** La hora de una dimension que no es el Overworld. */
    public interface Own {
        void tcorigenes$start(long time);
    }

    private final ServerLevel level;
    private final long start;

    private DayClock(ServerLevel level, long start) {
        this.level = level;
        this.start = start;
    }

    /** Overworld 40 minutos, Ashen Realm 80, las demas los 20 de siempre. */
    private static int pace(ResourceKey<Level> dimension) {
        return dimension == Level.OVERWORLD ? 2 : dimension == AshenWeather.ASHEN ? 4 : 1;
    }

    /** Si en este tick la hora da un paso. Da lo mismo en el servidor y en el cliente, asi el sol no vibra. */
    public static boolean advances(Level level) {
        return level.getGameTime() % pace(level.dimension()) == 0;
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.getLevelData().getClass() == DerivedLevelData.class) {
            long shared = level.getServer().overworld().getDayTime(); // la primera vez sigue desde la hora que compartian
            DayClock clock = level.getDataStorage().computeIfAbsent(tag -> new DayClock(level, tag.getLong("time")), () -> new DayClock(level, shared), NAME);
            ((Own) level.getLevelData()).tcorigenes$start(clock.start);
        }
    }

    /** El Overworld lo mueve el juego (ServerClockMixin). */
    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.START && event.level instanceof ServerLevel level && level.getLevelData().getClass() == DerivedLevelData.class
                && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) && advances(level)) {
            level.setDayTime(level.getDayTime() + 1);
        }
    }

    @Override
    public boolean isDirty() {
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("time", level.getDayTime());
        return tag;
    }
}
