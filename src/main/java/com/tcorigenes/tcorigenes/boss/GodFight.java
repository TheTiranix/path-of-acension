// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.boss;

import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * La pelea propia de un dios: sus etapas, sus movimientos y sus posturas. Corre solo en el servidor; lo que se ve viaja en GodBossEntity (etapa, postura, rayo).
 * Un movimiento es una funcion que recibe cuantos ticks lleva y devuelve true cuando termino; entre uno y otro el dios se acerca (approach).
 */
abstract class GodFight {
    @FunctionalInterface
    interface Move {
        boolean done(ServerLevel level, LivingEntity target, int t);
    }

    /** A cuanto se para la forma final: el ancho de su cuerpo y un paso mas, para que se le pueda pegar. */
    protected static final double STAND = 16.5;

    protected final GodBossEntity god;
    protected final RandomSource random;
    @Nullable
    private Move move;
    private int time;
    /** Ticks hasta el proximo movimiento. */
    protected int rest = 40;
    private boolean changing;
    /** Ticks entre que el servidor pide un golpe y que se lo ve empezar: la transicion de GeckoLib y el viaje hasta el cliente. */
    protected static final int LAG = 5;
    /** Lo cerca que tiene que pasar un arma para lastimar: su medio ancho y un poco mas; la de un gigante es mas ancha. */
    protected static final double NEAR = 0.45, GIANT_NEAR = 1.8;
    /** A los que ya les pego esta pasada del arma, y a los que ya alcanzo la onda de este movimiento. */
    private final Set<LivingEntity> struck = new HashSet<>(), waved = new HashSet<>();
    /** No le saca los ojos de encima; los movimientos en que no (invocar algo, esquivar) lo apagan con lookAway. */
    private boolean staring = true;
    /** Ticks que le quedan atravesando paredes porque se trabo. */
    private int ghost;

    GodFight(GodBossEntity god) {
        this.god = god;
        this.random = god.getRandom();
    }

    /** Cada dios tiene tres barras de vida, una por etapa: la ultima es su forma verdadera. */
    static final int LAST = 2;

    /** Empieza la etapa siguiente; mientras dura el movimiento que devuelve no se lo puede lastimar. */
    abstract Move change(int next);

    abstract void approach(ServerLevel level, LivingEntity target);

    abstract Move choose(ServerLevel level, LivingEntity target);

    /** La postura de cuando no hace nada: en paz, y en combate (con el arma lista). */
    abstract String idlePose();

    protected final boolean fighting() {
        return god.getTarget() != null;
    }

    /** Cuantos ticks dura su muerte: la de la forma final es una animacion de seis segundos, al ritmo de un gigante. */
    final int dying() {
        return god.last() ? 177 : 20;
    }

    /** Se quedo sin nadie con quien pelear. */
    void quit() {
    }

    /** true si esquiva ese golpe: no le llega. */
    boolean dodges(DamageSource source) {
        return false;
    }

    /** Lo golpearon (ya se le descontó la vida). */
    void hurtBy(@Nullable LivingEntity attacker) {
    }

    final boolean changing() {
        return changing;
    }

    /** Se le vacio una barra. */
    final void advance() {
        if (!changing) {
            changing = true;
            begin(change(god.stage() + 1));
        }
    }

    /** El mismo cuerpo, mas enojado: lo que hace entre la primera barra y la segunda el que no cambia de forma hasta el final. */
    protected final boolean rage(ServerLevel level, LivingEntity target, int t) {
        if (t == 0) {
            god.pose("estallar");
            sound(SoundEvents.WITHER_HURT, 6.0F, 0.5F);
        }
        particles(level, ParticleTypes.END_ROD, point(0.0, 5.0, 0.0), 4 + t / 4, 0.8 + t * 0.04, 0.1);
        if (t == 44) {
            god.stage(god.stage() + 1);
            god.pose(idlePose());
            sound(SoundEvents.TOTEM_USE, 6.0F, 0.5F);
            particles(level, ParticleTypes.EXPLOSION, point(0.0, 5.0, 0.0), 16, 3.0, 0.0);
            for (LivingEntity foe : foes(level, god.position(), 14.0)) {
                push(foe, foe.position().subtract(god.position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.6).add(0.0, 0.4, 0.0));
            }
        }
        return t >= 58;
    }

    protected final void begin(Move next) {
        move = next;
        time = 0;
        staring = true;
        waved.clear();
    }

    /** Este movimiento no lo hace mirando al otro. */
    protected final void lookAway() {
        staring = false;
    }

