package me.xNotSMP.anfangPlugin.command;

import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SpawnCommand implements CommandExecutor {
    private final TutorialManager tutorialManager;

    public SpawnCommand(TutorialManager tutorialManager) {
        this.tutorialManager = tutorialManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            tutorialManager.sendConfiguredMessage(sender, "messages.only-players");
            return true;
        }

        Location location = tutorialManager.getSpawnLocation();
        if (location == null || location.getWorld() == null) {
            tutorialManager.sendConfiguredMessage(player, "messages.spawn-not-set");
            return true;
        }

        player.teleport(location);
        tutorialManager.handleCommand(player, "spawn");
        tutorialManager.sendConfiguredMessage(player, "messages.spawn-teleported");
        return true;
    }
}
