// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Que seres vivos se pueden levantar en brazos: los domesticados por uno mismo y los animales chicos que no lastiman a nadie. Los gatos ajenos, no. */
public final class Liftable {
    private Liftable() {
    }

    public static boolean allows(Player player, Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return true; // lo que no es un ser vivo sigue como estaba
        }
        if (living instanceof OwnableEntity owned && player.getUUID().equals(owned.getOwnerUUID()) || living instanceof AbstractHorse horse && player.getUUID().equals(horse.getOwnerUUID())) {
            return true;
        }
        return false;
    }
}