    final void tick(ServerLevel level, @Nullable LivingEntity target) {
        god.watch(target == null || changing || move != null && !staring && !god.last() ? null : target, move == null);
        if (move != null && (target != null || changing)) {
            if (god.last() && god.tickCount % 3 == 0) {
                return; // un gigante se mueve mas lento: dos de cada tres ticks, igual que sus animaciones (GodBossEntity.PACE)
            }
            if (move.done(level, target, time++)) {
                move = null;
                changing = false;
                god.beam(Vec3.ZERO);
                god.pose(idlePose());
            }
            return;
        }
        move = null;
        god.beam(Vec3.ZERO);
        if (target == null) {
            quit();
            god.pose(idlePose());
            god.noPhysics = god.last();
            boolean floating = clip(level, god.position(), new Vec3(0.0, -1.0, 0.0), 3.0).distanceTo(god.position()) > 2.9;
            step(new Vec3(0.0, floating ? -0.12 : 0.0, 0.0));
            return;
        }
        approach(level, target);
        if (--rest <= 0) {
            Move next = choose(level, target);
            god.pose(idlePose());
            begin(next);
        }
    }

    // ------------------------------------------------------------------ herramientas de las peleas

    protected final float damage(double part) {
        return (float) (god.getAttributeValue(Attributes.ATTACK_DAMAGE) * part);
    }

    /** true si le hizo daño (no lo paro un escudo ni era invulnerable). */
    protected final boolean hit(LivingEntity target, double part) {
        target.invulnerableTime = 0;
        return target.hurt(god.damageSources().mobAttack(god), damage(part));
    }

