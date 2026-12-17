package dev.jaredalyon.celeste.fabric;

import dev.jaredalyon.celeste.StarWorld;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

record FabricWorld(ServerLevel level) implements StarWorld {

    /** Config item names are upper case (Bukkit Material style); registry ids are lower case. */
    static Identifier itemId(String item) {
        return Identifier.tryParse(item.toLowerCase(Locale.ROOT));
    }

    static boolean itemExists(String item) {
        Identifier id = itemId(item);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    @Override
    public String name() {
        return level.dimension().identifier().toString();
    }

    @Override
    public boolean isOverworld() {
        return level.dimensionTypeRegistration().is(BuiltinDimensionTypes.OVERWORLD);
    }

    @Override
    public long time() {
        return Math.floorMod(level.getDefaultClockTime(), 24000L);
    }

    @Override
    public long fullTime() {
        return level.getDefaultClockTime();
    }

    @Override
    public boolean hasStorm() {
        return level.isRaining();
    }

    @Override
    public List<Spot> players() {
        List<Spot> spots = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            spots.add(new Spot(this, p.getX(), p.getY(), p.getZ()));
        }
        return spots;
    }

    @Override
    public int surfaceY(double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
    }

    @Override
    public void particle(Particle particle, double x, double y, double z, double dx, double dy, double dz, double speed) {
        SimpleParticleType type = switch (particle) {
            case FIREWORK -> ParticleTypes.FIREWORK;
            case POOF -> ParticleTypes.POOF;
            case LAVA -> ParticleTypes.LAVA;
        };
        // overrideLimiter = true matches Bukkit's force flag: visible from up to 512 blocks
        level.sendParticles(type, true, false, x, y, z, 0, dx, dy, dz, speed);
    }

    @Override
    public void bell(double x, double y, double z, float volume, float pitch) {
        level.playSound(null, x, y, z, SoundEvents.BELL_RESONATE, SoundSource.MASTER, volume, pitch);
    }

    @Override
    public void dropItem(String item, double x, double y, double z) {
        ItemEntity entity = new ItemEntity(level, x, y, z, new ItemStack(BuiltInRegistries.ITEM.getValue(itemId(item))));
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    @Override
    public void lootTable(String table, double x, double y, double z) {
        MinecraftServer server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level),
                String.format(Locale.ROOT, "loot spawn %s %s %s loot %s", x, y, z, table));
    }

    @Override
    public void experience(int amount, double x, double y, double z) {
        level.addFreshEntity(new ExperienceOrb(level, x, y, z, amount));
    }
}
