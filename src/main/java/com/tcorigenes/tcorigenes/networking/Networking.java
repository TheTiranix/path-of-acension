// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking;

import com.tcorigenes.tcorigenes.networking.packet.CompendiumPacket;
import com.tcorigenes.tcorigenes.networking.packet.NeonStrikePacket;
import com.tcorigenes.tcorigenes.networking.packet.NeonPointPacket;
import com.tcorigenes.tcorigenes.networking.packet.MadnessPacket;
import com.tcorigenes.tcorigenes.networking.packet.BestiaryPacket;
import com.tcorigenes.tcorigenes.networking.packet.SwingPacket;
import com.tcorigenes.tcorigenes.networking.packet.ElectrifyPacket;
import com.tcorigenes.tcorigenes.networking.packet.BatteryPacket;
import com.tcorigenes.tcorigenes.ability.network.AbilityCooldownSyncPacket;
import com.tcorigenes.tcorigenes.ability.network.ActivateAbilityPacket;
import com.tcorigenes.tcorigenes.ability.network.ActivateRacialAbilityPacket;
import com.tcorigenes.tcorigenes.favor.network.FavorSyncPacket;
import com.tcorigenes.tcorigenes.intro.IntroAnswersPacket;
import com.tcorigenes.tcorigenes.intro.IntroManualPacket;
import com.tcorigenes.tcorigenes.intro.IntroResultPacket;
import com.tcorigenes.tcorigenes.intro.StartIntroPacket;
import com.tcorigenes.tcorigenes.networking.packet.BedMenusPacket;
import com.tcorigenes.tcorigenes.networking.packet.BedPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseCheckpointPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseClassPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseRacePacket;
import com.tcorigenes.tcorigenes.networking.packet.CloseCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.CoinflipResultPacket;
import com.tcorigenes.tcorigenes.networking.packet.DamagePopPacket;
import com.tcorigenes.tcorigenes.networking.packet.DropsResultPacket;
import com.tcorigenes.tcorigenes.networking.packet.ForbiddenPacket;
import com.tcorigenes.tcorigenes.networking.packet.HeavyCrossbowPacket;
import com.tcorigenes.tcorigenes.networking.packet.ImpulsedStrikePacket;
import com.tcorigenes.tcorigenes.networking.packet.KnowledgePacket;
import com.tcorigenes.tcorigenes.networking.packet.NpcNamePacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenCheckpointScreenPacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenClassScreenPacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket;
import com.tcorigenes.tcorigenes.networking.packet.PacifistSyncPacket;
import com.tcorigenes.tcorigenes.networking.packet.ProfileDataPacket;
import com.tcorigenes.tcorigenes.networking.packet.QuadrupedPacket;
import com.tcorigenes.tcorigenes.networking.packet.RaceSyncPacket;
import com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket;
import com.tcorigenes.tcorigenes.networking.packet.SayPacket;
import com.tcorigenes.tcorigenes.networking.packet.ServantPacket;
import com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket;
import com.tcorigenes.tcorigenes.networking.packet.SleepDebtPacket;
import com.tcorigenes.tcorigenes.networking.packet.SpellMathPacket;
import com.tcorigenes.tcorigenes.networking.packet.StormPacket;
import com.tcorigenes.tcorigenes.networking.packet.StudyPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkActionPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import com.tcorigenes.tcorigenes.networking.packet.TirePacket;
import com.tcorigenes.tcorigenes.networking.packet.ToggleKeresShadowsPacket;
import com.tcorigenes.tcorigenes.networking.packet.TogglePacifistPacket;
import com.tcorigenes.tcorigenes.networking.packet.ToggleQuadrupedPacket;
import com.tcorigenes.tcorigenes.networking.packet.TomeReadPacket;
import com.tcorigenes.tcorigenes.networking.packet.TumblePacket;
import com.tcorigenes.tcorigenes.networking.packet.WatchedPacket;
import com.tcorigenes.tcorigenes.networking.packet.WeakPointAimPacket;
import com.tcorigenes.tcorigenes.progression.network.BuyPointPacket;
import com.tcorigenes.tcorigenes.progression.network.SkillSyncPacket;
import com.tcorigenes.tcorigenes.progression.network.UnlockNodePacket;
import com.tcorigenes.tcorigenes.progression.network.UnlockNodesPacket;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Networking {
    private static SimpleChannel INSTANCE;
    private static int packetId = 0;

    private static <T> void toServer(Class<T> packet, BiConsumer<T, FriendlyByteBuf> write, Function<FriendlyByteBuf, T> read, BiConsumer<T, Supplier<NetworkEvent.Context>> handle) {
        add(packet, NetworkDirection.PLAY_TO_SERVER, write, read, handle);
    }

    private static <T> void toClient(Class<T> packet, BiConsumer<T, FriendlyByteBuf> write, Function<FriendlyByteBuf, T> read, BiConsumer<T, Supplier<NetworkEvent.Context>> handle) {
        add(packet, NetworkDirection.PLAY_TO_CLIENT, write, read, handle);
    }

    private static <T> void add(Class<T> packet, NetworkDirection way, BiConsumer<T, FriendlyByteBuf> write, Function<FriendlyByteBuf, T> read,
                                BiConsumer<T, Supplier<NetworkEvent.Context>> handle) {
        INSTANCE.messageBuilder(packet, packetId++, way).encoder(write).decoder(read).consumerMainThread(handle).add();
    }

    /** El numero de cada paquete sale del orden: los nuevos van al final. */
    public static void register() {
        INSTANCE = NetworkRegistry.ChannelBuilder
                .named(ResourceLocation.fromNamespaceAndPath("tcorigenes", "messages"))
                .networkProtocolVersion(() -> "1.1")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        toServer(ChooseRacePacket.class, ChooseRacePacket::toBytes, ChooseRacePacket::new, ChooseRacePacket::handle);
        toServer(ActivateAbilityPacket.class, ActivateAbilityPacket::toBytes, ActivateAbilityPacket::new, ActivateAbilityPacket::handle);
        toClient(AbilityCooldownSyncPacket.class, AbilityCooldownSyncPacket::toBytes, AbilityCooldownSyncPacket::new, AbilityCooldownSyncPacket::handle);
        toServer(UnlockNodePacket.class, UnlockNodePacket::toBytes, UnlockNodePacket::new, UnlockNodePacket::handle);
        toServer(UnlockNodesPacket.class, UnlockNodesPacket::toBytes, UnlockNodesPacket::new, UnlockNodesPacket::handle);
        toServer(BuyPointPacket.class, BuyPointPacket::toBytes, BuyPointPacket::new, BuyPointPacket::handle);
        toClient(SkillSyncPacket.class, SkillSyncPacket::toBytes, SkillSyncPacket::new, SkillSyncPacket::handle);
        toServer(ActivateRacialAbilityPacket.class, ActivateRacialAbilityPacket::toBytes, ActivateRacialAbilityPacket::new, ActivateRacialAbilityPacket::handle);
        toClient(FavorSyncPacket.class, FavorSyncPacket::toBytes, FavorSyncPacket::new, FavorSyncPacket::handle);
        toClient(RaceSyncPacket.class, RaceSyncPacket::toBytes, RaceSyncPacket::new, RaceSyncPacket::handle);
        toServer(ChooseClassPacket.class, ChooseClassPacket::toBytes, ChooseClassPacket::new, ChooseClassPacket::handle);
        toClient(StartIntroPacket.class, StartIntroPacket::toBytes, StartIntroPacket::new, StartIntroPacket::handle);
        toServer(IntroAnswersPacket.class, IntroAnswersPacket::toBytes, IntroAnswersPacket::new, IntroAnswersPacket::handle);
        toServer(IntroManualPacket.class, IntroManualPacket::toBytes, IntroManualPacket::new, IntroManualPacket::handle);
        toClient(IntroResultPacket.class, IntroResultPacket::toBytes, IntroResultPacket::new, IntroResultPacket::handle);
        toClient(OpenClassScreenPacket.class, OpenClassScreenPacket::toBytes, OpenClassScreenPacket::new, OpenClassScreenPacket::handle);
        toClient(OpenCoinflipPacket.class, OpenCoinflipPacket::toBytes, OpenCoinflipPacket::new, OpenCoinflipPacket::handle);
        // va y vuelve: sin direccion fija
        INSTANCE.messageBuilder(SkillCheckPacket.class, packetId++).encoder(SkillCheckPacket::toBytes).decoder(SkillCheckPacket::new).consumerMainThread(SkillCheckPacket::handle).add();
        toServer(ChooseCoinflipPacket.class, ChooseCoinflipPacket::toBytes, ChooseCoinflipPacket::new, ChooseCoinflipPacket::handle);
        toClient(CoinflipResultPacket.class, CoinflipResultPacket::toBytes, CoinflipResultPacket::new, CoinflipResultPacket::handle);
        toClient(CloseCoinflipPacket.class, CloseCoinflipPacket::toBytes, CloseCoinflipPacket::new, CloseCoinflipPacket::handle);
        toServer(WeakPointAimPacket.class, WeakPointAimPacket::toBytes, WeakPointAimPacket::new, WeakPointAimPacket::handle);
        toClient(DropsResultPacket.class, DropsResultPacket::toBytes, DropsResultPacket::new, DropsResultPacket::handle);
        toClient(TalkPacket.class, TalkPacket::toBytes, TalkPacket::new, TalkPacket::handle);
        toClient(SayPacket.class, SayPacket::toBytes, SayPacket::new, SayPacket::handle);
        toServer(HeavyCrossbowPacket.class, HeavyCrossbowPacket::toBytes, HeavyCrossbowPacket::new, HeavyCrossbowPacket::handle);
        toServer(TalkActionPacket.class, TalkActionPacket::toBytes, TalkActionPacket::new, TalkActionPacket::handle);
        toClient(OpenCheckpointScreenPacket.class, OpenCheckpointScreenPacket::toBytes, OpenCheckpointScreenPacket::new, OpenCheckpointScreenPacket::handle);
        toServer(ChooseCheckpointPacket.class, ChooseCheckpointPacket::toBytes, ChooseCheckpointPacket::new, ChooseCheckpointPacket::handle);
        toServer(TogglePacifistPacket.class, TogglePacifistPacket::toBytes, TogglePacifistPacket::new, TogglePacifistPacket::handle);
        toServer(ToggleKeresShadowsPacket.class, ToggleKeresShadowsPacket::toBytes, ToggleKeresShadowsPacket::new, ToggleKeresShadowsPacket::handle);
        toServer(ToggleQuadrupedPacket.class, ToggleQuadrupedPacket::toBytes, ToggleQuadrupedPacket::new, ToggleQuadrupedPacket::handle);
        toClient(QuadrupedPacket.class, QuadrupedPacket::toBytes, QuadrupedPacket::new, QuadrupedPacket::handle);
        toServer(ForbiddenPacket.class, ForbiddenPacket::toBytes, ForbiddenPacket::new, ForbiddenPacket::handle);
        toClient(PacifistSyncPacket.class, PacifistSyncPacket::toBytes, PacifistSyncPacket::new, PacifistSyncPacket::handle);
        toServer(OpenProfilePacket.class, OpenProfilePacket::toBytes, OpenProfilePacket::new, OpenProfilePacket::handle);
        toClient(RacialStateSyncPacket.class, RacialStateSyncPacket::toBytes, RacialStateSyncPacket::new, RacialStateSyncPacket::handle);
        toClient(ProfileDataPacket.class, ProfileDataPacket::toBytes, ProfileDataPacket::new, ProfileDataPacket::handle);
        toClient(SleepDebtPacket.class, SleepDebtPacket::toBytes, SleepDebtPacket::new, SleepDebtPacket::handle);
        toClient(StormPacket.class, StormPacket::toBytes, StormPacket::new, StormPacket::handle);
        toClient(TirePacket.class, TirePacket::toBytes, TirePacket::new, TirePacket::handle);
        toClient(SpellMathPacket.class, SpellMathPacket::toBytes, SpellMathPacket::new, SpellMathPacket::handle);
        toServer(ImpulsedStrikePacket.class, ImpulsedStrikePacket::toBytes, ImpulsedStrikePacket::new, ImpulsedStrikePacket::handle);
        toClient(KnowledgePacket.class, KnowledgePacket::toBytes, KnowledgePacket::new, KnowledgePacket::handle);
        toClient(BestiaryPacket.class, BestiaryPacket::toBytes, BestiaryPacket::new, BestiaryPacket::handle);
        toServer(StudyPacket.class, StudyPacket::toBytes, StudyPacket::new, StudyPacket::handle);
        toServer(TomeReadPacket.class, TomeReadPacket::toBytes, TomeReadPacket::new, TomeReadPacket::handle);
        toClient(BedPacket.class, BedPacket::toBytes, BedPacket::new, BedPacket::handle);
        toServer(BedMenusPacket.class, BedMenusPacket::toBytes, BedMenusPacket::new, BedMenusPacket::handle);
        toClient(TumblePacket.class, TumblePacket::toBytes, TumblePacket::new, TumblePacket::handle);
        toClient(DamagePopPacket.class, DamagePopPacket::toBytes, DamagePopPacket::new, DamagePopPacket::handle);
        toClient(WatchedPacket.class, WatchedPacket::toBytes, WatchedPacket::new, WatchedPacket::handle);
        toClient(NpcNamePacket.class, NpcNamePacket::toBytes, NpcNamePacket::new, NpcNamePacket::handle);
        toClient(ServantPacket.class, ServantPacket::toBytes, ServantPacket::new, ServantPacket::handle);
        toClient(BatteryPacket.class, BatteryPacket::toBytes, BatteryPacket::new, BatteryPacket::handle);
        toServer(ElectrifyPacket.class, ElectrifyPacket::toBytes, ElectrifyPacket::new, ElectrifyPacket::handle);
        toClient(MadnessPacket.class, MadnessPacket::toBytes, MadnessPacket::new, MadnessPacket::handle);
        toClient(NeonPointPacket.class, NeonPointPacket::toBytes, NeonPointPacket::new, NeonPointPacket::handle);
        toServer(NeonStrikePacket.class, NeonStrikePacket::toBytes, NeonStrikePacket::new, NeonStrikePacket::handle);
        toClient(CompendiumPacket.class, CompendiumPacket::toBytes, CompendiumPacket::new, CompendiumPacket::handle);
        toServer(SwingPacket.class, SwingPacket::toBytes, SwingPacket::new, SwingPacket::handle);
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.send(PacketDistributor.SERVER.noArg(), message);
    }

    public static <MSG> void sendToPlayer(ServerPlayer player, MSG message) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /** A los clientes que ven a la entidad (y a ella misma si es un jugador). */
    public static <MSG> void sendToTrackingAndSelf(Entity entity, MSG message) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        INSTANCE.send(PacketDistributor.ALL.noArg(), message);
    }
}
