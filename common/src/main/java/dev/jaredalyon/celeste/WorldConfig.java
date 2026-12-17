package dev.jaredalyon.celeste;

import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** The star settings that apply to one world. */
public final class WorldConfig {
    public final boolean newMoonMeteorShower;
    public final int beginSpawningStarsTime;
    public final int endSpawningStarsTime;

    public final boolean shootingStarsEnabled;
    public final double shootingStarsPerMinute;
    public final double shootingStarsPerMinuteMeteorShower;
    public final int shootingStarsMinHeight;
    public final int shootingStarsMaxHeight;

    public final boolean fallingStarsEnabled;
    public final double fallingStarsPerMinute;
    public final double fallingStarsPerMinuteMeteorShower;
    public final int fallingStarsRadius;
    public final boolean fallingStarsSoundEnabled;
    public final double fallingStarsVolume;
    public final int fallingStarsSparkTime;
    public final int fallingStarsExperience;
    public final WeightedRandomBag<String> fallingStarSimpleLoot;
    public final String fallingStarLootTable;

    /** @param global null when building the global config itself */
    WorldConfig(Settings.Src s, WorldConfig global, Predicate<String> itemExists, Log log) {
        newMoonMeteorShower = s.bool("new-moon-meteor-shower");
        beginSpawningStarsTime = s.integer("begin-spawning-stars-time");
        endSpawningStarsTime = s.integer("end-spawning-stars-time");

        shootingStarsEnabled = s.bool("shooting-stars-enabled");
        shootingStarsPerMinute = s.dbl("shooting-stars-per-minute");
        shootingStarsPerMinuteMeteorShower = s.dbl("shooting-stars-per-minute-during-meteor-showers");
        shootingStarsMinHeight = s.integer("shooting-stars-min-height");
        shootingStarsMaxHeight = s.integer("shooting-stars-max-height");

        fallingStarsEnabled = s.bool("falling-stars-enabled");
        fallingStarsPerMinute = s.dbl("falling-stars-per-minute");
        fallingStarsPerMinuteMeteorShower = s.dbl("falling-stars-per-minute-during-meteor-showers");
        fallingStarsRadius = s.integer("falling-stars-radius");
        fallingStarsSoundEnabled = s.bool("falling-stars-sound-enabled");
        fallingStarsVolume = s.dbl("falling-stars-volume");
        fallingStarsSparkTime = s.integer("falling-stars-spark-time");
        fallingStarsExperience = s.integer("falling-stars-experience");

        if (global == null || s.isSet("falling-stars-loot") || s.isSet("falling-stars-loot-table")) {
            // A world that overrides either kind of loot inherits neither: overriding only the loot table leaves the
            // simple loot empty, and vice versa.
            fallingStarLootTable = s.isSet("falling-stars-loot-table") ? s.str("falling-stars-loot-table") : null;
            fallingStarSimpleLoot = s.raw("falling-stars-loot") instanceof Map<?, ?> loot ? simpleLoot(loot, itemExists, log) : null;
        } else {
            fallingStarLootTable = global.fallingStarLootTable;
            fallingStarSimpleLoot = global.fallingStarSimpleLoot;
        }
    }

    private static WeightedRandomBag<String> simpleLoot(Map<?, ?> loot, Predicate<String> itemExists, Log log) {
        WeightedRandomBag<String> drops = new WeightedRandomBag<>();
        for (Map.Entry<?, ?> e : loot.entrySet()) {
            String item = String.valueOf(e.getKey()).toUpperCase(Locale.ROOT);
            if (!itemExists.test(item)) {
                log.severe("Error: Item with name " + item + " does not exist, skipping");
                continue;
            }
            drops.addEntry(item, e.getValue() instanceof Number n ? n.doubleValue() : 0);
        }
        return drops;
    }
}
