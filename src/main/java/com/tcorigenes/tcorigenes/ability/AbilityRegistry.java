// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability;

import com.tcorigenes.tcorigenes.ability.racial.RacialAbilities;
import com.tcorigenes.tcorigenes.core.WeakPointManager;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Registro simple en memoria (no necesita DeferredRegister: no son items/bloques). */
public final class AbilityRegistry {
    private static final Map<String, PlayerAbility> REGISTRY = new LinkedHashMap<>();

    private AbilityRegistry() {
    }

    public static void register(PlayerAbility ability) {
        REGISTRY.put(ability.id(), ability);
    }

    public static PlayerAbility get(String id) {
        return REGISTRY.get(id);
    }

    /**
     * Habilidad de prueba para validar el circuito completo (keybind -> paquete -> cooldown
     * server-side -> efecto -> HUD). Reemplazar/quitar cuando se registren las habilidades
     * reales de cada clase (Berserker, Escudero, etc).
     */
    public static void registerDefaults() {
        registerFuriaBerserker();
        registerGuardiaTotal();
        registerOjoDeHalcon();
        registerEspirituAnima();
        registerApoteosis();
        registerTeletransporteEnder();
        registerSobrecargaAutomata();
        RacialAbilities.registerAll();
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:grito_de_guerra";
            }

            @Override
            public int cooldownTicks() {
                return 20 * 30;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/totem_of_undying.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 5, 0, false, true, true));
                Level level = player.level();
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, player.getX(), player.getY() + 2.0, player.getZ(), 8, 0.3, 0.3, 0.3, 0.01);
                }
            }
        });
    }

    /**
     * "Furia Berserker" (fase provisoria: +40% daño / +15% crit exactos y el "desangre" bien
     * calibrado quedan para cuando definamos el sistema de daño critico del Berserker; por
     * ahora uso Fuerza II + Wither I como aproximacion jugable de "mas daño a cambio de sangrar").
     * Duracion 10s, cooldown 5 minutos, tal como pediste.
     */
    private static void registerFuriaBerserker() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:furia_berserker";
            }

            @Override
            public int cooldownTicks() {
                return BerserkerFury.COOLDOWN_TICKS;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/iron_sword.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                BerserkerFury.start(player);
                player.level().playSound(null, player.blockPosition(), SoundEvents.GOAT_SCREAMING_HORN_BREAK,
                        SoundSource.PLAYERS, 1.0F, 0.7F);
            }
        });
    }

    /**
     * "Guardia Total" (Escudero): 99,8% menos de daño por 10s (TotalGuard) y taunt a todo enemigo en un cubo de 20x20x20 a su
     * alrededor (los fuerza a atacarlo a el). Cooldown de 3 minutos (documento v2-1).
     */
    private static void registerGuardiaTotal() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:guardia_total";
            }

            @Override
            public int cooldownTicks() {
                return 20 * 60 * 3;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/shield.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                TotalGuard.start(player, 20 * 10);
                player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
                // Taunt: todos los enemigos en un cubo de 20x20x20 (10 de radio) pasan a atacarte a vos.
                var box = player.getBoundingBox().inflate(10.0);
                for (Mob mob : player.level().getEntitiesOfClass(
                        Mob.class, box,
                        m -> m instanceof Enemy && m.isAlive())) {
                    mob.setTarget(player);
                }
            }
        });
    }

    /** "Apoteosis" (Ritualista Arcano), ver ArcaneApotheosis. */
    private static void registerApoteosis() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:apoteosis";
            }

            @Override
            public int cooldownTicks() {
                return ArcaneApotheosis.COOLDOWN;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/mob_effect/apoteosis.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                ArcaneApotheosis.start(player);
            }
        });
    }

    /**
     * "Ojo de Halcón" (Arquero): marca un punto debil (particula roja grande) en todos los
     * enemigos en 30 bloques por 20s; los proyectiles que lo aciertan hacen +40% de daño y +15%
     * de daño real (ver WeakPointManager). Cooldown 3 minutos (documento v2-1).
     */
    private static void registerOjoDeHalcon() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:ojo_de_halcon";
            }

            @Override
            public int cooldownTicks() {
                return 20 * 60 * 3;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/spyglass.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                int marked = WeakPointManager.markForArcher(player);
                player.displayClientMessage(marked > 0 ? Component.translatable("pa.m.hawk_marked", marked)
                        : Component.translatable("pa.m.hawk_none"), true);
                player.level().playSound(null, player.blockPosition(), SoundEvents.SPYGLASS_USE,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        });
    }

    /**
     * "Espíritu Ánima" (Guerrero Ánima): invoca un genio de la lampara (ver AnimaSpiritEntity y AnimaSpiritTracker), de color segun
     * la raza, que levita en el lugar durante 15s, es inmune a todo y no puede ser elegido de objetivo por los enemigos, y golpea a
     * los mobs hostiles cercanos. Ademas da un buff propio de 15s. Cooldown 4 minutos.
     */
    private static void registerEspirituAnima() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:espiritu_anima";
            }

            @Override
            public int cooldownTicks() {
                return 20 * 60 * 4;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/nether_star.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                AnimaSpiritTracker.summon(player);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 15, 1, false, true, true));
                player.level().playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        });
    }

    /** Teletransporte del Ender Warrior: 20 bloques en la direccion en la que mira. Cooldown 4 min. */
    private static void registerTeletransporteEnder() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:teletransporte_ender";
            }

            @Override
            public int cooldownTicks() {
                return 20 * 60 * 4;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/ender_eye.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                Vec3 start = player.getEyePosition();
                Vec3 look = player.getLookAngle();
                Vec3 end = start.add(look.scale(20.0));

                ClipContext clipContext = new ClipContext(
                        start, end, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player);
                BlockHitResult hit = player.level().clip(clipContext);

                Vec3 destination = hit.getType() == HitResult.Type.BLOCK
                        ? start.add(look.scale(Math.max(0.0, start.distanceTo(hit.getLocation()) - 1.0)))
                        : end;

                player.teleportTo(destination.x, destination.y, destination.z);
                player.fallDistance = 0;
                player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        });
    }

    /** "Sobrecarga" del Autómata: +50% daño elemental de aire a cambio de -35% velocidad, 20s. Cooldown 60s. */
    private static void registerSobrecargaAutomata() {
        register(new PlayerAbility() {
            @Override
            public String id() {
                return "tcorigenes:sobrecarga_automata";
            }

            @Override
            public int cooldownTicks() {
                return AutomataOverload.COOLDOWN_TICKS;
            }

            @Override
            public ResourceLocation icon() {
                return ResourceLocation.withDefaultNamespace("textures/item/iron_ingot.png");
            }

            @Override
            public void activate(ServerPlayer player) {
                AutomataOverload.start(player);
                player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                        SoundSource.PLAYERS, 1.0F, 0.6F);
            }
        });
    }
}
