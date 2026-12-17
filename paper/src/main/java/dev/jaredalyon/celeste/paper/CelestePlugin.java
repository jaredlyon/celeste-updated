package dev.jaredalyon.celeste.paper;

import dev.jaredalyon.celeste.Log;
import dev.jaredalyon.celeste.Settings;
import dev.jaredalyon.celeste.Sky;
import dev.jaredalyon.celeste.StarWorld;
import dev.jaredalyon.celeste.UpdateChecker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

public final class CelestePlugin extends JavaPlugin implements Listener {

    private final Log log = new Log() {
        @Override
        public void info(String message) {
            getLogger().info(message);
        }

        @Override
        public void severe(String message) {
            getLogger().severe(message);
        }
    };
    private Sky sky;
    private UpdateChecker updates;

    @Override
    public void onEnable() {
        sky = new Sky(loadSettings(), log);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, () -> sky.tick(this::worlds), 0, 1);
        startUpdateCheck();
    }

    @Override
    public void onDisable() {
        if (updates != null) updates.stop();
    }

    private Settings loadSettings() {
        try {
            return Settings.load(getDataFolder().toPath().resolve("config.yml"), CelestePlugin::itemExists, log);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean itemExists(String item) {
        try {
            Material.valueOf(item);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void startUpdateCheck() {
        if (updates != null) updates.stop();
        Settings s = sky.settings();
        updates = s.bool("check-for-updates") ? UpdateChecker.start(version(), "paper", log, s.debug()) : null;
    }

    private String version() {
        return getPluginMeta().getVersion();
    }

    private List<StarWorld> worlds() {
        List<StarWorld> worlds = new ArrayList<>();
        for (World w : getServer().getWorlds()) {
            worlds.add(new PaperWorld(w));
        }
        return worlds;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String notice = updates == null ? null : updates.notice();
        if (notice != null && event.getPlayer().isOp()) {
            event.getPlayer().sendMessage(notice);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        return switch (command.getName()) {
            case "celeste" -> celeste(sender, args);
            case "shootingstar" -> summon(sender, args, false);
            case "fallingstar" -> summon(sender, args, true);
            default -> false;
        };
    }

    private boolean celeste(CommandSender sender, String[] args) {
        if (args.length != 1) return false;
        Settings s = sky.settings();
        if (args[0].equalsIgnoreCase("reload")) {
            if (sender.hasPermission("celeste.reload")) {
                sky.setSettings(loadSettings());
                startUpdateCheck();
                sender.sendMessage("Celeste has been reloaded");
            } else {
                sender.sendMessage("You do not have permission to use this command");
            }
            return true;
        } else if (args[0].equalsIgnoreCase("info")) {
            if (sender.hasPermission("celeste.info")) {
                sender.sendMessage("Celeste v" + version());
                sender.sendMessage("Shooting stars: " + (s.bool("shooting-stars-enabled") ? "Enabled" : "Disabled"));
                sender.sendMessage("Falling stars: " + (s.bool("falling-stars-enabled") ? "Enabled" : "Disabled"));
                sender.sendMessage("Meteor showers: " + (s.bool("new-moon-meteor-shower") ? "Enabled" : "Disabled"));
            } else {
                sender.sendMessage("You do not have permission to use this command");
            }
            return true;
        }
        return false;
    }

    private boolean summon(CommandSender sender, String[] args, boolean falling) {
        Player target;
        if (args.length > 0) {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage("\u00a7cError: Player not found.");
                return true;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            return false;
        }
        Location l = target.getLocation();
        StarWorld.Spot spot = new StarWorld.Spot(new PaperWorld(target.getWorld()), l.getX(), l.getY(), l.getZ());
        if (falling) {
            sky.fallingStar(spot, false);
        } else {
            sky.shootingStar(spot, false);
        }
        String message = sky.settings().string(falling ? "falling-stars-summon-text" : "shooting-stars-summon-text");
        if (message != null) {
            sender.sendMessage(message);
        }
        return true;
    }
}
