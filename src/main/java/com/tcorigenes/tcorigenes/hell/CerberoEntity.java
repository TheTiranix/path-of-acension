// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Cerbero, el segundo guardian. Pelea encadenado al esternon de Deiros hasta la mitad de su vida; ahi corta la cadena, corre por toda la arena y
 * escupe fuego mas seguido. Despues de escupir fuego queda jadeando: es el momento de pegarle.
 */
public class CerberoEntity extends Guardian {
    public static final int PELEA = 1, JADEA = 2;
    private static final int PANT = 70, BURN = 90;
    /** Hasta donde llega la cadena, contado como parte de la arena. */
    private static final double CHAINED = 0.5, LOOSE = 0.8;

    private static final class Fire {
        private final Vec3 pos;
        private int age;

        private Fire(Vec3 pos) {
            this.pos = pos;
        }
    }

    private final List<Fire> fires = new ArrayList<>();
    private Vec3 leapFrom = Vec3.ZERO, leapTo = Vec3.ZERO;
    private boolean loose;
    private int done;

    public CerberoEntity(EntityType<? extends CerberoEntity> type, Level level) {
        super(type, level, HellEvents.CERBERO, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(180_000.0, 110.0);
    }

    @Override
    protected double edge(double x, double z) {
        return Math.hypot((x - HellShape.KENNEL_X) / 80.0, (z - HellShape.KENNEL_Z) / 65.0);
    }

    @Override
    protected double ground() {
        return HellShape.LAKE + 2;
    }

    @Override
    protected boolean exposed() {
        return state() == JADEA;
    }

    @Override
    protected List<String> moves() {
        return List.of("mordida", "zarpazo", "salto", "fuego", "rugido");
    }

    @Override
    protected String pose() {
        return state() == DORMIDO ? "dormir" : pace() > 0.3 ? "correr" : pace() > 0.03 ? "caminar" : "quieto";
    }

    @Override
    protected AABB makeBoundingBox() {
        return oriented(17.0, 7.5, 9.0);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected void wake() {
        super.wake();
        state(PELEA);
        begin("rugido");
    }

    @Override
    protected void fight(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        tickFires(level, fighters);
        if (state() == DORMIDO) {
            if (fighters.stream().anyMatch(p -> isPlayerNear(p, position(), 34.0, 14.0))) {
                wake();
            }
            return;
        }
        if (state() == JADEA) {
            if (tickCount % 5 == 0) {
                Vec3 mouth = position().add(way(facing).scale(9.0));
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, mouth.x, mouth.y + 5.0, mouth.z, 4, 1.5, 0.5, 1.5, 0.01);
            }
            if (stateTick > PANT) {
                state(PELEA);
            }
            return;
        }
        if (!attack.isEmpty()) {
            run(level, fighters, target);
            return;
        }
        if (target == null) {
            return;
        }
        if (!loose && getHealth() < getMaxHealth() / 2) { // corta la cadena
            loose = true;
            begin("rugido");
            sound(SoundEvents.CHAIN_BREAK, 4.0F, 0.5F);
            say("loose");
            return;
        }
        double far = flat(target.position());
        turn(target.position(), loose ? 7.0F : 5.0F);
        if (far > 11.0) {
            Vec3 next = keep(position().add(way(facing).scale(loose ? 0.44 : 0.24)), loose ? LOOSE : CHAINED);
            setPos(next.x, ground(), next.z);
        }
        if (--cooldown > 0) {
            return;
        }
        done++;
        if (done % 4 == 0 && far < 34.0) {
            begin("fuego");
        } else if (far > 17.0) {
            begin("salto");
        } else {
            begin(off(target.position()) > 45.0 || random.nextInt(3) == 0 ? "zarpazo" : "mordida");
        }
    }

    private void run(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        int rest = loose ? 14 : 28;
        switch (attack) {
            case "mordida" -> {
                if (attackTick < 11 && target != null) {
                    turn(target.position(), 6.0F);
                } else if (attackTick == 16) {
                    sound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.6F);
                    sweep(fighters, position(), 16.0, 42.0, 1.15, 0.8);
                } else if (attackTick > 30) {
                    end(rest);
                }
            }
            case "zarpazo" -> {
                if (attackTick == 17) {
                    sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
                    sweep(fighters, position(), 15.0, 95.0, 0.9, 1.7);
                } else if (attackTick > 28) {
                    end(rest);
                }
            }
            case "salto" -> leap(level, fighters, target, rest);
            case "fuego" -> breathe(level, fighters, target);
            default -> { // rugido: empuja a todos
                if (attackTick == 22) {
                    sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
                    for (ServerPlayer player : fighters) {
                        Vec3 to = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                        if (to.length() < 28.0) {
                            to = to.normalize().scale(1.8);
                            player.setDeltaMovement(to.x, 0.5, to.z);
                            player.hurtMarked = true;
                        }
                    }
                } else if (attackTick > 60) {
                    end(10);
                }
            }
        }
    }

