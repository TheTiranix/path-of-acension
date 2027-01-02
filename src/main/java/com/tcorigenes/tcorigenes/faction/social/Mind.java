// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que un habitante sabe y siente de cada jugador: el vinculo, el peor crimen que le conoce y si ya lo conto. Lo que solo sabe el se pierde si
 * muere antes de avisar.
 */
public final class Mind {
    /** Dos hechos iguales con menos de estos ticks en el medio son el mismo. */
    static final int SAME_CRIME = 1200;
    /** Ticks que sigue una pista sin ver al culpable. */
    private static final int TRUST = 15;
    private static final int TRAIL = 400;
    private static final int SURPRISE = 16;
    private static final int RETURN = 5;
    private static final double SHOUT = 24.0;

    static final class Memory {
        int bond;
        @Nullable
        Crime crime;
        long when;
        boolean told = true;
        long trail = -TRAIL;
        long joked = -99999;
        /** La ultima vez que hablaron. */
        long seen;
        long talkDay = -1;
        int talks;
        /** Los temas y chistes que ya pasaron entre ellos. */
        final Set<String> shared = new HashSet<>();
        int rumors;
        int families;
        /** El favor que le pidio (Talks.BOOK) o -1, desde que dia, el dia del ultimo cumplido y cuantos van. */
        int favor = -1;
        long favorDay;
        long favorDone = -1;
        int favors;
        long treatDay;
        long sorryDay = -1;
        long cured = -99999;
        /** La ultima vez que le dijo algo al pasar; no se guarda. */
        long greeted = -99999;
        String gift = "";
        int repeats;
        long giftDay;
        int giftToday;
        /** Le dijo como se llama. */
        boolean named;
        /** Le dijo su nombre arcano (ArcaneNames), y que dia le pregunto por ultima vez. */
        boolean arcane;
        long arcaneDay = -1;
    }

    /** El vinculo va de -100 a esto. */
    private static final int MOST = 1000;

    /** Ese jugador ya sabe su nombre. */
    boolean hasTold(Player player) {
        Memory memory = memories.get(player.getUUID());
        return memory != null && memory.named;
    }

    private final FactionNpcEntity npc;
    private final Map<UUID, Memory> memories = new HashMap<>();
    @Nullable
    private UUID leader;
    private boolean waiting;
    @Nullable
    private BlockPos home;
    private long surprised = -99999;
    @Nullable
    private UUID culprit;
    @Nullable
    private UUID talker;
    private long talkUntil;
    /** Hasta cuando dura una alarma, adonde lo mandaron y si es a cuidar una salida. */
    private long alarmed;
    @Nullable
    private BlockPos alarmAt;
    private boolean alarmExit;
    /** La charla abierta con un jugador. */
    @Nullable
    Dialogue dialogue;
    /** El vecino con el que esta charlando, y hasta cuando (ver ChatterGoal). */
    @Nullable
    private FactionNpcEntity partner;
    private long partnerUntil;
    @Nullable
    private List<Kin> kin;

    public Mind(FactionNpcEntity npc) {
        this.npc = npc;
    }

    private long now() {
        return npc.level().getGameTime();
    }

    Memory of(UUID player) {
        return memories.computeIfAbsent(player, id -> new Memory());
    }

    public int bond(Player player) {
        Memory memory = memories.get(player.getUUID());
        return memory == null ? 0 : memory.bond;
    }

    void addBond(Player player, int amount) {
        Memory memory = of(player.getUUID());
        memory.bond = Mth.clamp(memory.bond + amount, -100, MOST);
        if (memory.bond >= 0 && memory.told && memory.crime != Crime.MURDER) {
            memory.crime = null; // perdonado
        }
    }

    /** Como lo trata: lo que vivio con el, mas lo que se dice en el reino. */
    int attitude(Player player) {
        return Mth.clamp(bond(player) + Reputation.weight(player, npc.getKingdom()), -100, 100);
    }

    /** Al que le desconfian no lo ayudan: ni lo curan ni le sacan un monstruo de encima. A una rata humana, hasta que se gane un poco de confianza. */
    public boolean helps(Player player) {
        return RatRules.isRat(player) ? attitude(player) >= TRUST : Reputation.get(player, npc.getKingdom()) > Reputation.DISTRUST;
    }

