package mc.rellox.spawnermeta.api;

import mc.rellox.spawnermeta.api.configuration.IPlayerData;
import mc.rellox.spawnermeta.api.events.EventExecutor;
import mc.rellox.spawnermeta.api.events.IEvent;
import mc.rellox.spawnermeta.api.spawner.IGenerator;
import mc.rellox.spawnermeta.api.spawner.IGeneratorSnapshot;
import mc.rellox.spawnermeta.api.spawner.ISpawner;
import mc.rellox.spawnermeta.configuration.Settings;
import mc.rellox.spawnermeta.configuration.location.LocationRegistry;
import mc.rellox.spawnermeta.events.EventRegistry;
import mc.rellox.spawnermeta.spawner.generator.GeneratorRegistry;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

public final class APIRegistry implements APIInstance {

    private boolean registered;

    private final List<WrappedExecutor<?>> executors;

    private Function<Player, Boolean> silk_touch_provider;

    public APIRegistry() {
        this.executors = new ArrayList<>();
        this.silk_touch_provider = Settings.settings::has_silk;
    }

    public boolean registered() {
        return registered;
    }

    @Override
    public <E extends IEvent> void register(Class<E> clazz, EventExecutor<E> executor) {
        Objects.requireNonNull(clazz, "Event class cannot be null");
        Objects.requireNonNull(executor, "Event executor cannot be null");
        WrappedExecutor<?> wrapper = new WrappedExecutor<>(clazz, executor);
        int j = 0;
        for(int i = 0; i < executors.size(); i++) {
            if(executors.get(i).subclass(clazz)) {
                j = i + 1;
                break;
            }
        }
        executors.add(j, wrapper);
        registered = true;
    }

    @Override
    public void setSilkTouchProvider(Function<Player, Boolean> provider) {
        Objects.requireNonNull(provider, "Silk touch provider cannot be null");
        silk_touch_provider = provider;
    }

    @Override
    public boolean hasSilkTouch(Player player) {
        return silk_touch_provider.apply(player);
    }

    @Override
    public boolean breakSpawner(Block block, boolean drop, boolean particles) {
        Objects.requireNonNull(block, "Block cannot be null");
        return EventRegistry.destroy(block, drop, particles);
    }

    @Override
    public boolean placeSpawner(Block block, Player player, IGeneratorSnapshot snapshot) {
        Objects.requireNonNull(block, "Block cannot be null");
        Objects.requireNonNull(snapshot, "Generator snapshot cannot be null");
        return EventRegistry.place(block, player, snapshot);
    }

    @Override
    public IGeneratorSnapshot getSnapshot(ItemStack item) {
        Objects.requireNonNull(item, "Item cannot be null");
        return IGeneratorSnapshot.of(item);
    }

    @Override
    public IGeneratorSnapshot getSnapshot(Block block) {
        Objects.requireNonNull(block, "Block cannot be null");
        return IGeneratorSnapshot.of(block);
    }

    @Override
    public ISpawner getSpawner(Block block) {
        Objects.requireNonNull(block, "Block cannot be null");
        return ISpawner.of(block);
    }

    @Override
    public IGenerator getGenerator(Block block) {
        Objects.requireNonNull(block, "Block cannot be null");
        return GeneratorRegistry.get(block);
    }

    @Override
    public List<IGenerator> getGenerators() {
        return GeneratorRegistry.list(null);
    }

    @Override
    public List<IGenerator> getGenerators(World world) {
        return GeneratorRegistry.list(world);
    }

    @Override
    public int remove(boolean fully, Predicate<IGenerator> filter) {
        return GeneratorRegistry.remove(null, fully, filter);
    }

    @Override
    public int remove(World world, boolean fully, Predicate<IGenerator> filter) {
        return GeneratorRegistry.remove(world, fully, filter);
    }

    @Override
    public IPlayerData getLocations(UUID id) throws IllegalArgumentException {
        Objects.requireNonNull(id, "ID cannot be null");
        return LocationRegistry.get(id);
    }

    public void execute(IEvent event) {
        executors.forEach(wrapper -> {
            if(!wrapper.castable(event)) return;
            wrapper.execute(event);
        });
    }

    private record WrappedExecutor<E>(Class<E> type, EventExecutor<E> executor) {

        public boolean subclass(Class<?> a) {
            return type.isAssignableFrom(a);
        }

        public boolean castable(Object o) {
            return type.isInstance(o);
        }

        @SuppressWarnings("unchecked")
        public void execute(Object o) {
            executor.execute((E) o);
        }

    }

}
