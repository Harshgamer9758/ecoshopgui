package com.blockmart.ecoshopgui.listeners;

import com.blockmart.ecoshopgui.managers.ShopManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

public class ShopListener implements Listener {

    private final ShopManager shopManager;

    public ShopListener(ShopManager shopManager) {
        this.shopManager = shopManager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null) return;

        InventoryHolder holder = event.getClickedInventory().getHolder();
        if (holder instanceof ShopManager.ShopGUIHolder) {
            event.setCancelled(true);
            shopManager.handleShopClick(event);
        }
    }
}