// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Bonds;
import com.tcorigenes.tcorigenes.faction.social.Crime;
import com.tcorigenes.tcorigenes.faction.social.Personality;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TalkActionPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Charla con un habitante: quien es, que siente por el jugador, que dice y que se le puede pedir. */
public class TalkScreen extends Screen {
    private static final int W = 300;
    private static final int H = 176;
    private static final int GOLD = 0xFFE8C46A;
    private static final int TEXT = 0xFFEDE3D6;
    private static final int DIM = 0xFFA8988C;
    private TalkPacket talk;
    private int left;
    private int top;

    private TalkScreen(TalkPacket talk) {
        super(Component.translatable("pa.habla.titulo"));
        this.talk = talk;
    }

    public static void show(TalkPacket talk) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof TalkScreen open && open.talk.npc() == talk.npc()) {
            open.talk = talk;
            open.rebuildWidgets();
        } else if (game.screen == null) {
            game.setScreen(new TalkScreen(talk));
        }
    }

    private FactionNpcEntity npc() {
        return minecraft.level != null && minecraft.level.getEntity(talk.npc()) instanceof FactionNpcEntity npc ? npc : null;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int x = left + 96;
        int y = top + H - 50;
        button(x, y, "charlar", Bonds.Action.TALK, true);
        button(x + 66, y, "bromear", Bonds.Action.JOKE, true);
        button(x + 132, y, "regalar", Bonds.Action.GIFT, !minecraft.player.getMainHandItem().isEmpty());
        if (talk.follows()) {
            button(x, y + 23, talk.waiting() ? "seguime" : "espera", talk.waiting() ? Bonds.Action.FOLLOW : Bonds.Action.STAY, true);
            button(x + 66, y + 23, "casa", Bonds.Action.HOME, true);
        } else {
            button(x, y + 23, "seguime", Bonds.Action.FOLLOW, true);
        }
        addRenderableWidget(Button.builder(Component.translatable("pa.habla.btn.chau"), b -> onClose()).bounds(x + 132, y + 23, 62, 20).build());
    }

    private void button(int x, int y, String key, Bonds.Action action, boolean active) {
        Button button = Button.builder(Component.translatable("pa.habla.btn." + key), b -> Networking.sendToServer(new TalkActionPacket(talk.npc(), action))).bounds(x, y, 62, 20).build();
        button.active = active;
        addRenderableWidget(button);
    }

    @Override
    public void tick() {
        FactionNpcEntity npc = npc();
        if (npc == null || !npc.isAlive() || npc.distanceToSqr(minecraft.player) > 64.0) {
            onClose();
        }
    }

    @Override
    public void removed() {
        Networking.sendToServer(new TalkActionPacket(talk.npc(), Bonds.Action.CLOSE));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF6E1A22);
        g.fill(left, top, left + W, top + H, 0xF0150B0D);
        g.fill(left + 6, top + 6, left + 88, top + H - 6, 0xFF24130F);
        FactionNpcEntity npc = npc();
        if (npc != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 47, top + H - 30, 56, left + 47 - mouseX, top + 50 - mouseY, npc);
            int x = left + 96;
            g.drawString(font, npc.getName(), x, top + 9, GOLD);
            Component people = Component.translatable("pa.pueblo." + npc.getPeople().name().toLowerCase(Locale.ROOT));
            g.drawString(font, Component.translatable("pa.habla." + switch (npc.job()) {
                case GUARD, ARCHER -> "guardia";
                case HEALER -> "medico";
                case BUILDER -> "constructor";
                default -> "vecino";
            }, people, npc.getKingdom().getDisplayName()), x, top + 21, DIM);
            Personality personality = Personality.values()[talk.personality()];
            g.drawString(font, Component.translatable("pa.habla.caracter", Component.translatable("pa.caracter." + personality.id())), x, top + 32, DIM);
            bar(g, x, top + 46, "pa.habla.vinculo", talk.bond(), 0xFFB3263A, talk.friendAt());
            bar(g, x, top + 62, "pa.habla.fama", talk.reputation(), 0xFFC79A3B, 0);
            if (talk.crime() >= 0) {
                g.drawString(font, Component.translatable("pa.habla.recuerda." + Crime.values()[talk.crime()].name().toLowerCase(Locale.ROOT)), x, top + 77, 0xFFE05A5A);
            }
            int y = top + 90;
            for (var row : font.split(Component.literal("«").append(talk.line()).append("»"), W - 106)) {
                g.drawString(font, row, x, y, TEXT);
                y += 10;
            }
        }
        super.render(g, mouseX, mouseY, partial);
        ItemStack held = minecraft.player.getMainHandItem();
        if (!held.isEmpty()) {
            g.renderItem(held, left + W - 22, top + 6); // lo que se regalaria
        }
    }

    /** De -100 a 100 con el cero en el medio; mark señala desde donde acepta acompañar. */
    private void bar(GuiGraphics g, int x, int y, String key, int value, int color, int mark) {
        g.drawString(font, Component.translatable(key, value), x, y, TEXT);
        int bx = x + 98;
        int bw = 94;
        g.fill(bx - 1, y, bx + bw + 1, y + 8, 0xFF3A2420);
        int zero = bx + bw / 2;
        int end = zero + value * bw / 200;
        g.fill(Math.min(zero, end), y + 1, Math.max(zero, end), y + 7, value < 0 ? 0xFF6B6B78 : color);
        g.fill(zero, y, zero + 1, y + 8, 0xFF8C7A6E);
        if (mark > 0) {
            g.fill(zero + mark * bw / 200, y, zero + mark * bw / 200 + 1, y + 8, GOLD);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
