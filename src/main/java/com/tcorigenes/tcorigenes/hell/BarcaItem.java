// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Llama a la barca y sube a su dueño: sobre cualquier liquido o suelo, o delante del jugador si abajo solo hay vacio. El objeto no se gasta y cada uno tiene una sola barca. */
public class BarcaItem extends LegendarioItem {
    /** Mas largo que la mano: desde una orilla alta no se llega a tocar la lava. */
    private static final double REACH = 10.0;

    public BarcaItem() {
        super(4);
    }

    private static HitResult clip(Level level, Player player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot()), ahead = player.position().add(look.scale(2.5));
        HitResult hit = clip(level, player, player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(REACH)));
        if (hit.getType() == HitResult.Type.MISS) { // mirando a lo lejos: lo que haya delante, hacia abajo
            hit = clip(level, player, ahead.add(0.0, 0.5, 0.0), ahead.subtract(0.0, REACH, 0.0));
        }
        if (hit.getType() == HitResult.Type.MISS && !BarcaEntity.overVoid(level, ahead.x, ahead.z)) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 at = hit.getType() == HitResult.Type.MISS ? ahead : hit.getLocation();
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer owner)) {
            return InteractionResultHolder.success(stack);
        }
        boolean lake = level.dimension() == DimensionTravelCommand.HELL && HellShape.lake(player.getX(), player.getZ());
        if (!lake && !player.isCreative() && !HellEvents.beaten(owner, HellEvents.CARONTE)) { // mientras el viva, solo navega en su lago
            player.displayClientMessage(Component.translatable("tcorigenes.hell.boat_owned"), true);
            return InteractionResultHolder.fail(stack);
        }
        Vec3 spot = null;
        for (double d = 0.0; d <= 5.0 && spot == null; d += 0.5) { // desde una orilla no entra justo donde se apunta: se la empuja hacia adelante
            Vec3 next = at.add(look.scale(d));
            spot = level.noCollision(ModEntityTypes.BARCA_DE_CARONTE.get().getAABB(next.x, next.y + 0.05, next.z)) ? next : null;
        }
        BarcaEntity boat = spot == null ? null : ModEntityTypes.BARCA_DE_CARONTE.get().create(server);
        if (boat == null) {
            player.displayClientMessage(Component.translatable("tcorigenes.hell.boat_room"), true);
            return InteractionResultHolder.fail(stack);
        }
        boat.moveTo(spot.x, spot.y + 0.05, spot.z, player.getYRot(), 0.0F);
        boat.setOwner(player.getUUID());
        for (BarcaEntity old : server.getEntities(ModEntityTypes.BARCA_DE_CARONTE.get(), b -> player.getUUID().equals(b.owner()))) {
            old.vanish();
        }
        server.addFreshEntity(boat);
        player.startRiding(boat, true); // directo arriba: llamarla desde la orilla de un lago de lava y tener que saltar seria una trampa
        level.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 2.0F, 0.6F);
        player.getCooldowns().addCooldown(this, 30);
        return InteractionResultHolder.consume(stack);
    }
}
