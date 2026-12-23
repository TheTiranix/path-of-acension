// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.google.gson.Gson;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.server.level.ServerLevel;

/** De que se habla y con quien: data/tcorigenes/charlas.json, que escribe tools/gen_npc_lines.py junto con los textos. */
public final class Talks {
    /** quien: caracter, reino, oficio, raza o momento (ver suits). efecto: lo que mueve el vinculo cada respuesta. */
    record Topic(String id, String quien, int[] efecto) {
    }

    record Favor(String quien, String item, int cantidad) {
    }

    record Book(List<Topic> temas, List<Favor> favores, List<String> entre, int rumores, int chistes) {
    }

    static final Book BOOK;

    static {
        try (Reader in = new InputStreamReader(Objects.requireNonNull(Talks.class.getResourceAsStream("/data/tcorigenes/charlas.json")), StandardCharsets.UTF_8)) {
            BOOK = new Gson().fromJson(in, Book.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Talks() {
    }

    static String job(FactionNpcEntity npc) {
        return switch (npc.job()) {
            case CITIZEN -> "vecino";
            case GUARD, SENTRY, MAGE, GUNNER, WATCH -> "guardia";
            case ARCHER -> "arquero";
            case HEALER -> "medico";
            case BUILDER -> "constructor";
        };
    }

    static boolean isMoment(String who) {
        return who.equals("noche") || who.equals("lluvia") || who.equals("roto");
    }

    static boolean suits(String who, FactionNpcEntity npc) {
        return switch (who) {
            case "todos" -> true;
            case "noche" -> npc.level().dimensionType().hasSkyLight() && npc.level().isNight();
            case "lluvia" -> npc.level().isRaining() && npc.level().dimensionType().hasSkyLight();
            case "roto" -> npc.level() instanceof ServerLevel level && Repairs.isDamaged(level, npc.blockPosition());
            default -> who.equals(npc.mind().personality().id()) || who.equals(npc.getKingdom().id()) || who.equals(job(npc))
                    || who.equals("guardia") && npc.isArcher() || who.equals(npc.getPeople().name().toLowerCase(Locale.ROOT));
        };
    }
}
