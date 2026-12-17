package dev.jaredalyon.celeste;

import java.util.List;

/** One world (Paper) or dimension (Fabric), as seen by the platform-neutral star logic in {@link Sky}. */
public interface StarWorld {

    enum Particle { FIREWORK, POOF, LAVA }

    /** A position in a world, usually where a player stands. */
    record Spot(StarWorld world, double x, double y, double z) {}

    /** The key used for world-overrides: the world name on Paper, the dimension id on Fabric. */
    String name();

    /** Whether this is an overworld-type world; others only get stars when they have overrides. */
    boolean isOverworld();

    /** Time of day, 0-23999. */
    long time();

    /** Absolute day time, used for the moon phase. */
    long fullTime();

    boolean hasStorm();

    List<Spot> players();

    /** The y of the first free block above the highest motion-blocking block at x, z. */
    int surfaceY(double x, double z);

    /** A single directional particle (count 0) seen from long range, like Bukkit's spawnParticle with force. */
    void particle(Particle particle, double x, double y, double z, double dx, double dy, double dz, double speed);

    void bell(double x, double y, double z, float volume, float pitch);

    /** Drops one of the item; the id has already been validated by the platform's item check. */
    void dropItem(String item, double x, double y, double z);

    void lootTable(String table, double x, double y, double z);

    void experience(int amount, double x, double y, double z);
}
