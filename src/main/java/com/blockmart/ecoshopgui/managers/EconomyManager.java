package com.blockmart.ecoshopgui.managers;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

public class EconomyManager {

    private final Economy economy;

    public EconomyManager(Economy economy) {
        this.economy = economy;
    }

    public CompletableFuture<Boolean> hasFunds(Player player, double amount) {
        return CompletableFuture.supplyAsync(() -> economy.has(player, amount));
    }

    public CompletableFuture<Boolean> withdraw(Player player, double amount) {
        return CompletableFuture.supplyAsync(() -> {
            if (economy.has(player, amount)) {
                economy.withdrawPlayer(player, amount);
                return true;
            }
            return false;
        });
    }

    public CompletableFuture<Void> deposit(Player player, double amount) {
        return CompletableFuture.runAsync(() -> economy.depositPlayer(player, amount));
    }

    public String format(double amount) {
        return economy.format(amount);
    }
}