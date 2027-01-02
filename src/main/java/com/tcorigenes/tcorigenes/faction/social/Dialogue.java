// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.item.Arcan;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * La charla de un jugador con un habitante. La lleva el servidor: cada paso es una frase del habitante y una lista de respuestas, y cada respuesta
 * lleva al paso siguiente. El cliente (TalkScreen) solo muestra y manda cual eligio.
 */
public final class Dialogue {
    /** De que se trata una respuesta: le da el color al punto de la izquierda. BYE cierra la charla. */
    public enum Kind { TALK, ASK, FAVOR, GIFT, HEAL, JOKE, GO, BYE }

    private record Choice(Kind kind, Component text, boolean enabled, Runnable run) {
    }

    private static final int TALKS_PER_DAY = 4;
    private static final int JOKE_REST = 2400;
    private static final int HEAL_REST = 6000;
    /** Con menos vinculo que esto el medico cobra. */
    private static final int FREE_CURE = 15;
    private static final int CURE_PRICE = 9;
    /** Cuantos lugares se ofrecen juntos: con las dos respuestas de siempre son nueve, las que se eligen con las teclas 1 a 9. */
    private static final int PLACES = 7;
    /** Dias que espera a que le traigan lo que pidio. */
    private static final int FAVOR_DAYS = 3;
    /** A que se dedica cada vecino. */
    private static final String[] TRADES = {"panadero", "sastre", "alfarero", "carpintero", "pescador", "jardinero", "musico", "escriba", "herrero", "molinero"};

    private final ServerPlayer player;
    private final FactionNpcEntity npc;
    private final Mind mind;
    private final Mind.Memory memory;
    private final List<Choice> choices = new ArrayList<>();
    private int turn;

    private Dialogue(ServerPlayer player, FactionNpcEntity npc) {
        this.player = player;
        this.npc = npc;
        this.mind = npc.mind();
        this.memory = mind.of(player.getUUID());
    }

    // ------------------------------------------------------------------ entrada

    public static void open(ServerPlayer player, FactionNpcEntity npc) {
        if (!canTalk(player, npc)) {
            return;
        }
        Dialogue other = npc.mind().dialogue;
        if (other != null && other.player != player && canHear(other.player, npc)) {
            player.displayClientMessage(Component.translatable("pa.habla.ocupado", Introductions.nameFor(player, npc)), true);
            return;
        }
        Dialogue talk = new Dialogue(player, npc);
        npc.mind().dialogue = talk;
        npc.mind().listen(player);
        talk.hello();
    }

    public static void answer(ServerPlayer player, FactionNpcEntity npc, int turn, int choice) {
        Dialogue talk = npc.mind().dialogue;
        if (talk == null || talk.player != player) {
            return;
        }
        if (choice < 0 || !canTalk(player, npc)) {
            npc.mind().listen(null);
            npc.mind().dialogue = null;
            if (choice < 0 && talk.turn > 1 && npc.isAlive() && !talk.isCold()) {
                Speech.say(npc, Speech.line(npc, npc.isBaby() ? "nino.adios" : "adios"));
            }
        } else if (turn == talk.turn && choice < talk.choices.size() && talk.choices.get(choice).enabled) {
            npc.mind().listen(player);
            talk.choices.get(choice).run.run();
        }
    }

    private static boolean canHear(ServerPlayer player, FactionNpcEntity npc) {
        return player.isAlive() && !player.isRemoved() && player.level() == npc.level() && npc.distanceToSqr(player) <= 64.0;
    }

