// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.compat.SanityCompat;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.item.drink.Drink;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tomar: devuelve la cordura, y con mas de una botella en diez minutos emborracha. Cada botella que se suma sin esperar sube un nivel; en el quinto se desmaya y se despierta al dia siguiente, salvo que
 * lo encuentre algo antes. Como se ve y como responde el cuerpo lo hace client.Drunk.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Drunkenness {
    public static final int FAINTS = 5;
    private static final int WINDOW = 12000, MINUTE = 1200;
    private static final int QUEASY = 60;
    /** Lo que dura el desmayo de verdad; el dia se adelanta entero. */
    private static final int OUT = 400, DAY_STEPS = 24000;
    /** Si donde cayo aparecen monstruos, la chance de que lo encuentren a mitad del sueño. */
    private static final float FOUND = 0.65F;
    private static final ResourceLocation TIPSY = new ResourceLocation("valoria", "tipsy");

    private record Sip(long when, float amount) {
    }

    private static final class Faint {
        private long since = -1;
        private boolean midway;
    }

    private static final Map<UUID, Deque<Sip>> SIPS = new HashMap<>();
    private static final Map<UUID, Faint> FAINTS_NOW = new HashMap<>();

    private Drunkenness() {
    }

    /** De 1 a 5; 0 si esta sobrio. */
    public static int level(Player player) {
        MobEffectInstance drunk = player.getEffect(ModEffects.DRUNK.get());
        return drunk == null ? 0 : Math.min(FAINTS, drunk.getAmplifier() + 1);
    }

    @SubscribeEvent
    public static void onDrink(LivingEntityUseItemEvent.Finish event) {
        Drink drink = event.getEntity() instanceof ServerPlayer ? Drink.of(event.getItem()) : null;
        if (drink == null) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        SanityCompat.add(player, drink.vessel().calm);
        if (drink.strong() && drink.vessel() == Drink.Vessel.FLASK) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, QUEASY));
        }
        long now = player.level().getGameTime();
        Deque<Sip> sips = SIPS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        sips.removeIf(sip -> now - sip.when > WINDOW || sip.when > now);
        sips.add(new Sip(now, drink.vessel().calm));
        float bottles = (float) sips.stream().mapToDouble(Sip::amount).sum();
        int before = level(player);
        if (bottles < 1.01F && before == 0 || player.hasEffect(ModEffects.SOBRIETY.get())) {
            return;
        }
        int level = Mth.clamp(Math.max(Mth.ceil(bottles - 1.01F), before + (drink.vessel() == Drink.Vessel.BOTTLE && before > 0 ? 1 : 0)), 1, FAINTS);
        player.removeEffect(ModEffects.DRUNK.get());
        player.addEffect(new MobEffectInstance(ModEffects.DRUNK.get(), (int) (MINUTE * Mth.clamp(bottles, 1.0F, 5.0F)), level - 1, false, false, true));
        if (level == FAINTS) {
            FAINTS_NOW.putIfAbsent(player.getUUID(), new Faint());
        }
    }

    /** El efecto de Valoria ya no existe para nadie, y el sobrio no se emborracha. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (TIPSY.equals(ForgeRegistries.MOB_EFFECTS.getKey(event.getEffectInstance().getEffect())) || event.getEffectInstance().getEffect() == ModEffects.DRUNK.get() && event.getEntity().hasEffect(ModEffects.SOBRIETY.get())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() == ModEffects.SOBRIETY.get() && event.getEntity() instanceof ServerPlayer player) {
            player.removeEffect(ModEffects.DRUNK.get());
            forget(player);
        }
    }

    // ------------------------------------------------------------------ el desmayo

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (FAINTS_NOW.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Faint faint = FAINTS_NOW.get(player.getUUID());
        if (faint == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (faint.since < 0) {
            if (level(player) < FAINTS || !player.isAlive()) {
                FAINTS_NOW.remove(player.getUUID()); // se le paso antes de caer
            } else if (player.tickCount % 10 == 0 && SleepDebt.collapse(player, OUT)) {
                faint.since = level.getGameTime();
            }
            return;
        }
        long asleep = level.getGameTime() - faint.since;
        if (!SleepDebt.isFainted(player) || !player.isSleeping()) { // se desperto: por un golpe, o porque termino
            FAINTS_NOW.remove(player.getUUID());
            SIPS.remove(player.getUUID());
            player.removeEffect(ModEffects.DRUNK.get());
            if (asleep >= OUT - 2) {
                pass(level, player, DAY_STEPS / 2);
            }
        } else if (!faint.midway && asleep >= OUT / 2) {
            faint.midway = true;
            pass(level, player, DAY_STEPS / 2);
            if (isWild(level, player) && level.random.nextFloat() < FOUND) {
                hunt(level, player); // si le pegan se despierta ahi, con medio dia pasado
            }
        }
    }

    /** El tiempo solo se adelanta si no hay nadie mas despierto en esa dimension. */
    private static void pass(ServerLevel level, ServerPlayer player, int steps) {
        if (level.players().stream().anyMatch(other -> other != player && !other.isSleeping() && !other.isSpectator())) {
            return;
        }
        level.setDayTime(level.getDayTime() + steps);
    }

    private static boolean isWild(ServerLevel level, ServerPlayer player) {
        return level.getDifficulty() != Difficulty.PEACEFUL && player.gameMode.isSurvival() && level.getBrightness(LightLayer.BLOCK, player.blockPosition()) == 0
                && !KingdomPiece.isInCity(level, player.blockPosition(), 8);
    }

    /** De uno a tres de los que viven en ese bioma, a unos pasos y ya sobre el. */
    private static void hunt(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.random;
        for (int i = 1 + random.nextInt(3), tries = 0; i > 0 && tries < 40; tries++) {
            BlockPos at = player.blockPosition().offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8);
            at = level.canSeeSky(player.blockPosition()) ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at) : at;
            MobSpawnSettings.SpawnerData one = level.getBiome(at).value().getMobSettings().getMobs(MobCategory.MONSTER).getRandom(random).orElse(null);
            if (one == null || at.closerToCenterThan(player.position(), 4.0) || !level.getBlockState(at.below()).isSolid() || !level.noCollision(one.type.getAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
                continue;
            }
            Entity born = one.type.spawn(level, at, MobSpawnType.EVENT);
            if (born instanceof Mob mob) {
                mob.setTarget(player);
                i--;
            }
        }
    }

    private static void forget(Player player) {
        SIPS.remove(player.getUUID());
        FAINTS_NOW.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity());
    }
}
