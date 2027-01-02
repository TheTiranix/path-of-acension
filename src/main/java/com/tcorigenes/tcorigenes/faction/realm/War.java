// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.realm;

import com.tcorigenes.tcorigenes.item.Arcan;
import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.faction.Mounts;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Borders;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomPiece;
import com.tcorigenes.tcorigenes.faction.kingdom.Outposts;
import com.tcorigenes.tcorigenes.faction.kingdom.Outposts.Outpost;
import com.tcorigenes.tcorigenes.faction.kingdom.Territory;
import com.tcorigenes.tcorigenes.faction.social.Reputation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * La guerra por la tierra: cuando hay un jugador cerca, el reino rival manda tropa a tomar una avanzada. Se pelea hasta que no queda nadie de un lado, dure lo que dure, y los soldados que
 * andan de paso por ahi se pueden sumar al suyo. Si la toma se queda con ella y con lo que la rodea (ver Territory). Tambien salen patrullas por las fronteras, y si dos enemigas se cruzan se pelean. La regla doPatrolSpawning apaga todo esto.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class War {
    private static final int EVERY = 20;
    private static final int SIGHT = 110;
    private static final int HERE = 48;
    private static final int GONE = 170;
    private static final double INSIDE = 24.0;
    /** Mas cerca que esto del centro ya entro, y a esta otra distancia salen a recibirlo. */
    private static final double STORMED = 17.0;
    private static final double ALARM = 34.0;
    /** Hasta donde tiran los que estan arriba de una torre o del adarve. */
    private static final double SHOT = 52.0;
    /** Segundos sin que caiga nadie: pasados estos, los que quedan dejan su lugar y van a buscar a los del otro lado (FactionNpcEntity.hunt). */
    private static final int QUIET = 25;
    /** Desde donde se entera de la batalla uno que anda de paso, y la chance de que ayude a los de su dios y a los de su mismo reino. */
    private static final double HEARS = 72.0;
    private static final float HELPS = 0.60F;
    private static final float HELPS_OWN = 0.80F;
    private static final int TROOP = 24;
    private static final int FIRST = 700;
    private static final int REST = 26000;
    private static final int PATROL = 9000;

    private static final Map<BlockPos, Battle> BATTLES = new HashMap<>();
    /** Cuando puede ser el proximo ataque a cada avanzada. No se guarda: al volver a entrar al mundo hay un rato de paz y nada mas. */
    private static final Map<BlockPos, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Long> PATROLS = new HashMap<>();

    private static final class Battle {
        private final ServerLevel level;
        private final Outpost outpost;
        private final Kingdom defender;
        private final Kingdom attacker;
        private final List<UUID> troops = new ArrayList<>();
        private final List<UUID> garrison = new ArrayList<>();
        /** Los que estaban de paso y ya decidieron si se metian. */
        private final Set<UUID> asked = new HashSet<>();
        private final List<UUID> mounts = new ArrayList<>();
        private final ServerBossEvent bar;
        /** Lo que hizo cada jugador: positivo por los que defienden, negativo por los que atacan. */
        private final Map<UUID, Integer> deeds = new HashMap<>();
        private int quiet;
        private int standing;

        private Battle(ServerLevel level, Outpost outpost, Kingdom defender, Kingdom attacker) {
            this.level = level;
            this.outpost = outpost;
            this.defender = defender;
            this.attacker = attacker;
            this.bar = new ServerBossEvent(Component.translatable("pa.guerra.barra", attacker.getDisplayName(), defender.getDisplayName()), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }

    private War() {
    }

    // ------------------------------------------------------------------ cuando

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.getGameTime() % EVERY != 0) {
            return;
        }
        BATTLES.values().removeIf(battle -> battle.level == level && !fight(battle));
        if (level.players().isEmpty() || !level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)) {
            return;
        }
        long now = level.getGameTime();
        Set<BlockPos> tended = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (Outpost outpost : Outposts.near(level, player.getBlockX(), player.getBlockZ(), SIGHT, false)) {
                if (isStanding(level, outpost)) {
                    Territory.mend(level, outpost);
                    if (tended.add(outpost.center()) && !BATTLES.containsKey(outpost.center())) {
                        Garrison.tick(level, outpost);
                    }
                }
                long next = NEXT.computeIfAbsent(outpost.center(), pos -> now + FIRST + level.random.nextInt(FIRST * 3));
                if (now >= next && BATTLES.isEmpty() && isStanding(level, outpost)) {
                    attack(level, outpost);
                }
            }
            long next = PATROLS.computeIfAbsent(player.getUUID(), id -> now + PATROL / 4 + level.random.nextInt(PATROL));
            if (now >= next) {
                PATROLS.put(player.getUUID(), now + PATROL / 2 + level.random.nextInt(PATROL));
                patrol(level, player);
            }
        }
    }

    /** En lo que se genero antes de que existieran las avanzadas no hay ninguna: se la reconoce por el mastil. */
    private static boolean isStanding(ServerLevel level, Outpost outpost) {
        return level.isPositionEntityTicking(outpost.center()) && KingdomPiece.isMast(level, outpost);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        BATTLES.clear();
        NEXT.clear();
        PATROLS.clear();
        Garrison.clear();
    }

    // ------------------------------------------------------------------ el ataque

    /** Lanza un ataque a la avanzada donde esta parado (/debug attack). El texto dice que paso. */
    public static String attackHere(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Outpost here = Outposts.near(level, player.getBlockX(), player.getBlockZ(), HERE, true).stream().filter(one -> isStanding(level, one))
                .min(Comparator.comparingDouble(one -> one.center().distToCenterSqr(player.position()))).orElse(null);
        return here == null ? "none" : BATTLES.containsKey(here.center()) ? "already" : attack(level, here) ? "on" : "far";
    }

    public static boolean attack(ServerLevel level, Outpost outpost) {
        Kingdom holder = Territory.holder(level, outpost);
        Kingdom foe = holder == outpost.owner() ? outpost.rival() : outpost.owner();
        RandomSource random = level.random;
        BlockPos from = approach(level, outpost.center(), foe);
        NEXT.put(outpost.center(), level.getGameTime() + (from == null ? 200 : REST + random.nextInt(REST)));
        if (from == null) {
            return false; // el terreno de alrededor todavia no esta cargado
        }
        Battle battle = new Battle(level, outpost, holder, foe);
        List<FactionNpcEntity> defenders = soldiers(level, outpost.center(), holder, INSIDE + 8.0);
        defenders.stream().filter(n -> n.job() != Job.HEALER).forEach(n -> battle.garrison.add(n.getUUID())); // los medicos curan: con ellos solos no se defiende nada
        int count = Math.max(6, Math.min(TROOP, defenders.size() - 3 + random.nextInt(7)));
        List<BlockPos> gates = KingdomPiece.gates(outpost);
        for (int i = 0; i < count; i++) {
            Job job = i % 8 == 1 && random.nextInt(5) < 2 ? Job.MAGE : i % 8 == 2 || i % 8 == 5 ? Job.ARCHER : Job.GUARD;
            FactionNpcEntity one = enlist(level, foe, job, from, 8, i == 0 || i % 8 == 3 && random.nextBoolean());
            if (one != null) {
                one.fightAt(outpost.center(), gates, true);
                battle.troops.add(one.getUUID());
                if (one.getVehicle() != null) {
                    battle.mounts.add(one.getVehicle().getUUID());
                }
                if (i == 0) {
                    one.setItemSlot(EquipmentSlot.HEAD, banner(foe));
                    one.setDropChance(EquipmentSlot.HEAD, 0.0F);
                }
            }
        }
        if (battle.troops.isEmpty()) {
            return false;
        }
        BATTLES.put(outpost.center(), battle);
        level.playSound(null, from, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 64.0F, 0.9F);
        for (ServerPlayer player : level.players()) {
            double far = Math.sqrt(player.distanceToSqr(outpost.center().getCenter()));
            if (far < GONE) {
                player.sendSystemMessage(Component.translatable("pa.guerra.ataque", foe.getDisplayName(), holder.getDisplayName(), (int) far, side(player, outpost.center())).withStyle(ChatFormatting.GOLD));
            }
        }
        return true;
    }

    private static Component side(ServerPlayer player, BlockPos to) {
        double angle = Math.toDegrees(Math.atan2(to.getZ() + 0.5 - player.getZ(), to.getX() + 0.5 - player.getX()));
        String[] names = {"este", "sureste", "sur", "suroeste", "oeste", "noroeste", "norte", "noreste"};
        return Component.translatable("pa.guerra.rumbo." + names[Math.floorMod((int) Math.round(angle / 45.0), 8)]);
    }

    /** De donde llega la tropa: del lado de su tierra si se sabe, a unos cincuenta bloques. */
    @Nullable
    static BlockPos approach(ServerLevel level, BlockPos center, Kingdom foe) {
        double toward = level.random.nextDouble() * Math.PI * 2;
        for (int far = 60; far <= 340; far += 70) {
            boolean found = false;
            for (int i = 0; i < 8 && !found; i++) {
                double a = i * Math.PI / 4;
                if (Territory.at(level, center.getX() + (int) (Math.cos(a) * far), center.getZ() + (int) (Math.sin(a) * far)).kingdom() == foe) {
                    toward = a;
                    found = true;
                }
            }
            if (found) {
                break;
            }
        }
        for (int i = 0; i < 24; i++) {
            double a = toward + (i % 2 == 0 ? 1 : -1) * (i / 2) * 0.26;
            BlockPos at = ground(level, center.getX() + (int) (Math.cos(a) * (44 + i % 5 * 3)), center.getZ() + (int) (Math.sin(a) * (44 + i % 5 * 3)));
            if (at != null && Math.abs(at.getY() - center.getY()) < 18) {
                return at;
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos ground(ServerLevel level, int x, int z) {
        BlockPos at = new BlockPos(x, 0, z);
        if (!level.isPositionEntityTicking(at)) {
            return null;
        }
        at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        return level.getFluidState(at.below()).isEmpty() && level.getBlockState(at.below()).isSolid() ? at : null;
    }

    /** Un soldado nuevo cerca de ese lugar, o null si no hay donde pararlo. */
    @Nullable
    static FactionNpcEntity enlist(ServerLevel level, Kingdom kingdom, Job job, BlockPos near, int spread, boolean mounted) {
        RandomSource random = level.random;
        for (int i = 0; i < 12; i++) {
            BlockPos at = ground(level, near.getX() + random.nextInt(spread * 2 + 1) - spread, near.getZ() + random.nextInt(spread * 2 + 1) - spread);
            if (at == null || Math.abs(at.getY() - near.getY()) > 6) {
                continue;
            }
            FactionNpcEntity one = ModEntityTypes.FACTION_NPC.get().create(level);
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F); // antes de vestirlo: el equipo depende de donde esta
            one.settle(kingdom, job, random);
            if (job == Job.ARCHER) {
                one.arm();
            }
            one.enlist();
            one.setPersistenceRequired();
            Mob mount = mounted ? Mounts.create(level, kingdom, true, random) : null;
            if (mount != null) {
                mount.moveTo(one.getX(), one.getY(), one.getZ(), one.getYRot(), 0.0F);
                one.startRiding(mount, true);
                level.addFreshEntityWithPassengers(mount);
            } else {
                level.addFreshEntity(one);
            }
            return one;
        }
        return null;
    }

    private static ItemStack banner(Kingdom kingdom) {
        return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(KingdomPiece.color(kingdom) + "_banner")));
    }

    private static List<FactionNpcEntity> soldiers(ServerLevel level, BlockPos center, Kingdom kingdom, double reach) {
        return level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(center).inflate(reach, 16.0, reach), n -> n.isAlive() && n.isSoldier() && n.getKingdom() == kingdom);
    }

    /** Un segundo de batalla; false cuando termino. */
    private static boolean fight(Battle battle) {
        ServerLevel level = battle.level;
        BlockPos center = battle.outpost.center();
        Set<ServerPlayer> watching = new HashSet<>();
        level.players().stream().filter(p -> p.distanceToSqr(center.getCenter()) < GONE * GONE).forEach(watching::add);
        if (!level.isPositionEntityTicking(center)) {
            if (!watching.isEmpty()) {
                return true; // quedo fuera de lo que se mueve: sigue cuando alguien se acerque
            }
        } else if (!watching.isEmpty()) {
            join(battle);
        }
        List<FactionNpcEntity> troops = alive(level, battle.troops);
        List<FactionNpcEntity> defenders = alive(level, battle.garrison);
        if (watching.isEmpty()) { // nadie mira: se vuelven, y queda para otra vez
            troops.forEach(War::dismiss);
            defenders.forEach(FactionNpcEntity::stopFighting);
            battle.bar.removeAllPlayers();
            NEXT.put(center, level.getGameTime() + FIRST * 4L);
            return false;
        }
        int standing = troops.size() * 1000 + defenders.size();
        battle.quiet = standing == battle.standing ? battle.quiet + 1 : 0;
        battle.standing = standing;
        boolean hunt = battle.quiet > QUIET;
        battle.bar.setProgress(Math.min(1.0F, (float) troops.size() / battle.troops.size()));
        new HashSet<>(battle.bar.getPlayers()).stream().filter(p -> !watching.contains(p)).forEach(battle.bar::removePlayer);
        watching.stream().filter(p -> p.distanceToSqr(center.getCenter()) < SIGHT * SIGHT).forEach(battle.bar::addPlayer);
        List<BlockPos> gates = KingdomPiece.gates(battle.outpost);
        for (FactionNpcEntity one : troops) {
            one.fightAt(center, gates, true);
            one.hunt(hunt);
        }
        defenders.forEach(one -> one.hunt(hunt));
        for (FactionNpcEntity one : troops) { // el que ya no ve a nadie va por el que quede: siempre hay alguno arriba de la torre, y a caballo no se sube
            FactionNpcEntity foe = one.getTarget() == null && (hunt || one.distanceToSqr(center.getCenter()) < STORMED * STORMED) ? nearest(one, defenders) : null;
            if (foe != null) {
                one.setTarget(foe);
                if (foe.getY() > one.getY() + 2.0) {
                    one.stopRiding();
                }
            }
        }
        List<FactionNpcEntity> close = troops.stream().filter(n -> n.distanceToSqr(center.getCenter()) < ALARM * ALARM).toList();
        for (FactionNpcEntity one : defenders) { // al que ya entro lo atacan; a los que vienen los esperan en el porton por donde van a pasar
            one.fightAt(center, gates, false);
            FactionNpcEntity foe = one.getTarget() != null ? null : hunt || !one.isArcher() ? nearest(one, hunt ? troops : close) : nearest(one, troops.stream().filter(n -> n.distanceTo(one) < SHOT && one.hasLineOfSight(n)).toList());
            if (foe != null && one.isArcher() && !hunt) { // desde su puesto, al que tenga a tiro
                one.setTarget(foe);
                continue;
            }
            if (foe == null) {
                one.guard(null);
            } else if (hunt || one.isInFort(foe)) {
                one.guard(null);
                one.setTarget(foe);
            } else {
                BlockPos gate = gates.stream().min(Comparator.comparingDouble(g -> g.distToCenterSqr(foe.position()))).orElse(center);
                one.guard(center.offset((gate.getX() - center.getX()) * 2 / 3, 1, (gate.getZ() - center.getZ()) * 2 / 3));
            }
        }
        if (troops.isEmpty() || defenders.isEmpty()) {
            finish(battle, !troops.isEmpty(), watching, troops.isEmpty() ? defenders : troops);
            return false;
        }
        return true;
    }

    /** Los que siguen en pie; al que quedo en un pedazo de mundo sin cargar no se lo cuenta. */
    private static List<FactionNpcEntity> alive(ServerLevel level, List<UUID> all) {
        List<FactionNpcEntity> out = new ArrayList<>();
        for (UUID id : all) {
            if (level.getEntity(id) instanceof FactionNpcEntity one && one.isAlive() && !RacialAbilities.isServant(one)) {
                out.add(one);
            }
        }
        return out;
    }

    /** Un soldado que anda de paso y escucha la pelea puede meterse: casi siempre si es de su propio reino, y mas de la mitad de las veces si solo son del mismo dios. */
    private static void join(Battle battle) {
        for (FactionNpcEntity one : battle.level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(battle.outpost.center()).inflate(HEARS, 24.0, HEARS), n -> n.isAlive() && n.isSoldier() && n.isRoaming())) {
            if (battle.troops.contains(one.getUUID()) || battle.garrison.contains(one.getUUID()) || !battle.asked.add(one.getUUID())) {
                continue;
            }
            float defends = help(one.getKingdom(), battle.defender);
            float attacks = help(one.getKingdom(), battle.attacker);
            if (one.getRandom().nextFloat() < Math.max(defends, attacks)) {
                (defends >= attacks ? battle.garrison : battle.troops).add(one.getUUID());
                one.fightAt(battle.outpost.center(), KingdomPiece.gates(battle.outpost), defends < attacks);
            }
        }
    }

    private static float help(Kingdom own, Kingdom side) {
        return own == side ? HELPS_OWN : own.faction != null && own.faction == side.faction ? HELPS : 0.0F;
    }

    /** El que tiene mas a mano, contando que subir o bajar lleva mucho mas que caminar. */
    @Nullable
    private static FactionNpcEntity nearest(FactionNpcEntity one, List<FactionNpcEntity> foes) {
        return foes.stream().min(Comparator.comparingDouble(foe -> one.distanceTo(foe) + 5.0 * Math.abs(foe.getY() - one.getY()))).orElse(null);
    }

    private static void dismiss(FactionNpcEntity one) {
        if (one.getVehicle() instanceof Mob mount) {
            mount.discard();
        }
        one.discard();
    }

    private static void finish(Battle battle, boolean taken, Set<ServerPlayer> watching, List<FactionNpcEntity> left) {
        ServerLevel level = battle.level;
        BlockPos center = battle.outpost.center();
        Kingdom winner = taken ? battle.attacker : battle.defender;
        Kingdom loser = taken ? battle.defender : battle.attacker;
        battle.bar.removeAllPlayers();
        soldiers(level, center, winner, SIGHT).forEach(FactionNpcEntity::stopFighting);
        for (UUID id : battle.mounts) { // los animales que se quedaron sin jinete no se acumulan, salvo que alguien se haya llevado uno
            if (level.getEntity(id) instanceof Mob mount && !mount.isVehicle() && !mount.isLeashed()) {
                mount.discard();
            }
        }
        if (taken) {
            Territory.take(level, battle.outpost, winner);
            KingdomPiece.raiseFlag(level, battle.outpost, winner);
        }
        if (taken) { // los que la defendieron vuelven cada uno a su puesto
            left.forEach(one -> one.setHome(center));
        }
        Garrison.aftermath(level, battle.outpost);
        level.playSound(null, center, taken ? SoundEvents.RAID_HORN.value() : SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 48.0F, taken ? 0.7F : 1.0F);
        for (ServerPlayer player : watching) {
            player.sendSystemMessage(Component.translatable(taken ? "pa.guerra.tomada" : "pa.guerra.defendida", winner.getDisplayName(), loser.getDisplayName())
                    .withStyle(Borders.color(winner)));
            int deed = battle.deeds.getOrDefault(player.getUUID(), 0) * (taken ? -1 : 1);
            if (deed > 0) {
                Reputation.add(player, winner, Math.min(12, 4 + deed * 2));
                Arcan.pay(player, Math.min(12, 3 + deed * 2) * 6);
                player.sendSystemMessage(Component.translatable("pa.guerra.gracias", winner.getDisplayName()).withStyle(ChatFormatting.GREEN));
            }
        }
    }

    public static boolean isFighting(FactionNpcEntity soldier) {
        return battle(soldier) != null;
    }

    /** Esta ayudando a ese reino a defender una avanzada: ya bajo a alguno de los que atacan. */
    public static boolean isDefending(ServerPlayer player, Kingdom kingdom) {
        return BATTLES.values().stream().anyMatch(one -> one.defender == kingdom && one.level == player.level() && one.deeds.getOrDefault(player.getUUID(), 0) > 0);
    }

    /** La batalla en la que esta peleando, o null. */
    @Nullable
    private static Battle battle(FactionNpcEntity soldier) {
        for (Battle one : BATTLES.values()) {
            if (soldier.isSoldier() && one.level == soldier.level() && (soldier.getKingdom() == one.attacker || soldier.getKingdom() == one.defender)
                    && soldier.distanceToSqr(one.outpost.center().getCenter()) < SIGHT * SIGHT) {
                return one;
            }
        }
        return null;
    }

    /** El que baja a un soldado en medio de una batalla eligio un lado. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof FactionNpcEntity dead && event.getSource().getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            Battle battle = battle(dead);
            if (battle != null) {
                Reputation.add(player, dead.getKingdom(), -3);
                battle.deeds.merge(player.getUUID(), dead.getKingdom() == battle.attacker ? 1 : -1, Integer::sum);
            }
        }
    }

    // ------------------------------------------------------------------ patrullas

    /** Tres o cuatro soldados que cruzan cerca del jugador; cerca de una frontera, y sobre todo en la franja de nadie, a veces viene tambien una del otro lado. */
    private static void patrol(ServerLevel level, ServerPlayer player) {
        Kingdom here = Territory.at(level, player.getBlockX(), player.getBlockZ()).kingdom();
        if (KingdomPiece.isInCity(level, player.blockPosition(), 60)
                || !level.getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(90.0), n -> n.isSoldier() && n.isRoaming()).isEmpty()) {
            return;
        }
        double home = level.random.nextDouble() * Math.PI * 2;
        double front = 0.0;
        boolean owned = here != null;
        Kingdom foe = null;
        for (int i = 0; i < 16 && foe == null; i++) {
            double look = i * Math.PI / 4;
            int far = i < 8 ? 120 : 240;
            Kingdom there = Territory.at(level, player.getBlockX() + (int) (Math.cos(look) * far), player.getBlockZ() + (int) (Math.sin(look) * far)).kingdom();
            if (here == null) {
                here = there;
                home = look;
            } else if (here.isAtWar(there)) {
                foe = there;
                front = look;
            }
        }
        if (here == null) {
            return;
        }
        march(level, player, here, foe != null && owned ? front + Math.PI : home);
        if (foe != null && level.random.nextInt(3) > 0) {
            march(level, player, foe, front);
        }
    }

    private static void march(ServerLevel level, ServerPlayer player, Kingdom kingdom, double from) {
        BlockPos start = null;
        for (int i = 0; i < 12 && start == null; i++) {
            double a = from + (level.random.nextDouble() - 0.5) * 1.4;
            start = ground(level, player.getBlockX() + (int) (Math.cos(a) * 52), player.getBlockZ() + (int) (Math.sin(a) * 52));
        }
        if (start == null) {
            return;
        }
        BlockPos to = new BlockPos(player.getBlockX() * 2 - start.getX(), start.getY(), player.getBlockZ() * 2 - start.getZ());
        for (int i = 0; i < 3 + level.random.nextInt(2); i++) {
            FactionNpcEntity one = enlist(level, kingdom, i == 2 ? Job.ARCHER : Job.GUARD, start, 4, i == 0 && level.random.nextInt(3) == 0);
            if (one != null) {
                one.setOrders(to);
                one.roam();
            }
        }
    }
}
