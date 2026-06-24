package me.xNotSMP.anfangPlugin;

import me.xNotSMP.anfangPlugin.command.NavCommand;
import me.xNotSMP.anfangPlugin.command.SellCommand;
import me.xNotSMP.anfangPlugin.command.SetEndCommand;
import me.xNotSMP.anfangPlugin.command.SetFarmworldCommand;
import me.xNotSMP.anfangPlugin.command.SetNetherCommand;
import me.xNotSMP.anfangPlugin.command.SetSpawnCommand;
import me.xNotSMP.anfangPlugin.command.SpawnCommand;
import me.xNotSMP.anfangPlugin.command.StarterCommand;
import me.xNotSMP.anfangPlugin.command.TutorialCommand;
import me.xNotSMP.anfangPlugin.listener.GuideMenuListener;
import me.xNotSMP.anfangPlugin.listener.SellGuiListener;
import me.xNotSMP.anfangPlugin.listener.TutorialListener;
import me.xNotSMP.anfangPlugin.sell.SellManager;
import me.xNotSMP.anfangPlugin.starter.StarterManager;
import me.xNotSMP.anfangPlugin.tutorial.GuideMenu;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class AnfangPlugin extends JavaPlugin {
    private TutorialManager tutorialManager;
    private StarterManager starterManager;
    private GuideMenu guideMenu;
    private SellManager sellManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        starterManager = new StarterManager(this);
        starterManager.load();
        tutorialManager = new TutorialManager(this);
        tutorialManager.load();
        sellManager = new SellManager(this);
        try {
            sellManager.load();
        } catch (Throwable throwable) {
            getLogger().severe("Sell-System konnte nicht geladen werden: " + throwable.getMessage());
            throwable.printStackTrace();
        }
        guideMenu = new GuideMenu(this, tutorialManager, starterManager);

        getServer().getPluginManager().registerEvents(new TutorialListener(this, tutorialManager), this);
        getServer().getPluginManager().registerEvents(new GuideMenuListener(guideMenu), this);
        getServer().getPluginManager().registerEvents(new SellGuiListener(sellManager), this);

        if (getCommand("tutorial") != null) {
            TutorialCommand tutorialCommand = new TutorialCommand(tutorialManager, guideMenu);
            getCommand("tutorial").setExecutor(tutorialCommand);
            getCommand("tutorial").setTabCompleter(tutorialCommand);
        }

        if (getCommand("starter") != null) {
            StarterCommand starterCommand = new StarterCommand(starterManager, tutorialManager);
            getCommand("starter").setExecutor(starterCommand);
            getCommand("starter").setTabCompleter(starterCommand);
        }

        if (getCommand("setfarmwelt") != null) {
            getCommand("setfarmwelt").setExecutor(new SetFarmworldCommand(this, tutorialManager));
        }

        if (getCommand("setnether") != null) {
            getCommand("setnether").setExecutor(new SetNetherCommand(this, tutorialManager));
        }

        if (getCommand("setend") != null) {
            getCommand("setend").setExecutor(new SetEndCommand(this, tutorialManager));
        }

        if (getCommand("setspawn") != null) {
            getCommand("setspawn").setExecutor(new SetSpawnCommand(this, tutorialManager));
        }

        if (getCommand("spawn") != null) {
            getCommand("spawn").setExecutor(new SpawnCommand(tutorialManager));
        }

        if (getCommand("sell") != null) {
            getCommand("sell").setExecutor(new SellCommand(sellManager, tutorialManager));
        }

        if (getCommand("nav") != null) {
            NavCommand navCommand = new NavCommand(guideMenu, tutorialManager);
            getCommand("nav").setExecutor(navCommand);
            getCommand("nav").setTabCompleter(navCommand);
        }
    }

    @Override
    public void onDisable() {
        if (starterManager != null) {
            starterManager.save();
        }
        if (tutorialManager != null) {
            tutorialManager.shutdown();
        }
    }
}
