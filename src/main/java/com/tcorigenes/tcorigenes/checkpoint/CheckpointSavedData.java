// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.checkpoint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Lista de puntos de guardado compartida por TODO el mundo (no por dimension): se guarda en el overworld. */
public final class CheckpointSavedData extends SavedData {
    private static final String KEY = "tcorigenes_checkpoints";

    final List<Checkpoint> checkpoints = new ArrayList<>();
    /** El save inicial de ESTE mundo. Antes habia uno solo para todos: salir de un mundo sin camas lo pisaba con el principio de otro. */
    UUID initialId;
    /** Proximo numero de save que se le asigna a un punto de guardado nuevo. */
    int nextNumber = 1;
    /** Tick (overworld) del ultimo save de cama creado: cooldown entre saves. Long.MIN_VALUE = ninguno. */
    long lastSaveTick = Long.MIN_VALUE;
    /** Cama que es el punto de guardado vigente de cada jugador (la ultima que coloco): "dim|pos". */
    final Map<UUID, String> saveBed = new HashMap<>();
    /** Desde cuando se espera en cada cama nueva ("dim|pos" -> tick) para poder guardar en ella. */
    final Map<String, Long> bedPlacedAt = new HashMap<>();
    /** Camas colocadas que su dueño todavia no toco ("dim|pos" -> dueño): recien al hacerles click derecho pasan a ser su punto de guardado. */
    final Map<String, UUID> newBeds = new HashMap<>();

    public static CheckpointSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CheckpointSavedData::load, CheckpointSavedData::new, KEY);
    }

    private static CheckpointSavedData load(CompoundTag tag) {
        CheckpointSavedData data = new CheckpointSavedData();
        ListTag list = tag.getList("checkpoints", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            data.checkpoints.add(Checkpoint.load(list.getCompound(i)));
        }
        data.initialId = tag.hasUUID("initial_id") ? tag.getUUID("initial_id") : null;
        data.nextNumber = Math.max(1, tag.getInt("next_number"));
        // saves de antes de que existiera la numeracion: se numeran por orden de creacion
        List<Checkpoint> unnumbered = new ArrayList<>();
        for (Checkpoint checkpoint : data.checkpoints) {
            if (checkpoint.number > 0) {
                data.nextNumber = Math.max(data.nextNumber, checkpoint.number + 1);
            } else {
                unnumbered.add(checkpoint);
            }
        }
        unnumbered.sort(Comparator.comparingLong(c -> c.placedAtTick));
        for (Checkpoint checkpoint : unnumbered) {
            checkpoint.number = data.nextNumber++;
        }
        if (tag.contains("last_save")) {
            data.lastSaveTick = tag.getLong("last_save");
        }
        ListTag saveBeds = tag.getList("save_beds", Tag.TAG_COMPOUND);
        for (int i = 0; i < saveBeds.size(); i++) {
            data.saveBed.put(saveBeds.getCompound(i).getUUID("o"), saveBeds.getCompound(i).getString("k"));
        }
        ListTag newBeds = tag.getList("new_beds", Tag.TAG_COMPOUND);
        for (int i = 0; i < newBeds.size(); i++) {
            data.newBeds.put(newBeds.getCompound(i).getString("k"), newBeds.getCompound(i).getUUID("o"));
        }
        ListTag beds = tag.getList("beds", Tag.TAG_COMPOUND);
        for (int i = 0; i < beds.size(); i++) {
            data.bedPlacedAt.put(beds.getCompound(i).getString("k"), beds.getCompound(i).getLong("t"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Checkpoint checkpoint : this.checkpoints) {
            list.add(checkpoint.save(new CompoundTag()));
        }
        tag.put("checkpoints", list);
        if (this.initialId != null) {
            tag.putUUID("initial_id", this.initialId);
        }
        tag.putInt("next_number", this.nextNumber);
        if (this.lastSaveTick != Long.MIN_VALUE) {
            tag.putLong("last_save", this.lastSaveTick);
        }
        ListTag beds = new ListTag();
        this.bedPlacedAt.forEach((k, t) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("k", k);
            entry.putLong("t", t);
            beds.add(entry);
        });
        tag.put("beds", beds);
        ListTag saveBeds = new ListTag();
        this.saveBed.forEach((owner, key) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("o", owner);
            entry.putString("k", key);
            saveBeds.add(entry);
        });
        tag.put("save_beds", saveBeds);
        ListTag newBeds = new ListTag();
        this.newBeds.forEach((key, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("k", key);
            entry.putUUID("o", owner);
            newBeds.add(entry);
        });
        tag.put("new_beds", newBeds);
        return tag;
    }
}
