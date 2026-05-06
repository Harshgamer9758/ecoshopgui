package com.blockmart.ecoshopgui.managers;

import com.blockmart.ecoshopgui.EcoShopGUI;
import com.blockmart.ecoshopgui.models.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.nbt.NBTTagCompound;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ShopManager {

    private final EcoShopGUI plugin;
    private final DatabaseManager databaseManager;
    private final EconomyManager economyManager;
    private final Map<Integer, ShopItem> shopItems = new ConcurrentHashMap<>();
    private final String GUI_TITLE;

    public ShopManager(EcoShopGUI plugin, DatabaseManager databaseManager, EconomyManager economyManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.economyManager = economyManager;
        this.GUI_TITLE = ChatColor.translateAlternateColorCodes('&', plugin.getConfig().getString("shop.title", "&8Eco Shop"));
    }

    public void loadShopItems() {
        shopItems.clear();
        databaseManager.executeQuery(
                "SELECT id, display_name, material, amount, price, nbt_data, slot FROM shop_items",
                rs -> {
                    List<ShopItem> loadedItems = new ArrayList<>();
                    while (rs.next()) {
                        String displayName = rs.getString("display_name");
                        Material material = Material.valueOf(rs.getString("material"));
                        int amount = rs.getInt("amount");
                        double price = rs.getDouble("price");
                        String nbtDataBase64 = rs.getString("nbt_data");
                        int slot = rs.getInt("slot");

                        ItemStack itemStack = new ItemStack(material, amount);

                        ItemMeta meta = itemStack.getItemMeta();
                        if (meta != null) {
                            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));
                            List<String> lore = new ArrayList<>();
                            lore.add(ChatColor.GRAY + "Price: " + economyManager.format(price));
                            meta.setLore(lore);
                            itemStack.setItemMeta(meta);
                        }

                        // Apply NBT data if present
                        if (nbtDataBase64 != null && !nbtDataBase64.isEmpty()) {
                            try {
                                byte[] decoded = Base64Coder.decodeLines(nbtDataBase64);
                                ByteArrayInputStream bais = new ByteArrayInputStream(decoded);
                                BukkitObjectInputStream bois = new BukkitObjectInputStream(bais);
                                // NBTTagCompound nbt = (NBTTagCompound) bois.readObject(); // This would require NMS
                                // For non-NMS NBT, we might store persistent data Container strings.
                                // For a simpler approach, let's assume specific data is stored.
                                // For this example, we'll just show how it *could* be handled, actual implementation depends heavily on NBT API.
                            } catch (IOException e) {
                                plugin.getLogger().log(Level.WARNING, "Failed to decode NBT data for item: " + displayName, e);
                            }
                        }
                        shopItems.put(slot, new ShopItem(itemStack, price)); // Slot based
                    }
                    return loadedItems;
                }).thenAccept(items -> plugin.getLogger().info("Loaded " + shopItems.size() + " shop items."))
                .exceptionally(e -> {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load shop items: " + e.getMessage());
                    return null;
                });
    }

    public void openShopGUI(Player player) {
        int size = (int) Math.ceil(shopItems.size() / 9.0) * 9;
        if (size == 0) size = 9; // Minimum 9 slots
        else if (size > 54) size = 54; // Max 54 slots

        Inventory shopGUI = Bukkit.createInventory(new ShopGUIHolder(), size, GUI_TITLE);

        shopItems.forEach((slot, shopItem) -> {
            if (slot >= 0 && slot < size) {
                shopGUI.setItem(slot, shopItem.getItemStack());
            }
        });

        player.openInventory(shopGUI);
    }

    public void handleShopClick(InventoryClickEvent event) {
        Player player = (Player) event.getWhoClicked();
        int clickedSlot = event.getSlot();

        ShopItem shopItem = shopItems.get(clickedSlot);

        if (shopItem == null) {
            return; // Clicked empty slot or decorative item
        }

        double itemPrice = shopItem.getPrice();
        ItemStack itemToGive = shopItem.getItemStack();

        economyManager.hasFunds(player, itemPrice).thenAccept(hasFunds -> {
            if (!hasFunds) {
                player.sendMessage(ChatColor.RED + "You don't have enough money to buy this item!");
                player.closeInventory();
                return;
            }

            economyManager.withdraw(player, itemPrice).thenAccept(success -> {
                if (success) {
                    giveItemToPlayer(player, itemToGive);
                    player.sendMessage(ChatColor.GREEN + "You purchased " + itemToGive.getAmount() + "x " + itemToGive.getType().name() + " for " + economyManager.format(itemPrice) + "!");
                } else {
                    player.sendMessage(ChatColor.YELLOW + "Failed to withdraw money. Please try again.");
                }
                player.closeInventory();
            });
        });
    }

    private void giveItemToPlayer(Player player, ItemStack item) {
        if (player.getInventory().firstEmpty() == -1) {
            player.getWorld().dropItemNaturally(player.getLocation(), item);
            player.sendMessage(ChatColor.YELLOW + "Your inventory was full, the item was dropped at your feet.");
        } else {
            player.getInventory().addItem(item);
        }
    }

    // Helper for NBT serialization/deserialization (basic placeholde)
    public String itemStackToBase64(ItemStack item) throws IllegalStateException {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream);

            // For serialization of NBT data to string, it's typically more complex.
            // A simple approach without NMS is to store a serialized item stack itself.
            dataOutput.writeObject(item);

            dataOutput.close();
            return Base64Coder.encodeLines(outputStream.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("Unable to save item stacks.", e);
        }
    }

    public static class ShopGUIHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null; // This is a marker interface, no actual inventory tied here
        }
    }

    public void addShopItem(String displayName, Material material, int amount, double price, int slot, String nbtDataBase64) {
        String sql = "INSERT INTO shop_items (display_name, material, amount, price, slot, nbt_data) VALUES (?, ?, ?, ?, ?, ?)";
        databaseManager.executeUpdate(sql, displayName, material.name(), amount, price, slot, nbtDataBase64)
                .thenRun(this::loadShopItems) // Reload items after adding
                .exceptionally(e -> {
                    plugin.getLogger().log(Level.SEVERE, "Failed to add shop item: " + e.getMessage());
                    return null;
                });
    }

    public void removeShopItem(int slot) {
        String sql = "DELETE FROM shop_items WHERE slot = ?";
        databaseManager.executeUpdate(sql, slot)
                .thenRun(this::loadShopItems)
                .exceptionally(e -> {
                    plugin.getLogger().log(Level.SEVERE, "Failed to remove shop item with slot " + slot + ": " + e.getMessage());
                    return null;
                });
    }
}