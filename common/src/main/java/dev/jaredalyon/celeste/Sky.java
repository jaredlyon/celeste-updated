package dev.jaredalyon.celeste;

import dev.jaredalyon.celeste.StarWorld.Particle;
import dev.jaredalyon.celeste.StarWorld.Spot;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Spawns shooting and falling stars. The platform calls {@link #tick} once per server tick on the main thread;
 * every 10 ticks each eligible world gets a chance to spawn stars, and active falling stars advance every tick.
 */
public final class Sky {

    private final Log log;
    private volatile Settings settings;
    private final List<FallingStar> fallingStars = new ArrayList<>();
    private long ticks;

    public Sky(Settings settings, Log log) {
        this.settings = settings;
        this.log = log;
    }

    public Settings settings() {
        return settings;
    }

    public void setSettings(Settings settings) {
        this.settings = settings;
    }

    public void tick(Supplier<? extends Iterable<? extends StarWorld>> worlds) {
        fallingStars.removeIf(star -> !star.tick());
        if (ticks++ % 10 == 0) {
            for (StarWorld world : worlds.get()) {
                stargaze(world);
            }
        }
    }

    private void stargaze(StarWorld world) {
        Settings s = settings;
        WorldConfig config = s.forWorld(world.name());
        if (!s.hasOverrides(world.name()) && !world.isOverworld()) {
            // Only overworld-type worlds get stars unless the world has overrides in the config
            return;
        }
        List<Spot> players = world.players();
        if (players.isEmpty()) {
            return;
        }
        long time = world.time();
        if (time < config.beginSpawningStarsTime || time > config.endSpawningStarsTime || world.hasStorm()) {
            return;
        }
        double shootingStarChance;
        double fallingStarChance;
        if (config.newMoonMeteorShower && (world.fullTime() / 24000) % 8 == 4) {
            shootingStarChance = config.shootingStarsPerMinuteMeteorShower / 120d;
            fallingStarChance = config.fallingStarsPerMinuteMeteorShower / 120d;
        } else {
            shootingStarChance = config.shootingStarsPerMinute / 120d;
            fallingStarChance = config.fallingStarsPerMinute / 120d;
        }
        Random random = ThreadLocalRandom.current();
        if (config.shootingStarsEnabled && random.nextDouble() <= shootingStarChance) {
            shootingStar(players.get(random.nextInt(players.size())), true);
        }
        if (config.fallingStarsEnabled && random.nextDouble() <= fallingStarChance) {
            fallingStar(players.get(random.nextInt(players.size())), true);
        }
    }

    /** @param approximate spread the star up to 100 blocks around the spot instead of directly above it */
    public void shootingStar(Spot at, boolean approximate) {
        Random random = ThreadLocalRandom.current();
        WorldConfig config = settings.forWorld(at.world().name());
        double w = 100 * Math.sqrt(random.nextDouble());
        double t = 2d * Math.PI * random.nextDouble();
        double range = Math.max(0, config.shootingStarsMaxHeight - config.shootingStarsMinHeight);
        double y = Math.max(random.nextDouble() * range + config.shootingStarsMinHeight, at.y() + 50);
        double x = at.x() + (approximate ? w * Math.cos(t) : 0);
        double z = at.z() + (approximate ? w * Math.sin(t) : 0);
        double dx = random.nextDouble() * 2 - 1;
        double dy = random.nextDouble() * -0.75d;
        double dz = random.nextDouble() * 2 - 1;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;
        double speed = random.nextDouble() * 2 + 0.75;
        at.world().particle(Particle.FIREWORK, x, y, z, dx, dy, dz, speed);
        if (random.nextDouble() >= 0.5) {
            at.world().particle(Particle.POOF, x, y, z, dx, dy, dz, speed);
        }
        if (settings.debug()) {
            log.info("Shooting star at " + format(x, y, z) + " in world " + at.world().name());
        }
    }

    /** @param approximate land within falling-stars-radius of the spot instead of on it */
    public void fallingStar(Spot at, boolean approximate) {
        WorldConfig config = settings.forWorld(at.world().name());
        double x = at.x();
        double z = at.z();
        if (approximate) {
            Random random = ThreadLocalRandom.current();
            double w = config.fallingStarsRadius * Math.sqrt(random.nextDouble());
            double t = 2d * Math.PI * random.nextDouble();
            x += w * Math.cos(t);
            z += w * Math.sin(t);
        }
        fallingStars.add(new FallingStar(at.world(), x, z, config));
        if (settings.debug()) {
            log.info("Falling star at " + format(x, at.y(), z) + " in world " + at.world().name());
        }
    }

    private static String format(double x, double y, double z) {
        DecimalFormat format = new DecimalFormat("##.00");
        format.setRoundingMode(RoundingMode.HALF_UP);
        return "x: " + format.format(x) + " y: " + format.format(y) + " z: " + format.format(z);
    }

    /** A star falling from y 256 to the surface, one block per tick, then sparking for falling-stars-spark-time. */
    private final class FallingStar {
        private static final double STEP = 1;
        private final StarWorld world;
        private final double x;
        private final double z;
        private final double dropY;
        private final WorldConfig config;
        private double y = 256;
        private boolean soundPlayed;
        private boolean lootDropped;
        private int sparkTimer;

        FallingStar(StarWorld world, double x, double z, WorldConfig config) {
            this.world = world;
            this.x = x;
            this.z = z;
            this.config = config;
            this.dropY = world.surfaceY(x, z);
            this.sparkTimer = config.fallingStarsSparkTime;
        }

        /** @return false once the star has finished sparking */
        boolean tick() {
            Random random = ThreadLocalRandom.current();
            world.particle(Particle.FIREWORK, x, y, z, 0, random.nextDouble(), 0, 0.2);
            world.particle(Particle.FIREWORK, x, y + random.nextDouble() * STEP, z, 0, -1, 0, 1);
            if (y % (STEP * 2) == 0) {
                world.particle(Particle.LAVA, x, y + random.nextDouble(), z, 0, random.nextDouble(), 0, 0.2);
            }
            if (config.fallingStarsSoundEnabled && !soundPlayed && y <= dropY + 75) {
                world.bell(x, dropY, z, (float) config.fallingStarsVolume, 0.5f);
                soundPlayed = true;
            }
            if (y <= dropY) {
                if (!lootDropped) {
                    dropLoot();
                    lootDropped = true;
                }
                if (y % (STEP * 5) == 0) {
                    world.particle(Particle.LAVA, x, dropY, z, 0, random.nextDouble(), 0, 1);
                }
                if (--sparkTimer <= 0) {
                    return false;
                }
            }
            y -= STEP;
            return true;
        }

        private void dropLoot() {
            boolean debug = settings.debug();
            // Both simple loot and the loot table drop if both are configured
            if (config.fallingStarSimpleLoot != null && !config.fallingStarSimpleLoot.isEmpty()) {
                world.dropItem(config.fallingStarSimpleLoot.getRandom(), x, dropY, z);
                if (debug) log.info("Spawned simple falling star loot");
            }
            if (config.fallingStarLootTable != null) {
                world.lootTable(config.fallingStarLootTable, x, dropY, z);
                if (debug) log.info("Spawned falling star loot from loot table '" + config.fallingStarLootTable + "'");
            }
            if (config.fallingStarsExperience > 0) {
                world.experience(config.fallingStarsExperience, x, dropY, z);
                if (debug) log.info("Dropping experience orbs with value " + config.fallingStarsExperience);
            }
        }
    }
}
