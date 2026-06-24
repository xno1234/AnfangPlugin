package me.xNotSMP.anfangPlugin.listener;

import me.xNotSMP.anfangPlugin.sell.SellManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class SellGuiListener implements Listener {
    private final SellManager sellManager;

    public SellGuiListener(SellManager sellManager) {
        this.sellManager = sellManager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        sellManager.handleClick(event);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        sellManager.handleDrag(event);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        sellManager.handleClose(event);
    }
}
