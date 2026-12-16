
package mc.rellox.spawnermeta.shop;

import mc.rellox.spawnermeta.api.spawner.IGeneratorSnapshot;
import mc.rellox.spawnermeta.configuration.Language;
import mc.rellox.spawnermeta.configuration.Settings;
import mc.rellox.spawnermeta.items.ItemMatcher;
import mc.rellox.spawnermeta.prices.Group;
import mc.rellox.spawnermeta.prices.Price;
import mc.rellox.spawnermeta.spawner.type.SpawnerType;
import mc.rellox.spawnermeta.utility.Utility;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class PrivateSell {

    protected final Player player;

    private final SpawnerShopSell sell;
    private final SellGroup group;
    private final Inventory inventory;

    private final List<SpawnerItem> spawners = new ArrayList<>();

    private static final int[] UPGRADE_SLOTS = { 0, 1, 2 };

    public PrivateSell(Player player, SpawnerShopSell sell) {
        this.player = player;
        this.sell = sell;
        this.group = sell.group;
        this.inventory = group.create();

        update();
    }

    public void open() {
        player.openInventory(inventory);
        sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 2f);
    }

    protected boolean click(InventoryClickEvent event) {
        if(!player.equals(event.getWhoClicked())) return false;
        if(!inventory.equals(event.getInventory())) return false;

        event.setCancelled(true);

        Inventory clicked = event.getClickedInventory();
        if(clicked == null) return false;

        int slot = event.getSlot();

        if(clicked.equals(inventory)) click_top(slot);
        else click_bottom(event, clicked, slot);

        return true;
    }

    private void click_top(int slot) {
        if(slot == inventory.getSize() - 6) {
            give();
            sell.remove(player);
            player.closeInventory();
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 1f);
            return;
        }

        if(slot == inventory.getSize() - 4) {
            accept();
            return;
        }

        if(slot < 9 || slot >= 9 + spawners.size()) return;

        SpawnerItem item = spawners.remove(slot - 9);
        ItemMatcher.add(player, item.item);

        sound(Sound.ENTITY_ITEM_FRAME_REMOVE_ITEM, 1f);
        update();

    }

    private void click_bottom(InventoryClickEvent event, Inventory clicked,
                              int slot) {
        if(spawners.size() >= inventory.getSize() - 18) return;

        ItemStack item = clicked.getItem(slot);
        IGeneratorSnapshot snapshot = IGeneratorSnapshot.of(item);

        if(snapshot == null) return;

        if(snapshot.isEmpty()) {
            message("Shop-sell.selling.unable");
            return;
        }

        SellData data = group.get(snapshot.getType());

        if(data == null) {
            message("Shop-sell.selling.unable");
            return;
        }

        if(!ShopRegistry.canSell(player, data.type)) {
            message("Shop-sell.permission.selling");
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 1f);
            return;
        }

        int amount = item.getAmount();
        int add = event.isShiftClick() ? amount : 1;

        if(amount > add) {
            ItemStack clone = item.clone();
            clone.setAmount(amount - add);
            clicked.setItem(slot, clone);
        } else {
            clicked.setItem(slot, null);
        }

        spawners.add(new SpawnerItem(
                data,
                item.clone(),
                snapshot,
                add
        ));

        sound(Sound.ENTITY_ITEM_FRAME_PLACE, 1.5f);
        update();
    }

    private void accept() {
        if(spawners.isEmpty()) {
            message("Shop-sell.selling.empty");
            return;
        }

        message("Shop-sell.selling.success");

        for(Price price : total()) {
            player.sendMessage(Language.get(
                    "Shop-sell.items.selling.price",
                    "price", price
            ).text());
        }

        spawners.forEach(item -> item.refund(player));
        spawners.clear();

        sound(Sound.BLOCK_GRINDSTONE_USE, 1.5f);
        sell.remove(player);
        player.closeInventory();
    }

    private List<Price> total() {
        Refund total = spawners.stream()
                .map(item -> item.refund)
                .reduce(Refund.ZERO, Refund::add);

        return total.prices();
    }

    private void give() {
        if(spawners.isEmpty()) return;

        spawners.forEach(item -> ItemMatcher.add(player, item.item));
        spawners.clear();
    }

    protected boolean close(Player player) {
        give();
        return this.player.equals(player)
                || inventory.getViewers().isEmpty();
    }

    private void update() {
        ItemStack background = group.background();
        for(int i = 0; i < 9; i++)
            inventory.setItem(i, background);

        int end = inventory.getSize();
        for(int i = end - 9; i < end; i++)
            inventory.setItem(i, background);

        int slot = 9;
        for(SpawnerItem item : spawners)
            inventory.setItem(slot++, item.display());

        for(int i = slot; i < end - 9; i++)
            inventory.setItem(i, null);

        inventory.setItem(end - 6, item_close());
        inventory.setItem(end - 4, item_sell());
    }

    private ItemStack item_sell() {
        ItemStack item = new ItemStack(group.sell());
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(Language.get("Shop-sell.accept").text());

        List<Price> prices = total();

        if(!prices.isEmpty()) {
            List<String> lore = new ArrayList<>();

            lore.add("");
            lore.add(Language.get("Shop-sell.items.selling.name").text());

            for(Price price : prices) {
                lore.add(Language.get(
                        "Shop-sell.items.selling.price",
                        "price", price
                ).text());
            }

            meta.setLore(lore);
        }

        decorate(meta);
        item.setItemMeta(meta);

        return item;
    }

    private ItemStack item_close() {
        ItemStack item = new ItemStack(group.close());
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(Language.get("Shop-sell.cancel").text());

        decorate(meta);
        item.setItemMeta(meta);

        return item;
    }

    private static void decorate(ItemMeta meta) {
        meta.addItemFlags(Utility.ITEM_FLAGS);
        meta.addEnchant(Utility.enchantment_power, 1, true);
    }

    private void message(String key) {
        player.sendMessage(Language.get(key).text());
    }

    private void sound(Sound sound, float pitch) {
        player.playSound(player.getEyeLocation(), sound, 2f, pitch);
    }

    private record Refund(int shop, int upgrades) {

        private static final Refund ZERO = new Refund(0, 0);

        private Refund add(Refund other) {
            return new Refund(
                    shop + other.shop,
                    upgrades + other.upgrades
            );
        }

        private List<Price> prices() {
            if(shop <= 0) return List.of();

            Price shop_price = Price.of(Group.shop, shop);

            if(upgrades <= 0) return List.of(shop_price);

            Price upgrade_price = Price.of(Group.upgrades, upgrades);

            if(shop_price.type == upgrade_price.type) {
                return List.of(Price.of(
                        Group.shop,
                        shop + upgrades
                ));
            }

            return List.of(shop_price, upgrade_price);
        }
    }

    public static class SpawnerItem {

        private final SellData sell;
        private final ItemStack item;
        private final IGeneratorSnapshot snapshot;
        private final int amount;
        private final Refund refund;

        private SpawnerItem(SellData sell, ItemStack item,
                            IGeneratorSnapshot snapshot, int amount) {
            this.sell = sell;
            this.item = item;
            this.item.setAmount(amount);
            this.snapshot = snapshot;
            this.amount = amount;
            this.refund = refund();
        }

        private ItemStack display() {
            ItemStack clone = item.clone();
            ItemMeta meta = clone.getItemMeta();

            List<String> lore = meta.getLore();
            if(lore == null) lore = new ArrayList<>();
            else lore = new ArrayList<>(lore);

            lore.add("");
            lore.add(Language.get("Shop-sell.items.selling.name").text());

            for(Price price : refund.prices()) {
                lore.add(Language.get(
                        "Shop-sell.items.selling.price",
                        "price", price
                ).text());
            }

            meta.setLore(lore);
            meta.addItemFlags(Utility.ITEM_FLAGS);

            clone.setItemMeta(meta);

            return clone;
        }

        private void refund(Player player) {
            refund.prices().forEach(price -> price.refund(player));
        }

        private Refund refund() {
            SpawnerType type = snapshot.getType();

            boolean[] enabled = Settings.settings.upgrades_upgradeable.get(type);
            int[] prices = Settings.settings.upgrades_prices.get(type);
            int[] increases = Settings.settings.spawner_value_increase.get(type);
            int[] levels = snapshot.getUpgradeLevels();

            int total = 0;

            for(int i : UPGRADE_SLOTS) {
                if(!enabled[i]) continue;

                int price = prices[i];
                for(int j = 1; j < levels[i]; j++) {
                    total += price;
                    price = Settings.settings.upgrade_increase_type.price(
                            price,
                            increases[i]
                    );
                }
            }

            return new Refund(
                    sell.refund * amount,
                    (int) (total * sell.upgrades) * amount
            );
        }
    }
}
