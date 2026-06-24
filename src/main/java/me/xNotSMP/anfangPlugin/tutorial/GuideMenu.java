package me.xNotSMP.anfangPlugin.tutorial;

import java.util.ArrayList;
import java.util.List;
import me.xNotSMP.anfangPlugin.AnfangPlugin;
import me.xNotSMP.anfangPlugin.starter.StarterManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import me.xNotSMP.anfangPlugin.ChatUtils;

public final class GuideMenu {
    private final AnfangPlugin plugin;
    private final TutorialManager tutorialManager;
    private final StarterManager starterManager;

    public GuideMenu(AnfangPlugin plugin, TutorialManager tutorialManager, StarterManager starterManager) {
        this.plugin = plugin;
        this.tutorialManager = tutorialManager;
        this.starterManager = starterManager;
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(player, 27, colorize(plugin.getConfig().getString("gui.title", "&6Guide-Menü")));
        setItem(inventory, 10, "starter");
        setItem(inventory, 12, "plot-auto");
        setItem(inventory, 14, "farmwelt");
        setItem(inventory, 16, "plot-home");
        player.openInventory(inventory);
    }

    public boolean isGuideMenuView(String title) {
        return title.equals(colorize(plugin.getConfig().getString("gui.title", "&6Guide-Menü")));
    }

    public void handleClick(Player player, int slot) {
        switch (slot) {
            case 10 -> player.performCommand("starter");
            case 12 -> player.performCommand("p auto");
            case 14 -> teleportToFarmwelt(player);
            case 16 -> player.performCommand("p home");
            default -> {
                return;
            }
        }

        player.closeInventory();
    }

    public void teleportToFarmwelt(Player player) {
        Location location = tutorialManager.getFarmworldLocation();
        if (location == null || location.getWorld() == null) {
            starterManager.sendMessage(player, "messages.farmworld-not-set");
            return;
        }

        player.teleport(location);
        starterManager.sendMessage(player, "messages.farmworld-teleported");
    }

    public void teleportToNether(Player player) {
        Location location = tutorialManager.getNetherLocation();
        if (location == null || location.getWorld() == null) {
            starterManager.sendMessage(player, "messages.nether-not-set");
            return;
        }

        player.teleport(location);
        starterManager.sendMessage(player, "messages.nether-teleported");
    }

    public void teleportToSpawn(Player player) {
        Location location = tutorialManager.getSpawnLocation();
        if (location == null || location.getWorld() == null) {
            starterManager.sendMessage(player, "messages.spawn-not-set");
            return;
        }

        player.teleport(location);
        starterManager.sendMessage(player, "messages.spawn-teleported");
    }

    public void teleportToEnd(Player player) {
        Location location = tutorialManager.getEndLocation();
        if (location == null || location.getWorld() == null) {
            starterManager.sendMessage(player, "messages.end-not-set");
            return;
        }

        player.teleport(location);
        starterManager.sendMessage(player, "messages.end-teleported");
    }

    private void setItem(Inventory inventory, int slot, String key) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("gui.items." + key);
        if (section == null) {
            return;
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            material = Material.STONE;
        }

        ItemStack itemStack = new ItemStack(material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            inventory.setItem(slot, itemStack);
            return;
        }

        itemMeta.setDisplayName(colorize(section.getString("name", "&fButton")));
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList("lore")) {
            lore.add(colorize(line));
        }
        itemMeta.setLore(lore);
        itemMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        itemStack.setItemMeta(itemMeta);
        inventory.setItem(slot, itemStack);
    }

    private String colorize(String message) {
        return ChatUtils.colorize(message);
    }
}
