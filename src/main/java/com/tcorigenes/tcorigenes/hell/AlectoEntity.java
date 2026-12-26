// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Alecto, la ultima: la furia que no deja de perseguir. Vuela en circulos alrededor de su presa, tira plumas y se lanza en picada. Si la picada no le
 * da a nadie queda clavada en el piso: es el momento de pegarle. El grito marca a un jugador, y mientras dura solo lo busca a el.
 */
public class AlectoEntity extends Guardian {
    public static final int VUELA = 1, CLAVADA = 2;
    private static final int STUCK = 80, MARK = 200;
    /** Hasta donde llega el antorchazo, desde el centro del cuerpo. */
    private static final double TORCH = 8.5;

    private static final class Quill {
        private Vec3 pos;
        private final Vec3 speed;
        private int life = 60;

        private Quill(Vec3 pos, Vec3 speed) {
            this.pos = pos;
            this.speed = speed;
        }
    }

    private final List<Quill> quills = new ArrayList<>();
    private Vec3 diveFrom = Vec3.ZERO, diveTo = Vec3.ZERO;
    private ServerPlayer prey;
    private int marked, done, side = 1;
    private boolean angry;

    public AlectoEntity(EntityType<? extends AlectoEntity> type, Level level) {
        super(type, level, HellEvents.ALECTO, BossEvent.BossBarColor.WHITE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(200_000.0, 130.0);
    }

    @Override
    protected double edge(double x, double z) {
        return Math.hypot(x - HellShape.NEST_CX, z - HellShape.NEST_CZ) / 45.0;
    }

    @Override
    protected double ground() {
        return HellShape.NEST_Y;
    }

    @Override
    protected boolean exposed() {
        return state() == CLAVADA;
    }

    @Override
    protected List<String> moves() {
        return List.of("picada", "antorchazo", "plumas", "grito");
    }

    @Override
    protected String pose() {
        return state() == DORMIDO ? "dormir" : pace() > 0.45 ? "volar" : "flotar";
    }

    @Override
    protected AABB makeBoundingBox() {
        return AABB.ofSize(position().add(0.0, 5.0, 0.0), 5.0, 10.5, 5.0);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected void wake() {
        super.wake();
        state(VUELA);
        begin("grito");
    }

    @Override
    protected void fight(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer near) {
        tickQuills(level, fighters);
        if (state() == DORMIDO) {
            if (fighters.stream().anyMatch(p -> isPlayerNear(p, position(), 30.0, 16.0))) {
                wake();
            }
            return;
        }
        marked--;
        ServerPlayer target = marked > 0 && prey != null && fighters.contains(prey) ? prey : near;
        if (!angry && getHealth() < getMaxHealth() / 2) {
            angry = true;
            say("angry");
        }
        if (state() == CLAVADA) {
            fly(new Vec3(getX(), ground(), getZ()), 0.5);
            if (stateTick > STUCK) {
                state(VUELA);
                sound(SoundEvents.PHANTOM_FLAP, 3.0F, 0.5F);
            }
            return;
        }
        if (!attack.isEmpty()) {
            run(level, fighters, target);
            return;
        }
        if (target == null) {
            fly(new Vec3(getX(), ground() + 4.0, getZ()), 0.1);
            return;
        }
        // da vueltas alrededor de el, a poca altura para que se la alcance
        turn(target.position(), 9.0F);
        Vec3 away = position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        away = (away.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : away.normalize()).yRot(side * 0.35F).scale(angry ? 4.5 : 5.5);
        if (random.nextInt(120) == 0) {
            side = -side;
        }
        Vec3 to = keep(target.position().add(away), 0.95);
        fly(new Vec3(to.x, ground() + 2.0 + 1.5 * Math.sin(tickCount * 0.05), to.z), angry ? 0.62 : 0.48);
        if (--cooldown > 0) {
            return;
        }
        done++;
        double far = flat(target.position());
        if (done % 6 == 0) {
            begin("grito");
        } else if (done % 3 == 1) {
            begin("picada");
        } else {
            begin(far < 9.0 && random.nextInt(3) > 0 ? "antorchazo" : "plumas");
        }
    }

    private void fly(Vec3 to, double most) {
        Vec3 step = to.subtract(position());
        double length = step.length();
        setPos(position().add(length > most ? step.scale(most / length) : step));
    }

    private void run(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        int rest = angry ? 12 : 26;
        switch (attack) {
            case "picada" -> dive(level, fighters, target, rest);
            case "antorchazo" -> {
                if (attackTick < 12 && target != null) {
                    turn(target.position(), 9.0F);
                    fly(new Vec3(getX(), ground(), getZ()).add(way(facing).scale(flat(target.position()) > 4.5 ? 0.75 : 0.0)), 0.85); // se le tira encima
                } else if (attackTick == 16) {
                    sound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.6F);
                    for (int i = -8; i <= 8; i++) {
                        Vec3 at = position().add(way(facing + i * 11.0).scale(6.5));
                        level.sendParticles(ParticleTypes.FLAME, at.x, ground() + 1.5, at.z, 10, 0.5, 0.8, 0.5, 0.04);
                    }
                    for (ServerPlayer player : fighters) {
                        if (flat(player.position()) < TORCH && off(player.position()) < 95.0 && player.getY() < ground() + 9.0) {
                            player.setSecondsOnFire(7);
                        }
                    }
                    sweep(fighters, position(), TORCH, 95.0, 1.0, 1.4);
                } else if (attackTick > 28) {
                    end(rest);
                }
            }
            case "plumas" -> {
                if (target != null) {
                    turn(target.position(), 5.0F);
                }
                if (attackTick >= 23 && attackTick <= 35 && (attackTick - 23) % 6 == 0 && target != null) {
                    sound(SoundEvents.TRIDENT_THROW, 3.0F, 0.7F);
                    Vec3 from = position().add(0.0, 6.0, 0.0), aim = ahead(target, 10.0).add(0.0, 0.9, 0.0).subtract(from).normalize();
                    int half = angry ? 6 : 4;
                    for (int i = -half; i <= half; i++) { // entre pluma y pluma se pasa
                        quills.add(new Quill(from, aim.yRot((float) Math.toRadians(i * 9.0 + (attackTick == 29 ? 4.5 : 0.0))).scale(0.95)));
                    }
                } else if (attackTick > 42) {
                    end(rest);
                }
            }
            default -> { // grito: marca a la presa
                if (attackTick == 18) {
                    sound(SoundEvents.ENDERMAN_SCREAM, 4.0F, 0.5F);
                    sound(SoundEvents.WARDEN_ROAR, 3.0F, 1.5F);
                    prey = fighters.isEmpty() ? null : fighters.get(random.nextInt(fighters.size()));
                    marked = MARK;
                    for (ServerPlayer player : fighters) {
                        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
                    }
                    if (prey != null) {
                        prey.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK, 0, false, false));
                        prey.sendSystemMessage(Component.translatable("tcorigenes.hell.alecto.prey"));
                    }
                } else if (attackTick > 46) {
                    end(8);
                }
            }
        }
    }

    /** Sube, marca donde va a caer y baja como un halcon. */
    private void dive(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target, int rest) {
        if (attackTick < 11) {
            if (target != null) {
                turn(target.position(), 12.0F);
                Vec3 spot = keep(ahead(target, 12.0), 0.95);
                diveTo = new Vec3(spot.x, ground(), spot.z);
            }
            fly(new Vec3(getX(), ground() + 13.0, getZ()), 1.0);
            diveFrom = position();
        } else if (attackTick <= 24) {
            double t = Mth.clamp((attackTick - 11) / 13.0, 0.0, 1.0);
            setPos(diveFrom.lerp(diveTo, t * t));
            if (attackTick % 3 == 0) {
                circle(level, diveTo.x, ground(), diveTo.z, 4.2);
            }
            if (attackTick == 24) {
                sound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.8F);
                level.sendParticles(ParticleTypes.EXPLOSION, getX(), ground() + 0.5, getZ(), 8, 2.5, 0.3, 2.5, 0.0);
                if (!sweep(fighters, position(), 4.5, 180.0, 1.4, 1.4)) { // se clavo en el piso
                    end(20);
                    state(CLAVADA);
                }
            }
        } else if (attackTick > 32) {
            end(rest);
        }
    }

    private void tickQuills(ServerLevel level, List<ServerPlayer> fighters) {
        for (Iterator<Quill> it = quills.iterator(); it.hasNext(); ) {
            Quill quill = it.next();
            quill.pos = quill.pos.add(quill.speed);
            level.sendParticles(ParticleTypes.SQUID_INK, quill.pos.x, quill.pos.y, quill.pos.z, 1, 0.05, 0.05, 0.05, 0.0);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, quill.pos.x, quill.pos.y, quill.pos.z, 2, 0.1, 0.1, 0.1, 0.0);
            boolean over = --quill.life <= 0 || quill.pos.y < ground() || !level.getBlockState(BlockPos.containing(quill.pos)).getCollisionShape(level, BlockPos.containing(quill.pos)).isEmpty();
            for (ServerPlayer player : fighters) {
                if (!over && player.getBoundingBox().inflate(0.5).contains(quill.pos)) {
                    strike(player, 0.4, quill.speed.normalize(), 0.4);
                    over = true;
                }
            }
            if (over) {
                it.remove();
            }
        }
    }
}
