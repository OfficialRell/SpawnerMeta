package mc.rellox.spawnermeta.api.events;

import mc.rellox.spawnermeta.api.spawner.IGenerator;
import mc.rellox.spawnermeta.api.spawner.IGeneratorSnapshot;
import mc.rellox.spawnermeta.prices.Price;
import org.bukkit.entity.Player;

public class SpawnerStackEvent extends SpawnerInteractEvent {

    private final IGeneratorSnapshot item;
    /**
     * {@code true} if the player has placed the spawner nearby.
     * {@code false} if the player clicked at the spawner.
     */
    public final boolean direct;
    /**
     * The amount that will be stacked to the spawner.
     */
    public int stacked;
    /**
     * The stacking limit of the spawner.
     */
    public final int limit;

    public SpawnerStackEvent(Player player, IGenerator generator, Price price,
                             IGeneratorSnapshot item, boolean direct, int stacked, int limit) {
        super(player, generator, BlockAction.STACK, price);
        this.item = item;
        this.direct = direct;
        this.stacked = stacked;
        this.limit = limit;
    }

    public final IGeneratorSnapshot getItem() {
        return item;
    }

}