    /** Salta a donde va a estar el jugador. Al caer suelta un anillo de fuego. */
    private void leap(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target, int rest) {
        if (attackTick < 13) {
            if (target != null) {
                turn(target.position(), 9.0F);
                leapTo = keep(ahead(target, 14.0), loose ? LOOSE : CHAINED);
            }
            leapFrom = position();
        } else if (attackTick <= 31) {
            double t = (attackTick - 13) / 18.0;
            setPos(leapFrom.x + (leapTo.x - leapFrom.x) * t, ground() + 6.0 * Math.sin(Math.PI * t), leapFrom.z + (leapTo.z - leapFrom.z) * t);
            if (attackTick % 3 == 0) {
                circle(level, leapTo.x, ground(), leapTo.z, 8.0);
            }
            if (attackTick == 31) {
                setPos(leapTo.x, ground(), leapTo.z);
                sweep(fighters, position(), 8.0, 180.0, 1.3, 1.2);
                wave(position());
            }
        } else if (attackTick > 40) {
            end(rest);
        }
    }

    /** Las tres cabezas barren a la vez. Donde pega el fuego queda ardiendo un rato. */
    private void breathe(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        if (attackTick < 20 && target != null) {
            turn(target.position(), 6.0F);
        } else if (attackTick >= 23 && attackTick <= 52) {
            double swing = 24.0 * Math.sin((attackTick - 23) / 29.0 * Math.PI * 2.0);
            if (attackTick % 6 == 0) {
                sound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.5F);
            }
            for (int head = -1; head <= 1; head++) {
                Vec3 way = way(facing + head * 26.0 + swing), mouth = position().add(way.scale(8.0)).add(0.0, 5.0, 0.0);
                for (double d = 0.0; d < 22.0; d += 1.4) {
                    Vec3 at = mouth.add(way.scale(d)).add(0.0, -5.0 * Math.min(1.0, d / 12.0) + 0.6, 0.0);
                    level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.2 + d * 0.03, 0.2, 0.2 + d * 0.03, 0.02);
                }
                if (attackTick % 5 == 0) {
                    Vec3 spot = position().add(way.scale(12.0 + random.nextDouble() * 16.0));
                    if (edge(spot.x, spot.z) < 1.0) {
                        fires.add(new Fire(new Vec3(spot.x, ground(), spot.z)));
                    }
                    for (ServerPlayer player : fighters) {
                        Vec3 to = player.position().subtract(position());
                        if (Math.hypot(to.x, to.z) < 30.0 && to.y < 7.0 && new Vec3(to.x, 0.0, to.z).normalize().dot(way) > 0.985) {
                            strike(player, 0.45, way, 0.3);
                            player.setSecondsOnFire(5);
                        }
                    }
                }
            }
        } else if (attackTick > 62) {
            end(20);
            state(JADEA);
        }
    }

    private void tickFires(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Fire> it = fires.iterator(); it.hasNext(); ) {
            Fire fire = it.next();
            if (++fire.age % 4 == 0) {
                level.sendParticles(ParticleTypes.FLAME, fire.pos.x, fire.pos.y + 0.3, fire.pos.z, 5, 1.0, 0.2, 1.0, 0.01);
            }
            if (fire.age % 10 == 0) {
                for (ServerPlayer player : fighters) {
                    if (isPlayerNear(player, fire.pos, 1.9, 1.5)) {
                        strike(player, 0.12, Vec3.ZERO, 0.0);
                        player.setSecondsOnFire(3);
                    }
                }
            }
            if (fire.age > BURN) {
                it.remove();
            }
        }
    }
}
