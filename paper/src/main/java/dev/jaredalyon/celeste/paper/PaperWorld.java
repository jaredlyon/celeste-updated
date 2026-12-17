package dev.jaredalyon.celeste.paper;

import dev.jaredalyon.celeste.StarWorld;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

record PaperWorld(World world) implements StarWorld {

    @Override
    public String name() {
        return world.getName();
    }

    @Override
    public boolean isOverworld() {
        return world.getEnvironment() == World.Environment.NORMAL;
    }

    @Override
    public long time() {
        return world.getTime();
    }

    @Override
    public long fullTime() {
        return world.getFullTime();
    }

    @Override
    public boolean hasStorm() {
        return world.hasStorm();
    }

    @Override
    public List<Spot> players() {
        List<Spot> spots = new ArrayList<>();
        for (Player p : world.getPlayers()) {
            Location l = p.getLocation();
            spots.add(new Spot(this, l.getX(), l.getY(), l.getZ()));
        }
        return spots;
    }

    @Override
    public int surfaceY(double x, double z) {
        return world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1;
    }

    @Override
    public void particle(Particle particle, double x, double y, double z, double dx, double dy, double dz, double speed) {
        org.bukkit.Particle type = switch (particle) {
            case FIREWORK -> org.bukkit.Particle.FIREWORK;
            case POOF -> org.bukkit.Particle.POOF;
            case LAVA -> org.bukkit.Particle.LAVA;
        };
        world.spawnParticle(type, x, y, z, 0, dx, dy, dz, speed, null, true);
    }

    @Override
    public void bell(double x, double y, double z, float volume, float pitch) {
        world.playSound(new Location(world, x, y, z), Sound.BLOCK_BELL_RESONATE, volume, pitch);
    }

    @Override
    public void dropItem(String item, double x, double y, double z) {
        world.dropItem(new Location(world, x, y, z), new ItemStack(Material.valueOf(item), 1));
    }

    @Override
    public void lootTable(String table, double x, double y, double z) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), String.format("execute in %s run loot spawn %s %s %s loot %s",
                world.getKey().asString(), x, y, z, table));
    }

    @Override
    public void experience(int amount, double x, double y, double z) {
        ExperienceOrb orb = (ExperienceOrb) world.spawnEntity(new Location(world, x, y, z), EntityType.EXPERIENCE_ORB);
        orb.setExperience(amount);
    }
}