    /** A los que pelean contra el, no a los animales ni a sus propias criaturas. */
    protected final List<LivingEntity> foes(ServerLevel level, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, god.getBoundingBox().minmax(new AABB(at, at)).inflate(radius),
                e -> e != god && god.isFoe(e) && e.getBoundingBox().getCenter().distanceTo(at) < radius);
    }

    /**
     * Una pasada de las armas entre dos ticks de su animacion: lastima una vez al que alguna toca, o al que le pasa a menos de near bloques. t son los ticks del movimiento,
     * que tiene que haber pedido la animacion en el cero.
     */
    protected final void swing(ServerLevel level, String weapon, String act, int t, int from, int to, double near, double part, Consumer<LivingEntity> touch) {
        int now = t - LAG;
        if (now == from) {
            struck.clear();
        }
        if (now < from || now > to) {
            return;
        }
        float[][] path = Blades.path(weapon, act);
        float[] before = path[Math.min(Math.max(now - 1, 0), path.length - 1)], after = path[Math.min(now, path.length - 1)];
        for (int blade = 0; blade < after.length; blade += Blades.STRIDE) {
            for (int step = 1; step <= 4; step++) { // entre un tick y otro la punta recorre varios bloques
                Vec3 hilt = edge(before, after, blade, step / 4.0), tip = edge(before, after, blade + 3, step / 4.0);
                for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, new AABB(hilt, tip).inflate(near + 1.0), e -> e != god && god.isFoe(e) && !struck.contains(e))) {
                    AABB body = foe.getBoundingBox().inflate(near);
                    if (body.contains(hilt) || body.clip(hilt, tip).isPresent()) {
                        struck.add(foe);
                        if (hit(foe, part)) {
                            touch.accept(foe);
                        }
                    }
                }
            }
        }
    }

    private Vec3 edge(float[] before, float[] after, int at, double part) {
        return point(Mth.lerp(part, before[at], after[at]), Mth.lerp(part, before[at + 1], after[at + 1]), Mth.lerp(part, before[at + 2], after[at + 2]));
    }

    /** true la primera vez que este movimiento alcanza a ese. */
    protected final boolean once(LivingEntity foe) {
        return waved.add(foe);
    }

    /** El borde de una onda que corre a ras del piso: lastima una vez a cada uno cuando le llega, si no la salta. */
    protected final void wave(ServerLevel level, Vec3 center, double radius, double part, Consumer<LivingEntity> touch) {
        for (LivingEntity foe : foes(level, center, radius + 2.0)) {
            double away = foe.position().subtract(center).horizontalDistance();
            if (Math.abs(away - radius) < 1.0 && Math.abs(foe.getY() - center.y) < 1.2 && once(foe) && hit(foe, part)) {
                touch.accept(foe);
            }
        }
    }

    protected static void push(LivingEntity target, Vec3 speed) {
        target.setDeltaMovement(speed);
        target.hurtMarked = true;
        target.fallDistance = 0.0F;
    }

    protected final Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, god.getYRot());
    }

    /** Un punto del cuerpo: a la izquierda, arriba y adelante, en bloques del modelo (el de la forma final se dibuja mas grande). */
    protected final Vec3 point(double left, double up, double ahead) {
        return god.position().add(new Vec3(left, up, ahead).scale(god.size()).yRot((float) -Math.toRadians(god.getYRot())));
    }

    protected final void face(Vec3 at, float most) {
        float yaw = (float) Math.toDegrees(Math.atan2(at.z - god.getZ(), at.x - god.getX())) - 90.0F;
        god.setYRot(Mth.approachDegrees(god.getYRot(), yaw, most));
    }

    /** Donde pararse para pelear: a esa distancia del otro. En la forma final no retrocede: si te le metes abajo, te quedas abajo. */
    protected final Vec3 beside(LivingEntity target, double near) {
        Vec3 flat = god.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        if (flat.lengthSqr() < 0.01) {
            return target.position().add(forward().scale(-near));
        }
        double part = (god.last() ? STAND : near) / flat.length();
        return target.position().add(flat.scale(god.last() ? Math.min(1.0, part) : part));
    }

    /** Hasta to a esa velocidad; devuelve lo que falta. */
    protected final double fly(Vec3 to, double speed) {
        Vec3 from = god.position(), way = to.subtract(from);
        double length = way.length();
        step(length <= speed ? way : way.scale(speed / length));
        if (god.position().distanceTo(from) < Math.min(length, speed) * 0.2) {
            ghost = 20;
        }
        return god.position().distanceTo(to);
    }

    /** A un dios no lo frena una pared: si no ve al otro, o se trabo, la atraviesa. La forma final no entra en ningun lado: atraviesa todo. */
    protected final void passWalls(LivingEntity target) {
        god.noPhysics = god.last() || --ghost > 0 || !god.hasLineOfSight(target);
    }

    private void step(Vec3 by) {
        god.setDeltaMovement(Vec3.ZERO);
        god.move(MoverType.SELF, by);
    }

    /** Ese lugar, pero con los pies en el piso si hay piso cerca. */
    protected final Vec3 floor(ServerLevel level, Vec3 at) {
        double size = god.size();
        Vec3 below = clip(level, at.add(0.0, 2.0 * size, 0.0), new Vec3(0.0, -1.0, 0.0), 14.0 * size);
        return below.y > at.y - 11.5 * size ? new Vec3(at.x, below.y, at.z) : at;
    }

    /** true si desde ahi se le ve el cuerpo: no hay una pared en el medio. */
    protected final boolean exposed(ServerLevel level, Vec3 from, LivingEntity foe) {
        Vec3 way = foe.getBoundingBox().getCenter().subtract(from);
        return clip(level, from, way, way.length()).distanceTo(from) > way.length() - 0.1;
    }

    /**
     * Un tick del rayo de una forma final: sale de from, dobla hacia el que mira mas lento de lo que ese corre, y le pega a los que toca cada cinco ticks. Devuelve para donde
     * quedo apuntando.
     */
    protected final Vec3 sear(ServerLevel level, LivingEntity target, Vec3 from, Vec3 aim, int t, double part, Consumer<LivingEntity> touch) {
        Vec3 to = target.getBoundingBox().getCenter().subtract(from).normalize();
        double angle = Math.acos(Mth.clamp(aim.dot(to), -1.0, 1.0)), most = 0.47 / from.distanceTo(target.position()); // lo que corre alguien, medido desde ahi arriba
        Vec3 way = angle <= most ? to : aim.lerp(to, most / angle).normalize(), end = clip(level, from, way, 120.0);
        god.beam(end.subtract(god.position()));
        level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 12, 2.0, 0.4, 2.0, 0.0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, end.x, end.y, end.z, 12, 2.4, 0.6, 2.4, 0.03);
        if (t % 5 == 0) {
            sound(SoundEvents.BEACON_AMBIENT, 4.0F, 1.8F);
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(4.0), e -> e != god && god.isFoe(e))) {
                AABB body = foe.getBoundingBox().inflate(3.0);
                if (body.contains(end) || body.clip(from, end).isPresent()) {
                    hit(foe, part);
                    touch.accept(foe);
                }
            }
        }
        return way;
    }

    /** Lo primero que toca una linea, a lo sumo a tanta distancia. */
    protected final Vec3 clip(ServerLevel level, Vec3 from, Vec3 way, double most) {
        HitResult wall = level.clip(new ClipContext(from, from.add(way.normalize().scale(most)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, god));
        return wall.getLocation();
    }

    protected final void sound(SoundEvent sound, float volume, float pitch) {
        god.level().playSound(null, god.getX(), god.getY(0.6), god.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** Particulas que se ven de lejos: las de sendParticles comun se cortan a 32 bloques. */
    protected static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
        }
    }

    protected static boolean playing(LivingEntity target) {
        return target.isAlive() && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }
}
