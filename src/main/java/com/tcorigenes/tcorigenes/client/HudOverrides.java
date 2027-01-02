// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tcorigenes.tcorigenes.ability.AbilityRegistry;
import com.tcorigenes.tcorigenes.ability.PlayerAbility;
import com.tcorigenes.tcorigenes.ability.client.ClientAbilityCooldowns;
import com.tcorigenes.tcorigenes.ability.network.ActivateRacialAbilityPacket;
import com.tcorigenes.tcorigenes.client.HudSheet.Icon;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.core.AutomataBattery;
import com.tcorigenes.tcorigenes.core.Race;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import toughasnails.temperature.TemperatureOverlayRenderer;

/**
 * La interfaz del jugador, en lugar de la de Minecraft. Todo entra en el ancho de la barra rapida: arriba de ella la linea de experiencia y dos filas de barras a cada lado de un rombo con la raza, que corta los marcos en
 * diagonal (vida, y hambre con sed, a la izquierda; mana y estamina a la derecha). Lo que no es una barra va en placas apoyadas arriba: proteccion y dureza a la izquierda, nivel y aire a la derecha. Afuera, a la izquierda la
 * cordura y la otra mano; a la derecha la temperatura y la habilidad en espera. Los dibujos salen de HudSheet, pixel por pixel. Se apaga entera con customHud (HudConfig).
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class HudOverrides {
    private static final ResourceLocation SANITY = ResourceLocation.fromNamespaceAndPath("sanitydim", "sanitydim.sanity_indicator");
    private static final ResourceLocation LOW_HEALTH = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/hud/low_health.png");

    /** Media consola, y los altos de cada cosa desde el primer marco (TOP desde abajo de la pantalla). */
    private static final int HALF = 91, TOP = 57, ROW = 15, FRAME = 13, EXPERIENCE = 29, HOTBAR = 34, TABS = 12;
    /** Media diagonal del rombo, que empieza dos pixeles arriba del primer marco. */
    private static final int ROMB = 16;
    /** El hueco de un marco: desde que columna, su alto, y la que separa el hambre de la sed. */
    private static final int FROM = 2, DEEP = 9, SPLIT = 38;
    /** El relleno empieza despues del icono: con poca vida, si no, quedaba todo tapado. */
    private static final int BAR = FROM + DEEP + 1;
    /** De la consola a lo que va afuera. */
    private static final int ASIDE = 5;
    /** Todo lo que ocupa de alto: los textos que pone el juego arriba de la barra rapida empiezan aca. */
    private static final int HEIGHT = TOP + TABS + 10;

    private static final int TEXT = 0xFFEEEE, HOT = 0xFF4458;
    private static final int[] HEALTH = {0xF04858, 0xA01A30}, FOOD = {0xF0AA4C, 0xB06822}, ROTTEN = {0x9DB048, 0x4A5A1C}, WATER = {0x5CC8F8, 0x2876C4}, STAMINA = {0x60E0A8, 0x288C64}, TIRED = {0x8A8A8A, 0x4A4A4A},
            BATTERY = {0x5CF6E8, 0x1688A8}, MANA = {0xA080FF, 0x5038D0}, XP = {0xFFE890, 0xC8A040}, JUMP = {0xBFE6FF, 0x5C9CD0}, AIR = {0xA8DCFF, 0x3C74BE}, MOUNT = {0xE08A58, 0x8C4424};

    private HudOverrides() {
    }

    // ------------------------------------------------------------------ que capa de la interfaz reemplaza cada cosa

    private static boolean survival(Minecraft mc) {
        return mc.gameMode != null && mc.gameMode.canHurtPlayer() && mc.getCameraEntity() instanceof LocalPlayer;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.gui instanceof ForgeGui gui) || mc.player == null || mc.gameMode == null || !HudConfig.CUSTOM_HUD.get()) {
            return;
        }
        ResourceLocation id = event.getOverlay().id();
        GuiGraphics g = event.getGuiGraphics();
        int middle = event.getWindow().getGuiScaledWidth() / 2, bottom = event.getWindow().getGuiScaledHeight();
        LocalPlayer player = mc.player;
        if (id.equals(VanillaGuiOverlay.HOTBAR.id())) {
            if (mc.gameMode.getPlayerMode() != GameType.SPECTATOR && mc.getCameraEntity() instanceof Player) {
                event.setCanceled(true);
                hotbar(g, mc, player, middle, bottom - TOP + HOTBAR, event.getPartialTick());
            }
        } else if (id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())) {
            if (mc.gameMode.hasExperience() && player.jumpableVehicle() == null && mc.getCameraEntity() instanceof Player) {
                event.setCanceled(true);
                line(g, middle, bottom - TOP + EXPERIENCE, player.experienceProgress, XP);
            }
        } else if (id.equals(VanillaGuiOverlay.JUMP_BAR.id())) {
            PlayerRideableJumping mount = player.jumpableVehicle();
            if (mount != null) {
                event.setCanceled(true);
                line(g, middle, bottom - TOP + EXPERIENCE, player.getJumpRidingScale(), JUMP);
            }
        } else if (id.getNamespace().equals("irons_spellbooks") && id.getPath().equals("mana_overlay") || id.getNamespace().equals("parcool") && id.getPath().contains("stamina")) {
            event.setCanceled(true); // tienen su barra aca
        } else if (!survival(mc)) {
            return;
        } else if (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) {
            event.setCanceled(true);
            console(g, mc, player, middle, bottom - TOP, event.getPartialTick());
            lowHealth(g, player, event.getWindow().getGuiScaledWidth(), bottom);
            gui.leftHeight = gui.rightHeight = HEIGHT;
        } else if (id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id()) || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id()) || id.equals(VanillaGuiOverlay.MOUNT_HEALTH.id())
                || id.getNamespace().equals("toughasnails") && id.getPath().contains("thirst")) {
            event.setCanceled(true); // todo esto ya lo dibujo console
        }
    }

    /** Tough As Nails dibuja sus gotas adentro de la capa del aire, sin una propia (GlitchCore la envuelve): se la cancela antes que nadie. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAirOverlay(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getOverlay().id().equals(VanillaGuiOverlay.AIR_LEVEL.id()) && mc.player != null && HudConfig.CUSTOM_HUD.get() && survival(mc)) {
            event.setCanceled(true);
        }
    }

    private static boolean isSanity(RenderGuiOverlayEvent event) {
        return event.getOverlay().id().equals(SANITY) && Minecraft.getInstance().player != null && HudConfig.CUSTOM_HUD.get();
    }

    /** El cerebro de la cordura se para al lado de la barra rapida, y se corre solo si hay algo en la otra mano: va siempre en el mismo lugar, al lado de las barras y arriba de ese casillero. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeSanity(RenderGuiOverlayEvent.Pre event) {
        if (isSanity(event)) {
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(Minecraft.getInstance().player.getOffhandItem().isEmpty() ? 1.0F : 30.0F, -26.0F, 0.0F);
        }
    }

    @SubscribeEvent
    public static void afterSanity(RenderGuiOverlayEvent.Post event) {
        if (isSanity(event)) {
            event.getGuiGraphics().pose().popPose();
        }
    }

    // ------------------------------------------------------------------ las barras

    /** Hasta que columna llega un marco de la izquierda en esa fila, contada desde la de arriba de todo: sigue el lado del rombo a dos pixeles (igual que tools/gen_hud.py). */
    private static int reach(int row) {
        int k = row + 2, half = k + 1 <= ROMB ? k + 1 : 2 * ROMB - k;
        return HALF - Math.max(0, half) - 2;
    }

    /** Las columnas del hueco de un marco, desde la de afuera: la de la derecha, sin contarla, en cada fila. */
    private static int end(int row0, int deep, int split) {
        return Math.min(split, reach(row0 + 2 + deep) - 3);
    }

    private static int longest(int row0, int split) {
        return Math.max(end(row0, 0, split), end(row0, DEEP - 1, split));
    }

    /** Pinta un pedazo del hueco, entre dos columnas contadas desde afuera; del lado del rombo lo corta la diagonal. */
    private static void stripe(GuiGraphics g, int middle, int y, int row0, int deep, int from, int to, int split, boolean left, int color) {
        int until = Math.min(to, end(row0, deep, split));
        if (until > from) {
            g.fill(left ? middle - HALF + from : middle + HALF - until, y + 2 + deep, left ? middle - HALF + until : middle + HALF - from, y + 3 + deep, color);
        }
    }

    /** El relleno de una barra, que crece hacia el rombo: claro arriba y oscuro abajo. trail: hasta donde estaba recien. */
    private static void fill(GuiGraphics g, int middle, int y, int row0, int from, int split, boolean left, float ratio, float trail, int[] shades) {
        int wide = longest(row0, split) - from, to = from + Math.round(wide * Mth.clamp(ratio, 0.0F, 1.0F)), was = from + Math.round(wide * Mth.clamp(trail, 0.0F, 1.0F));
        for (int deep = 0; deep < DEEP; deep++) {
            int color = HudSheet.lerp(shades[0], shades[1], deep / (DEEP - 1.0F));
            color = deep == 0 ? HudSheet.lerp(color, 0xFFFFFF, 0.38F) : deep == 1 ? HudSheet.lerp(color, 0xFFFFFF, 0.12F) : deep == DEEP - 1 ? HudSheet.lerp(color, 0x000000, 0.3F) : color;
            stripe(g, middle, y, row0, deep, from, to, split, left, color);
            if (was > to) {
                stripe(g, middle, y, row0, deep, to, was, split, left, 0xFFE8C8C0);
            }
        }
    }

    /** El fondo de una barra que esta por acabarse late en rojo. */
    private static void alarm(GuiGraphics g, int middle, int y, int row0, int from, int split, boolean left) {
        int alpha = (int) (40 + 90 * beat(6.0));
        for (int deep = 0; deep < DEEP; deep++) {
            stripe(g, middle, y, row0, deep, from, 999, split, left, alpha << 24 | HOT);
        }
    }

    private static float beat(double speed) {
        return 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() / 1000.0 * speed);
    }

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    /** Sin decimales cuando no entran: con mas de cien de vida un decimo no dice nada. */
    private static String health(float value) {
        return value >= 100.0F ? Integer.toString(Mth.ceil(value)) : number(value);
    }

    private static void console(GuiGraphics g, Minecraft mc, LocalPlayer player, int middle, int top, float partial) {
        int low = top + ROW, left = middle - HALF;
        int thirst = thirstOf(player);
        boolean automata = ClientRaceData.get(player.getUUID()) == Race.AUTOMATA, shared = !automata && thirst >= 0;
        HudSheet.piece(g, left, top, 0, 0, HALF, FRAME);
        HudSheet.piece(g, middle, top, HALF, 0, HALF, FRAME);
        HudSheet.piece(g, left, low, 0, shared ? 2 * FRAME : FRAME, HALF, FRAME);
        HudSheet.piece(g, middle, low, HALF, FRAME, HALF, FRAME);

        float max = Math.max(1.0F, player.getMaxHealth()), now = Mth.clamp(player.getHealth(), 0.0F, max), extra = player.getAbsorptionAmount();
        int solid = HudConfig.solidColor(HudConfig.HEALTH_COLOR.get());
        int[] blood = solid == 0 ? HEALTH : new int[] {solid & 0xFFFFFF, (solid & 0xFEFEFE) >> 1};
        trail(now / max);
        int food = player.getFoodData().getFoodLevel(), charge = AutomataBattery.shown(), split = shared ? SPLIT - 1 : 999;
        float saturation = Math.min(player.getFoodData().getSaturationLevel(), food);
        double manaMax = manaMax(player);
        int mana = manaMax > 0.0 ? mana() : 0;
        int[] stamina = automata ? null : stamina(player);

        g.drawManaged(() -> { // todos los rellenos juntos
            if (now / max <= 0.3F) {
                alarm(g, middle, top, 0, BAR, 999, true);
            }
            fill(g, middle, top, 0, BAR, 999, true, now / max, trail, blood);
            for (int deep = DEEP - 2; extra > 0.0F && deep < DEEP; deep++) { // los corazones de mas, dorados, abajo
                stripe(g, middle, top, 0, deep, BAR, BAR + Math.round((longest(0, 999) - BAR) * Math.min(1.0F, extra / max)), 999, true, deep == DEEP - 1 ? 0xFFB88A20 : 0xFFFFDC60);
            }
            if (automata) { // una sola bateria, que sigue del otro lado del rombo
                fill(g, middle, low, ROW, BAR, 999, true, charge / 50.0F, 0.0F, BATTERY);
                fill(g, middle, low, ROW, BAR, 999, false, 0.0F, 0.0F, BATTERY);
                rest(g, middle, low, charge / 50.0F - 1.0F);
            } else {
                if (food <= 6) {
                    alarm(g, middle, low, ROW, BAR, split, true);
                }
                fill(g, middle, low, ROW, BAR, split, true, food / 20.0F, 0.0F, player.hasEffect(MobEffects.HUNGER) ? ROTTEN : FOOD);
                stripe(g, middle, low, ROW, DEEP - 1, BAR, BAR + Math.round((longest(ROW, split) - BAR) * saturation / 20.0F), split, true, 0xFFFFE6A0);
                if (shared) {
                    if (thirst <= 6) {
                        alarm(g, middle, low, ROW, SPLIT + 2 + DEEP + 1, 999, true);
                    }
                    fill(g, middle, low, ROW, SPLIT + 2 + DEEP + 1, 999, true, thirst / 20.0F, 0.0F, WATER);
                }
            }
            if (manaMax > 0.0) {
                fill(g, middle, top, 0, BAR, 999, false, (float) (mana / manaMax), 0.0F, MANA);
            }
            if (stamina != null) {
                if (stamina[2] != 0) {
                    alarm(g, middle, low, ROW, BAR, 999, false);
                }
                fill(g, middle, low, ROW, BAR, 999, false, stamina[0] / (float) stamina[1], 0.0F, stamina[2] != 0 ? TIRED : STAMINA);
            }
        });

        int in = left + BAR, out = middle - ROMB, y1 = top + 2, y2 = low + 2; // entre el icono y el rombo van los numeros
        HudSheet.icon(g, Icon.HEALTH, left + FROM, y1);
        if (HudConfig.HEALTH_TEXT.get()) {
            HudSheet.centered(g, health(now + extra) + "/" + health(max), in, out, y1, extra > 0.0F ? 0xFFE890 : TEXT);
        }
        if (automata) {
            HudSheet.icon(g, Icon.BATTERY, left + FROM, y2);
            HudSheet.centered(g, charge + "/100", in, out, y2, TEXT);
        } else {
            HudSheet.icon(g, Icon.FOOD, left + FROM, y2);
            HudSheet.centered(g, Integer.toString(food), in, shared ? left + SPLIT - 1 : out, y2, TEXT);
            if (shared) {
                HudSheet.icon(g, Icon.THIRST, left + SPLIT + 2, y2);
                HudSheet.centered(g, Integer.toString(thirst), left + SPLIT + 3 + DEEP, out, y2, TEXT);
            }
        }
        int end = middle + HALF - FROM - DEEP;
        if (manaMax > 0.0) {
            HudSheet.icon(g, Icon.MANA, end, y1);
            HudSheet.centered(g, mana + "/" + (int) manaMax, middle + ROMB, end - 1, y1, TEXT);
        }
        if (stamina != null) {
            HudSheet.icon(g, Icon.STAMINA, end, y2);
            HudSheet.centered(g, Integer.toString(stamina[0]), middle + ROMB, end - 1, y2, TEXT);
        }
        emblem(g, player, middle, top - 2);
        tabs(g, mc, player, middle, top - TABS);
        if (TanCompat.isLoaded()) { // la dibuja Tough As Nails: centra su icono de 16 en el ancho que se le pasa y lo pone 52 arriba del alto
            int x = middle + HALF + ASIDE, y = top + 3;
            HudSheet.slot(g, x, y);
            RenderSystem.enableBlend();
            TemperatureOverlayRenderer.renderTemperature(g, partial, (x + 11) * 2, y + 3 + 52);
        }
    }

    /** La segunda mitad de la bateria: empieza en el rombo y va para afuera. */
    private static void rest(GuiGraphics g, int middle, int y, float ratio) {
        int wide = longest(ROW, 999) - FROM, from = FROM + wide - Math.round(wide * Mth.clamp(ratio, 0.0F, 1.0F));
        for (int deep = 0; ratio > 0.0F && deep < DEEP; deep++) {
            int color = HudSheet.lerp(BATTERY[0], BATTERY[1], deep / (DEEP - 1.0F));
            stripe(g, middle, y, ROW, deep, from, 999, 999, false, deep == 0 ? HudSheet.lerp(color, 0xFFFFFF, 0.38F) : deep == DEEP - 1 ? HudSheet.lerp(color, 0x000000, 0.3F) : color);
        }
    }

    /** Lo que se acaba de perder queda un momento en claro y se va achicando. */
    private static float trail;
    private static long trailAt, hurtAt;

    private static void trail(float ratio) {
        long time = System.currentTimeMillis();
        if (ratio >= trail) {
            trail = ratio;
            hurtAt = time;
        } else if (time - hurtAt > 450L) {
            trail = Math.max(ratio, trail - Math.min(100L, time - trailAt) * 0.0006F);
        }
        trailAt = time;
    }

    // ------------------------------------------------------------------ las placas de arriba

    private static void tabs(GuiGraphics g, Minecraft mc, LocalPlayer player, int middle, int y) {
        String armor = number(player.getArmorValue()), toughness = number(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS)), level = Integer.toString(player.experienceLevel);
        int x = middle - HALF;
        HudSheet.plate(g, x, y, 24 + HudSheet.width(armor) + HudSheet.width(toughness) + 3);
        HudSheet.icon(g, Icon.ARMOR, x + 1, y + 1);
        x = HudSheet.number(g, armor, x + 11, y + 1, TEXT) + 3;
        HudSheet.icon(g, Icon.TOUGHNESS, x, y + 1);
        HudSheet.number(g, toughness, x + 10, y + 1, 0x9AE9F5);

        int wide = 13 + HudSheet.width(level), right = middle + HALF - wide;
        HudSheet.plate(g, right, y, wide);
        HudSheet.icon(g, Icon.LEVEL, right + 1, y + 1);
        HudSheet.number(g, level, right + 11, y + 1, 0xFFECAA);
        right -= 3;
        int air = player.getAirSupply(), most = player.getMaxAirSupply();
        if (player.isEyeInFluid(FluidTags.WATER) || air < most) {
            gauge(g, middle, right, y, Icon.AIR, air / (float) most, AIR);
            y -= TABS;
        }
        if (player.getVehicle() instanceof LivingEntity mount) {
            gauge(g, middle, right, y, Icon.MOUNT, mount.getHealth() / Math.max(1.0F, mount.getMaxHealth()), MOUNT);
        }
    }

    /** Una placa con una barra chica: el aire, o la vida de la montura. */
    private static void gauge(GuiGraphics g, int middle, int right, int y, Icon icon, float ratio, int[] shades) {
        int wide = Math.min(62, right - middle - 4), x = right - wide, from = x + 12, to = from + Math.round((wide - 15) * Mth.clamp(ratio, 0.0F, 1.0F));
        HudSheet.plate(g, x, y, wide);
        g.drawManaged(() -> {
            g.fill(from, y + 3, x + wide - 3, y + 8, 0xFF000000 | 0x0C0406);
            g.fillGradient(from, y + 3, to, y + 8, 0xFF000000 | shades[0], 0xFF000000 | shades[1]);
        });
        HudSheet.icon(g, icon, x + 1, y + 1);
    }

    // ------------------------------------------------------------------ el rombo: la raza y la espera de su habilidad

    /** Color de cada raza: el de las gemas y el filo del rombo, y el de la casilla elegida. */
    private static int accentOf(Race race) {
        return switch (race) {
            case ANGEL -> 0xFFF2B0;
            case DEVOTO -> 0xFFE08A;
            case DEMONIO -> 0xF03030;
            case SIERVO_DE_LA_LUNA -> 0x5A82FF;
            case MALNACIDO -> 0xC81850;
            case STONE_GIANT -> 0xC8A070;
            case ENDER_WARRIOR -> 0xB050F0;
            case AUTOMATA -> 0x40D8E0;
            case RATA -> 0xB89C88;
            case HEREJE -> 0xB8B8B8;
            default -> 0xE03048;
        };
    }

    private static String clock(int millis) {
        int seconds = (millis + 999) / 1000;
        return seconds >= 60 ? seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60) : Integer.toString(seconds);
    }

    /** Si la raza tiene habilidad, el filo late cuando esta lista; en espera, una cortina oscura baja del tope y se va recogiendo, con el tiempo que falta. */
    private static void emblem(GuiGraphics g, LocalPlayer player, int middle, int top) {
        Race race = ClientRaceData.get(player.getUUID());
        String id = ActivateRacialAbilityPacket.RACE_ABILITIES.get(race);
        PlayerAbility ability = id == null ? null : AbilityRegistry.get(id);
        int waits = ability == null ? 0 : ClientAbilityCooldowns.getRemainingMillis(id), accent = accentOf(race), x = middle - ROMB;
        HudSheet.piece(g, x, top, 0, 40, 32, 32);
        HudSheet.tint(g, accent, ability != null && waits <= 0 ? 0.45F + 0.55F * beat(2.4) : 0.3F);
        HudSheet.piece(g, x, top, 64, 40, 32, 32);
        HudSheet.tint(g, accent, 1.0F);
        HudSheet.piece(g, x, top, 32, 40, 32, 32);
        HudSheet.plain(g);
        g.blit(raceIcon(race), middle - 8, top + 8, 0.0F, 0.0F, 16, 16, 16, 16);
        if (waits > 0) {
            int inside = ROMB - 3, covered = Math.round(2 * inside * Mth.clamp(waits / (ability.cooldownTicks() * 50.0F), 0.0F, 1.0F));
            g.drawManaged(() -> {
                for (int i = 0; i < covered; i++) {
                    int half = i < inside ? i + 1 : 2 * inside - i;
                    g.fill(middle - half, top + 3 + i, middle + half, top + 4 + i, 0xB8000000);
                }
            });
            String left = clock(waits);
            HudSheet.centered(g, left, middle - ROMB, middle + ROMB, top + 12, 0xFFFFFF);
        }
    }

    private static ResourceLocation raceIcon(Race race) {
        String name = switch (race) {
            case SIERVO_DE_LA_LUNA -> "siervo";
            case ENDER_WARRIOR -> "ender";
            default -> race.name().toLowerCase(Locale.ROOT);
        };
        return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/hud/emblem/" + name + ".png");
    }

    // ------------------------------------------------------------------ la linea de experiencia y la barra rapida

    /** Una linea del ancho de la barra rapida, partida en el medio para la punta del rombo. */
    private static void line(GuiGraphics g, int middle, int y, float ratio, int[] shades) {
        int left = middle - HALF, full = left + 1 + Math.round(2 * (HALF - 1) * Mth.clamp(ratio, 0.0F, 1.0F));
        g.drawManaged(() -> {
            for (int side = 0; side < 2; side++) {
                int from = side == 0 ? left : middle + 4, to = side == 0 ? middle - 4 : middle + HALF;
                g.fill(from, y, to, y + 4, HudSheet.INNER);
                g.fill(from + 1, y + 1, to - 1, y + 3, 0xF01E0E0C);
                int until = Math.min(to - 1, full);
                if (until > from + 1) {
                    g.fill(from + 1, y + 1, until, y + 2, 0xFF000000 | shades[0]);
                    g.fill(from + 1, y + 2, until, y + 3, 0xFF000000 | shades[1]);
                }
            }
        });
    }

    /** Donde va el casillero suelto del lado de la otra mano, o el del lado contrario. */
    public static int asideX(Player player, int middle, boolean offhand) {
        return player.getMainArm().getOpposite() == HumanoidArm.LEFT == offhand ? middle - HALF - ASIDE - 22 : middle + HALF + ASIDE;
    }

    public static int hotbarY(int bottom) {
        return bottom - TOP + HOTBAR;
    }

    private static void hotbar(GuiGraphics g, Minecraft mc, LocalPlayer player, int middle, int y, float partial) {
        int x = middle - HALF, aside = asideX(player, middle, true);
        HudSheet.piece(g, x, y, 0, 72, 2 * HALF, 22);
        HudSheet.slot(g, aside, y);
        HudSheet.tint(g, HudSheet.lerp(accentOf(ClientRaceData.get(player.getUUID())), 0xFFFFFF, 0.15F), 1.0F);
        HudSheet.piece(g, x - 1 + player.getInventory().selected * 20, y - 1, 96, 40, 24, 24);
        HudSheet.plain(g);
        for (int i = 0; i < 9; i++) {
            item(g, mc, player, player.getInventory().items.get(i), x + 3 + i * 20, y + 3, partial, i + 1);
        }
        item(g, mc, player, player.getOffhandItem(), aside + 3, y + 3, partial, 10);
    }

    /** Recien agarrado, salta como en la barra de Minecraft. */
    private static void item(GuiGraphics g, Minecraft mc, LocalPlayer player, ItemStack stack, int x, int y, float partial, int seed) {
        if (stack.isEmpty()) {
            return;
        }
        float pop = stack.getPopTime() - partial;
        if (pop > 0.0F) {
            float much = 1.0F + pop / 5.0F;
            g.pose().pushPose();
            g.pose().translate(x + 8, y + 12, 0.0F);
            g.pose().scale(1.0F / much, (much + 1.0F) / 2.0F, 1.0F);
            g.pose().translate(-(x + 8), -(y + 12), 0.0F);
        }
        g.renderItem(player, stack, x, y, seed);
        if (pop > 0.0F) {
            g.pose().popPose();
        }
        g.renderItemDecorations(mc.font, stack, x, y);
    }

    // ------------------------------------------------------------------ poca vida

    /** Con menos del 20 % de vida los bordes de la pantalla se tiñen de rojo y laten, mas rapido abajo del 10 %. */
    private static void lowHealth(GuiGraphics g, LocalPlayer player, int width, int height) {
        float ratio = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
        if (ratio >= 0.2F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, (0.35F + 0.4F * beat(ratio < 0.1F ? 7.0 : 4.0)) * (1.0F - ratio * 2.0F));
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, -90.0F);
        g.blit(LOW_HEALTH, 0, 0, width, height, 0.0F, 0.0F, 128, 128, 128, 128);
        g.pose().popPose();
        HudSheet.plain(g);
    }

    /** El escudito de la proteccion o el de la dureza, para usarlo tambien en las listas de armaduras. */
    public static void defenseIcon(GuiGraphics g, int x, int y, boolean toughness) {
        HudSheet.icon(g, toughness ? Icon.TOUGHNESS : Icon.ARMOR, x, y);
    }

    // ------------------------------------------------------------------ lo que se les pregunta a los otros mods, por reflexion

    private static Method thirstHelper, thirstGetter, manaGetter, staminaOf, staminaValue, staminaMax, staminaExhausted;
    private static boolean thirstMissing, manaMissing, staminaMissing;

    /** La sed, de 0 a 20; -1 si no esta Tough As Nails o cambio. */
    private static int thirstOf(Player player) {
        if (thirstMissing) {
            return -1;
        }
        try {
            if (thirstHelper == null) {
                thirstHelper = Class.forName("toughasnails.api.thirst.ThirstHelper").getMethod("getThirst", Player.class);
                thirstGetter = Class.forName("toughasnails.api.thirst.IThirst").getMethod("getThirst");
            }
            return (Integer) thirstGetter.invoke(thirstHelper.invoke(null, player));
        } catch (ReflectiveOperationException | LinkageError gone) {
            thirstMissing = true;
            return -1;
        }
    }

    private static double manaMax(Player player) {
        if (manaMissing || !ModList.get().isLoaded("irons_spellbooks")) {
            return 0.0;
        }
        var attribute = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "max_mana"));
        return attribute == null ? 0.0 : player.getAttributeValue(attribute);
    }

    private static int mana() {
        try {
            if (manaGetter == null) {
                manaGetter = Class.forName("io.redspace.ironsspellbooks.player.ClientMagicData").getMethod("getPlayerMana");
            }
            return (Integer) manaGetter.invoke(null);
        } catch (ReflectiveOperationException | LinkageError gone) {
            manaMissing = true;
            return 0;
        }
    }

    /** La estamina de ParCool, su maximo y si esta agotada; null si no hay. */
    private static int[] stamina(Player player) {
        if (staminaMissing || !ModList.get().isLoaded("parcool")) {
            return null;
        }
        try {
            if (staminaOf == null) {
                Class<?> type = Class.forName("com.alrex.parcool.common.capability.IStamina");
                staminaValue = type.getMethod("get");
                staminaMax = type.getMethod("getActualMaxStamina");
                staminaExhausted = type.getMethod("isExhausted");
                staminaOf = type.getMethod("get", Player.class);
            }
            Object its = staminaOf.invoke(null, player);
            int most = its == null ? 0 : (Integer) staminaMax.invoke(its);
            return most <= 0 ? null : new int[] {(Integer) staminaValue.invoke(its), most, (Boolean) staminaExhausted.invoke(its) ? 1 : 0};
        } catch (ReflectiveOperationException | LinkageError gone) {
            staminaMissing = true;
            return null;
        }
    }
}