    private static boolean canTalk(ServerPlayer player, FactionNpcEntity npc) {
        if (!npc.isAlive() || player.isSpectator() || !canHear(player, npc)) {
            return false;
        }
        if (npc.getTarget() == player || npc.mind().isAfter(player) || npc.mind().hasNews()) {
            player.displayClientMessage(Speech.line(npc, "hostil"), true);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ armado de cada paso

    private Component line(String pool, Object... args) {
        return Speech.line(npc, pool, args);
    }

    private void add(Kind kind, String key, Runnable run, Object... args) {
        choices.add(new Choice(kind, Component.translatable("pa.habla.op." + key, args), true, run));
    }

    private void send(Component said) {
        turn++;
        Crime crime = mind.crimeOf(player);
        Voices.TALK.from(npc);
        Networking.sendToPlayer(player, new TalkPacket(npc.getId(), turn, mind.bond(player), Reputation.get(player, npc.getKingdom()), mind.personality().ordinal(), mind.mood().ordinal(),
                crime == null ? -1 : crime.ordinal(), npc.isGuard() ? Bonds.GUARD_FRIEND : Bonds.FRIEND, said,
                choices.stream().map(c -> new TalkPacket.Option(c.kind, c.text, c.enabled)).toList()));
    }

    private boolean isCold() {
        return mind.attitude(player) < Bonds.COLD;
    }

    private long day() {
        return npc.level().getGameTime() / 24000;
    }

    private void hello() {
        int attitude = mind.attitude(player);
        long last = memory.seen;
        memory.seen = npc.level().getGameTime();
        if (npc.isBaby()) {
            child(line(isCold() ? "nino.miedo" : attitude >= Bonds.FRIEND ? "nino.amigo" : "nino.saludo", player.getName()));
            return;
        }
        Kin lost = mind.mourned();
        boolean away = last > 0 && memory.seen - last > 72000;
        if (memory.favor >= 0 && day() - memory.favorDay > FAVOR_DAYS) {
            memory.favor = -1;
        }
        String pool = "saludo_mal";
        if (attitude >= Bonds.COLD) {
            if (player.getHealth() < player.getMaxHealth() * 0.4F) {
                pool = "saludo_herido";
            } else if (memory.bond >= Bonds.FRIEND && day() - memory.treatDay >= 3 && lost == null) {
                memory.treatDay = day();
                ItemHandlerHelper.giveItemToPlayer(player, treat());
                pool = "saludo_regalo";
            } else if (lost != null) {
                root(line("luto", lost.name));
                return;
            } else if (memory.favor >= 0) {
                pool = "saludo_favor";
            } else if (away && memory.bond >= FREE_CURE) {
                pool = "saludo_hace_mucho";
            } else if (Talks.suits("roto", npc) && npc.getRandom().nextBoolean()) {
                pool = "saludo_roto";
            } else if (Talks.suits("lluvia", npc) && npc.level().canSeeSky(npc.blockPosition()) && npc.getRandom().nextBoolean()) {
                pool = "saludo_lluvia";
            } else if (Talks.suits("noche", npc) && !npc.isGuard() && npc.getRandom().nextBoolean()) {
                pool = "saludo_noche";
            } else if (attitude < Bonds.FRIEND && isKindred() && npc.getRandom().nextInt(3) == 0) {
                pool = "saludo_paisano";
            } else {
                pool = attitude < 15 ? "saludo_nuevo" : attitude < Bonds.FRIEND ? "saludo_conocido" : attitude < Bonds.INTIMATE ? "saludo_amigo" : "saludo_intimo";
            }
        }
        root(line(pool, player.getName()));
    }

    /** De su misma raza, si es una que se nota: entre humanos no llama la atencion. */
    private boolean isKindred() {
        Race race = FavorManager.getFavorRace(player);
        return race == NpcRaces.of(npc) && race != Race.HUMANO;
    }

    /** Con un chico se habla de otras cosas: como se llama, a que juega, un cuento. Ni favores, ni acompañar, ni chismes de grandes. */
    private void child(Component said) {
        choices.clear();
        if (isCold()) {
            add(Kind.TALK, "perdon", this::sorry);
        } else {
            add(Kind.ASK, "nino.quien", () -> {
                Introductions.tell(player, npc);
                child(line("nino.soy", npc.getName()));
            });
            add(Kind.ASK, "nino.juego", () -> child(line("nino.juego")));
            add(Kind.ASK, "familia", () -> child(family()));
            add(Kind.TALK, "nino.cuento", () -> {
                boolean first = memory.talkDay != day();
                memory.talkDay = day();
                if (first) {
                    Bonds.react(npc, player, 4);
                }
                child(line(first ? "nino.cuento" : "nino.otro_dia"));
            });
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            add(Kind.GIFT, "regalar", () -> child(line(Bonds.gift(npc, player, memory).equals("regalo_feo") ? "nino.regalo_feo" : "nino.regalo", player.getName())), held.getHoverName());
        }
        add(Kind.BYE, "chau", () -> {
        });
        send(said);
    }

    private void root(Component said) {
        if (npc.isBaby()) {
            child(said);
            return;
        }
        choices.clear();
        if (isCold()) {
            add(Kind.ASK, "que_pasa", () -> {
                Crime crime = mind.crimeOf(player);
                root(line("te_hice." + (crime == null ? "fama" : crime.name().toLowerCase(Locale.ROOT))));
            });
            add(Kind.TALK, "perdon", this::sorry);
        } else {
            if (npc.isSelling()) {
                add(Kind.GIFT, "comerciar", this::trade);
            }
            add(Kind.TALK, "charlar", this::talk);
            add(Kind.ASK, "preguntar", () -> ask(line("pregunta")));
            favorChoice();
            if (npc.job() == Job.HEALER && player.getHealth() < player.getMaxHealth()) {
                boolean free = memory.bond >= FREE_CURE;
                choices.add(new Choice(Kind.HEAL, free ? Component.translatable("pa.habla.op.curar") : Component.translatable("pa.habla.op.curar_paga", many(Arcan.of(CURE_PRICE).get(0))),
                        free || Arcan.purse(player) >= CURE_PRICE, this::heal));
            }
            add(Kind.JOKE, "broma", this::jokes);
            if (memory.bond >= ArcaneNames.ASKS && FavorManager.getFavorRace(player) == Race.SIERVO_DE_LA_LUNA) {
                add(Kind.ASK, "arcano", this::arcane);
            }
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            add(Kind.GIFT, "regalar", () -> root(line(Bonds.gift(npc, player, memory), player.getName())), held.getHoverName());
        }
        if (mind.follows(player)) {
            if (mind.isWaiting()) {
                add(Kind.GO, "seguime", this::follow);
            } else {
                add(Kind.GO, "espera", () -> {
                    mind.stay();
                    root(line("espera"));
                });
            }
            add(Kind.GO, "casa", () -> {
                mind.goHome();
                root(line("casa", player.getName()));
            });
        } else if (!isCold()) {
            add(Kind.GO, "seguime", this::follow);
        }
        add(Kind.BYE, "chau", () -> {
        });
        send(said);
    }

    // ------------------------------------------------------------------ charlar

    private void talk() {
        if (memory.talkDay != day()) {
            memory.talkDay = day();
            memory.talks = 0;
        }
        if (memory.talks >= TALKS_PER_DAY) {
            root(line("cansado"));
            return;
        }
        List<Talks.Topic> fitting = Talks.BOOK.temas().stream().filter(t -> Talks.suits(t.quien(), npc)).toList();
        List<Talks.Topic> fresh = fitting.stream().filter(t -> !memory.shared.contains(t.id())).toList();
        if (fresh.isEmpty()) {
            // ya hablaron de todo: vuelven sobre lo mismo
            fitting.forEach(t -> memory.shared.remove(t.id()));
            fresh = fitting;
        }
        // lo que esta pasando ahora se comenta primero
        List<Talks.Topic> now = fresh.stream().filter(t -> Talks.isMoment(t.quien())).toList();
        List<Talks.Topic> from = !now.isEmpty() && npc.getRandom().nextInt(3) > 0 ? now : fresh;
        Talks.Topic topic = from.get(npc.getRandom().nextInt(from.size()));
        memory.shared.add(topic.id());
        memory.talks++;
        String key = "pa.habla.tema." + topic.id();
        choices.clear();
        List<Integer> order = IntStream.range(0, topic.efecto().length).boxed().collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(order);
        for (int i : order) {
            choices.add(new Choice(Kind.TALK, Component.translatable(key + ".r" + i), true, () -> {
                int effect = topic.efecto()[i];
                int bonus = mind.mood().bonus + (effect > 0 && mind.personality().talk >= 3 ? 1 : 0);
                if (effect != 0) {
                    Bonds.react(npc, player, effect > 0 ? Math.max(1, effect + bonus) : Math.min(-1, effect + bonus));
                }
                root(Component.translatable(key + ".a" + i));
            }));
        }
        send(Component.translatable(key));
    }

    private void jokes() {
        long now = npc.level().getGameTime();
        if (now - memory.joked < JOKE_REST) {
            root(line("cansado"));
            return;
        }
        choices.clear();
        List<Integer> all = IntStream.range(0, Talks.BOOK.chistes()).boxed().collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(all);
        for (int joke : all.subList(0, 3)) {
            choices.add(new Choice(Kind.JOKE, Component.translatable("pa.habla.chiste." + joke), true, () -> {
                memory.joked = now;
                if (!memory.shared.add("chiste" + joke)) {
                    Bonds.react(npc, player, -2);
                    root(line("chiste_viejo"));
                    return;
                }
                boolean funny = npc.getRandom().nextInt(100) < mind.personality().humor + mind.bond(player) / 4 + mind.mood().bonus * 15;
                Bonds.react(npc, player, funny ? 5 : -3);
                root(line(funny ? "broma_bien" : "broma_mal"));
            }));
        }
        add(Kind.TALK, "volver", () -> root(line("algo_mas")));
        send(line("a_ver"));
    }

    private void sorry() {
        if (memory.sorryDay == day()) {
            root(line("perdon_no"));
            return;
        }
        memory.sorryDay = day();
        boolean heard = mind.crimeOf(player) != Crime.MURDER && npc.getRandom().nextInt(100) < 45 + mind.personality().talk * 10;
        if (heard) {
            Bonds.react(npc, player, 10);
            Reputation.add(player, npc.getKingdom(), 2);
        }
        root(line(heard ? "perdon_si" : "perdon_no"));
    }

    // ------------------------------------------------------------------ preguntar

    private void ask(Component said) {
        choices.clear();
        add(Kind.ASK, "quien", () -> {
            Introductions.tell(player, npc);
            ask(line("soy." + Talks.job(npc), npc.getName()));
        });
        add(Kind.ASK, "familia", () -> ask(family()));
        Map<String, BlockPos> places = Repairs.places(player.serverLevel(), npc.blockPosition());
        if (mind.attitude(player) < Bonds.FRIEND) {
            places.remove("alcantarilla"); // eso se le cuenta solo a un amigo
        }
        if (!places.isEmpty()) {
            add(Kind.ASK, "lugar", () -> where(places, 0));
        }
        add(Kind.ASK, "rumor", () -> ask(Component.translatable("pa.habla.rumor." + rumor())));
        add(Kind.ASK, "opinas", () -> ask(opinion()));
        add(Kind.ASK, "reino", () -> ask(line("reino." + npc.getKingdom().id())));
        add(Kind.TALK, "volver", () -> root(line("algo_mas")));
        send(said);
    }

    /** Los va contando de a uno, sin repetir hasta terminar. */
    private int rumor() {
        return Math.floorMod(npc.getUUID().hashCode() + memory.rumors++, Talks.BOOK.rumores());
    }

    /** De a PLACES, del mas cercano al mas lejano. */
    private void where(Map<String, BlockPos> places, int from) {
        choices.clear();
        List<Map.Entry<String, BlockPos>> near = places.entrySet().stream().sorted(Comparator.comparingDouble(e -> e.getValue().distSqr(npc.blockPosition()))).toList();
        int to = Math.min(from + PLACES, near.size());
        near.subList(from, to).forEach(e -> {
            Component place = Component.translatable("pa.habla.lugar." + e.getKey());
            choices.add(new Choice(Kind.ASK, place, true, () -> {
                Guide.show(player, e.getValue());
                ask(way(place, e.getValue()));
            }));
        });
        if (near.size() > PLACES) {
            add(Kind.ASK, "otros_lugares", () -> where(places, to < near.size() ? to : 0));
        }
        add(Kind.TALK, "volver", () -> root(line("algo_mas")));
        send(line("buscas"));
    }

    private Component way(Component place, BlockPos pos) {
        double far = Math.hypot(pos.getX() + 0.5 - player.getX(), pos.getZ() + 0.5 - player.getZ());
        MutableComponent out = far < 8.0 ? Component.translatable("pa.habla.donde_aca", place) : line("donde", place, heading(pos.getCenter()), steps(far)).copy();
        double up = pos.getY() - player.getY();
        return up > 3.0 ? out.append(Component.translatable("pa.habla.donde_arriba")) : up < -3.0 ? out.append(Component.translatable("pa.habla.donde_abajo")) : out;
    }

    private static int steps(double far) {
        return Math.max(5, (int) Math.round(far / 5.0) * 5);
    }

    private Component heading(Vec3 to) {
        double yaw = Math.toDegrees(Mth.atan2(-(to.x - player.getX()), to.z - player.getZ()));
        return Component.translatable("pa.habla.rumbo." + Math.floorMod(Math.round(yaw / 45.0), 8));
    }

    private Component family() {
        List<Kin> kin = mind.kin();
        if (kin.isEmpty()) {
            return line(npc.isBaby() ? "nino.solo" : "familia.nadie");
        }
        Kin one = kin.get(Math.floorMod(memory.families++, kin.size()));
        if (one.lost >= 0) {
            return line(npc.isBaby() ? "nino.luto" : "luto", one.name);
        }
        MutableComponent out = line(npc.isBaby() && one.bond == Kin.Bond.AMIGO ? "nino.amiguito" : one.key(), Component.literal(one.name).withStyle(ChatFormatting.GOLD)).copy();
        Entity body = player.serverLevel().getEntity(one.id);
        if (body != null && body.distanceToSqr(player) > 36.0) {
            out.append(Component.translatable("pa.habla.anda", heading(body.position()), steps(body.distanceTo(player))));
        }
        return out;
    }

    private Component opinion() {
        int attitude = mind.attitude(player);
        String level = attitude < -60 ? "odio" : attitude < 0 ? "mal" : attitude < 15 ? "nuevo" : attitude < Bonds.FRIEND ? "conocido" : attitude < Bonds.INTIMATE ? "amigo" : "intimo";
        MutableComponent out = line("opinas." + level).copy();
        if (memory.favors > 1) {
            out.append(Component.translatable("pa.habla.opinas_favores", memory.favors));
        }
        return mind.crimeOf(player) != null ? out.append(Component.translatable("pa.habla.opinas_crimen")) : out;
    }

    // ------------------------------------------------------------------ favores

    private Item wanted(int favor) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(Talks.BOOK.favores().get(favor).item()));
    }

