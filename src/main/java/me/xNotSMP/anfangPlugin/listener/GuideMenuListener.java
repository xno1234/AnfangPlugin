package me.xNotSMP.anfangPlugin.listener;

import me.xNotSMP.anfangPlugin.tutorial.GuideMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class GuideMenuListener implements Listener {
    private final GuideMenu guideMenu;

    public GuideMenuListener(GuideMenu guideMenu) {
        this.guideMenu = guideMenu;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!guideMenu.isGuideMenuView(event.getView().getTitle())) {
            return;
        }

        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player) {
            guideMenu.handleClick(player, event.getRawSlot());
        }
    }
}