    public Personality personality() {
        return Personality.of(npc.getUUID());
    }

    /** Le hace frente a un criminal; los demas corren. */
    public boolean fights() {
        if (npc.isGuard()) {
            return true;
        }
        if (npc.isBaby()) {
            return false;
        }
        Kingdom.People people = npc.getPeople();
        double courage = personality().courage + (people == Kingdom.People.GIANT || people == Kingdom.People.DEMON ? 0.3 : people == Kingdom.People.ELF ? -0.15 : 0.0);
        return (npc.getUUID().getMostSignificantBits() >>> 20 & 1023) / 1024.0 < courage;
    }

    /** El animo sale del dia y de quien es, salvo que haya un motivo. */
    public Mood mood() {
        if (mourned() != null) {
            return Mood.TRISTE;
        }
        if (npc.getHealth() < npc.getMaxHealth() * 0.5F || npc.level() instanceof ServerLevel level && Repairs.isDamaged(level, npc.blockPosition())) {
            return Mood.PREOCUPADO;
        }
        int roll = new Random(npc.getUUID().getMostSignificantBits() ^ now() / 24000 * 31).nextInt(10) + (personality() == Personality.GRUNON ? 3 : 0);
        return roll < 4 ? Mood.CONTENTO : roll < 8 ? Mood.TRANQUILO : roll < 9 ? Mood.CANSADO : Mood.ENOJADO;
    }

    /** En lo que tenia guardado no hay nada de nadie. */
    public boolean isStranger(CompoundTag saved) {
        return saved.getAllKeys().stream().noneMatch(key -> saved.get(key) instanceof CollectionTag<?> list && !list.isEmpty() || saved.get(key) instanceof CompoundTag some && !some.isEmpty());
    }

    // ------------------------------------------------------------------ los suyos

