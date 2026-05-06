package com.blockmart.ecoshopgui;

import com.blockmart.ecoshopgui.commands.ShopCommand;
import com.blockmart.ecoshopgui.listeners.ShopListener;
import com.blockmart.ecoshopgui.managers.DatabaseManager;
import com.blockmart.ecoshopgui.managers.EconomyManager;
import com.blockmart.ecoshopgui.managers.ShopManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

public final class EcoShopGUI extends JavaPlugin {

    private DatabaseManager databaseManager;
    private EconomyManager economyManager;
    private ShopManager shopManager;

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().log(Level.SEVERE, "Disabled due to no Vault dependency found!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();

        File dbFile = new File(getDataFolder(), "database.db");
        this.databaseManager = new DatabaseManager(this, dbFile.getAbsolutePath());
        databaseManager.connect();
        databaseManager.createTables();

        this.shopManager = new ShopManager(this, databaseManager, economyManager);
        shopManager.loadShopItems();

        getCommand("shop").setExecutor(new ShopCommand(shopManager));
        getServer().getPluginManager().registerEvents(new ShopListener(shopManager), this);
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.disconnect();
        }
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economyManager = new EconomyManager(rsp.getProvider());
        return true;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }
}