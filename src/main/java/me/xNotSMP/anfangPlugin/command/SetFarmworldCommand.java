package me.xNotSMP.anfangPlugin.command;

import me.xNotSMP.anfangPlugin.AnfangPlugin;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SetFarmworldCommand implements CommandExecutor {
    private final AnfangPlugin plugin;
    private final TutorialManager tutorialManager;

    public SetFarmworldCommand(AnfangPlugin plugin, TutorialManager tutorialManager) {
        this.plugin = plugin;
        this.tutorialManager = tutorialManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            tutorialManager.sendConfiguredMessage(sender, "messages.only-players");
            return true;
        }

        if (!player.hasPermission("anfangplugin.farmwelt.set")) {
            tutorialManager.sendConfiguredMessage(player, "messages.no-permission");
            return true;
        }

        plugin.getConfig().set("settings.farmworld-location.world", player.getWorld().getName());
        plugin.getConfig().set("settings.farmworld-location.x", player.getLocation().getX());
        plugin.getConfig().set("settings.farmworld-location.y", player.getLocation().getY());
        plugin.getConfig().set("settings.farmworld-location.z", player.getLocation().getZ());
        plugin.getConfig().set("settings.farmworld-location.yaw", player.getLocation().getYaw());
        plugin.getConfig().set("settings.farmworld-location.pitch", player.getLocation().getPitch());
        plugin.saveConfig();
        tutorialManager.sendConfiguredMessage(player, "messages.farmworld-set");
        return true;
    }
}
