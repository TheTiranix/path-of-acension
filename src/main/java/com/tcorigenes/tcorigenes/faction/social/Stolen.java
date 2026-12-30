// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import com.tcorigenes.tcorigenes.faction.realm.War;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.compat.CuriosCompat;
import com.tcorigenes.tcorigenes.core.Stealth;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Outposts;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/**
 * Lo robado queda marcado con el reino de donde salio, tambien adentro de una bolsa o una mochila y en lo que se fabrique con eso adentro de la ciudad. Un
 * guardia que lo tenga cerca un rato se da cuenta. La marca se va sola a mas de 100 bloques de la ciudad o de la avanzada.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Stolen {
    public static final String MARK = "pa_robado";
    /** En el objeto tirado: era de un habitante que murio. */
    private static final String OWNED = "pa_de_un_muerto";
    private static final TagKey<Block> VALUABLE = TagKey.create(Registries.BLOCK, new ResourceLocation("tcorigenes", "valuables"));
    /** Cultivos, fardos y demas comida que crece o se guarda en bloques. */
    private static final TagKey<Block> FOOD = TagKey.create(Registries.BLOCK, new ResourceLocation("tcorigenes", "kingdom_food"));
    private static final int FAR = 100;
    /** Hasta donde un guardia alcanza a mirar lo que lleva alguien, y cuanto tarda en darse cuenta (de a medio segundo). */
    private static final double NEAR = 7.0;
    private static final int SURE = 100;
    private static final int LOOK = 12;
    private static final int DEPTH = 4;

    /** De que reino es lo que lleva robado cada jugador; se revisa cada dos segundos. */
    private static final Map<UUID, Kingdom> CARRY = new HashMap<>();
    private static final Map<UUID, Integer> SUSPICION = new HashMap<>();

    /** El ultimo bloque valioso que rompieron: lo que suelta aparece en ese mismo momento. */
    @Nullable
    private static BlockPos broken;
    private static long brokenAt;
    @Nullable
    private static Kingdom brokenFrom;

    private Stolen() {
    }

    // ------------------------------------------------------------------ marcar

    static void mark(ItemStack stack, Kingdom kingdom) {
        if (!stack.isEmpty()) {
            stack.getOrCreateTag().putString(MARK, kingdom.id());
        }
    }

    /** Despues de la moneda (CoinflipManager), que puede cambiar todo el botin. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) {
            return;
        }
        PrivateChestBlockEntity chest = Crimes.opened(player);
        Kingdom kingdom = chest == null ? null : Kingdom.byId(chest.getKingdom());
        if (kingdom != null && chest.isOpenFor(player)) {
            for (Slot slot : event.getContainer().slots) {
                if (slot.container != player.getInventory()) {
                    mark(slot.getItem(), kingdom);
                }
            }
            CARRY.put(player.getUUID(), kingdom); // lo mas probable es que se lleve algo: si no, se corrige en un rato
        }
    }

    /** Lo que deja un habitante al morir era suyo: llevarselo es robarle al reino, salvo al que lo esta ayudando a defender una avanzada. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity npc) {
            event.getDrops().forEach(drop -> {
                mark(drop.getItem(), npc.getKingdom());
                drop.getPersistentData().putBoolean(OWNED, true);
            });
        }
    }

    /** Agarrar lo de un muerto es robar en el acto, si alguien lo ve. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPickup(EntityItemPickupEvent event) {
        ItemEntity drop = event.getItem();
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || !drop.getPersistentData().getBoolean(OWNED)) {
            return;
        }
        drop.getPersistentData().remove(OWNED);
        String owner = drop.getItem().hasTag() ? drop.getItem().getTag().getString(MARK) : "";
        Kingdom kingdom = Kingdom.byId(owner);
        if (kingdom == null) {
            return;
        }
        if (War.isDefending(player, kingdom)) {
            drop.getItem().removeTagKey(MARK);
        } else {
            Crimes.steal(player, kingdom);
        }
    }

    /** Arrancar oro, hierro, diamantes, cultivos o fardos de una ciudad es robar, y lo que cae queda marcado. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || !event.getState().is(VALUABLE) && !event.getState().is(FOOD)) {
            return;
        }
        Kingdom kingdom = Repairs.owner(player.serverLevel(), event.getPos());
        if (kingdom != null) {
            broken = event.getPos().immutable();
            brokenAt = player.level().getGameTime();
            brokenFrom = kingdom;
            Crimes.steal(player, kingdom);
        }
    }

    @SubscribeEvent
    public static void onDrop(EntityJoinLevelEvent event) {
        if (broken != null && event.getEntity() instanceof ItemEntity drop && !event.getLevel().isClientSide()) {
            if (event.getLevel().getGameTime() != brokenAt) {
                broken = null;
            } else if (broken.distToCenterSqr(drop.position()) < 2.0) {
                mark(drop.getItem(), brokenFrom);
            }
        }
    }

    /** Con un ingrediente robado, el resultado tambien lo es. Se marca en la mesa, antes de que lo agarre. */
    private static void craft(ServerPlayer player, Kingdom kingdom) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean stolen = false;
        for (Slot slot : menu.slots) {
            stolen |= slot.container instanceof CraftingContainer && isMarked(slot.getItem(), 0);
        }
        if (stolen) {
            for (Slot slot : menu.slots) {
                if (slot.container instanceof ResultContainer) {
                    mark(slot.getItem(), kingdom);
                }
            }
        }
    }

    // ------------------------------------------------------------------ buscar y limpiar

    private static boolean isMarked(ItemStack stack, int depth) {
        return kingdomOf(stack, depth) != null;
    }

    /** De que reino es, si es robado o lleva algo robado adentro. */
    @Nullable
    private static String kingdomOf(ItemStack stack, int depth) {
        if (stack.isEmpty() || depth > DEPTH) {
            return null;
        }
        String own = stack.hasTag() ? search(stack.getTag(), 0) : null;
        if (own != null) {
            return own;
        }
        // una mochila guarda lo suyo en otro lado y lo muestra como inventario
        IItemHandler inside = stack.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        for (int i = 0; inside != null && i < inside.getSlots(); i++) {
            String found = kingdomOf(inside.getStackInSlot(i), depth + 1);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Nullable
    private static String search(Tag tag, int depth) {
        if (depth > DEPTH * 3) {
            return null;
        }
        if (tag instanceof CompoundTag compound) {
            if (compound.contains(MARK, Tag.TAG_STRING)) {
                return compound.getString(MARK);
            }
            for (String key : compound.getAllKeys()) {
                String found = search(compound.get(key), depth + 1);
                if (found != null) {
                    return found;
                }
            }
        } else if (tag instanceof ListTag list && (list.getElementType() == Tag.TAG_COMPOUND || list.getElementType() == Tag.TAG_LIST)) {
            for (Tag one : list) {
                String found = search(one, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void clean(ItemStack stack, int depth) {
        if (stack.isEmpty() || depth > DEPTH || kingdomOf(stack, depth) == null) {
            return;
        }
        if (stack.hasTag()) {
            strip(stack.getTag(), 0);
            if (stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        }
        IItemHandler inside = stack.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        for (int i = 0; inside instanceof IItemHandlerModifiable bag && i < bag.getSlots(); i++) {
            ItemStack one = bag.getStackInSlot(i);
            if (kingdomOf(one, depth + 1) != null) {
                ItemStack copy = one.copy();
                clean(copy, depth + 1);
                bag.setStackInSlot(i, copy);
            }
        }
    }

    private static void strip(Tag tag, int depth) {
        if (depth > DEPTH * 3) {
            return;
        }
        if (tag instanceof CompoundTag compound) {
            compound.remove(MARK);
            for (String key : List.copyOf(compound.getAllKeys())) {
                strip(compound.get(key), depth + 1);
            }
            if (compound.contains("tag", Tag.TAG_COMPOUND) && compound.getCompound("tag").isEmpty() && compound.contains("Count")) {
                compound.remove("tag"); // un objeto guardado con datos vacios no se junta con los comunes
            }
        } else if (tag instanceof ListTag list) {
            list.forEach(one -> strip(one, depth + 1));
        }
    }

    private static List<ItemStack> carried(ServerPlayer player) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            all.add(player.getInventory().getItem(i));
        }
        all.add(player.containerMenu.getCarried());
        CuriosCompat.collect(player, all);
        return all;
    }

    /** El reino al que le lleva algo robado, o null. */
    @Nullable
    public static Kingdom carrying(ServerPlayer player) {
        for (ItemStack stack : carried(player)) {
            String found = kingdomOf(stack, 0);
            if (found != null) {
                return Kingdom.byId(found);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ que se den cuenta

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        if (player.tickCount % 40 == 0) {
            Kingdom kingdom = carrying(player);
            if (kingdom != null && !Repairs.isNear(player.serverLevel(), player.blockPosition(), FAR) && Outposts.near(player.serverLevel(), player.getBlockX(), player.getBlockZ(), FAR, false).isEmpty()) {
                carried(player).forEach(stack -> clean(stack, 0));
                player.displayClientMessage(Component.translatable("pa.robado.libre").withStyle(ChatFormatting.GREEN), true);
                kingdom = null;
            }
            if (kingdom == null) {
                CARRY.remove(player.getUUID());
                SUSPICION.remove(player.getUUID());
            } else {
                CARRY.put(player.getUUID(), kingdom);
            }
        }
        Kingdom kingdom = CARRY.get(player.getUUID());
        if (kingdom == null) {
            return;
        }
        craft(player, kingdom);
        if (player.tickCount % 10 == 0 && !player.isCreative()) {
            watch(player, kingdom);
        }
    }

    /** De 0 a 1, cuanto sospechan de lo que lleva encima. */
    public static double suspicion(ServerPlayer player) {
        return SUSPICION.getOrDefault(player.getUUID(), 0) / (double) SURE;
    }

    /** Los guardias que lo tienen cerca y a la vista van sospechando; agachado, la mitad. Si se aleja, se olvidan. */
    private static void watch(ServerPlayer player, Kingdom kingdom) {
        ServerLevel level = player.serverLevel();
        int before = SUSPICION.getOrDefault(player.getUUID(), 0);
        FactionNpcEntity closest = null;
        int eyes = 0;
        for (FactionNpcEntity guard : level.getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(NEAR), n -> n.isGuard() && n.isAlive() && n.getKingdom() == kingdom)) {
            if (guard.mind().isAfter(player)) {
                SUSPICION.remove(player.getUUID());
                return; // ya lo estan buscando
            }
            if (guard.getTarget() == null && Crimes.sees(guard, player)) {
                eyes++;
                closest = closest == null || guard.distanceToSqr(player) < closest.distanceToSqr(player) ? guard : closest;
            }
        }
        int now = Math.max(0, before + (eyes == 0 ? -8 : (int) Math.round(Math.min(eyes, 3) * LOOK / (player.isShiftKeyDown() ? 2.0 : 1.0) / Stealth.slowsSuspicion(player))));
        if (now == 0) {
            SUSPICION.remove(player.getUUID());
            return;
        }
        SUSPICION.put(player.getUUID(), now);
        if (closest != null) {
            closest.getLookControl().setLookAt(player);
            player.displayClientMessage(Component.translatable("pa.robado.sospecha", closest.getName(), "▮".repeat(Math.min(10, now / 10)) + "▯".repeat(Math.max(0, 10 - now / 10)))
                    .withStyle(now < 50 ? ChatFormatting.YELLOW : ChatFormatting.RED), true);
            if (now >= SURE) {
                SUSPICION.remove(player.getUUID());
                Crimes.caught(player, closest);
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        CARRY.remove(event.getEntity().getUUID());
        SUSPICION.remove(event.getEntity().getUUID());
    }
}
