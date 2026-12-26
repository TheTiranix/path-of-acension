// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Cerbero, el segundo guardian. Rapido desde el principio: ronda al jugador, lo esquiva y encadena golpes. Pelea encadenado al esternon de Deiros hasta la
 * mitad de su vida; ahi se le abre el ojo del pecho, el poder le corta la cadena y no para mas: corre por toda la arena, encadena tres golpes seguidos y mira
 * con el ojo. Despues de lo mas fuerte queda jadeando: es el momento de pegarle.
 */
public class CerberoEntity extends Guardian {
    public static final int PELEA = 1, JADEA = 2, DESPIERTA = 3;
    private static final EntityDataAccessor<Boolean> AWAKENED = SynchedEntityData.defineId(CerberoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int PANT = 60, BURN = 90;
    /** Hasta donde llega la cadena, contado como parte de la arena. */
    private static final double CHAINED = 0.8, LOOSE = 0.88;
    /** Cuanto mas rapido que sus animaciones pelea en cada fase. */
    private static final double TEMPO = 1.1, WILD = 1.45;
    private static final DustParticleOptions GLARE = new DustParticleOptions(new Vector3f(1.0F, 0.16F, 0.08F), 2.6F);

    private static final class Fire {
        private final Vec3 pos;
        private int age;

        private Fire(Vec3 pos) {
            this.pos = pos;
        }
    }

    private final List<Fire> fires = new ArrayList<>();
    private Vec3 leapFrom = Vec3.ZERO, leapTo = Vec3.ZERO, rush = Vec3.ZERO;
    /** Desde el centro del cuerpo: el hocico queda a unos 9, asi que la mordida llega a un bloque y medio de los dientes. */
    private static final double BITE = 10.5, CLAW = 9.5;
    /** Mas lejos que esto primero se acerca. */
    private static final double NEAR = 11.0;
    /** El reloj del golpe, en ticks de su animacion, y como estaba en el tick anterior. Arranca antes de cero: lo que tarda en pasar de una pose a otra. */
    private double clock, before;
    private String last = "";
    /** Golpes que le quedan de la seguidilla. */
    private int chain, done, dodge, side = 1;
    private boolean hop;
    /** A quienes ya se llevo por delante en esta embestida. */
    private final Set<UUID> lastHit = new HashSet<>();

    public CerberoEntity(EntityType<? extends CerberoEntity> type, Level level) {
        super(type, level, HellEvents.CERBERO, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(180_000.0, 110.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AWAKENED, false);
    }

    /** Se le abrio el ojo del pecho. */
    public boolean isAwakened() {
        return entityData.get(AWAKENED);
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
        return List.of("mordida", "triple", "zarpazo", "zarpazos", "salto", "embestida", "giro", "esquiva_der", "esquiva_izq", "fuego", "rugido", "frenesi", "mirada", "poder");
    }

    @Override
    protected String pose() {
        String wild = isAwakened() ? "_loco" : "";
        return state() == DORMIDO ? "dormir" : state() == JADEA ? "jadear" : pace() > 0.3 ? "correr" + wild : pace() > 0.03 ? "caminar" : "quieto" + wild;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        RawAnimation open = RawAnimation.begin().thenLoop("animation.cerbero.ojo_abierto");
        RawAnimation shut = RawAnimation.begin().thenLoop("animation.cerbero.ojo_cerrado");
        controllers.add(new AnimationController<>(this, "ojo", 9, state -> state.setAndContinue(isAwakened() ? open : shut)));
    }

    /** Las animaciones van al mismo paso que el reloj de los golpes. */
    @Override
    protected double tempo() {
        return state() == DESPIERTA ? 1.0 : isAwakened() ? WILD : TEMPO;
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
    public boolean hurt(DamageSource source, float amount) {
        if (state() == DESPIERTA && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hit = super.hurt(source, amount);
        // le pegan mientras ronda: a veces ya no esta ahi para el golpe siguiente
        hop |= hit && dodge <= 0 && attack.isEmpty() && state() == PELEA && random.nextFloat() < (isAwakened() ? 0.45F : 0.22F);
        return hit;
    }

    @Override
    protected void begin(String move) {
        super.begin(move);
        last = move;
        clock = before = -4.0;
    }

    /** El reloj paso por ese momento en este tick. */
    private boolean at(double moment) {
        return before < moment && clock >= moment;
    }

    private boolean during(double from, double to) {
        return clock >= from && before < to;
    }

    private double reach() {
        return isAwakened() ? LOOSE : CHAINED;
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
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, mouth.x, mouth.y + 3.5, mouth.z, 4, 1.5, 0.5, 1.5, 0.01);
            }
            if (stateTick > (isAwakened() ? PANT - 15 : PANT)) {
                state(PELEA);
            }
            return;
        }
        dodge--;
        if (!attack.isEmpty()) {
            before = clock;
            clock += tempo();
            run(level, fighters, target);
            return;
        }
        if (!isAwakened() && getHealth() < getMaxHealth() / 2) {
            fires.clear();
            state(DESPIERTA);
            begin("poder");
            sound(SoundEvents.WARDEN_HEARTBEAT, 4.0F, 0.6F);
            return;
        }
        if (target == null) {
            return;
        }
        if (hop) {
            hop = false;
            dodge = isAwakened() ? 35 : 70;
            begin(random.nextBoolean() ? "esquiva_der" : "esquiva_izq");
            return;
        }
        prowl(target);
        if (--cooldown <= 0) {
            choose(target);
        }
    }

    /** Entre golpe y golpe no se queda quieto: se acerca corriendo o le da vueltas alrededor. */
    private void prowl(ServerPlayer target) {
        boolean wild = isAwakened();
        double far = flat(target.position());
        turn(target.position(), wild ? 13.0F : 8.5F);
        if (random.nextInt(wild ? 24 : 45) == 0) {
            side = -side;
        }
        Vec3 ahead = way(facing);
        Vec3 aside = new Vec3(-ahead.z, 0.0, ahead.x).scale(side);
        double speed = wild ? 0.70 : 0.40;
        Vec3 step = far > NEAR ? ahead.scale(speed).add(aside.scale(speed * 0.2)) : aside.scale(speed * 0.75).add(ahead.scale(far > 9.0 ? speed * 0.35 : far < 7.5 ? -speed * 0.6 : 0.0));
        Vec3 next = keep(position().add(step), reach());
        setPos(next.x, ground(), next.z);
    }

    /** El golpe que sigue: nunca el mismo dos veces, y lo mas fuerte cada tantos. */
    private void choose(ServerPlayer target) {
        boolean wild = isAwakened();
        double far = flat(target.position());
        if (far > NEAR && far < 26.0 && random.nextInt(3) > 0) {
            cooldown = 6; // los dientes no llegan: se le viene encima corriendo
            return;
        }
        if (chain > 0) {
            chain--;
        } else {
            done++;
            chain = wild ? 2 : random.nextInt(2);
            if (done % (wild ? 4 : 5) == 0) {
                chain = 0;
                begin(wild ? (done % 8 == 0 ? "fuego" : "mirada") : "fuego");
                return;
            }
        }
        List<String> options = new ArrayList<>();
        if (off(target.position()) > 100.0) {
            options.add("giro");
        } else if (far > NEAR) {
            options.addAll(List.of("salto", "embestida"));
        } else {
            options.addAll(List.of("mordida", "triple", "zarpazo", "zarpazos", "giro"));
            if (wild) {
                options.addAll(List.of("frenesi", "frenesi"));
            }
        }
        if (options.size() > 1) {
            options.removeIf(last::equals);
        }
        begin(options.get(random.nextInt(options.size())));
    }

    private void rest() {
        end(0);
        cooldown = chain > 0 ? 3 : isAwakened() ? 10 + random.nextInt(8) : 18 + random.nextInt(14);
    }

    /** Se tira hacia adelante con el golpe, sin pasarse del jugador. */
    private void lunge(ServerPlayer target, double from, double to, double far) {
        if (target != null && during(from, to)) {
            double most = Math.min(far / Math.max(1.0, (to - from) / tempo()), Math.max(0.0, flat(target.position()) - 7.0));
            Vec3 next = keep(position().add(way(facing).scale(most)), reach());
            setPos(next.x, ground(), next.z);
        }
    }

    /** Gira hacia el jugador mientras el reloj esta entre esos momentos. */
    private void track(ServerPlayer target, double from, double to, float most) {
        if (target != null && during(from, to)) {
            turn(target.position(), isAwakened() ? most * 1.4F : most);
        }
    }

    private void bite(List<ServerPlayer> fighters, double when, double force) {
        if (at(when)) {
            sound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.55F + 0.15F * random.nextFloat());
            sweep(fighters, position(), BITE, 40.0, force, 0.7);
        }
    }

