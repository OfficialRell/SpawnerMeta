package mc.rellox.spawnermeta.api.spawner;

import mc.rellox.spawnermeta.spawner.type.SpawnerType;
import mc.rellox.spawnermeta.utility.DataManager;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Deprecated(since = "26.1", forRemoval = true)
public interface IVirtual {

    @Deprecated(since = "26.1", forRemoval = true)
    static IGeneratorSnapshot of(ItemStack item) {
        return of(item, false);
    }

    @Deprecated(since = "26.1", forRemoval = true)
    static IGeneratorSnapshot of(ItemStack item, boolean nullable) {
        return DataManager.getSpawnerItem(item, nullable);
    }

    @Deprecated(since = "26.1", forRemoval = true)
    static IGeneratorSnapshot of(Block block) {
        return DataManager.getSpawnerItem(block);
    }

    default boolean exact(IGeneratorSnapshot other) {return false;}

    default SpawnerType getType() {return null;}

    default int[] getUpgradeLevels() {return null;}

    default int getCharges() {return 0;}

    default int getSpawnable() {return 0;}

    default boolean isEmpty() {return false;}

    default ItemStack getItem(int amount) {return null;}

    default ItemStack getItem() {return null;}

    default void place(Block block) {}

    default void place(Player owner, Block block) {}

}
