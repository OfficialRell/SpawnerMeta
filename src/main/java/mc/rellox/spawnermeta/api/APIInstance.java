package mc.rellox.spawnermeta.api;

import mc.rellox.spawnermeta.SpawnerMeta;
import mc.rellox.spawnermeta.api.configuration.IData;
import mc.rellox.spawnermeta.api.configuration.IPlayerData;
import mc.rellox.spawnermeta.api.events.EventExecutor;
import mc.rellox.spawnermeta.api.events.IEvent;
import mc.rellox.spawnermeta.api.spawner.IGenerator;
import mc.rellox.spawnermeta.api.spawner.IGeneratorSnapshot;
import mc.rellox.spawnermeta.api.spawner.ISpawner;
import mc.rellox.spawnermeta.api.spawner.IVirtual;
import mc.rellox.spawnermeta.configuration.location.LocationRegistry;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

public interface APIInstance {

    /**
     * Quick access to SpawnerMeta API instance.
     *
     * @return SpawnerMeta API instance
     */

    static APIInstance api() {
        return SpawnerMeta.instance().getAPI();
    }

    /**
     * Registers an event of the specified class type.
     *
     * @param <E>      event class type
     * @param clazz    event class
     * @param executor event executor
     * @throws NullPointerException if event class or executor is {@code null}
     */

    <E extends IEvent> void register(Class<E> clazz, EventExecutor<E> executor);

    /**
     * Sets a new silk touch provider.
     * Function takes player who broke the spawner.
     *
     * @param provider provider
     */

    void setSilkTouchProvider(Function<Player, Boolean> provider);

    /**
     * @param player player
     * @return {@code true} if this player is holding a tool with silk touch
     */

    boolean hasSilkTouch(Player player);

    /**
     * Tries to break the spawner at the specified block.
     *
     * @param block     spawner
     * @param drop      drops the spawner item if {@code true}
     * @param particles spawns particles if {@code true}
     * @return {@code true} it the spawner was broken, otherwise {@code false}
     * @throws NullPointerException if block is {@code null}
     */

    boolean breakSpawner(Block block, boolean drop, boolean particles);

    /**
     * Tries to break the spawner at the specified block.
     *
     * @param block spawner
     * @param drop  drops the spawner item if {@code true}
     * @return {@code true} it the spawner was broken, otherwise {@code false}
     * @throws NullPointerException if block is {@code null}
     */

    default boolean breakSpawner(Block block, boolean drop) {
        return breakSpawner(block, drop, true);
    }

    /**
     * Tries to break the spawner at the specified block.
     *
     * @param block spawner
     * @return {@code true} it the spawner was broken, otherwise {@code false}
     * @throws NullPointerException if block is {@code null}
     */

    default boolean breakSpawner(Block block) {
        return breakSpawner(block, true);
    }

    /**
     * Tries to place the spawner at the specified block.
     *
     * @param block    position
     * @param player   spawner owner
     * @param snapshot snapshot
     * @return {@code true} if the spawner was placed, otherwise {@code false}
     * @throws NullPointerException if block or spawner is {@code null}
     */

    boolean placeSpawner(Block block, Player player, IGeneratorSnapshot snapshot);

    /**
     * Tries to place the spawner at the specified block.
     *
     * @param block    position
     * @param snapshot snapshot
     * @return {@code true} if the spawner was placed, otherwise {@code false}
     * @throws NullPointerException if block or spawner is {@code null}
     */

    default boolean placeSpawner(Block block, IGeneratorSnapshot snapshot) {
        return placeSpawner(block, null, snapshot);
    }

    /**
     * Deprecated, use {@link #getSnapshot(ItemStack)} instead.
     */

    @Deprecated(since = "26.1", forRemoval = true)
    default IVirtual getVirtual(ItemStack item) {
        return getSnapshot(item);
    }

    /**
     * Deprecated, use {@link #getSnapshot(Block)} instead.
     */

    @Deprecated(since = "26.1", forRemoval = true)
    default IVirtual getVirtual(Block block) {
        return getSnapshot(block);
    }

    /**
     * Returns a generator snapshot with the data from the specified item.
     *
     * @param item spawner item
     * @return Generator snapshot or {@code null} if not a spawner
     * @throws NullPointerException if item is {@code null}
     */

    IGeneratorSnapshot getSnapshot(ItemStack item);

    /**
     * Returns a generator snapshot with the data from the specified block.
     *
     * @param block spawner block
     * @return Generator snapshot or {@code null} if not a spawner
     * @throws NullPointerException if block is {@code null}
     */

    IGeneratorSnapshot getSnapshot(Block block);

    /**
     * Returns a mutable spawner with the data from the specified block.
     *
     * @param block spawner block
     * @return Mutable spawner
     * @throws NullPointerException if block is {@code null}
     */

    ISpawner getSpawner(Block block);

    /**
     * Returns the entity generator or {@code null} if no spawner at this block.
     *
     * @param block spawner block
     * @return Entity generator
     * @throws NullPointerException if block is {@code null}
     */

    IGenerator getGenerator(Block block);

    /**
     * @return List of all generators
     */

    List<IGenerator> getGenerators();

    /**
     * @return List of all generators in a specific world
     */

    List<IGenerator> getGenerators(World world);

    /**
     * Removes matching generators in the specified world.
     * If fully is {@code true} then the block is set to air.
     *
     * @param world  world
     * @param fully  fully remove ({@code true} = remove spawner block)
     * @param filter filter
     * @return Removed generator count
     */

    int remove(World world, boolean fully, Predicate<IGenerator> filter);

    /**
     * Removes matching generators.
     * If fully is {@code true} then the block is set to air.
     *
     * @param fully  fully remove ({@code true} = remove spawner block)
     * @param filter filter
     * @return Removed generator count
     */

    int remove(boolean fully, Predicate<IGenerator> filter);

    /**
     * Returns spawner location file of the specified player. Never {@code null}.
     *
     * @param player player
     * @return Spawner location file
     */

    default IPlayerData getLocations(Player player) {
        return getLocations(player.getUniqueId());
    }

    /**
     * Returns spawner location file of the specified player. Never {@code null}.
     *
     * @param id identifier of the player
     * @return Spawner location file
     * @throws IllegalArgumentException thrown if the player with
     *                                  the specified ID has never played before
     */

    IPlayerData getLocations(UUID id) throws IllegalArgumentException;

    /**
     * Submits a new data parser for the player file.
     * With this data parser you can save additional data for each player.
     * <p>
     * Creating you own data parser:
     * <pre>
     * {@code
     * IData<Integer> data = new IData<Integer>() {
     *   // Value parameter will always be the data type.
     *   // In this example - an integer
     *   public void save(IFile file, Object value) {
     *     if(value != null) {
     *       file.set("Other-data", value);
     *     } else {
     *       file.delete("Other-data");
     *     }
     *   }
     *   public Integer load(IFile file) {
     *     return file.getInteger("Other-data");
     *   }
     *   public String id() {
     *     return "your_id";
     *   }
     * };
     * }</pre>
     * <p>
     * After creating and submitting your data parser
     * you can set and get data from the player file:
     *
     * <pre>
     * {@code
     * IPlayerFile file = ...;
     * file.set(data, 12);
     * // Can be null if no data was found
     * Integer i = file.get(data);
     * }</pre>
     *
     * @param data data parser
     */

    default void submitFileData(IData<?> data) {
        LocationRegistry.submit(data);
    }

}