    private void claw(List<ServerPlayer> fighters, double when, double force) {
        if (at(when)) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
            sweep(fighters, position(), CLAW, 75.0, force, 1.3);
        }
    }

    private void run(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        switch (attack) {
            case "mordida" -> {
                track(target, -9.0, 7.0, 9.0F);
                lunge(target, 5.0, 11.0, 6.0);
                bite(fighters, 10.0, 1.05);
                if (clock > 19.0) {
                    rest();
                }
            }
            case "triple" -> {
                track(target, -9.0, 22.0, 8.0F);
                lunge(target, 4.0, 9.0, 4.0);
                bite(fighters, 8.5, 0.6);
                lunge(target, 12.0, 17.0, 4.0);
                bite(fighters, 16.5, 0.6);
                lunge(target, 20.0, 25.0, 7.0);
                bite(fighters, 24.8, 0.95);
                if (clock > 35.0) {
                    rest();
                }
            }
            case "zarpazo" -> {
                track(target, -9.0, 7.0, 9.0F);
                lunge(target, 5.0, 10.0, 4.0);
                claw(fighters, 10.0, 0.85);
                if (clock > 18.0) {
                    rest();
                }
            }
            case "zarpazos" -> {
                track(target, -9.0, 24.0, 7.0F);
                lunge(target, 5.0, 9.0, 3.0);
                claw(fighters, 8.8, 0.6);
                lunge(target, 13.0, 17.5, 3.0);
                claw(fighters, 17.2, 0.6);
                lunge(target, 22.0, 27.5, 5.0);
                if (at(27.6)) { // las dos manos contra el piso
                    sweep(fighters, position(), CLAW, 70.0, 0.9, 1.0);
                    wave(position().add(way(facing).scale(6.0)));
                }
                if (clock > 34.0) {
                    rest();
                }
            }
            case "frenesi" -> {
                track(target, -9.0, 38.0, 7.0F);
                lunge(target, 3.0, 7.5, 4.0);
                bite(fighters, 7.2, 0.45);
                claw(fighters, 14.4, 0.5);
                lunge(target, 16.0, 21.0, 4.0);
                bite(fighters, 20.4, 0.45);
                claw(fighters, 27.2, 0.5);
                lunge(target, 29.0, 34.5, 5.0);
                bite(fighters, 34.0, 0.6);
                lunge(target, 37.0, 43.0, 8.0);
                bite(fighters, 42.4, 1.0);
                if (clock > 53.0) {
                    chain = 0;
                    rest();
                    state(JADEA);
                }
            }
            case "salto" -> leap(level, fighters, target);
            case "embestida" -> charge(level, fighters, target);
            case "giro" -> {
                if (during(8.0, 18.0)) { // la vuelta entera, con la cola estirada
                    facing = Mth.wrapDegrees(facing + (float) (36.0 * tempo()));
                    setYRot(facing);
                    if (tickCount % 3 == 0) {
                        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
                    }
                }
                if (at(10.0) || at(16.0)) {
                    sweep(fighters, position(), 11.0, 180.0, 0.6, 2.1);
                }
                if (clock > 25.0) {
                    rest();
                }
            }
            case "esquiva_der", "esquiva_izq" -> {
                if (at(2.2)) {
                    Vec3 ahead = way(facing);
                    leapFrom = position();
                    leapTo = keep(position().add(new Vec3(-ahead.z, 0.0, ahead.x).scale(attack.endsWith("der") ? 13.0 : -13.0)).add(ahead.scale(-2.0)), reach());
                    sound(SoundEvents.PHANTOM_FLAP, 3.0F, 0.5F);
                }
                if (during(2.2, 9.0)) {
                    double t = Mth.clamp((clock - 2.2) / 6.8, 0.0, 1.0);
                    setPos(Mth.lerp(t, leapFrom.x, leapTo.x), ground() + 1.6 * Math.sin(Math.PI * t), Mth.lerp(t, leapFrom.z, leapTo.z));
                }
                track(target, -9.0, 12.0, 10.0F);
                if (clock > 12.0) {
                    setPos(getX(), ground(), getZ());
                    end(0);
                    cooldown = isAwakened() ? 1 : 5; // y contesta
                }
            }
            case "fuego" -> breathe(level, fighters, target);
            case "mirada" -> stare(level, fighters, target);
            case "poder" -> awaken(level, fighters);
            default -> { // rugido: empuja a todos
                if (at(15.0)) {
                    howl(fighters, 1.8);
                }
                if (clock > 46.0) {
                    rest();
                }
            }
        }
    }

    private void howl(List<ServerPlayer> fighters, double force) {
        sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
        for (ServerPlayer player : fighters) {
            Vec3 to = player.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            if (to.length() < 28.0) {
                to = to.normalize().scale(force);
                player.setDeltaMovement(to.x, 0.5, to.z);
                player.hurtMarked = true;
            }
        }
    }

    /** Salta a donde va a estar el jugador. Al caer suelta un anillo de fuego. */
    private void leap(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        if (clock < 8.0) {
            if (target != null) {
                turn(target.position(), 14.0F);
                leapTo = keep(ahead(target, isAwakened() ? 9.0 : 11.0), reach());
            }
            leapFrom = position();
        } else if (during(8.0, 22.0)) {
            double t = Mth.clamp((clock - 8.0) / 14.0, 0.0, 1.0);
            setPos(Mth.lerp(t, leapFrom.x, leapTo.x), ground() + 6.5 * Math.sin(Math.PI * t), Mth.lerp(t, leapFrom.z, leapTo.z));
            if (tickCount % 3 == 0) {
                circle(level, leapTo.x, ground(), leapTo.z, 6.0);
            }
            if (at(22.0)) {
                setPos(leapTo.x, ground(), leapTo.z);
                sweep(fighters, position(), 6.0, 180.0, 1.2, 1.2);
                wave(position());
            }
        } else if (clock > 29.0) {
            rest();
        }
    }

    /** Corre en linea recta por donde estaba el jugador y se lleva por delante lo que encuentre. */
    private void charge(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        track(target, -9.0, 7.0, 14.0F);
        if (at(8.0)) {
            rush = way(facing);
            lastHit.clear();
            sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.8F);
        }
        if (during(8.0, 28.0)) {
            Vec3 next = keep(position().add(rush.scale((isAwakened() ? 1.45 : 1.25) * tempo())), reach());
            setPos(next.x, ground(), next.z);
            for (ServerPlayer player : fighters) {
                if (isPlayerNear(player, position().add(rush.scale(5.0)), 5.0, 7.0) && lastHit.add(player.getUUID())) {
                    strike(player, 1.0, rush.add(new Vec3(-rush.z, 0.0, rush.x).scale(random.nextBoolean() ? 0.6 : -0.6)), 1.9);
                }
            }
            if (tickCount % 2 == 0) {
                sound(SoundEvents.RAVAGER_STEP, 2.5F, 0.7F);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 5, 2.5, 0.2, 2.5, 0.02);
            }
        }
        if (clock > 39.0) {
            rest();
        }
    }

    /** Las tres cabezas barren a la vez. Donde pega el fuego queda ardiendo un rato. */
    private void breathe(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        track(target, -9.0, 14.0, 8.0F);
        if (during(16.0, 42.0)) {
            double swing = 26.0 * Math.sin((clock - 16.0) / 26.0 * Math.PI * 2.0);
            if (tickCount % 4 == 0) {
                sound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.5F);
            }
            for (int head = -1; head <= 1; head++) {
                Vec3 way = way(facing + head * 26.0 + swing), mouth = position().add(way.scale(8.0)).add(0.0, 5.0, 0.0);
                for (double d = 0.0; d < 22.0; d += 1.4) {
                    Vec3 at = mouth.add(way.scale(d)).add(0.0, -5.0 * Math.min(1.0, d / 12.0) + 0.6, 0.0);
                    level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.2 + d * 0.03, 0.2, 0.2 + d * 0.03, 0.02);
                }
                if (tickCount % 4 == 0) {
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
        } else if (clock > 51.0) {
            chain = 0;
            rest();
            state(JADEA);
        }
    }

    /** El rayo del ojo: sigue al jugador, pero gira mas lento de lo que se corre. */
    private void stare(ServerLevel level, List<ServerPlayer> fighters, ServerPlayer target) {
        track(target, -9.0, 12.0, 9.0F);
        if (at(8.0)) {
            sound(SoundEvents.BEACON_ACTIVATE, 4.0F, 0.6F);
            leapTo = target == null ? position().add(way(facing).scale(20.0)) : target.position();
        }
        if (during(16.0, 55.0)) {
            if (target != null) {
                turn(target.position(), 2.6F);
                double away = Mth.clamp(flat(target.position()), 9.0, 42.0);
                leapTo = position().add(way(facing).scale(away)).with(Direction.Axis.Y, Mth.lerp(0.25, leapTo.y, target.getY() + 0.8));
            }
            Vec3 eye = position().add(way(facing).scale(4.1)).add(0.0, 8.7, 0.0);
            Vec3 ray = leapTo.subtract(eye).normalize();
            double length = leapTo.subtract(eye).length() + 12.0;
            for (double d = 0.0; d < length; d += 0.7) {
                Vec3 at = eye.add(ray.scale(d));
                if (at.y < ground() - 0.2) {
                    length = d;
                    break;
                }
                particle(level, GLARE, at.x, at.y, at.z);
            }
            Vec3 end = eye.add(ray.scale(length));
            level.sendParticles(ParticleTypes.LAVA, end.x, ground() + 0.3, end.z, 3, 0.6, 0.1, 0.6, 0.0);
            if (tickCount % 4 == 0) {
                sound(SoundEvents.BEACON_AMBIENT, 3.0F, 1.8F);
                for (ServerPlayer player : fighters) {
                    Vec3 to = player.position().add(0.0, 0.9, 0.0).subtract(eye);
                    double along = Mth.clamp(to.dot(ray), 0.0, length);
                    if (to.subtract(ray.scale(along)).length() < 1.7) {
                        strike(player, 0.4, ray, 0.2);
                        player.setSecondsOnFire(3);
                    }
                }
            }
            if (tickCount % 6 == 0 && edge(end.x, end.z) < 1.0) {
                fires.add(new Fire(new Vec3(end.x, ground(), end.z)));
            }
        }
        if (clock > 67.0) {
            chain = 0;
            rest();
            state(JADEA);
        }
    }

    /** El cambio de fase: el poder se junta en el pecho, el ojo se abre, y al caer revienta la cadena y el piso. */
    private void awaken(ServerLevel level, List<ServerPlayer> fighters) {
        Vec3 eye = position().add(way(facing).scale(3.6)).add(0.0, clock > 36.0 && clock < 66.0 ? 10.3 : 5.0, 0.0);
        if (clock < 38.0) {
            if (tickCount % Math.max(3, 14 - (int) (clock / 3.5)) == 0) {
                sound(SoundEvents.WARDEN_HEARTBEAT, 4.0F, 0.6F + (float) clock * 0.012F);
            }
            gather(level, eye, 13.0 - clock * 0.2);
        }
        if (at(36.0)) {
            entityData.set(AWAKENED, true);
            bar.setColor(BossEvent.BossBarColor.PURPLE);
            sound(SoundEvents.WARDEN_SONIC_BOOM, 4.0F, 0.5F);
            level.sendParticles(ParticleTypes.FLASH, eye.x, eye.y, eye.z, 3, 0.3, 0.3, 0.3, 0.0);
            say("loose");
        }
        if (during(38.0, 64.0)) {
            gather(level, eye, 20.0);
            level.sendParticles(GLARE, eye.x, eye.y, eye.z, 14, 1.2, 1.2, 1.2, 0.0);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, eye.x, eye.y, eye.z, 6, 0.4, 0.4, 0.4, 0.16);
        }
        if (at(67.0)) {
            sound(SoundEvents.CHAIN_BREAK, 4.0F, 0.5F);
            wave(position());
            sweep(fighters, position(), 12.0, 180.0, 0.8, 2.0);
        }
        if (at(73.0)) {
            howl(fighters, 2.4);
            wave(position());
        }
        if (at(88.0)) {
            sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.7F);
        }
        if (clock > 103.0) {
            state(PELEA);
            end(0);
            cooldown = 1;
            done = 0;
            chain = 2;
        }
    }

    /** Chispas que vienen de todos lados hacia el ojo. */
    private void gather(ServerLevel level, Vec3 eye, double from) {
        for (int i = 0; i < 9; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.7, random.nextGaussian()).normalize();
            Vec3 at = eye.add(way.scale(from));
            for (ServerPlayer player : level.players()) {
                level.sendParticles(player, i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, true, at.x, at.y, at.z, 0, -way.x, -way.y, -way.z, from * 0.055);
            }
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
