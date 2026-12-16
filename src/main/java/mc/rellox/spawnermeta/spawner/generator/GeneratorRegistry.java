package mc.rellox.spawnermeta.spawner.generator;

import com.tcoded.folialib.wrapper.task.WrappedTask;
import mc.rellox.spawnermeta.SpawnerMeta;
import mc.rellox.spawnermeta.api.spawner.IGenerator;
import mc.rellox.spawnermeta.configuration.Settings;
import mc.rellox.spawnermeta.utility.reflect.Reflect.RF;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class GeneratorRegistry implements Listener {

    private static final Map<World, SpawnerWorld> SPAWNERS = new HashMap<>();

    private static WrappedTask active_task;
    private static WrappedTask offline_task;

    public static void initialize() {
        Bukkit.getPluginManager().registerEvents(new GeneratorRegistry(), SpawnerMeta.instance());
        load();
        retime();
    }

    public static void retime() {
        if(active_task != null) active_task.cancel();
        int[] t = { 0 };
        final int f = Math.max(100, Settings.settings.check_present_interval / Settings.settings.ticking_interval);
        active_task = SpawnerMeta.scheduler().runTimer(() -> {
            for(SpawnerWorld spawner_world : SPAWNERS.values()) {
                spawner_world.tick();
            }
            if(++t[0] > f) {
                t[0] = 0;
                for(SpawnerWorld spawner_world : SPAWNERS.values()) {
                    spawner_world.reduce();
                }
            }
        }, 20, Settings.settings.ticking_interval);
        offline();
    }

    private static void offline() {
        if(offline_task != null && !offline_task.isCancelled()) offline_task.cancel();
        if(Settings.settings.owned_offline_time <= 0) return;

        offline_task = SpawnerMeta.scheduler().runTimer(() -> {
            for(SpawnerWorld spawner_world : SPAWNERS.values()) {
                spawner_world.control();
            }
        }, 20 * 60, 20 * 60);
    }

    private static void control() {
        try {
            SpawnerMeta.scheduler().runLater(() -> {
                for(SpawnerWorld spawner_world : SPAWNERS.values()) {
                    spawner_world.control();
                }
            }, 5);
        } catch(Exception ignored) {}
    }

    public static void load() {
        try {
            for(World world : Bukkit.getWorlds()) {
                SpawnerWorld spawner_world = get(world);
                if(spawner_world != null) {
                    spawner_world.load();
                }
            }
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    public static void reload() {
        try {
            clear();
            load();
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    public static int active(World world) {
        if(world == null) {
            int total = 0;
            for(SpawnerWorld spawner_world : SPAWNERS.values()) {
                total += spawner_world.active();
            }
            return total;
        }
        if(Settings.inactive(world)) return 0;
        return get(world).active();
    }

    private static SpawnerWorld get(World world) {
        if(Settings.inactive(world)) return null;
        return SPAWNERS.computeIfAbsent(world, SpawnerWorld::new);
    }

    public static void put(Block block) {
        if(Settings.inactive(block.getWorld())) return;
        get(block.getWorld()).put(block);
    }

    public static IGenerator get(Block block) {
        if(Settings.inactive(block.getWorld())) return null;
        return get(block.getWorld()).get(block);
    }

    public static IGenerator raw(Block block) {
        if(Settings.inactive(block.getWorld())) return null;
        return get(block.getWorld()).raw(block);
    }

    public static List<IGenerator> list(World world) {
        if(world != null) {
            SpawnerWorld spawner_world = get(world);
            return spawner_world == null ? new ArrayList<>()
                    : new ArrayList<>(spawner_world.spawners.values());
        }
        List<IGenerator> result = new ArrayList<>();
        for(SpawnerWorld spawner_world : SPAWNERS.values()) {
            result.addAll(spawner_world.spawners.values());
        }
        return result;
    }

    public static void update(Block block) {
        World world = block.getWorld();
        if(Settings.inactive(world)) return;

        IGenerator generator = get(world).get(block);
        if(generator != null) {
            generator.update();
            generator.valid();
            generator.rewrite();
        }
        SpawningManager.unlink(block);
    }

    public static void update() {
        for(SpawnerWorld spawner_world : SPAWNERS.values()) {
            spawner_world.update();
        }
    }

    public static void remove(Block block) {
        if(Settings.inactive(block.getWorld())) return;
        IGenerator generator = get(block.getWorld()).raw(block);
        if(generator != null) generator.remove(false);
    }

    public static void delete(Block block) {
        if(Settings.inactive(block.getWorld())) return;
        IGenerator generator = get(block.getWorld()).raw(block);
        if(generator != null) generator.remove(true);
        else block.setType(Material.AIR);
    }

    public static int remove(World world, boolean fully, Predicate<IGenerator> filter) {
        if(world != null) {
            if(Settings.inactive(world)) return 0;
            return get(world).remove(fully, filter);
        }
        int total = 0;
        for(SpawnerWorld spawner_world : SPAWNERS.values()) {
            total += spawner_world.remove(fully, filter);
        }
        return total;
    }

    public static void clear() {
        for(SpawnerWorld spawner_world : SPAWNERS.values()) {
            spawner_world.clear();
        }
        SPAWNERS.clear();
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();

        SpawningManager.removeWorldFromCache(world);

        try {
            if(Settings.inactive(world)) return;

            SpawnerWorld spawner_world = new SpawnerWorld(world);
            SPAWNERS.put(world, spawner_world);
            spawner_world.load();
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onWorldUnload(WorldUnloadEvent event) {
        World world = event.getWorld();

        SpawningManager.removeWorldFromCache(world);

        try {
            if(Settings.inactive(world)) return;

            SPAWNERS.remove(world);
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    private void onChunkLoad(ChunkLoadEvent event) {
        try {
            World world = event.getWorld();
            SpawnerWorld spawner_world = get(world);
            if(spawner_world == null) return;

            spawner_world.load(event.getChunk());
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    private void onChunkUnload(ChunkUnloadEvent event) {
        try {
            final World world = event.getWorld();
            SpawnerWorld spawner_world = get(world);
            if(spawner_world == null) return;

            spawner_world.unload(event.getChunk());
        } catch(Exception e) {
            String m = e.getMessage();
            if(m != null && m.contains("Chunk not there when requested")) return;
            RF.debug(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    private void onJoin(PlayerJoinEvent event) {
        control();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    private void onQuit(PlayerQuitEvent event) {
        control();
    }

}
