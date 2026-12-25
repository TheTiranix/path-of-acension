// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Minos, el tercero: el juez. Es lento y cada golpe suyo se ve venir, pero la plaza es una sola y el mazo la parte. Cuando lee la tabla condena a
 * todos: durante unos segundos le caen mazazos encima a cada uno, donde este parado. Con la mitad de la vida las condenas son mas largas.
 */
public class MinosEntity extends Guardian {
    public static final int PELEA = 1;
    private static final int FALL = 22, CRACK = 26;
    /** Adentro de la plaza, sin pisar su sitial. */
    private static final double LIMIT = 0.72;
    /** Hasta donde pega la cola, desde el centro del cuerpo. */
    private static final double TAIL = 18.0;

    /** Un mazazo que cae del cielo. */
    private static final class Blow {
        private final Vec3 pos;
        private int age;

        private Blow(Vec3 pos) {
            this.pos = pos;
        }
    }

    /** Una grieta que corre por el piso desde donde pego el mazo. */
    private static final class Crack {
        private final Vec3 from, way;
        private final List<ServerPlayer> hit = new ArrayList<>();
        private int age;

        private Crack(Vec3 from, Vec3 way) {
            this.from = from;
            this.way = way;
        }
    }

    private final List<Blow> blows = new ArrayList<>();
    private final List<Crack> cracks = new ArrayList<>();
    private int done, sentence;
    private boolean angry;

