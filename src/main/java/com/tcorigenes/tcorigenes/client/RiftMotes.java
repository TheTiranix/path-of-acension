// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.realm.AshenWeather;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Lo que flota en el aire de Heaven, de Hell y de las cuatro dimensiones sin fin, segun el bioma: luces, plumas y petalos arriba; brasas, ceniza, escarcha y esporas abajo. No son las del bioma,
 * que con las particulas en minimo no aparecen nunca: estas van directo al motor y en ese caso solo salen menos. Texturas de tools/gen_rift_particles.py.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class RiftMotes {
    /** rise: bloques por tick, hacia arriba. sway: cuanto se va para los costados. glow: se ve igual en lo oscuro, y titila. */
    private enum Kind {
        STAR("rift_star", 0.085F, 150, 0.006F, 0.010F, true, 0xFFF3C8, 0xFFFFFF, 0xBFDCFF, 0xFFD0F0), GOLD("rift_star", 0.10F, 150, 0.014F, 0.008F, true, 0xFFD36A, 0xFFE9A8, 0xFFB84D),
        VIOLET("rift_star", 0.09F, 150, 0.004F, 0.010F, true, 0xC08CFF, 0xFF9CE0, 0x9FB4FF), FEATHER("rift_feather", 0.17F, 240, -0.022F, 0.030F, false, 0xFFFFFF, 0xF4EEFF, 0xFFF4DC),
        PETAL("rift_petal", 0.10F, 200, -0.026F, 0.034F, false, 0xFFB7D9, 0xFFD9EC, 0xFFE08A), EMBER("rift_ember", 0.12F, 90, 0.034F, 0.022F, true, 0xFF8A2A, 0xFFB040, 0xFF4A1C),
        ASH("rift_petal", 0.09F, 190, -0.020F, 0.026F, false, 0x4A4446, 0x6A6062, 0x2E2A2C), FROST("rift_star", 0.075F, 170, -0.016F, 0.020F, true, 0xBFF4FF, 0xFFFFFF, 0x8CD8F0),
        PLUME("rift_feather", 0.17F, 230, -0.024F, 0.030F, false, 0x2C2630, 0x46404C, 0x1C181F), SPORE("rift_ember", 0.10F, 170, 0.005F, 0.014F, true, 0xD8323C, 0xFF6A5C, 0x9C1C30),
        PLANKTON("rift_star", 0.07F, 220, 0.004F, 0.012F, true, 0x4FE8E0, 0x6FA8FF, 0xA88CFF), SNOW("rift_petal", 0.05F, 260, -0.012F, 0.010F, false, 0x8FA3B8, 0x6C7F96),
        SPARK("rift_ember", 0.07F, 60, 0.020F, 0.034F, true, 0xFFB54A, 0xFF8A3A, 0xFFD98A), SOOT("rift_petal", 0.08F, 200, -0.012F, 0.022F, false, 0x2E2824, 0x4E4439, 0x1B1715),
        SAND("rift_petal", 0.07F, 110, -0.004F, 0.020F, 0.16F, false, 0xF2EBDD, 0xE0D2B4, 0xFFF9EC),
        DUST("rift_petal", 0.045F, 150, -0.002F, 0.024F, 0.07F, false, 0xA58A62, 0x7C6647, 0xC7AA7C),
        RUST("rift_petal", 0.07F, 110, -0.004F, 0.020F, 0.16F, false, 0xC46A3A, 0xE08A52, 0x9C4A28), GLINT("rift_star", 0.09F, 130, 0.008F, 0.008F, true, 0xFFC860, 0x9FF0FF, 0xFFFFFF);

        final ResourceLocation sprite;
        final float size;
        final int life;
        final float rise;
        final float sway;
        /** Bloques por tick que lo lleva el viento en calma; la direccion y la tormenta las pone AshenWind. */
        final float wind;
        final boolean glow;
        final int[] tints;

        Kind(String sprite, float size, int life, float rise, float sway, boolean glow, int... tints) {
            this(sprite, size, life, rise, sway, 0.0F, glow, tints);
        }

        Kind(String sprite, float size, int life, float rise, float sway, float wind, boolean glow, int... tints) {
            this.sprite = ResourceLocation.fromNamespaceAndPath("tcorigenes", sprite);
            this.size = size;
            this.life = life;
            this.rise = rise;
            this.sway = sway;
            this.wind = wind;
            this.glow = glow;
            this.tints = tints;
        }
    }

    /** Cuantas nacen por tick, en promedio. */
    private record Mix(Kind kind, float rate) {
    }

    private static final int REACH = 22;

    private RiftMotes() {
    }

    private static Mix[] mix(String biome) {
        return switch (biome) {
            case "heaven" -> new Mix[] {new Mix(Kind.STAR, 1.5F), new Mix(Kind.FEATHER, 0.22F)};
            case "heaven_gardens" -> new Mix[] {new Mix(Kind.STAR, 0.9F), new Mix(Kind.PETAL, 0.6F), new Mix(Kind.FEATHER, 0.12F)};
            case "heaven_ruins" -> new Mix[] {new Mix(Kind.VIOLET, 1.2F), new Mix(Kind.ASH, 0.5F)};
            case "heaven_throne" -> new Mix[] {new Mix(Kind.GOLD, 1.6F), new Mix(Kind.FEATHER, 0.35F)};
            case "hell" -> new Mix[] {new Mix(Kind.EMBER, 2.6F), new Mix(Kind.ASH, 0.9F)};
            case "hell_fire" -> new Mix[] {new Mix(Kind.EMBER, 3.4F), new Mix(Kind.ASH, 0.7F)};
            case "hell_frost", "hell_souls" -> new Mix[] {new Mix(Kind.FROST, 1.9F)};
            case "hell_feathers" -> new Mix[] {new Mix(Kind.PLUME, 0.5F), new Mix(Kind.ASH, 0.9F), new Mix(Kind.EMBER, 0.4F)};
            case "hell_flesh" -> new Mix[] {new Mix(Kind.SPORE, 1.7F)};
            case "tidal_ossuary", "tidal_city", "tidal_forest", "tidal_columns" -> new Mix[] {new Mix(Kind.PLANKTON, 0.8F), new Mix(Kind.SNOW, 1.6F)};
            case "tidal_reef", "tidal_glow" -> new Mix[] {new Mix(Kind.PLANKTON, 2.4F), new Mix(Kind.SNOW, 0.7F)};
            case "tidal_trench", "tidal_flesh", "tidal_silence" -> new Mix[] {new Mix(Kind.PLANKTON, 0.35F), new Mix(Kind.SNOW, 2.6F)};
            case "synthetic_dustland" -> new Mix[] {new Mix(Kind.DUST, 5.0F), new Mix(Kind.SOOT, 0.4F)};
            case "synthetic_ruins" -> new Mix[] {new Mix(Kind.DUST, 3.0F), new Mix(Kind.SOOT, 0.8F)};
            case "synthetic_wasteland" -> new Mix[] {new Mix(Kind.DUST, 2.4F), new Mix(Kind.SOOT, 1.3F), new Mix(Kind.RUST, 0.6F)};
            case "synthetic_grid" -> new Mix[] {new Mix(Kind.DUST, 1.6F), new Mix(Kind.SOOT, 0.9F), new Mix(Kind.SPARK, 0.10F)};
            case "synthetic_foundry" -> new Mix[] {new Mix(Kind.DUST, 1.6F), new Mix(Kind.SOOT, 1.8F), new Mix(Kind.EMBER, 0.8F)};
            case "synthetic_storm" -> new Mix[] {new Mix(Kind.DUST, 2.4F), new Mix(Kind.SOOT, 1.5F), new Mix(Kind.SPARK, 0.35F)};
            case "ashen_dunes", "ashen_mesas" -> new Mix[] {new Mix(Kind.SAND, 1.9F)};
            case "ashen_salt_flats" -> new Mix[] {new Mix(Kind.SAND, 1.0F), new Mix(Kind.GLINT, 0.3F)};
            case "ashen_red_waste" -> new Mix[] {new Mix(Kind.RUST, 2.2F)};
            case "ashen_crystal_fields" -> new Mix[] {new Mix(Kind.GLINT, 1.6F), new Mix(Kind.SAND, 0.8F)};
            default -> new Mix[0];
        };
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (event.phase != TickEvent.Phase.END || level == null || mc.isPaused() || !(level.effects() instanceof RiftSky || level.effects() instanceof RealmSky)) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        var biome = level.getBiome(BlockPos.containing(eye)).unwrapKey();
        if (biome.isEmpty()) {
            return;
        }
        float amount = switch (mc.options.particles().get()) {
            case ALL -> 1.0F;
            case DECREASED -> 0.7F;
            case MINIMAL -> 0.45F;
        };
        RandomSource random = level.random;
        for (Mix mix : mix(biome.get().location().getPath())) {
            float left = mix.rate * amount * (mix.kind.wind > 0.0F ? (level.dimension() == AshenWeather.ASHEN ? AshenWeather.haze(level) : 1.0F) + 22.0F * AshenWind.felt() : 1.0F);
            for (; left > 0.0F && random.nextFloat() < left; left--) {
                double x = eye.x + (random.nextFloat() - random.nextFloat()) * REACH;
                double y = eye.y + (random.nextFloat() - random.nextFloat()) * REACH * 0.6F - mix.kind.rise * mix.kind.life * 0.4F;
                double z = eye.z + (random.nextFloat() - random.nextFloat()) * REACH;
                if (open(level, x, y, z, mix.kind)) {
                    mc.particleEngine.add(new Mote(level, x, y, z, mix.kind));
                }
            }
        }
    }

    /** Los del mar viven en el agua; el resto, en el aire. */
    private static boolean open(ClientLevel level, double x, double y, double z, Kind kind) {
        var state = level.getBlockState(BlockPos.containing(x, y, z));
        return kind == Kind.PLANKTON || kind == Kind.SNOW ? state.is(Blocks.WATER) : state.isAir();
    }

    private static final class Mote extends TextureSheetParticle {
        private final Kind kind;
        private final float phase;
        private final float pace;
        private final float full;

        Mote(ClientLevel level, double x, double y, double z, Kind kind) {
            super(level, x, y, z);
            this.kind = kind;
            this.phase = random.nextFloat() * Mth.TWO_PI;
            this.pace = 0.7F + 0.6F * random.nextFloat();
            this.lifetime = (int) (kind.life * pace);
            this.quadSize = full = kind.size * (0.6F + 0.8F * random.nextFloat());
            this.hasPhysics = false;
            this.alpha = 0.0F;
            this.roll = this.oRoll = kind.glow ? 0.0F : phase;
            int tint = kind.tints[random.nextInt(kind.tints.length)];
            setColor((tint >> 16 & 255) / 255.0F, (tint >> 8 & 255) / 255.0F, (tint & 255) / 255.0F);
            setSprite(((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(kind.sprite));
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            oRoll = roll;
            if (++age >= lifetime) {
                remove();
                return;
            }
            float t = age * 0.045F * pace + phase;
            Vec3 wind = kind.wind > 0.0F ? AshenWind.carry().scale(kind.wind * pace) : Vec3.ZERO;
            setPos(x + Mth.sin(t) * kind.sway + wind.x, y + kind.rise * pace * (kind.glow ? 1.0F : 0.75F + 0.25F * Mth.sin(t * 2.0F)), z + Mth.cos(t * 0.8F) * kind.sway + wind.z);
            if (age % 5 == 0 && age < lifetime - 12 && !open(level, x, y, z, kind)) {
                age = lifetime - 12; // toco algo: se apaga
            }
            float seen = Math.min(1.0F, Math.min(age / 18.0F, (lifetime - age) / 12.0F));
            if (kind.glow) {
                alpha = seen * (0.55F + 0.45F * Mth.sin(age * 0.21F * pace + phase));
                quadSize = full * (0.8F + 0.2F * alpha);
            } else {
                alpha = seen;
                quadSize = kind.wind > 0.0F ? full * (1.0F + 1.6F * AshenWind.felt()) : full;
                roll += 0.03F * Mth.cos(t);
            }
        }

        @Override
        protected int getLightColor(float partialTick) {
            return kind.glow ? 0xF000F0 : super.getLightColor(partialTick);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