    private int count(Item item) {
        return player.getInventory().items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static Component many(ItemStack stack) {
        return Component.literal(stack.getCount() + "× ").append(stack.getItem().getName(stack)).withStyle(ChatFormatting.GOLD);
    }

    private void favorChoice() {
        if (memory.favor >= Talks.BOOK.favores().size()) {
            memory.favor = -1; // quedo de una version con mas favores
        }
        if (memory.favor < 0) {
            add(Kind.FAVOR, "favor", this::offer);
            return;
        }
        Item item = wanted(memory.favor);
        int need = Talks.BOOK.favores().get(memory.favor).cantidad();
        int have = count(item);
        if (have >= need) {
            add(Kind.FAVOR, "favor_dar", this::deliver, many(new ItemStack(item, need)));
        } else {
            choices.add(new Choice(Kind.FAVOR, Component.translatable("pa.habla.op.favor_falta", new ItemStack(item).getHoverName(), have, need), false, () -> {
            }));
        }
    }

    private void offer() {
        List<Talks.Favor> all = Talks.BOOK.favores();
        List<Integer> fitting = IntStream.range(0, all.size()).filter(i -> Talks.suits(all.get(i).quien(), npc)).boxed().toList();
        if (memory.favorDone == day() || fitting.isEmpty()) {
            root(line("favor_no"));
            return;
        }
        // el mismo pedido todo el dia, aunque le digan que no
        int favor = fitting.get(new Random(npc.getUUID().getLeastSignificantBits() ^ day()).nextInt(fitting.size()));
        choices.clear();
        add(Kind.FAVOR, "acepto", () -> {
            memory.favor = favor;
            memory.favorDay = day();
            root(line("favor_gracias"));
        });
        add(Kind.TALK, "ahora_no", () -> root(line("favor_despues")));
        send(Component.translatable("pa.habla.favor." + favor, many(new ItemStack(wanted(favor), all.get(favor).cantidad()))));
    }

    private void deliver() {
        Item item = wanted(memory.favor);
        int left = Talks.BOOK.favores().get(memory.favor).cantidad();
        if (count(item) < left) {
            root(line("algo_mas"));
            return;
        }
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), left, player.inventoryMenu.getCraftSlots());
        memory.favor = -1;
        memory.favorDone = day();
        memory.favors++;
        Bonds.react(npc, player, 12);
        Reputation.add(player, npc.getKingdom(), 5);
        Arcan.pay(player, 12 + npc.getRandom().nextInt(16));
        player.giveExperiencePoints(12);
        root(line("favor_listo"));
    }

    /** Lo que le guarda a un amigo. */
    private ItemStack treat() {
        return switch (npc.job()) {
            case GUARD, ARCHER, SENTRY, GUNNER, MAGE, WATCH -> new ItemStack(Items.ARROW, 8 + npc.getRandom().nextInt(9));
            case HEALER -> PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.HEALING);
            case BUILDER -> new ItemStack(Items.TORCH, 12);
            case CITIZEN -> switch (npc.getRandom().nextInt(4)) {
                case 0 -> new ItemStack(Items.BREAD, 2);
                case 1 -> new ItemStack(Items.CANDLE, 2);
                case 2 -> Arcan.of(5 + npc.getRandom().nextInt(4)).get(0);
                default -> new ItemStack(Items.IRON_INGOT, 2);
            };
        };
    }

    // ------------------------------------------------------------------ curar y acompañar

    private void heal() {
        long now = npc.level().getGameTime();
        if (!mind.helps(player)) {
            root(line("rata_no_cura"));
            return;
        }
        if (now - memory.cured < HEAL_REST) {
            root(line("curar_espera"));
            return;
        }
        if (memory.bond < FREE_CURE) {
            if (!Arcan.charge(player, CURE_PRICE)) {
                root(line("algo_mas"));
                return;
            }
        }
        memory.cured = now;
        npc.swing(InteractionHand.MAIN_HAND);
        player.heal(player.getMaxHealth() * 0.5F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.9F, 1.1F);
        root(line("curado"));
    }

    /** Solo si confia lo suficiente, y aun asi lo piensa: una vez por dia, con mas suerte cuanto mas lo quiere. */
    private void arcane() {
        if (!memory.arcane) {
            if (memory.arcaneDay == day()) {
                root(line("arcano_manana"));
                return;
            }
            memory.arcaneDay = day();
            int over = memory.bond - ArcaneNames.trust(npc);
            if (over < 0) {
                root(line("arcano_no"));
                return;
            }
            if (npc.getRandom().nextFloat() > 0.3F + over / 600.0F) {
                root(line("arcano_duda"));
                return;
            }
            memory.arcane = true;
        }
        ArcaneNames.hear(player, npc);
        root(line("arcano_si", Component.literal(ArcaneNames.of(npc)).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)));
        player.displayClientMessage(Component.translatable("pa.compendio.recordar").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private void trade() {
        if (!npc.isSelling()) {
            root(line("algo_mas"));
            return;
        }
        npc.setTradingPlayer(player);
        npc.openTradingScreen(player, Component.translatable("pa.mercado.titulo", trade(npc)), 0);
    }

    private void follow() {
        root(line(Bonds.follow(player, npc), player.getName()));
    }

    // ------------------------------------------------------------------ quien es

    /** Su oficio, con genero: el de un vecino sale de su UUID. Sirve en los dos lados. */
    public static Component trade(FactionNpcEntity npc) {
        return Component.translatable("pa.habla.oficio." + craft(npc) + (npc.isFemale() ? ".f" : ".m"));
    }

    static String craft(FactionNpcEntity npc) {
        String trade = npc.isBaby() ? "nino" : Talks.job(npc);
        if (!trade.equals("vecino")) {
            return trade;
        }
        int seed = npc.getUUID().hashCode();
        int food = Math.floorMod(seed >>> 15, 10); // tres de cada diez trabajan con la comida
        return food < 3 ? food == 0 ? "carnicero" : "agricultor" : TRADES[Math.floorMod(seed >>> 9, TRADES.length)];
    }
}
