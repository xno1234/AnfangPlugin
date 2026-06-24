package me.xNotSMP.anfangPlugin.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.xNotSMP.anfangPlugin.tutorial.GuideMenu;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class NavCommand implements CommandExecutor, TabCompleter {
    private final GuideMenu guideMenu;
    private final TutorialManager tutorialManager;

    public NavCommand(GuideMenu guideMenu, TutorialManager tutorialManager) {
        this.guideMenu = guideMenu;
        this.tutorialManager = tutorialManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            tutorialManager.sendConfiguredMessage(sender, "messages.only-players");
            return true;
        }

        if (args.length == 1 && (args[0].equalsIgnoreCase("farmwelt") || args[0].equalsIgnoreCase("farm"))) {
            guideMenu.teleportToFarmwelt(player);
            tutorialManager.handleCommand(player, args[0].equalsIgnoreCase("farmwelt") ? "nav farmwelt" : "nav farm");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("nether")) {
            guideMenu.teleportToNether(player);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("spawn")) {
            player.performCommand("spawn");
            tutorialManager.handleCommand(player, "nav spawn");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("end")) {
            guideMenu.teleportToEnd(player);
            return true;
        }

        tutorialManager.sendConfiguredMessage(player, "messages.nav-usage");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            suggestions.add("farmwelt");
            suggestions.add("farm");
            suggestions.add("nether");
            suggestions.add("spawn");
            suggestions.add("end");
            return suggestions;
        }

        return Collections.emptyList();
    }
}
