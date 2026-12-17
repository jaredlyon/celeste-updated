package dev.jaredalyon.celeste;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * config.yml: the global settings plus per-world overrides. Missing or mistyped global values fall back to the
 * bundled defaults, and world values fall back to the global ones, exactly like Bukkit's configuration API.
 */
public final class Settings {

    private static final String DEFAULTS = "/config.yml";

    /** A config section that falls back to a parent section for missing or mistyped values. */
    record Src(Map<?, ?> map, Src parent) {
        boolean isSet(String key) {
            return map.get(key) != null;
        }

        Object raw(String key) {
            return map.get(key);
        }

        boolean bool(String key) {
            return map.get(key) instanceof Boolean b ? b : parent != null && parent.bool(key);
        }

        int integer(String key) {
            return map.get(key) instanceof Number n ? n.intValue() : parent == null ? 0 : parent.integer(key);
        }

        double dbl(String key) {
            return map.get(key) instanceof Number n ? n.doubleValue() : parent == null ? 0 : parent.dbl(key);
        }

        String str(String key) {
            Object v = map.get(key);
            return v != null ? v.toString() : parent == null ? null : parent.str(key);
        }
    }

    private final Src root;
    public final WorldConfig global;
    private final Map<String, WorldConfig> worlds = new HashMap<>();

    private Settings(Map<?, ?> user, Map<?, ?> defaults, Predicate<String> itemExists, Log log) {
        root = new Src(user, new Src(defaults, null));
        global = new WorldConfig(root, null, itemExists, log);
        if (root.raw("world-overrides") instanceof Map<?, ?> overrides) {
            for (Map.Entry<?, ?> e : overrides.entrySet()) {
                String world = String.valueOf(e.getKey());
                if (!(e.getValue() instanceof Map<?, ?> section)) {
                    log.severe("Your world override config for world '" + world + "' is malformed, please review example configs at https://github.com/jaredlyon/celeste-updated");
                    continue;
                }
                worlds.put(world, new WorldConfig(new Src(section, root), global, itemExists, log));
            }
        }
    }

    /**
     * Writes the bundled defaults to {@code file} if it does not exist, then loads it. A file that cannot be parsed
     * is logged and treated as empty, so the defaults apply.
     */
    public static Settings load(Path file, Predicate<String> itemExists, Log log) throws IOException {
        Map<?, ?> defaults;
        try (InputStream in = Settings.class.getResourceAsStream(DEFAULTS)) {
            defaults = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            try (InputStream in = Settings.class.getResourceAsStream(DEFAULTS)) {
                Files.copy(in, file);
            }
        }
        Map<?, ?> user;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            user = parse(r);
        } catch (RuntimeException e) {
            log.severe("Cannot load " + file + ", using the defaults: " + e.getMessage());
            user = Map.of();
        }
        return new Settings(user, defaults, itemExists, log);
    }

    private static Map<?, ?> parse(Object source) {
        Object doc = source instanceof Reader r ? new Yaml().load(r) : new Yaml().load((String) source);
        if (doc == null) return Map.of();
        if (doc instanceof Map<?, ?> m) return m;
        throw new IllegalArgumentException("top level is not a map");
    }

    public boolean bool(String key) {
        return root.bool(key);
    }

    public String string(String key) {
        return root.str(key);
    }

    public boolean debug() {
        return root.bool("debug");
    }

    /** The config for a world (case-sensitive), or the global config if it has no overrides. */
    public WorldConfig forWorld(String world) {
        return worlds.getOrDefault(world, global);
    }

    public boolean hasOverrides(String world) {
        return worlds.containsKey(world);
    }
}
