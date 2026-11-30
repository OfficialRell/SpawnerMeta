package mc.rellox.spawnermeta.api.spawner;

import mc.rellox.spawnermeta.spawner.type.SpawnerType;
import mc.rellox.spawnermeta.utility.DataManager;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public interface IGeneratorSnapshot extends IVirtual {

    static IGeneratorSnapshot of(ItemStack item) {
        return of(item, false);
    }

    static IGeneratorSnapshot of(ItemStack item, boolean nullable) {
        return DataManager.getSpawnerItem(item, nullable);
    }

    static IGeneratorSnapshot of(Block block) {
        return DataManager.getSpawnerItem(block);
    }

    /**
     * @param other generator snapshot to compare with
     * @return {@code true} if both generator snapshots are exactly equal
     */

    boolean exact(IGeneratorSnapshot other);

    /**
     * @return Spawner type of this snapshot
     */

    SpawnerType getType();

    /**
     * @return Upgrade levels of this snapshot
     */

    int[] getUpgradeLevels();

    /**
     * @return Spawner charges of this snapshot
     */

    int getCharges();

    /**
     * @return Spawnable entity limit of this snapshot
     */

    int getSpawnable();

    /**
     * @return {@code true} if this snapshot is empty
     */

    boolean isEmpty();

    /**
     * @param amount amount
     * @return Generator snapshot item stack
     */

    ItemStack getItem(int amount);

    /**
     * @return Generator snapshot item stack
     */

    default ItemStack getItem() {
        return getItem(1);
    }

    /**
     * Places this generator snapshot at the specified block.
     *
     * @param block block to place the snapshot at
     */

    default void place(Block block) {
        place(null, block);
    }

    /**
     * Places this generator snapshot at the specified block with the specified owner.
     *
     * @param owner player who owns the generator snapshot
     * @param block block to place snapshot at
     */

    default void place(Player owner, Block block) {
        block.setType(Material.SPAWNER);
        DataManager.setNewSpawner(owner, block, getType(), getUpgradeLevels(),
                getCharges(), getSpawnable(), isEmpty());
    }

}
