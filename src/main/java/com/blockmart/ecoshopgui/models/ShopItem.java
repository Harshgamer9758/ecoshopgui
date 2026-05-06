package com.blockmart.ecoshopgui.models;

import org.bukkit.inventory.ItemStack;
import org.bukkit.nbt.NBTTagCompound;

public class ShopItem {
    private final ItemStack itemStack;
    private final double price;

    public ShopItem(ItemStack itemStack, double price) {
        this.itemStack = itemStack;
        this.price = price;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public double getPrice() {
        return price;
    }
}