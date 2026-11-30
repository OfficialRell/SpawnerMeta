package mc.rellox.spawnermeta.api.events;

import mc.rellox.spawnermeta.api.spawner.IGeneratorSnapshot;
import mc.rellox.spawnermeta.prices.Price;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Optional;

public class SpawnerPlaceEvent extends SpawnerPlayerEvent implements IPriceEvent {

    private final Block block;
    private final IGeneratorSnapshot item;

    private Price price;

    public SpawnerPlaceEvent(Player player, Block block, Price price, IGeneratorSnapshot item) {
        super(player);
        this.block = block;
        this.item = item;

        this.price = price;
    }

    public final Block getBlock() {
        return block;
    }

    public final IGeneratorSnapshot getItem() {
        return item;
    }

    @Override
    public Optional<Price> getPrice() {
        return Optional.ofNullable(price);
    }

    @Override
    public void setPrice(Price price) {
        this.price = price;
    }

}
