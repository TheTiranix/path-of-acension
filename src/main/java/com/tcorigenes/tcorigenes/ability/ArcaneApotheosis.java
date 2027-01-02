// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability;

import com.tcorigenes.tcorigenes.compat.DebugMagic;
import com.tcorigenes.tcorigenes.effect.ModEffects;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * La Apoteosis del Ritualista Arcano: 90 segundos con los hechizos un 35% mas fuertes y un 20% mas rapidos de lanzar. Tampoco gastan mana, mientras acierte uno de
 * precision (un proyectil o un rayo) cada 6 segundos y no erre ninguno; si lo pierde, lo recupera con el proximo acierto.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class ArcaneApotheosis {
    public static final int COOLDOWN = 20 * 60 * 5;
    private static final int LASTS = 20 * 90, RHYTHM = 20 * 6;
    private static final double POWER = 0.35, HASTE = 0.20;
    private static final UUID POWER_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000081"), HASTE_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000082");
    private static final Set<String> MAGIC = Set.of("irons_spellbooks", "ars_nouveau", "ars_elemental");
    /** Los rayos: pegan sin proyectil. */
    private static final Set<String> RAYS = Set.of("ray_of_frost", "ray_of_siphoning", "eldritch_blast", "sonic_boom");
    /** Mas lejos que esto del que lo lanza no salio de su mano: cae del cielo o sale del piso, y no se puede errar. */
    private static final double OWN_HAND = 5.0;

    private static final class Trance {
        final long until;
        long lastHit;
        boolean free = true;

        Trance(long now) {
            until = now + LASTS;
            lastHit = now;
        }
    }

    /** Los proyectiles que salieron juntos: alcanza con que pegue uno. */
    private static final class Volley {
        final UUID caster;
        final long at;
        int flying;
        boolean hit;

        Volley(UUID caster, long at) {
            this.caster = caster;
            this.at = at;
        }
    }

    private static final Map<UUID, Trance> TRANCES = new HashMap<>();
    private static final Map<UUID, Volley> LATEST = new HashMap<>();
    private static final Map<Entity, Volley> FLYING = new HashMap<>();

    private ArcaneApotheosis() {
    }

    static void start(ServerPlayer player) {
        TRANCES.put(player.getUUID(), new Trance(player.level().getGameTime()));
        modify(player, "spell_power", POWER_ID, POWER);
        modify(player, "cast_time_reduction", HASTE_ID, HASTE);
        player.addEffect(new MobEffectInstance(ModEffects.APOTHEOSIS.get(), LASTS, 0, false, false, true));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.5F);
        player.serverLevel().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 120, 0.7, 0.9, 0.7, 0.6);
    }

    private static void modify(Player player, String attribute, UUID id, double amount) {
        Attribute found = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", attribute));
        AttributeInstance instance = found == null ? null : player.getAttribute(found);
        if (instance != null) {
            instance.removeModifier(id);
            if (amount > 0.0) {
                instance.addTransientModifier(new AttributeModifier(id, "Apoteosis", amount, id == POWER_ID ? AttributeModifier.Operation.MULTIPLY_TOTAL : AttributeModifier.Operation.ADDITION));
            }
        }
    }

    /** Lo que multiplica a los hechizos de Ars Nouveau, que no miran el poder de hechizos de Iron's. */
    public static double power(Player player) {
        return TRANCES.containsKey(player.getUUID()) ? 1.0 + POWER : 1.0;
    }

    /** Si ahora mismo lanza sin gastar mana. */
    public static boolean isFree(Player player) {
        Trance trance = TRANCES.get(player.getUUID());
        return trance != null && trance.free || DebugMagic.isOn(player);
    }

    private static void setFree(ServerPlayer player, Trance trance, boolean free) {
        if (trance.free != free) {
            trance.free = free;
            player.displayClientMessage(Component.translatable(free ? "pa.apoteosis.libre" : "pa.apoteosis.perdido").withStyle(free ? ChatFormatting.AQUA : ChatFormatting.RED), true);
            player.playNotifySound(free ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, free ? 1.4F : 1.6F);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Trance trance = TRANCES.get(player.getUUID());
        if (trance == null) {
            return;
        }
        long now = player.level().getGameTime();
        if (now >= trance.until || !player.isAlive()) {
            TRANCES.remove(player.getUUID());
            modify(player, "spell_power", POWER_ID, 0.0);
            modify(player, "cast_time_reduction", HASTE_ID, 0.0);
            player.removeEffect(ModEffects.APOTHEOSIS.get());
            return;
        }
        if (now - trance.lastHit > RHYTHM) {
            setFree(player, trance, false);
        }
        if (now % 6 == 0) {
            player.serverLevel().sendParticles(trance.free ? ParticleTypes.ENCHANT : ParticleTypes.SMOKE, player.getX(), player.getY() + 1.4, player.getZ(), trance.free ? 6 : 1, 0.4, 0.6, 0.4, 0.3);
        }
    }

    // ---------------------------------------------------------------- acertar y errar

    @SubscribeEvent
    public static void onLaunch(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile projectile) || !(projectile.getOwner() instanceof ServerPlayer caster)
                || !TRANCES.containsKey(caster.getUUID()) || projectile.distanceTo(caster) > OWN_HAND) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(projectile.getType());
        if (id == null || !MAGIC.contains(id.getNamespace())) {
            return;
        }
        long now = event.getLevel().getGameTime();
        Volley volley = LATEST.get(caster.getUUID());
        if (volley == null || volley.at != now) {
            volley = new Volley(caster.getUUID(), now);
            LATEST.put(caster.getUUID(), volley);
        }
        volley.flying++;
        FLYING.put(projectile, volley);
    }

    @SubscribeEvent
    public static void onLand(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return; // en un jugador, la copia del cliente tiene el mismo numero y borraria la del servidor antes del golpe
        }
        Volley volley = FLYING.remove(event.getEntity());
        if (volley == null || --volley.flying > 0 || volley.hit) {
            return;
        }
        Trance trance = TRANCES.get(volley.caster);
        if (trance != null && event.getLevel().getPlayerByUUID(volley.caster) instanceof ServerPlayer caster) {
            setFree(caster, trance, false);
        }
    }

    /** Antes que nadie: enseguida el golpe se convierte en uno elemental, que ya no dice de que hechizo vino. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer caster) || event.getAmount() <= 0.0F || event.getEntity() == caster) {
            return;
        }
        Trance trance = TRANCES.get(caster.getUUID());
        if (trance == null) {
            return;
        }
        Volley volley = FLYING.get(event.getSource().getDirectEntity());
        if (volley != null) {
            volley.hit = true;
        } else if (!ModList.get().isLoaded("irons_spellbooks") || !Irons.isRay(event.getSource())) {
            return;
        }
        trance.lastHit = caster.level().getGameTime();
        setFree(caster, trance, true);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        TRANCES.clear();
        LATEST.clear();
        FLYING.clear();
    }

    /** Aparte, para que sin Iron's Spellbooks no se cargue. */
    private static final class Irons {
        static boolean isRay(DamageSource source) {
            return source instanceof SpellDamageSource spell && RAYS.contains(spell.spell().getSpellResource().getPath());
        }
    }
}
