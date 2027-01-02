// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.item.Arcan;
import com.tcorigenes.tcorigenes.weapon.RemovedItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Lo que venden y compran los que atienden un puesto del mercado (entity.StallGoal), cada uno lo de su oficio, y donde hay puestos. Se paga con arcanes. */
public final class Market {
    /** Por oficio (Dialogue.job): lo que vende como cosa*cantidad=precio y, con un + adelante, lo que compra. El precio es en monedas de bronce. */
    private static final Map<String, String> GOODS = Map.ofEntries(
            Map.entry("carnicero", "cooked_beef*2=14 cooked_porkchop*2=13 cooked_chicken*2=10 cooked_mutton*2=11 cooked_rabbit*2=10 leather*3=9 +beef*6=7 +porkchop*6=6 +chicken*6=5 +mutton*6=5"),
            Map.entry("agricultor", "wheat_seeds*8=5 beetroot_seeds*6=5 carrot*3=8 potato*3=8 melon_seeds*3=12 pumpkin_seeds*3=12 apple*3=9 baked_potato*3=10 +wheat*16=6 +bone_meal*12=4 +pumpkin*4=5"),
            Map.entry("panadero", "bread*2=7 cake=22 cookie*6=9 pumpkin_pie*2=14 +wheat*12=5 +egg*8=4 +sugar*12=4"),
            Map.entry("pescador", "cooked_cod*2=8 cooked_salmon*2=10 fishing_rod=12 dried_kelp*6=6 nautilus_shell=30 +cod*6=5 +salmon*6=6 +string*10=4"),
            Map.entry("jardinero", "bone_meal*6=6 flower_pot*2=4 oak_sapling*2=7 cherry_sapling=12 azalea=8 moss_block*4=8 rose_bush*2=6 +clay_ball*12=4 +dandelion*8=3"),
            Map.entry("sastre", "leather_chestplate=20 leather_boots=12 white_wool*4=8 string*6=5 lead=9 white_carpet*6=6 +white_wool*12=6 +string*12=5 +leather*6=8"),
            Map.entry("alfarero", "brick*16=8 decorated_pot=14 terracotta*8=7 glass*8=8 candle*3=6 +clay_ball*16=5 +sand*24=4 +coal*12=6"),
            Map.entry("carpintero", "oak_planks*16=6 chest=6 ladder*8=5 oak_boat=8 barrel=7 bow=16 +oak_log*16=6 +spruce_log*16=6 +stick*32=3"),
            Map.entry("escriba", "book*2=12 paper*8=6 map=12 compass=18 writable_book=12 name_tag=40 +paper*16=5 +ink_sac*6=6 +feather*10=5"),
            Map.entry("herrero", "iron_pickaxe=30 iron_axe=30 iron_sword=24 bucket=24 shears=16 shield=20 arrow*16=12 +iron_ingot*6=12 +gold_ingot*4=16 +coal*16=7 +diamond=22 +tcorigenes:cosmisium=162"),
            Map.entry("molinero", "wheat*6=6 bread*2=7 sugar*6=6 hay_block*2=16 +wheat*16=6 +wheat_seeds*24=4"));
    private static final int SELLS = 5, BUYS = 2;
    /** Cuantas veces por dia. */
    private static final int STOCK = 4;
    private static final int REACH = 3;

    private Market() {
    }

    public static boolean isTrader(FactionNpcEntity npc) {
        return GOODS.containsKey(Dialogue.craft(npc));
    }

    /** Lo de hoy: cambia todos los dias, y es siempre lo mismo para el mismo habitante. */
    public static MerchantOffers today(FactionNpcEntity npc, long day) {
        List<String> all = new ArrayList<>(List.of(GOODS.getOrDefault(Dialogue.craft(npc), "").split(" ")));
        Collections.shuffle(all, new Random(npc.getUUID().getLeastSignificantBits() ^ day * 7919));
        MerchantOffers out = new MerchantOffers();
        all.stream().filter(good -> !good.startsWith("+")).limit(SELLS).forEach(good -> add(out, good, false));
        all.stream().filter(good -> good.startsWith("+")).limit(BUYS).forEach(good -> add(out, good.substring(1), true));
        return out;
    }

