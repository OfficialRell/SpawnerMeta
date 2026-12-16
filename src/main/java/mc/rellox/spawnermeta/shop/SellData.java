package mc.rellox.spawnermeta.shop;

import mc.rellox.spawnermeta.spawner.type.SpawnerType;

public class SellData {

    public final SpawnerType type;
    public final int refund;
    public double upgrades;

    public SellData(SpawnerType type, int refund, double upgrades) {
        this.type = type;
        this.refund = refund;
        this.upgrades = upgrades;
    }

}
