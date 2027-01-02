// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.client.NpcNames;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.social.Crime;
import com.tcorigenes.tcorigenes.faction.social.Dialogue;
import com.tcorigenes.tcorigenes.faction.social.Mood;
import com.tcorigenes.tcorigenes.faction.social.Personality;
import com.tcorigenes.tcorigenes.faction.social.Reputation;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TalkActionPacket;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Charla con un habitante: abajo de la pantalla, con su retrato, lo que dice y las respuestas para elegir (clic o su numero). Ver Dialogue. */
public class TalkScreen extends Screen {
    private static final int H = 150;
    private static final int PORTRAIT = 82;
    private static final int GOLD = 0xFFE8C46A;
    private static final int TEXT = 0xFFF1E8DA;
    private static final int DIM = 0xFFA8988C;
    /** Letras por tick al ir apareciendo la frase. */
    private static final int SPEED = 3;
    private TalkPacket talk;
    private int left;
    private int top;
    private int w;
    private int typed;

    private TalkScreen(TalkPacket talk) {
        super(Component.translatable("pa.habla.titulo"));
        this.talk = talk;
    }

    public static void show(TalkPacket talk) {
        Minecraft game = Minecraft.getInstance();
        if (game.screen instanceof TalkScreen open && open.talk.npc() == talk.npc()) {
            open.talk = talk;
            open.typed = 0;
            open.rebuildWidgets();
        } else if (game.screen == null) {
            game.setScreen(new TalkScreen(talk));
        }
    }

    private FactionNpcEntity npc() {
        return minecraft.level != null && minecraft.level.getEntity(talk.npc()) instanceof FactionNpcEntity npc ? npc : null;
    }