    /** Su gente: alguien con el mismo apellido es su sangre, y ademas una pareja, amistad o rivalidad. Se decide una vez, para los dos. */
    List<Kin> kin() {
        if (kin == null) {
            kin = new ArrayList<>();
            List<FactionNpcEntity> near = npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(48.0),
                    o -> o != npc && o.isAlive() && o.isAlliedTo(npc) && !o.getName().getString().equals(npc.getName().getString()));
            near.sort(Comparator.comparing(FactionNpcEntity::getUUID));
            String surname = surname(npc);
            if (npc.isBaby()) {
                // lo cria alguien de su apellido, o el que haya; y de amigo, otro chico
                near.stream().filter(o -> !o.isBaby() && !o.isGuard() && o.mind().accepts(npc, Kin.Bond.HIJO)).min(Comparator.comparing(o -> !surname(o).equals(surname)))
                        .ifPresent(o -> tie(o, Kin.Bond.PADRES));
                near.stream().filter(o -> o.isBaby() && o.mind().accepts(npc, Kin.Bond.AMIGO)).findFirst().ifPresent(o -> tie(o, Kin.Bond.AMIGO));
                return kin;
            }
            near.removeIf(FactionNpcEntity::isBaby);
            near.stream().filter(o -> surname(o).equals(surname) && o.mind().accepts(npc, Kin.Bond.HERMANO)).findFirst().ifPresent(o -> tie(o, Kin.Bond.HERMANO));
            int roll = Math.floorMod(npc.getUUID().hashCode() >>> 13, 10);
            Kin.Bond bond = roll < 4 ? Kin.Bond.PAREJA : roll < 7 ? Kin.Bond.AMIGO : roll < 9 ? Kin.Bond.RIVAL : null;
            if (bond != null) {
                near.stream().filter(o -> !surname(o).equals(surname) && o.mind().accepts(npc, bond)).findFirst().ifPresent(o -> tie(o, bond));
            }
        }
        return kin;
    }

    private static String surname(FactionNpcEntity npc) {
        String name = npc.getName().getString();
        return name.substring(name.lastIndexOf(' ') + 1);
    }

    private boolean accepts(FactionNpcEntity other, Kin.Bond bond) {
        return kin == null || kin.stream().noneMatch(k -> k.bond == bond || k.id.equals(other.getUUID()));
    }

    private void tie(FactionNpcEntity other, Kin.Bond bond) {
        kin.add(new Kin(other.getUUID(), other.getName().getString(), bond));
        Mind mind = other.mind();
        if (mind.kin == null) {
            mind.kin = new ArrayList<>();
        }
        mind.kin.add(new Kin(npc.getUUID(), npc.getName().getString(), bond.back()));
    }

    /** Murio alguien de la ciudad: si era de los suyos, lo llora. */
    void hearDeath(FactionNpcEntity dead) {
        for (Kin one : kin == null ? List.<Kin>of() : kin) {
            if (one.id.equals(dead.getUUID())) {
                one.lost = now();
            }
        }
    }

    /** Por quien esta de luto: son tres dias, y por un rival no. */
    @Nullable
    Kin mourned() {
        for (Kin one : kin == null ? List.<Kin>of() : kin) {
            if (one.lost >= 0 && one.bond != Kin.Bond.RIVAL && now() - one.lost < 72000) {
                return one;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ hablar con otros vecinos

    /** Sin nada mejor que hacer que charlar. */
    public boolean isFree() {
        return isAtPeace() && !npc.isArcher() && !npc.isBaby() && partner == null && !npc.isSleeping();
    }

    /** Puede seguir atendiendo un puesto: con un cliente hablandole tambien. */
    public boolean isAtWork() {
        return npc.isAlive() && !npc.isPassenger() && npc.getTarget() == null && leader == null && !hasNews() && !isAlarmed();
    }

    /** Nada lo apura: puede irse a dormir o a que lo curen. */
    public boolean isAtPeace() {
        return npc.isAlive() && !npc.isPassenger() && npc.getTarget() == null && leader == null && talker == null && !hasNews() && !isSurprised() && !isAlarmed();
    }

    public void chatWith(FactionNpcEntity other, int ticks) {
        partner = other;
        partnerUntil = now() + ticks;
    }

    public void endChat() {
        partner = null;
    }

    /** Alguien con fama en el reino, buena o mala, que anda cerca: da de que hablar. */
    @Nullable
    public Player gossip() {
        Player near = npc.level().getNearestPlayer(npc, 14.0);
        return near != null && !near.isSpectator() && Math.abs(Reputation.get(near, npc.getKingdom())) >= 20 ? near : null;
    }

    /** Al que pasa cerca le dice algo, cada tanto. */
    private void greet() {
        Player near = npc.level().getNearestPlayer(npc, 5.0);
        if (!(near instanceof ServerPlayer player) || player.isSpectator() || !isFree() || now() - player.getPersistentData().getLong("pa_saludo") < 160 || npc.getRandom().nextInt(4) > 0
                || !Crimes.sees(npc, player)) {
            return;
        }
        Memory memory = of(player.getUUID());
        if (now() - memory.greeted < 4800) {
            return;
        }
        memory.greeted = now();
        player.getPersistentData().putLong("pa_saludo", now());
        int attitude = attitude(player);
        String own = npc.getRandom().nextInt(3) == 0 ? npc.getKingdom().id() : personality().id();
        String pool = attitude < Bonds.COLD ? "paso_mal" : player.getHealth() < player.getMaxHealth() * 0.4F ? "paso_herido" : attitude >= Bonds.FRIEND ? "paso_amigo"
                : npc.getRandom().nextBoolean() ? "charla." + own : Talks.suits("noche", npc) ? "paso_noche" : "paso_nuevo";
        npc.getLookControl().setLookAt(player);
        Speech.say(npc, Speech.line(npc, pool, player.getName()));
    }

    // ------------------------------------------------------------------ crimenes

    /** Lo vio con sus propios ojos. Devuelve false si ya lo sabia o si es tan amigo que se hace el distraido. */
    boolean witness(ServerPlayer player, Crime crime) {
        Memory memory = of(player.getUUID());
        if (crime == Crime.THEFT && memory.crime == null && memory.bond >= Bonds.INTIMATE) {
            return false;
        }
        memory.trail = now();
        if (memory.crime != null && memory.crime.compareTo(crime) >= 0 && now() - memory.when < SAME_CRIME) {
            return false;
        }
        memory.crime = memory.crime == null || crime.compareTo(memory.crime) > 0 ? crime : memory.crime;
        memory.when = now();
        memory.told = false;
        memory.bond = Mth.clamp(memory.bond + crime.bond, -100, MOST);
        Reputation.learned(player, npc, crime, memory.when);
        surprised = now();
        culprit = player.getUUID();
        abandon(player.getUUID());
        return true;
    }

    private void hear(UUID player, Crime crime, long when) {
        Memory memory = of(player);
        memory.trail = now();
        if (memory.crime == null || when > memory.when) {
            memory.crime = memory.crime == null || crime.compareTo(memory.crime) > 0 ? crime : memory.crime;
            memory.when = when;
            memory.told = true;
            memory.bond = Mth.clamp(memory.bond + crime.bond / 2, -100, MOST);
            if (npc.level().getPlayerByUUID(player) instanceof ServerPlayer culprit) {
                Reputation.learned(culprit, npc, crime, when);
            }
        }
        abandon(player);
    }

    /** Sono la alarma: tiene que ir a ese lugar, sin saber quien fue. exit: es una salida, y se queda ahi. */
    void raise(BlockPos at, boolean exit, int ticks) {
        alarmed = now() + ticks;
        alarmAt = at;
        alarmExit = exit;
        if (leader != null) {
            abandon(leader);
        }
    }

    /** Adonde lo mando la alarma, mientras no tenga a quien perseguir; null si no hay ninguna. */
    @Nullable
    public BlockPos alarm() {
        return isAlarmed() && npc.getTarget() == null && !isSurprised() ? alarmAt : null;
    }

    public boolean guardsExit() {
        return alarmExit;
    }

    /** La alarma suena mas tiempo. */
    void keepAlarmed(int ticks) {
        alarmed = Math.max(alarmed, now() + ticks);
    }

    public boolean isAlarmed() {
        return now() < alarmed;
    }

    public boolean hasNews() {
        return memories.values().stream().anyMatch(m -> m.crime != null && !m.told);
    }

    /** Se da por vencido: no encontro a quien contarle. */
    public void dropNews() {
        memories.values().forEach(m -> m.told = true);
    }

    /** Le cuenta todo lo que vio a ese, y se enteran los guardias que esten cerca de el. */
    public void tell(FactionNpcEntity listener) {
        memories.forEach((id, memory) -> {
            if (memory.crime == null || memory.told) {
                return;
            }
            memory.told = true;
            listener.mind().hear(id, memory.crime, memory.when);
            boolean guards = listener.isGuard();
            for (FactionNpcEntity other : npc.level().getEntitiesOfClass(FactionNpcEntity.class, listener.getBoundingBox().inflate(SHOUT),
                    o -> o != npc && o.isGuard() && o.isAlive() && o.isAlliedTo(npc))) {
                other.mind().hear(id, memory.crime, memory.when);
                guards = true;
            }
            if (guards && npc.level().getPlayerByUUID(id) instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("pa.crimen.aviso", npc.getName()), true);
            }
        });
    }

    private boolean atLarge(Player player, Memory memory) {
        return memory.crime != null && memory.when > Reputation.lastDeath(player);
    }

    /** A quien hay que ir a buscar: alguien que le debe una, o para un guardia, un enemigo del reino. */
    @Nullable
    public Player wanted() {
        for (Player player : npc.level().players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
                continue;
            }
            Memory memory = memories.get(player.getUUID());
            if (memory != null && atLarge(player, memory) || npc.isGuard() && Reputation.get(player, npc.getKingdom()) <= Reputation.OUTLAW) {
                return player;
            }
        }
        return null;
    }

    public boolean isAfter(Player player) {
        return fights() && player == wanted();
    }

    /** Los miedosos no se le acercan a alguien al que vieron hacer algo malo. */
    public boolean dreads(Player player) {
        Memory memory = memories.get(player.getUUID());
        return memory != null && memory.crime != null && !fights() && (memory.crime == Crime.MURDER || atLarge(player, memory));
    }

    public void keepTrail(Player player) {
        of(player.getUUID()).trail = now();
    }

    public boolean onTrail(Player player) {
        Memory memory = memories.get(player.getUUID());
        return memory != null && now() - memory.trail < TRAIL;
    }

    public boolean isSurprised() {
        return now() - surprised < SURPRISE;
    }

    @Nullable
    Crime crimeOf(Player player) {
        Memory memory = memories.get(player.getUUID());
        return memory == null ? null : memory.crime;
    }

    // ------------------------------------------------------------------ seguir a alguien

    /** Tuvo trato con algun jugador, bueno o malo. */
    public boolean isAcquainted() {
        return !memories.isEmpty() || leader != null;
    }

    @Nullable
    public Player leader() {
        return leader == null || waiting ? null : npc.level().getPlayerByUUID(leader);
    }

    boolean follows(Player player) {
        return player.getUUID().equals(leader);
    }

    boolean isWaiting() {
        return waiting;
    }

    void follow(Player player) {
        if (home == null && npc.hasRestriction()) {
            home = npc.getRestrictCenter();
        }
        leader = player.getUUID();
        waiting = false;
        npc.clearRestriction();
    }

    void stay() {
        waiting = true;
        npc.restrictTo(npc.blockPosition(), 2);
    }

    void goHome() {
        leader = null;
        waiting = false;
        if (home != null) {
            npc.restrictTo(home, RETURN); // hasta que llegue; despues vuelve a tener toda su zona (ver tick)
            if (home.distSqr(npc.blockPosition()) > 64 * 64) {
                npc.stopRiding();
                npc.level().getChunkAt(home);
                npc.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
            }
            home = null;
        }
    }

    private void abandon(UUID player) {
        if (player.equals(leader)) {
            goHome();
        }
    }

    /** Se queda quieto mirando al que le habla. */
    void listen(@Nullable Player player) {
        talker = player == null ? null : player.getUUID();
        talkUntil = now() + 600;
    }

    // ------------------------------------------------------------------ cada tick, solo en el servidor

    public void tick() {
        if (partner != null && (now() > partnerUntil || !partner.isAlive() || npc.getTarget() != null)) {
            partner = null;
        }
        if (partner != null) {
            npc.getNavigation().stop();
            npc.getLookControl().setLookAt(partner, 30.0F, 30.0F);
        }
        if ((npc.tickCount + npc.getId()) % 30 == 0) {
            greet();
        }
        Player shown = isSurprised() ? culprit == null ? null : npc.level().getPlayerByUUID(culprit)
                : talker == null || now() > talkUntil ? null : npc.level().getPlayerByUUID(talker);
        if (shown != null && shown.distanceToSqr(npc) < (isSurprised() ? 4096 : 64)) {
            npc.getNavigation().stop();
            npc.getLookControl().setLookAt(shown, 60.0F, 60.0F);
        } else {
            talker = null;
        }
        if (now() == surprised + 1 && npc.onGround()) {
            npc.getJumpControl().jump(); // el salto del susto
        }
        if (npc.tickCount % 20 == 0 && fights() && hasNews()) {
            npc.level().getEntitiesOfClass(FactionNpcEntity.class, npc.getBoundingBox().inflate(12.0),
                    o -> o != npc && o.isGuard() && o.isAlive() && o.isAlliedTo(npc) && npc.hasLineOfSight(o)).stream().findAny().ifPresent(this::tell);
        }
        if (leader == null && npc.tickCount % 20 == 0 && npc.getRestrictRadius() == RETURN) {
            BlockPos at = npc.getRestrictCenter();
            if (npc.isWithinRestriction()) {
                npc.setHome(at);
                npc.useDoors(false);
            } else if (talker == null && npc.getTarget() == null && npc.getNavigation().isDone()) {
                npc.useDoors(true);
                npc.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.9);
            }
        }
        if (leader != null && npc.tickCount % 100 == 0 && of(leader).bond < Bonds.FRIEND - 10) {
            abandon(leader);
        }
    }

    // ------------------------------------------------------------------ guardado

    public CompoundTag save() {
        ListTag list = new ListTag();
        memories.forEach((id, m) -> {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putInt("Bond", m.bond);
            if (m.crime != null) {
                tag.putString("Crime", m.crime.name());
                tag.putLong("When", m.when);
                tag.putBoolean("Told", m.told);
            }
            tag.putLong("Seen", m.seen);
            tag.putLong("TalkDay", m.talkDay);
            tag.putInt("Talks", m.talks);
            ListTag told = new ListTag();
            m.shared.forEach(t -> told.add(StringTag.valueOf(t)));
            tag.put("Said", told);
            tag.putInt("Rumors", m.rumors);
            tag.putInt("Favor", m.favor);
            tag.putLong("FavorDay", m.favorDay);
            tag.putBoolean("Named", m.named);
            tag.putBoolean("Arcane", m.arcane);
            tag.putLong("ArcaneDay", m.arcaneDay);
            tag.putLong("FavorDone", m.favorDone);
            tag.putInt("Favors", m.favors);
            tag.putLong("TreatDay", m.treatDay);
            tag.putLong("SorryDay", m.sorryDay);
            tag.putLong("Cured", m.cured);
            tag.putLong("Joked", m.joked);
            tag.putString("Gift", m.gift);
            tag.putInt("Repeats", m.repeats);
            tag.putLong("GiftDay", m.giftDay);
            tag.putInt("GiftToday", m.giftToday);
            list.add(tag);
        });
        CompoundTag out = new CompoundTag();
        out.put("Memories", list);
        if (leader != null) {
            out.putUUID("Leader", leader);
            out.putBoolean("Waiting", waiting);
        }
        if (home != null) {
            out.putLong("Home", home.asLong());
        }
        if (kin != null) {
            ListTag own = new ListTag();
            kin.forEach(k -> own.add(k.save()));
            out.put("Kin", own);
        }
        return out;
    }

    public void load(CompoundTag in) {
        memories.clear();
        for (Tag each : in.getList("Memories", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) each;
            Memory m = of(tag.getUUID("Id"));
            m.bond = tag.getInt("Bond");
            if (tag.contains("Crime")) {
                m.crime = Crime.valueOf(tag.getString("Crime"));
                m.when = tag.getLong("When");
                m.told = tag.getBoolean("Told");
            }
            if (tag.contains("Seen")) { // antes de la v0.4.135 no estaba nada de esto
                m.seen = tag.getLong("Seen");
                m.talkDay = tag.getLong("TalkDay");
                m.talks = tag.getInt("Talks");
                tag.getList("Said", Tag.TAG_STRING).forEach(t -> m.shared.add(t.getAsString()));
                m.rumors = tag.getInt("Rumors");
                m.favor = tag.getInt("Favor");
                m.favorDay = tag.getLong("FavorDay");
                m.named = tag.getBoolean("Named");
                m.arcane = tag.getBoolean("Arcane");
                m.arcaneDay = tag.contains("ArcaneDay") ? tag.getLong("ArcaneDay") : -1;
                m.favorDone = tag.getLong("FavorDone");
                m.favors = tag.getInt("Favors");
                m.treatDay = tag.getLong("TreatDay");
                m.sorryDay = tag.getLong("SorryDay");
                m.cured = tag.getLong("Cured");
            }
            m.joked = tag.getLong("Joked");
            m.gift = tag.getString("Gift");
            m.repeats = tag.getInt("Repeats");
            m.giftDay = tag.getLong("GiftDay");
            m.giftToday = tag.getInt("GiftToday");
        }
        leader = in.hasUUID("Leader") ? in.getUUID("Leader") : null;
        waiting = in.getBoolean("Waiting");
        home = in.contains("Home") ? BlockPos.of(in.getLong("Home")) : null;
        if (in.contains("Kin")) {
            kin = new ArrayList<>();
            in.getList("Kin", Tag.TAG_COMPOUND).forEach(tag -> kin.add(Kin.load((CompoundTag) tag)));
        }
    }
}
