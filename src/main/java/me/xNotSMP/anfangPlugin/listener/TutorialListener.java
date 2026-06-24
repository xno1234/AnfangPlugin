package me.xNotSMP.anfangPlugin.listener;

import me.xNotSMP.anfangPlugin.AnfangPlugin;
import me.xNotSMP.anfangPlugin.tutorial.TutorialManager;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public final class TutorialListener implements Listener {
    private final AnfangPlugin plugin;
    private final TutorialManager tutorialManager;

    public TutorialListener(AnfangPlugin plugin, TutorialManager tutorialManager) {
        this.plugin = plugin;
        this.tutorialManager = tutorialManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        tutorialManager.handleJoin(event.getPlayer());
        Location spawnLocation = tutorialManager.getSpawnLocation();
        if (spawnLocation != null && spawnLocation.getWorld() != null) {
            plugin.getServer().getScheduler().runTask(plugin, () -> event.getPlayer().teleport(spawnLocation));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tutorialManager.handleQuit(event.getPlayer());
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        tutorialManager.handleFarmBlockBreak(event.getPlayer(), event.getBlock().getType());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (tutorialManager.isFarmWorld(event.getPlayer().getWorld().getName())) {
            tutorialManager.handleFarmWorldEnter(event.getPlayer());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Location spawnLocation = tutorialManager.getSpawnLocation();
        if (spawnLocation != null && spawnLocation.getWorld() != null) {
            event.setRespawnLocation(spawnLocation);
        }
    }
}
