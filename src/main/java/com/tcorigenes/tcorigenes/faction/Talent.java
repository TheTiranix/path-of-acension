// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.Random;
import java.util.UUID;

/** En que se destaca cada habitante. Sale de quien es, asi que no cambia; ademas nadie es exactamente igual a otro. */
public enum Talent {
    PAREJO(0, 0, 0, 0, 0.04F),
    DURO(0.30, -0.03, 0, -0.04, 0.02F),
    FUERTE(0.05, 0.25, 0, -0.02, 0.04F),
    VELOZ(-0.08, 0, 0.12, 0.04, 0.12F),
    DIESTRO(0, 0.05, 0.02, 0.18, 0.14F),
    ESQUIVO(-0.10, 0, 0.06, 0.06, 0.45F);

    /** Cuanto se aparta de lo normal, sin contar el talento. */
    private static final double SPREAD = 0.08;

    final double health;
    final double attack;
    final double speed;
    final double haste;
    /** Con que ganas se corre del camino de un golpe, de 0 a 1. */
    public final float dodge;

    Talent(double health, double attack, double speed, double haste, float dodge) {
        this.health = health;
        this.attack = attack;
        this.speed = speed;
        this.haste = haste;
        this.dodge = dodge;
    }

    public static Talent of(UUID id) {
        int roll = Math.floorMod(id.hashCode() >>> 7, 20);
        return roll < 8 ? PAREJO : roll < 11 ? DURO : roll < 14 ? FUERTE : roll < 16 ? VELOZ : roll < 18 ? DIESTRO : ESQUIVO;
    }

    public static Talent of(FactionNpcEntity npc) {
        return of(npc.getUUID());
    }

    /** {vida, ataque, paso} de ese habitante respecto de uno comun. */
    static double[] bonus(UUID id) {
        Talent talent = of(id);
        Random own = new Random(id.getLeastSignificantBits());
        return new double[] {talent.health + spread(own), talent.attack + spread(own), talent.speed + spread(own) * 0.4};
    }

    private static double spread(Random own) {
        return (own.nextDouble() * 2.0 - 1.0) * SPREAD;
    }
}
