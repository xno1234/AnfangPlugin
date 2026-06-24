package me.xNotSMP.anfangPlugin.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.xNotSMP.anfangPlugin.starter.StarterManager;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class StarterCommand implements CommandExecutor, TabCompleter {
    private final StarterManager starterManager;
    private final TutorialManager tutorialManager;

    public StarterCommand(StarterManager starterManager, TutorialManager tutorialManager) {
        this.starterManager = starterManager;
        this.tutorialManager = tutorialManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            starterManager.sendMessage(sender, "messages.only-players");
            return true;
        }

        if (args.length == 0) {
            starterManager.giveStarter(player);
            return true;
        }

        if (!player.hasPermission("anfangplugin.starter.admin")) {
            starterManager.sendMessage(player, "messages.no-permission");
            return true;
        }

        if (args[0].equalsIgnoreCase("add")) {
            starterManager.addHeldItem(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("remove")) {
            starterManager.removeHeldItem(player);
            return true;
        }

        starterManager.sendMessage(player, "messages.starter-usage");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || !player.hasPermission("anfangplugin.starter.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            suggestions.add("add");
            suggestions.add("remove");
            return suggestions;
        }

        return Collections.emptyList();
    }
}
