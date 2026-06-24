package me.xNotSMP.anfangPlugin.command;

import java.util.Collections;
import java.util.List;
import me.xNotSMP.anfangPlugin.tutorial.GuideMenu;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class TutorialCommand implements CommandExecutor, TabCompleter {
    private final TutorialManager tutorialManager;
    private final GuideMenu guideMenu;

    public TutorialCommand(TutorialManager tutorialManager, GuideMenu guideMenu) {
        this.tutorialManager = tutorialManager;
        this.guideMenu = guideMenu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            tutorialManager.sendConfiguredMessage(sender, "messages.only-players");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("leave")) {
            if (!tutorialManager.leaveTutorial(player)) {
                tutorialManager.sendConfiguredMessage(player, "messages.no-active-tutorial");
            }
            return true;
        }

        if (args.length == 0) {
            guideMenu.open(player);
            return true;
        }

        tutorialManager.sendConfiguredMessage(player, "messages.tutorial-usage");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Collections.singletonList("leave");
        }
        return Collections.emptyList();
    }
}