    public MinosEntity(EntityType<? extends MinosEntity> type, Level level) {
        super(type, level, HellEvents.MINOS, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(220_000.0, 130.0);
    }

    @Override
    protected double edge(double x, double z) {
        return Math.hypot(x - HellShape.CITY_X, z - HellShape.CITY_Z) / 35.0;
    }

    @Override
    protected double ground() {
        return HellShape.CITY_Y;
    }

    @Override
    protected List<String> moves() {
        return List.of("mazazo", "barrido", "sentencia", "coletazo", "pisoton");
    }

    @Override
    protected String pose() {
        return state() == DORMIDO ? "estatua" : pace() > 0.02 ? "caminar" : "quieto";
    }

    @Override
    protected AABB makeBoundingBox() {
        return AABB.ofSize(position().add(0.0, 7.5, 0.0), 6.5, 15.0, 6.5);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected void wake() {
        super.wake();
        state(PELEA);
    }

    @Override
    protected void fight(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        tickBlows(level, fighters);
        tickCracks(level, fighters);
        if (state() == DORMIDO) {
            if (fighters.stream().anyMatch(p -> edge(p.getX(), p.getZ()) < 0.95 && Math.abs(p.getY() - ground()) < 12.0)) {
                wake();
            }
            return;
        }
        if (sentence > 0 && --sentence % 14 == 0) { // la condena sigue corriendo mientras hace otra cosa
            for (ServerPlayer player : fighters) {
                if (!player.isCreative() && edge(player.getX(), player.getZ()) < 1.3) {
                    Vec3 at = ahead(player, 7.0);
                    blows.add(new Blow(new Vec3(at.x, ground(), at.z)));
                }
            }
        }
        if (!angry && getHealth() < getMaxHealth() / 2) {
            angry = true;
            say("angry");
        }
        if (!attack.isEmpty()) {
            run(level, fighters, target);
            return;
        }
        if (target == null) {
            return;
        }
        double far = flat(target.position());
        turn(target.position(), 4.0F);
        if (far > 7.5) { // va hacia el: el mazo no llega de lejos
            Vec3 next = keep(position().add(way(facing).scale(angry ? 0.36 : 0.27)), LIMIT);
            setPos(Math.min(next.x, HellShape.CITY_X + 14.0), ground(), next.z);
        }
        if (--cooldown > 0) {
            return;
        }
        if (far > TAIL && (done + 1) % 5 != 2) {
            return; // sigue caminando
        }
        done++;
        if (done % 5 == 2 && sentence <= 0) {
            begin("sentencia");
        } else if (far > 11.0) {
            begin("coletazo");
        } else {
            begin(switch (random.nextInt(3)) {
                case 0 -> "barrido";
                case 1 -> "pisoton";
                default -> "mazazo";
            });
        }
    }

    private void run(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        int rest = angry ? 16 : 30;
        switch (attack) {
            case "mazazo" -> {
                Vec3 head = position().add(way(facing).scale(10.0));
                if (attackTick < 15 && target != null) {
                    turn(target.position(), 5.0F);
                } else if (attackTick < 23 && attackTick % 3 == 0) {
                    circle(level, head.x, ground(), head.z, 3.8);
                } else if (attackTick == 23) {
                    sound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
                    sound(SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()), head.x, ground() + 0.5, head.z, 160, 3.0, 0.5, 3.0, 0.4);
                    sweep(fighters, head, 3.8, 180.0, 1.5, 1.0);
                    for (int i = -2; i <= 2; i++) {
                        cracks.add(new Crack(head, way(facing + i * 24.0)));
                    }
                } else if (attackTick > 40) {
                    end(rest);
                }
            }
            case "barrido" -> { // hacia el borde: del otro lado esta el vacio
                if (attackTick < 12 && target != null) {
                    turn(target.position(), 5.0F);
                } else if (attackTick == 19) {
                    sound(SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.4F);
                    sweep(fighters, position(), 11.0, 95.0, 1.0, 2.3);
                } else if (attackTick > 34) {
                    end(rest);
                }
            }
            case "pisoton" -> {
                if (attackTick == 21) {
                    sweep(fighters, position(), 5.0, 180.0, 0.9, 1.2);
                    wave(position());
                } else if (angry && attackTick == 31) {
                    wave(position());
                } else if (attackTick > 40) {
                    end(rest);
                }
            }
            case "coletazo" -> tail(level, fighters, target, rest);
            default -> { // sentencia
                if (attackTick == 16) {
                    sound(SoundEvents.BELL_RESONATE, 4.0F, 0.5F);
                    say("sentence");
                } else if (attackTick == 40) {
                    sentence = 14 * (angry ? 10 : 6);
                } else if (attackTick > 56) {
                    end(rest);
                }
            }
        }
    }

    /** Como en Dante, enrosca con la cola a quien juzga: lo trae hasta sus pies. */
    private void tail(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target, int rest) {
        if (attackTick < 10 && target != null) {
            turn(target.position(), 8.0F);
        }
        Vec3 way = way(facing);
        if (attackTick < 18 && attackTick % 3 == 0) {
            for (double d = 5.0; d < TAIL; d += 1.5) {
                particle(level, ParticleTypes.SOUL_FIRE_FLAME, getX() + way.x * d, ground() + 0.2, getZ() + way.z * d);
            }
        } else if (attackTick == 18) {
            sound(SoundEvents.TRIDENT_RIPTIDE_2, 3.0F, 0.6F);
            for (ServerPlayer player : fighters) {
                Vec3 to = player.position().subtract(position());
                double along = to.x * way.x + to.z * way.z, side = Math.abs(to.x * way.z - to.z * way.x);
                if (along > 3.0 && along < TAIL && side < 2.0 && Math.abs(to.y) < 7.0) {
                    strike(player, 0.6, way, -Math.min(3.2, along * 0.13));
                }
            }
        } else if (attackTick > 32) {
            end(rest / 2); // el que quedo a sus pies recibe otro enseguida
        }
    }

    private void tickBlows(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Blow> it = blows.iterator(); it.hasNext(); ) {
            Blow blow = it.next();
            if (++blow.age < FALL) {
                if (blow.age % 3 == 1) {
                    circle(level, blow.pos.x, blow.pos.y, blow.pos.z, 3.2);
                }
                particle(level, ParticleTypes.END_ROD, blow.pos.x, blow.pos.y + 16.0 * (1.0 - blow.age / (double) FALL), blow.pos.z);
                continue;
            }
            level.sendParticles(ParticleTypes.EXPLOSION, blow.pos.x, blow.pos.y + 1.0, blow.pos.z, 4, 1.4, 0.4, 1.4, 0.0);
            level.playSound(null, blow.pos.x, blow.pos.y, blow.pos.z, SoundEvents.ANVIL_LAND, getSoundSource(), 1.6F, 0.5F);
            for (ServerPlayer player : fighters) {
                if (isPlayerNear(player, blow.pos, 3.3, 5.0)) {
                    strike(player, 0.8, player.position().subtract(blow.pos).multiply(1.0, 0.0, 1.0).normalize(), 0.5);
                }
            }
            it.remove();
        }
    }

    private void tickCracks(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Crack> it = cracks.iterator(); it.hasNext(); ) {
            Crack crack = it.next();
            Vec3 at = crack.from.add(crack.way.scale(6.0 + ++crack.age * 1.1));
            if (crack.age > CRACK || edge(at.x, at.z) > 1.05) {
                it.remove();
                continue;
            }
            level.sendParticles(ParticleTypes.LAVA, at.x, ground() + 0.2, at.z, 2, 0.4, 0.1, 0.4, 0.0);
            level.sendParticles(ParticleTypes.FLAME, at.x, ground() + 0.4, at.z, 6, 0.5, 0.5, 0.5, 0.02);
            for (ServerPlayer player : fighters) {
                if (isPlayerNear(player, at, 1.6, 1.2) && !crack.hit.contains(player)) {
                    crack.hit.add(player);
                    strike(player, 0.7, crack.way, 0.8);
                    player.setSecondsOnFire(4);
                }
            }
        }
    }
}
