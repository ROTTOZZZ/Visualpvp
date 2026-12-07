package com.visualpvp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Erkennt Treffer und Tode rein auf dem Client (funktioniert deshalb auch auf fremden Servern)
 * und spielt Partikel-Effekte ab. Alle Animationen sind eigene Entwuerfe.
 */
public final class CombatEffects {
    private CombatEffects() {}

    private static final Random RNG = new Random();
    private static final Map<Integer, Integer> LAST_HIT = new HashMap<>();
    private static final Set<Integer> DEAD = new HashSet<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static int ticker = 0;

    private static final double FLASH_RANGE = 24.0;
    private static final long FLASH_MS = 1300;
    private static volatile long flashStartNanos = -1;

    /** 0..1, wie stark der Bildschirm-Flash gerade ist (zeitbasiert, unabhaengig von der Tick-API). */
    public static float flashStrength() {
        long start = flashStartNanos;
        if (start < 0) {
            return 0f;
        }
        double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;
        if (elapsedMs >= FLASH_MS) {
            return 0f;
        }
        return (float) (1.0 - elapsedMs / FLASH_MS);
    }

    public static void tick(ClientWorld world) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ticker++;
        Set<Integer> present = new HashSet<>();

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity) {
                continue;
            }
            if (Config.onlyPlayers && !(entity instanceof PlayerEntity)) {
                continue;
            }
            if (!Config.effectsOnSelf && entity == mc.player) {
                continue;
            }

            int id = entity.getId();
            present.add(id);

            if (living.isDead()) {
                if (DEAD.add(id) && Config.deathAnimation) {
                    startDeath(world, living);
                }
            } else {
                DEAD.remove(id);
                // hurtTime wird beim Treffer auf maxHurtTime gesetzt und zaehlt dann runter.
                if (Config.hitEffect && living.hurtTime > 0 && living.hurtTime >= living.maxHurtTime - 1) {
                    Integer last = LAST_HIT.get(id);
                    if (last == null || ticker - last > 6) {
                        LAST_HIT.put(id, ticker);
                        hitBurst(world, living);
                    }
                }
            }
        }

        if (ticker % 100 == 0) {
            DEAD.retainAll(present);
            LAST_HIT.keySet().retainAll(present);
        }

        tickWaves(world);
    }

    public static void clear() {
        LAST_HIT.clear();
        DEAD.clear();
        WAVES.clear();
        flashStartNanos = -1;
    }

    private static void hitBurst(ClientWorld world, LivingEntity e) {
        double x = e.getX();
        double y = e.getBodyY(0.6);
        double z = e.getZ();
        for (int i = 0; i < 10; i++) {
            world.addParticleClient(ParticleTypes.CRIT, x, y, z,
                    (RNG.nextDouble() - 0.5) * 0.6, RNG.nextDouble() * 0.4, (RNG.nextDouble() - 0.5) * 0.6);
        }
        for (int i = 0; i < 4; i++) {
            world.addParticleClient(ParticleTypes.ENCHANTED_HIT, x, y, z,
                    (RNG.nextDouble() - 0.5) * 0.5, RNG.nextDouble() * 0.3, (RNG.nextDouble() - 0.5) * 0.5);
        }
    }

    // ------------------------------------------------------------------ Todes-Animationen

    private static void sound(ClientWorld world, double x, double y, double z, SoundEvent ev, float vol, float pitch) {
        world.playSoundClient(x, y, z, ev, SoundCategory.PLAYERS, vol, pitch, false);
    }

    private static int duration(DeathStyle s) {
        return switch (s) {
            case ASCENSION -> 50;
            case BEAM -> 48;
            case GHOST -> 50;
            case SHOCKWAVE -> 14;
            case LIGHTNING -> 12;
            case SOUL_RISE -> 40;
            case IMPLODE -> 18;
            case SUPERNOVA -> 16;
        };
    }

    private static void startDeath(ClientWorld world, LivingEntity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        DeathStyle style = Config.deathStyle;
        double x = e.getX();
        double y = e.getY() + 0.15;
        double z = e.getZ();
        WAVES.add(new Wave(x, y, z, style, e.getBodyYaw()));

        switch (style) {
            case ASCENSION, BEAM -> sound(world, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.9f, 0.9f);
            case GHOST -> sound(world, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.7f, 0.6f);
            case SHOCKWAVE -> {
                world.addParticleClient(ParticleTypes.EXPLOSION, x, y + 0.8, z, 0, 0, 0);
                sound(world, x, y, z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 1.4f);
            }
            case LIGHTNING -> sound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.8f, 1.2f);
            case SOUL_RISE -> { }
            case IMPLODE -> sound(world, x, y, z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.4f, 0.6f);
            case SUPERNOVA -> {
                world.addParticleClient(ParticleTypes.EXPLOSION, x, y + 1.0, z, 0, 0, 0);
                sound(world, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.8f, 1.0f);
            }
        }

        if (Config.screenFlash && mc.player != null
                && mc.player.squaredDistanceTo(e) < FLASH_RANGE * FLASH_RANGE) {
            flashStartNanos = System.nanoTime();
        }
    }

    private static void tickWaves(ClientWorld world) {
        Iterator<Wave> it = WAVES.iterator();
        while (it.hasNext()) {
            Wave w = it.next();
            switch (w.style) {
                case ASCENSION -> {
                    beam(world, w);
                    ghost(world, w);
                }
                case BEAM -> beam(world, w);
                case GHOST -> ghost(world, w);
                case SHOCKWAVE -> shockwave(world, w);
                case LIGHTNING -> lightning(world, w);
                case SOUL_RISE -> soulRise(world, w);
                case IMPLODE -> implode(world, w);
                case SUPERNOVA -> supernova(world, w);
            }
            w.t++;
            if (w.t > duration(w.style)) {
                it.remove();
            }
        }
    }

    private static double jitter(double amount) {
        return (RNG.nextDouble() - 0.5) * 2 * amount;
    }

    /**
     * Blau-weisser Lichtstrahl, der gerade in den Himmel schiesst, kurz steht
     * und dann zu einer Funkenwolke zerfaellt.
     */
    private static void beam(ClientWorld world, Wave w) {
        if (w.t < 28) {
            for (int i = 0; i < 50; i++) {
                double yy = w.y + RNG.nextDouble() * 36.0;
                world.addParticleClient(ParticleTypes.END_ROD, w.x + jitter(0.12), yy, w.z + jitter(0.12), 0, 0.25, 0);
            }
            for (int i = 0; i < 10; i++) {
                double yy = w.y + RNG.nextDouble() * 20.0;
                world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, w.x + jitter(0.3), yy, w.z + jitter(0.3),
                        jitter(0.05), 0.1, jitter(0.05));
            }
            if (w.t < 4) {
                for (int k = 0; k < 16; k++) {
                    double a = 2 * Math.PI * k / 16;
                    world.addParticleClient(ParticleTypes.END_ROD, w.x + Math.cos(a) * 0.6, w.y + 0.1, w.z + Math.sin(a) * 0.6,
                            Math.cos(a) * 0.08, 0.02, Math.sin(a) * 0.08);
                }
            }
        } else if (w.t < 48) {
            double cy = w.y + 4.0 + (w.t - 28) * 0.1;
            for (int i = 0; i < 6; i++) {
                world.addParticleClient(ParticleTypes.END_ROD, w.x + jitter(1.0), cy + jitter(1.2), w.z + jitter(1.0),
                        jitter(0.02), jitter(0.02), jitter(0.02));
            }
            world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, w.x + jitter(1.0), cy + jitter(1.2), w.z + jitter(1.0),
                    jitter(0.05), jitter(0.05), jitter(0.05));
        }
    }

    // Koerperteile fuer die Geister-Silhouette: {mitteX, mitteY, mitteZ, halbX, halbY, halbZ, gewicht}
    private static final double[][] BODY = {
            { 0.00, 1.75, 0.00, 0.25, 0.25, 0.25, 2.0 },   // Kopf
            { 0.00, 1.125, 0.00, 0.25, 0.375, 0.125, 4.0 }, // Torso
            { -0.60, 1.45, 0.00, 0.35, 0.10, 0.10, 1.5 },   // linker Arm (T-Pose)
            { 0.60, 1.45, 0.00, 0.35, 0.10, 0.10, 1.5 },    // rechter Arm
            { -0.12, 0.375, 0.00, 0.12, 0.375, 0.12, 2.0 }, // linkes Bein
            { 0.12, 0.375, 0.00, 0.12, 0.375, 0.12, 2.0 },  // rechtes Bein
    };

    /**
     * Leuchtende Silhouette aus Partikeln an der Stelle des Toten: erst weiss,
     * dann blau, und sie loest sich langsam auf.
     */
    private static void ghost(ClientWorld world, Wave w) {
        double density = Math.max(0.0, 1.0 - w.t / 45.0);
        int count = (int) (36 * density);
        double rot = Math.toRadians(-w.yaw);
        double cos = Math.cos(rot);
        double sin = Math.sin(rot);

        double total = 0;
        for (double[] part : BODY) {
            total += part[6];
        }

        for (int i = 0; i < count; i++) {
            // Koerperteil nach Gewicht waehlen
            double pick = RNG.nextDouble() * total;
            double[] part = BODY[0];
            for (double[] p : BODY) {
                pick -= p[6];
                if (pick <= 0) {
                    part = p;
                    break;
                }
            }
            // Zufallspunkt in der Box, dann auf eine Seitenflaeche schieben (nur die Huelle leuchtet)
            double[] local = {
                    jitter(part[3]), jitter(part[4]), jitter(part[5])
            };
            int axis = RNG.nextInt(3);
            local[axis] = (RNG.nextBoolean() ? 1 : -1) * part[3 + axis];

            double lx = part[0] + local[0];
            double ly = part[1] + local[1];
            double lz = part[2] + local[2];
            double wx = w.x + lx * cos - lz * sin;
            double wz = w.z + lx * sin + lz * cos;
            double wy = w.y + ly;

            boolean blue = w.t >= 35 || (w.t >= 15 && RNG.nextBoolean());
            if (blue) {
                world.addParticleClient(ParticleTypes.SOUL_FIRE_FLAME, wx, wy, wz, 0, 0.004, 0);
            } else {
                world.addParticleClient(ParticleTypes.END_ROD, wx, wy, wz, 0, 0.004, 0);
            }
        }
    }

    /** Sich ausbreitender Ring, weisser Kern, lila Rand. */
    private static void shockwave(ClientWorld world, Wave w) {
        double radius = 0.5 + w.t * 0.6;
        int points = 24 + w.t * 4;
        for (int k = 0; k < points; k++) {
            double angle = 2 * Math.PI * k / points;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double px = w.x + cos * radius;
            double pz = w.z + sin * radius;
            world.addParticleClient(ParticleTypes.END_ROD, px, w.y + 0.05, pz, cos * 0.03, 0.01, sin * 0.03);
            if (k % 2 == 0) {
                world.addParticleClient(ParticleTypes.WITCH, px, w.y + 0.1, pz, cos * 0.06, 0.03, sin * 0.06);
            }
            if (k % 3 == 0) {
                world.addParticleClient(ParticleTypes.PORTAL, px, w.y + 0.3, pz, cos * 0.1, 0.1, sin * 0.1);
            }
        }
    }

    /** Blitzsaeule von oben, kleiner Ring am Boden. */
    private static void lightning(ClientWorld world, Wave w) {
        if (w.t < 5) {
            for (int i = 0; i < 9; i++) {
                double yy = w.y + w.t * 2.5 + i * 0.3;
                world.addParticleClient(ParticleTypes.ELECTRIC_SPARK,
                        w.x + (RNG.nextDouble() - 0.5) * 0.4, yy, w.z + (RNG.nextDouble() - 0.5) * 0.4,
                        (RNG.nextDouble() - 0.5) * 0.3, (RNG.nextDouble() - 0.5) * 0.3, (RNG.nextDouble() - 0.5) * 0.3);
                world.addParticleClient(ParticleTypes.END_ROD, w.x, yy, w.z, 0, -0.05, 0);
            }
        }
        if (w.t == 0) {
            for (int k = 0; k < 20; k++) {
                double a = 2 * Math.PI * k / 20;
                world.addParticleClient(ParticleTypes.CLOUD, w.x + Math.cos(a), w.y, w.z + Math.sin(a),
                        Math.cos(a) * 0.15, 0.02, Math.sin(a) * 0.15);
            }
        }
    }

    /** Drei Seelen-Spiralen steigen nach oben. */
    private static void soulRise(ClientWorld world, Wave w) {
        double base = w.t * 0.5;
        double r = 0.6 + w.t * 0.02;
        double yy = w.y + w.t * 0.12;
        for (int s = 0; s < 3; s++) {
            double a = base + s * 2 * Math.PI / 3;
            double px = w.x + Math.cos(a) * r;
            double pz = w.z + Math.sin(a) * r;
            world.addParticleClient(ParticleTypes.SOUL, px, yy, pz, 0, 0.05, 0);
            world.addParticleClient(ParticleTypes.SOUL_FIRE_FLAME, px, yy, pz, 0, 0.03, 0);
        }
    }

    /** Partikel werden von aussen eingesaugt, dann Explosion. */
    private static void implode(ClientWorld world, Wave w) {
        if (w.t < 10) {
            double radius = 5.0 - w.t * 0.45;
            for (int k = 0; k < 20; k++) {
                double a = 2 * Math.PI * k / 20 + RNG.nextDouble() * 0.2;
                double cos = Math.cos(a);
                double sin = Math.sin(a);
                world.addParticleClient(ParticleTypes.REVERSE_PORTAL,
                        w.x + cos * radius, w.y + 0.2 + RNG.nextDouble() * 1.8, w.z + sin * radius,
                        -cos * 0.2, 0, -sin * 0.2);
            }
        } else if (w.t == 10) {
            world.addParticleClient(ParticleTypes.EXPLOSION, w.x, w.y + 0.9, w.z, 0, 0, 0);
            for (int i = 0; i < 40; i++) {
                double[] d = randomDir();
                world.addParticleClient(ParticleTypes.CRIT, w.x, w.y + 0.9, w.z, d[0] * 0.8, d[1] * 0.8, d[2] * 0.8);
            }
        }
    }

    /** Kugelfoermiger Ausbruch aus Feuerwerk und Flammen plus Ring. */
    private static void supernova(ClientWorld world, Wave w) {
        if (w.t < 3) {
            for (int i = 0; i < 40; i++) {
                double[] d = randomDir();
                world.addParticleClient(ParticleTypes.FIREWORK, w.x, w.y + 1.0, w.z, d[0] * 0.5, d[1] * 0.5, d[2] * 0.5);
                if (i % 2 == 0) {
                    world.addParticleClient(ParticleTypes.FLAME, w.x, w.y + 1.0, w.z, d[0] * 0.3, d[1] * 0.3, d[2] * 0.3);
                }
            }
        }
        double radius = 0.5 + w.t * 0.55;
        int points = 20 + w.t * 3;
        for (int k = 0; k < points; k++) {
            double a = 2 * Math.PI * k / points;
            world.addParticleClient(ParticleTypes.END_ROD, w.x + Math.cos(a) * radius, w.y + 0.05, w.z + Math.sin(a) * radius,
                    Math.cos(a) * 0.03, 0.01, Math.sin(a) * 0.03);
        }
    }

    private static double[] randomDir() {
        double dx = RNG.nextGaussian();
        double dy = RNG.nextGaussian();
        double dz = RNG.nextGaussian();
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
        return new double[] { dx / len, dy / len, dz / len };
    }

    private static final class Wave {
        final double x, y, z;
        final DeathStyle style;
        final float yaw;
        int t = 0;

        Wave(double x, double y, double z, DeathStyle style, float yaw) {
            this.x = x;
            this.y = y - 0.15;
            this.z = z;
            this.style = style;
            this.yaw = yaw;
        }
    }
}
