// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tcorigenes.tcorigenes.TCOrigenes;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Modelos de los habitantes de los reinos: assets/tcorigenes/npc/models.json, que sale de tools/npc_models (ahi estan
 * tambien los .bbmodel para abrirlos en Blockbench). Uno por reino y figura: "pater_1_m", "pater_1_f", "pater_1_g"...
 */
public final class NpcModels {
    /** looks: las variantes de piel y pelo que hay, por letra de raza ("h" -> h0, h1...). */
    record Entry(ModelLayerLocation layer, LayerDefinition definition, Map<Character, List<ResourceLocation>> looks) {
    }

    private static Map<String, Entry> entries;

    private NpcModels() {
    }

    static Map<String, Entry> all() {
        if (entries == null) {
            Map<String, Entry> out = new LinkedHashMap<>();
            try (InputStreamReader in = new InputStreamReader(
                    NpcModels.class.getResourceAsStream("/assets/" + TCOrigenes.MOD_ID + "/npc/models.json"), StandardCharsets.UTF_8)) {
                JsonParser.parseReader(in).getAsJsonObject().entrySet().forEach(e -> out.put(e.getKey(), entry(e.getKey(), e.getValue().getAsJsonObject())));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            entries = out;
        }
        return entries;
    }

    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        all().values().forEach(entry -> event.registerLayerDefinition(entry.layer, entry::definition));
    }

    private static Entry entry(String name, JsonObject json) {
        Map<Character, List<ResourceLocation>> looks = new HashMap<>();
        for (JsonElement look : json.getAsJsonArray("looks")) {
            looks.computeIfAbsent(look.getAsString().charAt(0), k -> new ArrayList<>())
                    .add(ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/npc/" + name + "_" + look.getAsString() + ".png"));
        }
        return new Entry(new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "npc_" + name), "main"), bake(json), looks);
    }

    /** En Blockbench y crece para arriba desde el piso; en el juego, para abajo desde y=24 y con x al reves. */
    private static LayerDefinition bake(JsonObject json) {
        Map<String, CubeListBuilder> straight = new HashMap<>();
        Map<String, List<JsonObject>> tilted = new HashMap<>();
        for (JsonElement e : json.getAsJsonArray("cubes")) {
            JsonObject cube = e.getAsJsonObject();
            String bone = cube.get("b").getAsString();
            float[] r = floats(cube.getAsJsonArray("r"));
            if (r[0] == 0 && r[1] == 0 && r[2] == 0) {
                straight.computeIfAbsent(bone, k -> CubeListBuilder.create());
            } else {
                tilted.computeIfAbsent(bone, k -> new ArrayList<>()).add(cube);
            }
        }
        Map<String, float[]> pivots = new HashMap<>();
        for (JsonElement e : json.getAsJsonArray("bones")) {
            pivots.put(e.getAsJsonArray().get(0).getAsString(), floats(e.getAsJsonArray().get(2).getAsJsonArray()));
        }
        for (JsonElement e : json.getAsJsonArray("cubes")) {
            JsonObject cube = e.getAsJsonObject();
            String bone = cube.get("b").getAsString();
            if (!tilted.getOrDefault(bone, List.of()).contains(cube)) {
                addBox(straight.get(bone), cube, pivots.get(bone));
            }
        }
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = new HashMap<>();
        for (JsonElement e : json.getAsJsonArray("bones")) {
            JsonArray bone = e.getAsJsonArray();
            String name = bone.get(0).getAsString();
            String parent = bone.get(1).isJsonNull() ? null : bone.get(1).getAsString();
            float[] at = pivots.get(name);
            float[] from = parent == null ? new float[]{0, 24, 0} : pivots.get(parent);
            PartDefinition part = (parent == null ? mesh.getRoot() : parts.get(parent)).addOrReplaceChild(name,
                    straight.getOrDefault(name, CubeListBuilder.create()), PartPose.offset(from[0] - at[0], from[1] - at[1], at[2] - from[2]));
            parts.put(name, part);
            int n = 0;
            for (JsonObject cube : tilted.getOrDefault(name, List.of())) {
                float[] o = floats(cube.getAsJsonArray("o"));
                float[] r = floats(cube.getAsJsonArray("r"));
                CubeListBuilder box = CubeListBuilder.create();
                addBox(box, cube, o);
                part.addOrReplaceChild(name + "_" + n++, box, PartPose.offsetAndRotation(at[0] - o[0], at[1] - o[1], o[2] - at[2],
                        (float) Math.toRadians(-r[0]), (float) Math.toRadians(-r[1]), (float) Math.toRadians(r[2])));
            }
        }
        return LayerDefinition.create(mesh, json.get("w").getAsInt(), json.get("h").getAsInt());
    }

    private static void addBox(CubeListBuilder out, JsonObject cube, float[] pivot) {
        float[] f = floats(cube.getAsJsonArray("f"));
        float[] s = floats(cube.getAsJsonArray("s"));
        float[] uv = floats(cube.getAsJsonArray("uv"));
        out.texOffs((int) uv[0], (int) uv[1]).mirror(cube.get("m").getAsBoolean())
                .addBox(pivot[0] - f[0] - s[0], pivot[1] - f[1] - s[1], f[2] - pivot[2], s[0], s[1], s[2], new CubeDeformation(cube.get("i").getAsFloat()));
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsFloat();
        }
        return out;
    }
}
