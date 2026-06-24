package me.xNotSMP.anfangPlugin.starter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import me.xNotSMP.anfangPlugin.AnfangPlugin;
import org.bukkit.Bukkit;
import me.xNotSMP.anfangPlugin.ChatUtils;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.configuration.file.YamlConfiguration;

public final class StarterManager {
    private final AnfangPlugin plugin;
    private final List<ItemStack> starterItems = new ArrayList<>();
    private final Set<UUID> claimedPlayers = new HashSet<>();
    private File dataFile;
    private YamlConfiguration dataConfig;

    public StarterManager(AnfangPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        dataFile = new File(plugin.getDataFolder(), "starter-data.yml");
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException exception) {
                plugin.getLogger().warning("Konnte starter-data.yml nicht erstellen: " + exception.getMessage());
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        List<?> rawItems = dataConfig.getList("starter-items");
        if (rawItems != null) {
            for (Object rawItem : rawItems) {
                if (rawItem instanceof ItemStack itemStack) {
                    starterItems.add(itemStack);
                }
            }
        }

        for (String rawUuid : dataConfig.getStringList("claimed-players")) {
            try {
                claimedPlayers.add(UUID.fromString(rawUuid));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        if (dataConfig == null || dataFile == null) {
            return;
        }

        dataConfig.set("starter-items", starterItems);
        List<String> claimed = new ArrayList<>();
        for (UUID uuid : claimedPlayers) {
            claimed.add(uuid.toString());
        }
        dataConfig.set("claimed-players", claimed);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dataConfig.save(dataFile);
            } catch (IOException exception) {
                plugin.getLogger().warning("Konnte starter-data.yml nicht speichern: " + exception.getMessage());
            }
        });
    }

    public boolean giveStarter(Player player) {
        if (claimedPlayers.contains(player.getUniqueId())) {
            sendMessage(player, "messages.starter-already-claimed");
            return false;
        }

        if (starterItems.isEmpty()) {
            sendMessage(player, "messages.starter-empty");
            return false;
        }

        for (ItemStack itemStack : starterItems) {
            java.util.HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(itemStack.clone());
            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }

        claimedPlayers.add(player.getUniqueId());
        sendMessage(player, "messages.starter-claimed");
        save();
        return true;
    }

    public boolean addHeldItem(Player player) {
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType().isAir()) {
            sendMessage(player, "messages.starter-no-item");
            return false;
        }

        starterItems.add(itemInHand.clone());
        sendMessage(player, "messages.starter-item-added");
        save();
        return true;
    }

    public boolean removeHeldItem(Player player) {
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType().isAir()) {
            sendMessage(player, "messages.starter-no-item");
            return false;
        }

        for (int index = 0; index < starterItems.size(); index++) {
            if (starterItems.get(index).isSimilar(itemInHand)) {
                starterItems.remove(index);
                sendMessage(player, "messages.starter-item-removed");
                save();
                return true;
            }
        }

        sendMessage(player, "messages.starter-item-not-found");
        return false;
    }

    public void sendMessage(CommandSender sender, String path) {
        String message = plugin.getConfig().getString(path, "");
        if (!message.isBlank()) {
            sender.sendMessage(ChatUtils.colorize(withPrefix(message)));
        }
    }

    private String withPrefix(String message) {
        String prefix = plugin.getConfig().getString("settings.message-prefix", "");
        if (prefix.isBlank()) {
            return message;
        }
        return prefix + " " + message;
    }
}
