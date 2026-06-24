package me.xNotSMP.anfangPlugin.command;

import me.xNotSMP.anfangPlugin.sell.SellManager;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SellCommand implements CommandExecutor {
    private final SellManager sellManager;
    private final TutorialManager tutorialManager;

    public SellCommand(SellManager sellManager, TutorialManager tutorialManager) {
        this.sellManager = sellManager;
        this.tutorialManager = tutorialManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            tutorialManager.sendConfiguredMessage(sender, "messages.only-players");
            return true;
        }

        sellManager.open(player);
        tutorialManager.handleCommand(player, "sell");
        return true;
    }
}