    /** El color de su reino. */
    private static int accent(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1 -> 0xFF4A6BD6;
            case PATER_2 -> 0xFFD9CE9C;
            case FILIS -> 0xFFE08DB2;
            case DEIROS_1 -> 0xFFD18B3C;
            case DEIROS_2 -> 0xFFB3242E;
            case LUNA -> 0xFF8E7CE0;
            case MEIDRIS_1 -> 0xFF63A64E;
            case MEIDRIS_2 -> 0xFF8CCB9C;
            case HEREJE -> 0xFFC1533A;
            case NYTHROS_1 -> 0xFF3FA3AC;
            case NYTHROS_2 -> 0xFF7A5BC4;
            case TEMPO -> 0xFFC9A24B;
        };
    }

    private static int dot(Dialogue.Kind kind) {
        return switch (kind) {
            case TALK -> 0xFFF1E8DA;
            case ASK -> 0xFF7FB6E8;
            case FAVOR -> 0xFFE8C46A;
            case GIFT -> 0xFFE58AB0;
            case HEAL -> 0xFFE05050;
            case JOKE -> 0xFFB8E07A;
            case GO -> 0xFF7AD0B0;
            case BYE -> 0xFF8C7A6E;
        };
    }

    // ------------------------------------------------------------------ armado

    @Override
    protected void init() {
        w = Math.min(width - 16, 430);
        left = (width - w) / 2;
        top = height - H - 8;
        List<TalkPacket.Option> options = talk.options();
        int x = left + PORTRAIT + 14;
        int room = w - PORTRAIT - 22;
        int start = top + 30 + said().size() * 10 + 8;
        int space = top + H - 6 - start;
        boolean two = options.size() > 4 && options.stream().allMatch(o -> font.width(o.text()) <= room / 2 - 20);
        int columns = two ? 2 : 1;
        int wide = two ? (room - 4) / 2 : room;
        int rows = (options.size() + columns - 1) / columns;
        int tall = options.stream().mapToInt(o -> font.split(o.text(), wide - 18).size()).max().orElse(1) * 9 + 5;
        int step = Math.min(tall + 2, space / Math.max(1, rows));
        for (int i = 0; i < options.size(); i++) {
            addRenderableWidget(new Reply(x + i % columns * (wide + 4), start + i / columns * step, wide, Math.min(tall, step), i, options.get(i)));
        }
    }

    private List<FormattedCharSequence> said() {
        return font.split(talk.line(), w - PORTRAIT - 26);
    }

    private void choose(int index) {
        if (index < 0 || index >= talk.options().size() || !talk.options().get(index).enabled()) {
            return;
        }
        if (talk.options().get(index).kind() == Dialogue.Kind.BYE) {
            onClose();
        } else {
            Networking.sendToServer(new TalkActionPacket(talk.npc(), talk.turn(), index));
        }
    }

    private int letters() {
        return talk.line().getString().length();
    }

    @Override
    public void tick() {
        typed += SPEED;
        FactionNpcEntity npc = npc();
        if (npc == null || !npc.isAlive() || npc.distanceToSqr(minecraft.player) > 64.0) {
            onClose();
        }
    }

    @Override
    public void removed() {
        Networking.sendToServer(new TalkActionPacket(talk.npc(), talk.turn(), -1));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key >= 49 && key <= 57) { // 1 a 9
            choose(key - 49);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (typed < letters() && getChildAt(x, y).isEmpty()) {
            typed = letters();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        FactionNpcEntity npc = npc();
        if (npc == null) {
            return;
        }
        int accent = accent(npc.getKingdom());
        // el mundo se sigue viendo; abajo se oscurece y tapa los medidores
        g.fillGradient(0, top - 46, width, top + 20, 0x00000000, 0xD8000000);
        g.fill(0, top + 20, width, height, 0xD8000000);
        frame(g, left, top, w, H, accent, 0xF2140B0D);
        frame(g, left + 6, top + 6, PORTRAIT, H - 12, dark(accent, 0.55F), 0xFF1E1212);
        g.fillGradient(left + 7, top + 7, left + 5 + PORTRAIT, top + H - 7, dark(accent, 0.12F), dark(accent, 0.4F));
        g.enableScissor(left + 7, top + 7, left + 5 + PORTRAIT, top + H - 7);
        float tall = npc.getBbHeight() * (npc.isPassenger() ? 0.9F : 1.0F);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 6 + PORTRAIT / 2, top + H + 22, Math.round(138.0F / tall),
                Mth.clamp(left + 6 + PORTRAIT / 2 - mouseX, -30, 30), Mth.clamp(top + 40 - mouseY, -10, 14), npc);
        g.disableScissor();
        header(g, npc, accent);

        List<FormattedCharSequence> rows = said();
        int x = left + PORTRAIT + 16;
        int shown = typed + (int) (partial * SPEED);
        for (int i = 0; i < rows.size(); i++) {
            int most = shown;
            int[] seen = {0};
            rows.get(i).accept((pos, style, code) -> {
                seen[0]++;
                return true;
            });
            FormattedCharSequence row = rows.get(i);
            FormattedCharSequence part = sink -> {
                int[] drawn = {0}; // la letra se recorre dos veces, por la sombra
                return row.accept((pos, style, code) -> drawn[0]++ < most && sink.accept(pos, style, code));
            };
            if (shown > 0) {
                g.drawString(font, part, x, top + 30 + i * 10, TEXT);
            }
            shown -= seen[0];
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private void header(GuiGraphics g, FactionNpcEntity npc, int accent) {
        int x = left + PORTRAIT + 16;
        int end = left + w - 8;
        g.drawString(font, NpcNames.plain(npc), x, top + 7, GOLD);
        Component people = Component.translatable("pa.pueblo." + npc.getPeople().name().toLowerCase(Locale.ROOT) + female(npc));
        small(g, Component.translatable("pa.habla.titulo_de", Dialogue.trade(npc), npc.getKingdom().getDisplayName(), people), x, top + 18, DIM);
        g.fill(x, top + 25, end, top + 26, dark(accent, 0.6F));

        int bx = end - 62;
        bar(g, bx, top + 7, "pa.habla.vinculo", talk.bond(), 0xFFC23447, talk.friendAt(), 1000);
        bar(g, bx, top + 16, "pa.habla.fama", talk.reputation(), 0xFFC79A3B, 0, Reputation.MOST);

        // el estado, chico, al pie del retrato
        int foot = top + H - 26;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 300.0F); // el habitante se dibuja con volumen: hay que pasarlo por delante
        g.fill(left + 7, foot - 3, left + 5 + PORTRAIT, top + H - 7, 0xB0000000);
        Component mood = Component.translatable("pa.animo." + Mood.values()[talk.mood()].id());
        Component character = Component.translatable("pa.caracter." + Personality.values()[talk.personality()].id() + female(npc));
        center(g, character, foot, TEXT);
        center(g, talk.crime() >= 0 ? Component.translatable("pa.habla.recuerda." + Crime.values()[talk.crime()].name().toLowerCase(Locale.ROOT)) : mood, foot + 9,
                talk.crime() >= 0 ? 0xFFE05A5A : DIM);
        g.pose().popPose();
    }

    private static String female(FactionNpcEntity npc) {
        return npc.isFemale() ? ".f" : "";
    }

    private void center(GuiGraphics g, Component text, int y, int color) {
        float scale = Math.min(0.75F, (PORTRAIT - 6.0F) / font.width(text));
        g.pose().pushPose();
        g.pose().translate(left + 6 + PORTRAIT / 2.0F, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, text, -font.width(text) / 2, 0, color);
        g.pose().popPose();
    }

    private void small(GuiGraphics g, Component text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    /** Hasta most para arriba; el vinculo baja hasta 100 y el favor del reino, lo mismo que sube. El del reino va con raiz: son 10000 puntos y los primeros cien se tienen que notar. mark señala desde donde acepta acompañar. */
    private void bar(GuiGraphics g, int x, int y, String key, int value, int color, int mark, int most) {
        Component name = Component.translatable(key, value);
        small(g, name, x - 4 - Math.round(font.width(name) * 0.75F), y, DIM);
        int bw = 60;
        g.fill(x - 1, y, x + bw + 1, y + 6, 0xFF3A2420);
        boolean fame = most == Reputation.MOST;
        int zero = fame ? x + bw / 2 : x + bw / 6; // el vinculo sube mucho mas de lo que baja
        int end = fame ? zero + Math.round(Math.signum(value) * (float) Math.sqrt(Math.min(1.0F, Math.abs(value) / (float) most)) * (bw / 2)) : value < 0 ? zero + value * (zero - x) / 100 : zero + value * (x + bw - zero) / most;
        g.fill(Math.min(zero, end), y + 1, Math.max(zero, end), y + 5, value < 0 ? 0xFF6B6B78 : color);
        g.fill(zero, y, zero + 1, y + 6, 0xFF8C7A6E);
        if (mark > 0) {
            int at = zero + mark * (x + bw - zero) / most;
            g.fill(at, y, at + 1, y + 6, GOLD);
        }
    }

    /** Marco fino con las cuatro esquinas marcadas. */
    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color, int inside) {
        g.fill(x, y, x + w, y + h, dark(color, 0.6F));
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, inside);
        for (int side = 0; side < 4; side++) {
            int cx = side % 2 == 0 ? x - 1 : x + w - 2;
            int cy = side < 2 ? y - 1 : y + h - 2;
            g.fill(cx, cy, cx + 3, cy + 3, color);
        }
    }

    private static int dark(int color, float light) {
        return 0xFF000000 | (int) ((color >> 16 & 255) * light) << 16 | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light);
    }

    /** Una respuesta: su numero, un punto del color de lo que es y el texto, que puede ocupar mas de un renglon. */
    private final class Reply extends AbstractButton {
        private final int index;
        private final TalkPacket.Option option;

        private Reply(int x, int y, int w, int h, int index, TalkPacket.Option option) {
            super(x, y, w, h, option.text());
            this.index = index;
            this.option = option;
            active = option.enabled();
        }

        @Override
        public void onPress() {
            choose(index);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean hot = active && isHoveredOrFocused();
            int color = active ? dot(option.kind()) : 0xFF5A4C46;
            g.fill(getX(), getY(), getX() + width, getY() + height, hot ? 0x38FFFFFF : 0x18FFFFFF);
            g.fill(getX(), getY(), getX() + (hot ? 3 : 2), getY() + height, color);
            List<FormattedCharSequence> rows = font.split(option.text(), width - 18);
            int y = getY() + (height - rows.size() * 9) / 2 + 1;
            g.drawString(font, String.valueOf(index + 1), getX() + 6, getY() + (height - 8) / 2, hot ? GOLD : 0xFF7A6A60);
            for (FormattedCharSequence row : rows) {
                g.drawString(font, row, getX() + 15, y, !active ? 0xFF7A6A60 : hot ? GOLD : TEXT);
                y += 9;
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