    private static void add(MerchantOffers out, String good, boolean buys) {
        String[] parts = good.split("[*=]");
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(parts[0]));
        ItemStack stack = new ItemStack(item, parts.length == 3 ? Integer.parseInt(parts[1]) : 1);
        List<ItemStack> price = Arcan.of(Integer.parseInt(parts[parts.length - 1]));
        if (item == Items.AIR || RemovedItems.isRemoved(stack)) {
            return;
        }
        if (buys) {
            out.add(new MerchantOffer(stack, price.get(0), STOCK, 0, 0.0F)); // la moneda mas grande: de vuelta entra una sola pila
        } else {
            out.add(new MerchantOffer(price.get(0), price.size() > 1 ? price.get(1) : ItemStack.EMPTY, stack, STOCK, 0, 0.0F));
        }
    }

    // ------------------------------------------------------------------ los puestos

    /** El lugar de cada puesto, por su barril, para no volver a buscarlo cada vez; los de un barril que no es de un puesto van en null. */
    private static final Map<ServerLevel, Map<BlockPos, Optional<BlockPos>>> STALLS = new WeakHashMap<>();
    /** Quien atiende cada uno o va en camino. */
    private static final Map<ServerLevel, Map<BlockPos, FactionNpcEntity>> TAKEN = new WeakHashMap<>();

    /** Donde se para el que atiende el puesto libre mas cercano, del lado de adentro del mostrador; null si no hay ninguno. Se los reconoce por el toldo de lana, el barril y el mostrador. */
    @Nullable
    public static BlockPos freeStall(ServerLevel level, FactionNpcEntity npc, int range) {
        Map<BlockPos, Optional<BlockPos>> known = STALLS.computeIfAbsent(level, its -> new HashMap<>());
        Map<BlockPos, FactionNpcEntity> taken = TAKEN.computeIfAbsent(level, its -> new HashMap<>());
        if (known.size() > 2000 || level.getGameTime() % 24000 < 20) { // se rompen y se arreglan: cada tanto se miran de nuevo
            known.clear();
        }
        BlockPos near = npc.blockPosition();
        return level.getPoiManager().getInRange(type -> type.is(PoiTypes.FISHERMAN), near, range, PoiManager.Occupancy.ANY)
                .flatMap(poi -> known.computeIfAbsent(poi.getPos(), barrel -> Optional.ofNullable(behind(level, barrel))).stream())
                .filter(spot -> !isTaken(taken.get(spot), spot, npc)).min(Comparator.comparingDouble(near::distSqr)).orElse(null);
    }

    public static void take(ServerLevel level, BlockPos spot, FactionNpcEntity npc) {
        TAKEN.computeIfAbsent(level, its -> new HashMap<>()).put(spot, npc);
    }

    private static boolean isTaken(@Nullable FactionNpcEntity who, BlockPos spot, FactionNpcEntity npc) {
        return who != null && who != npc && who.isAlive() && spot.equals(who.stall());
    }

    @Nullable
    private static BlockPos behind(ServerLevel level, BlockPos barrel) {
        BlockPos best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (BlockPos at : BlockPos.betweenClosed(barrel.offset(-REACH, 0, -REACH), barrel.offset(REACH, 0, REACH))) {
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                    || level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty() || counter(level, at) == null || !hasAwning(level, at)) {
                continue;
            }
            double score = (level.getBlockState(at.above(3)).is(BlockTags.WOOL) ? 20.0 : 0.0) - at.distSqr(barrel);
            if (score > most) {
                most = score;
                best = at.immutable();
            }
        }
        return best;
    }

    /** El mostrador, al lado de donde se atiende: una losa de las de arriba. */
    @Nullable
    public static BlockPos counter(ServerLevel level, BlockPos at) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var state = level.getBlockState(at.relative(side));
            if (state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.TOP) {
                return at.relative(side);
            }
        }
        return null;
    }

    private static boolean hasAwning(ServerLevel level, BlockPos at) {
        for (BlockPos over : BlockPos.betweenClosed(at.offset(-2, 3, -2), at.offset(2, 3, 2))) {
            if (level.getBlockState(over).is(BlockTags.WOOL)) {
                return true;
            }
        }
        return false;
    }
}
