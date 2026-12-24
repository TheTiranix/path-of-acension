// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.networking;

import com.tcorigenes.tcorigenes.ability.network.AbilityCooldownSyncPacket;
import com.tcorigenes.tcorigenes.ability.network.ActivateAbilityPacket;
import com.tcorigenes.tcorigenes.ability.network.ActivateRacialAbilityPacket;
import com.tcorigenes.tcorigenes.favor.network.FavorSyncPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseCheckpointPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseClassPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.CloseCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.CoinflipResultPacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenCheckpointScreenPacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenCoinflipPacket;
import com.tcorigenes.tcorigenes.networking.packet.PacifistSyncPacket;
import com.tcorigenes.tcorigenes.networking.packet.HeavyCrossbowPacket;
import com.tcorigenes.tcorigenes.networking.packet.SayPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkActionPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import com.tcorigenes.tcorigenes.networking.packet.TogglePacifistPacket;
import com.tcorigenes.tcorigenes.networking.packet.ToggleKeresShadowsPacket;
import com.tcorigenes.tcorigenes.networking.packet.WeakPointAimPacket;
import com.tcorigenes.tcorigenes.networking.packet.ChooseRacePacket;
import com.tcorigenes.tcorigenes.networking.packet.OpenClassScreenPacket;
import com.tcorigenes.tcorigenes.networking.packet.DropsResultPacket;
import com.tcorigenes.tcorigenes.networking.packet.RaceSyncPacket;
import com.tcorigenes.tcorigenes.progression.network.BuyPointPacket;
import com.tcorigenes.tcorigenes.progression.network.SkillSyncPacket;
import com.tcorigenes.tcorigenes.progression.network.UnlockNodePacket;
import com.tcorigenes.tcorigenes.progression.network.UnlockNodesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Networking {
    private static SimpleChannel INSTANCE;
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        SimpleChannel net = NetworkRegistry.ChannelBuilder
                .named(ResourceLocation.fromNamespaceAndPath("tcorigenes", "messages"))
                .networkProtocolVersion(() -> "1.1")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        net.messageBuilder(ChooseRacePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ChooseRacePacket::new)
                .encoder(ChooseRacePacket::toBytes)
                .consumerMainThread(ChooseRacePacket::handle)
                .add();

        net.messageBuilder(ActivateAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ActivateAbilityPacket::new)
                .encoder(ActivateAbilityPacket::toBytes)
                .consumerMainThread(ActivateAbilityPacket::handle)
                .add();

        net.messageBuilder(AbilityCooldownSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(AbilityCooldownSyncPacket::new)
                .encoder(AbilityCooldownSyncPacket::toBytes)
                .consumerMainThread(AbilityCooldownSyncPacket::handle)
                .add();

        net.messageBuilder(UnlockNodePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(UnlockNodePacket::new)
                .encoder(UnlockNodePacket::toBytes)
                .consumerMainThread(UnlockNodePacket::handle)
                .add();

        net.messageBuilder(UnlockNodesPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(UnlockNodesPacket::new)
                .encoder(UnlockNodesPacket::toBytes)
                .consumerMainThread(UnlockNodesPacket::handle)
                .add();

        net.messageBuilder(BuyPointPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(BuyPointPacket::new)
                .encoder(BuyPointPacket::toBytes)
                .consumerMainThread(BuyPointPacket::handle)
                .add();

        net.messageBuilder(SkillSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SkillSyncPacket::new)
                .encoder(SkillSyncPacket::toBytes)
                .consumerMainThread(SkillSyncPacket::handle)
                .add();

        net.messageBuilder(ActivateRacialAbilityPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ActivateRacialAbilityPacket::new)
                .encoder(ActivateRacialAbilityPacket::toBytes)
                .consumerMainThread(ActivateRacialAbilityPacket::handle)
                .add();

        net.messageBuilder(FavorSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(FavorSyncPacket::new)
                .encoder(FavorSyncPacket::toBytes)
                .consumerMainThread(FavorSyncPacket::handle)
                .add();

        net.messageBuilder(RaceSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(RaceSyncPacket::new)
                .encoder(RaceSyncPacket::toBytes)
                .consumerMainThread(RaceSyncPacket::handle)
                .add();

        net.messageBuilder(ChooseClassPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ChooseClassPacket::new)
                .encoder(ChooseClassPacket::toBytes)
                .consumerMainThread(ChooseClassPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.intro.StartIntroPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(com.tcorigenes.tcorigenes.intro.StartIntroPacket::new)
                .encoder(com.tcorigenes.tcorigenes.intro.StartIntroPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.intro.StartIntroPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.intro.IntroAnswersPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(com.tcorigenes.tcorigenes.intro.IntroAnswersPacket::new)
                .encoder(com.tcorigenes.tcorigenes.intro.IntroAnswersPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.intro.IntroAnswersPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.intro.IntroManualPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(com.tcorigenes.tcorigenes.intro.IntroManualPacket::new)
                .encoder(com.tcorigenes.tcorigenes.intro.IntroManualPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.intro.IntroManualPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.intro.IntroResultPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(com.tcorigenes.tcorigenes.intro.IntroResultPacket::new)
                .encoder(com.tcorigenes.tcorigenes.intro.IntroResultPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.intro.IntroResultPacket::handle)
                .add();

        net.messageBuilder(OpenClassScreenPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenClassScreenPacket::new)
                .encoder(OpenClassScreenPacket::toBytes)
                .consumerMainThread(OpenClassScreenPacket::handle)
                .add();

        net.messageBuilder(OpenCoinflipPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenCoinflipPacket::new)
                .encoder(OpenCoinflipPacket::toBytes)
                .consumerMainThread(OpenCoinflipPacket::handle)
                .add();

        // va y vuelve: sin direccion fija
        net.messageBuilder(com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket.class, id())
                .decoder(com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket::new)
                .encoder(com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket::handle)
                .add();

        net.messageBuilder(ChooseCoinflipPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ChooseCoinflipPacket::new)
                .encoder(ChooseCoinflipPacket::toBytes)
                .consumerMainThread(ChooseCoinflipPacket::handle)
                .add();

        net.messageBuilder(CoinflipResultPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(CoinflipResultPacket::new)
                .encoder(CoinflipResultPacket::toBytes)
                .consumerMainThread(CoinflipResultPacket::handle)
                .add();

        net.messageBuilder(CloseCoinflipPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(CloseCoinflipPacket::new)
                .encoder(CloseCoinflipPacket::toBytes)
                .consumerMainThread(CloseCoinflipPacket::handle)
                .add();

        net.messageBuilder(WeakPointAimPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(WeakPointAimPacket::new)
                .encoder(WeakPointAimPacket::toBytes)
                .consumerMainThread(WeakPointAimPacket::handle)
                .add();

        net.messageBuilder(DropsResultPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(DropsResultPacket::new)
                .encoder(DropsResultPacket::toBytes)
                .consumerMainThread(DropsResultPacket::handle)
                .add();

        net.messageBuilder(TalkPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(TalkPacket::new)
                .encoder(TalkPacket::toBytes)
                .consumerMainThread(TalkPacket::handle)
                .add();

        net.messageBuilder(SayPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SayPacket::new)
                .encoder(SayPacket::toBytes)
                .consumerMainThread(SayPacket::handle)
                .add();

        net.messageBuilder(HeavyCrossbowPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(HeavyCrossbowPacket::new)
                .encoder(HeavyCrossbowPacket::toBytes)
                .consumerMainThread(HeavyCrossbowPacket::handle)
                .add();

        net.messageBuilder(TalkActionPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(TalkActionPacket::new)
                .encoder(TalkActionPacket::toBytes)
                .consumerMainThread(TalkActionPacket::handle)
                .add();

        net.messageBuilder(OpenCheckpointScreenPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenCheckpointScreenPacket::new)
                .encoder(OpenCheckpointScreenPacket::toBytes)
                .consumerMainThread(OpenCheckpointScreenPacket::handle)
                .add();

        net.messageBuilder(ChooseCheckpointPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ChooseCheckpointPacket::new)
                .encoder(ChooseCheckpointPacket::toBytes)
                .consumerMainThread(ChooseCheckpointPacket::handle)
                .add();

        net.messageBuilder(TogglePacifistPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(TogglePacifistPacket::new)
                .encoder(TogglePacifistPacket::toBytes)
                .consumerMainThread(TogglePacifistPacket::handle)
                .add();

        net.messageBuilder(ToggleKeresShadowsPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ToggleKeresShadowsPacket::new)
                .encoder(ToggleKeresShadowsPacket::toBytes)
                .consumerMainThread(ToggleKeresShadowsPacket::handle)
                .add();

        net.messageBuilder(PacifistSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(PacifistSyncPacket::new)
                .encoder(PacifistSyncPacket::toBytes)
                .consumerMainThread(PacifistSyncPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket::new)
                .encoder(com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket::new)
                .encoder(com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket::handle)
                .add();

        net.messageBuilder(com.tcorigenes.tcorigenes.networking.packet.ProfileDataPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(com.tcorigenes.tcorigenes.networking.packet.ProfileDataPacket::new)
                .encoder(com.tcorigenes.tcorigenes.networking.packet.ProfileDataPacket::toBytes)
                .consumerMainThread(com.tcorigenes.tcorigenes.networking.packet.ProfileDataPacket::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.send(PacketDistributor.SERVER.noArg(), message);
    }

    public static <MSG> void sendToPlayer(ServerPlayer player, MSG message) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    /** A los clientes que ven a la entidad (y a ella misma si es un jugador). */
    public static <MSG> void sendToTrackingAndSelf(net.minecraft.world.entity.Entity entity, MSG message) {
        INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        INSTANCE.send(PacketDistributor.ALL.noArg(), message);
    }
}
