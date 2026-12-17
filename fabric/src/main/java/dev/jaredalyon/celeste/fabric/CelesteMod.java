package dev.jaredalyon.celeste.fabric;

import com.mojang.brigadier.CommandDispatcher;
import dev.jaredalyon.celeste.Log;
import dev.jaredalyon.celeste.Settings;
import dev.jaredalyon.celeste.Sky;
import dev.jaredalyon.celeste.StarWorld;
import dev.jaredalyon.celeste.UpdateChecker;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CelesteMod implements ModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("Celeste");
    private static final boolean PERMISSIONS_API = FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0");
    private final Log log = new Log() {
        @Override
        public void info(String message) {
            LOGGER.info(message);
        }

        @Override
        public void severe(String message) {
            LOGGER.error(message);
        }
    };
    private Sky sky;
    private UpdateChecker updates;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            sky = new Sky(loadSettings(), log);
            startUpdateCheck();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (updates != null) updates.stop();
            updates = null;
            sky = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (sky != null) sky.tick(() -> worlds(server));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            String notice = updates == null ? null : updates.notice();
            if (notice != null && server.getPlayerList().isOp(handler.player.nameAndId())) {
                handler.player.sendSystemMessage(Component.literal(notice));
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> register(dispatcher));
    }

    private Settings loadSettings() {
        try {
            return Settings.load(FabricLoader.getInstance().getConfigDir().resolve("celeste/config.yml"), FabricWorld::itemExists, log);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void startUpdateCheck() {
        if (updates != null) updates.stop();
        Settings s = sky.settings();
        String[] mc = SharedConstants.getCurrentVersion().name().split("\\.");
        String platform = "fabric-" + mc[0] + (mc.length > 1 ? "." + mc[1] : "");
        updates = s.bool("check-for-updates") ? UpdateChecker.start(version(), platform, log, s.debug()) : null;
    }

    private static String version() {
        return FabricLoader.getInstance().getModContainer("celeste").orElseThrow().getMetadata().getVersion().getFriendlyString();
    }

    private static List<StarWorld> worlds(MinecraftServer server) {
        List<StarWorld> worlds = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            worlds.add(new FabricWorld(level));
        }
        return worlds;
    }

    /** The Paper permission node through fabric-permissions-api when installed, otherwise op level 2. */
    private static boolean allowed(CommandSourceStack source, String node) {
        if (PERMISSIONS_API) {
            return me.lucko.fabric.api.permissions.v0.Permissions.check(source, node, net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS);
        }
        return source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    private static void send(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
    }

    private void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("celeste")
                .executes(c -> usage(c.getSource(), "/celeste <reload|info>"))
                .then(Commands.literal("reload").executes(c -> reload(c.getSource())))
                .then(Commands.literal("info").executes(c -> info(c.getSource()))));
        // Permissions are checked when the command runs: 26.4 rejects custom requires() predicates at startup.
        for (boolean falling : new boolean[]{false, true}) {
            dispatcher.register(Commands.literal(falling ? "fallingstar" : "shootingstar")
                    .executes(c -> summon(c.getSource(), null, falling))
                    .then(Commands.argument("player", Args.word())
                            .executes(c -> summon(c.getSource(), c.getArgument("player", String.class), falling))));
        }
    }

    private static int usage(CommandSourceStack source, String usage) {
        source.sendFailure(Component.literal(usage));
        return 0;
    }

    private int reload(CommandSourceStack source) {
        if (!allowed(source, "celeste.reload")) {
            send(source, "You do not have permission to use this command");
            return 0;
        }
        sky.setSettings(loadSettings());
        startUpdateCheck();
        send(source, "Celeste has been reloaded");
        return 1;
    }

    private int info(CommandSourceStack source) {
        if (!allowed(source, "celeste.info")) {
            send(source, "You do not have permission to use this command");
            return 0;
        }
        Settings s = sky.settings();
        send(source, "Celeste v" + version());
        send(source, "Shooting stars: " + (s.bool("shooting-stars-enabled") ? "Enabled" : "Disabled"));
        send(source, "Falling stars: " + (s.bool("falling-stars-enabled") ? "Enabled" : "Disabled"));
        send(source, "Meteor showers: " + (s.bool("new-moon-meteor-shower") ? "Enabled" : "Disabled"));
        return 1;
    }

    private int summon(CommandSourceStack source, String playerName, boolean falling) {
        if (!allowed(source, falling ? "celeste.fallingstar" : "celeste.shootingstar")) {
            send(source, "You do not have permission to use this command");
            return 0;
        }
        ServerPlayer target;
        if (playerName != null) {
            target = findPlayer(source.getServer(), playerName);
            if (target == null) {
                send(source, "\u00a7cError: Player not found.");
                return 0;
            }
        } else {
            target = source.getPlayer();
            if (target == null) {
                return usage(source, "/" + (falling ? "fallingstar" : "shootingstar") + " [player]");
            }
        }
        StarWorld.Spot spot = new StarWorld.Spot(new FabricWorld(target.level()), target.getX(), target.getY(), target.getZ());
        if (falling) {
            sky.fallingStar(spot, false);
        } else {
            sky.shootingStar(spot, false);
        }
        String message = sky.settings().string(falling ? "falling-stars-summon-text" : "shooting-stars-summon-text");
        if (message != null) {
            send(source, message);
        }
        return 1;
    }

    /** Bukkit.getPlayer semantics: an exact (case-insensitive) name, else the closest name starting with it. */
    private static ServerPlayer findPlayer(MinecraftServer server, String name) {
        ServerPlayer exact = server.getPlayerList().getPlayerByName(name);
        if (exact != null) return exact;
        String prefix = name.toLowerCase(Locale.ROOT);
        ServerPlayer best = null;
        int bestDelta = Integer.MAX_VALUE;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String n = p.getScoreboardName();
            if (n.toLowerCase(Locale.ROOT).startsWith(prefix) && n.length() - prefix.length() < bestDelta) {
                best = p;
                bestDelta = n.length() - prefix.length();
            }
        }
        return best;
    }
}
