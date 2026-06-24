package me.xNotSMP.anfangPlugin.tutorial;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.xNotSMP.anfangPlugin.AnfangPlugin;
import me.xNotSMP.anfangPlugin.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public final class TutorialManager {
    private static final EnumSet<Material> VALID_FARM_BLOCKS = EnumSet.of(Material.DIRT, Material.GRASS_BLOCK);

    private final AnfangPlugin plugin;
    private final Map<UUID, TutorialProgress> progressByPlayer = new HashMap<>();
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private File dataFile;
    private YamlConfiguration dataConfig;

    public TutorialManager(AnfangPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        dataFile = new File(plugin.getDataFolder(), "tutorial-data.yml");
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException exception) {
                plugin.getLogger().warning("Could not create tutorial-data.yml: " + exception.getMessage());
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        if (dataConfig.getConfigurationSection("players") == null) {
            return;
        }

        for (String rawUuid : dataConfig.getConfigurationSection("players").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(rawUuid);
                String basePath = "players." + rawUuid;
                TutorialState state = TutorialState.valueOf(dataConfig.getString(basePath + ".state", TutorialState.ACTIVE.name()));
                TutorialStep step = TutorialStep.valueOf(dataConfig.getString(basePath + ".step", TutorialStep.STARTER.name()));
                boolean minedFarmBlock = dataConfig.getBoolean(basePath + ".mined-farm-block", false);
                progressByPlayer.put(uuid, new TutorialProgress(state, step, minedFarmBlock));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Skipping invalid tutorial entry for " + rawUuid);
            }
        }
    }

    public void shutdown() {
        for (BossBar bossBar : bossBars.values()) {
            bossBar.removeAll();
        }
        bossBars.clear();
        save();
    }

    public void handleJoin(Player player) {
        TutorialProgress progress = progressByPlayer.get(player.getUniqueId());
        if (progress == null) {
            if (!player.hasPlayedBefore()) {
                startTutorial(player);
            }
            return;
        }

        if (progress.getState() == TutorialState.ACTIVE) {
            showBossBar(player, progress);
            sendMessage(player, "messages.resume");
        }
    }

    public void handleQuit(Player player) {
        BossBar bossBar = bossBars.remove(player.getUniqueId());
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
        save();
    }

    public boolean leaveTutorial(Player player) {
        TutorialProgress progress = getActiveProgress(player);
        if (progress == null) {
            return false;
        }

        progress.setState(TutorialState.LEFT);
        hideBossBar(player);
        sendMessage(player, "messages.left");
        savePlayer(player.getUniqueId(), progress);
        save();
        return true;
    }

    public void sendConfiguredMessage(CommandSender sender, String path) {
        String message = plugin.getConfig().getString(path, "");
        if (!message.isBlank()) {
            sender.sendMessage(colorize(withPrefix(message)));
        }
    }

    public void handleCommand(Player player, String commandLine) {
        TutorialProgress progress = getActiveProgress(player);
        if (progress == null) {
            return;
        }

        String normalized = normalizeCommand(commandLine);
        if (normalized.isEmpty()) {
            return;
        }

        switch (progress.getStep()) {
            case STARTER -> {
                if (normalized.equals("starter")) {
                    advance(player, progress);
                }
            }
            case CLAIM_PLOT -> {
                if (matches(normalized, "p auto")) {
                    advance(player, progress);
                }
            }
            case RETURN_TO_SPAWN -> {
                if (normalized.equals("spawn") || normalized.equals("nav spawn")) {
                    advance(player, progress);
                }
            }
            case GO_TO_FARM -> {
                if (normalized.equals("nav farm") || normalized.equals("nav farmwelt")) {
                    advance(player, progress);
                }
            }
            case BREAK_AND_SELL -> {
                if (progress.hasMinedFarmBlock() && matches(normalized, "sell")) {
                    advance(player, progress);
                }
            }
            case RETURN_HOME -> {
                if (matches(normalized, "p home")) {
                    advance(player, progress);
                }
            }
        }
    }

    public void handleFarmBlockBreak(Player player, Material material) {
        TutorialProgress progress = getActiveProgress(player);
        if (progress == null || progress.getStep() != TutorialStep.BREAK_AND_SELL) {
            return;
        }

        if (!VALID_FARM_BLOCKS.contains(material) || progress.hasMinedFarmBlock()) {
            return;
        }

        progress.setMinedFarmBlock(true);
        sendMessage(player, "messages.block-mined");
        showBossBar(player, progress);
        savePlayer(player.getUniqueId(), progress);
        save();
    }

    public boolean isFarmWorld(String worldName) {
        List<String> farmWorlds = plugin.getConfig().getStringList("settings.farm-worlds");
        for (String farmWorld : farmWorlds) {
            if (farmWorld.equalsIgnoreCase(worldName)) {
                return true;
            }
        }
        return false;
    }

    public void handleFarmWorldEnter(Player player) {
        TutorialProgress progress = getActiveProgress(player);
        if (progress != null && progress.getStep() == TutorialStep.GO_TO_FARM) {
            advance(player, progress);
        }
    }

    public org.bukkit.Location getFarmworldLocation() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("settings.farmworld-location");
        return getConfiguredLocation(section);
    }

    public org.bukkit.Location getSpawnLocation() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("settings.spawn-location");
        return getConfiguredLocation(section);
    }

    public org.bukkit.Location getNetherLocation() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("settings.nether-location");
        return getConfiguredLocation(section);
    }

    public org.bukkit.Location getEndLocation() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("settings.end-location");
        return getConfiguredLocation(section);
    }

    private org.bukkit.Location getConfiguredLocation(ConfigurationSection section) {
        if (section == null) {
            return null;
        }

        String worldName = section.getString("world");
        if (worldName == null) {
            return null;
        }

        org.bukkit.World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }

        return new org.bukkit.Location(
                world,
                section.getDouble("x"),
                section.getDouble("y"),
                section.getDouble("z"),
                (float) section.getDouble("yaw"),
                (float) section.getDouble("pitch")
        );
    }

    private void startTutorial(Player player) {
        TutorialProgress progress = TutorialProgress.active();
        progressByPlayer.put(player.getUniqueId(), progress);
        showBossBar(player, progress);
        sendMessage(player, "messages.started");
        for (String command : new ArrayList<>(plugin.getConfig().getStringList("settings.start-commands"))) {
            if (!command.isBlank()) {
                player.performCommand(command.startsWith("/") ? command.substring(1) : command);
            }
        }
        savePlayer(player.getUniqueId(), progress);
        save();
    }

    private void advance(Player player, TutorialProgress progress) {
        TutorialStep currentStep = progress.getStep();
        TutorialStep nextStep = currentStep.next();

        if (currentStep == TutorialStep.RETURN_TO_SPAWN) {
            sendMessage(player, "messages.spawn-info");
        }

        if (nextStep == null) {
            progress.setState(TutorialState.COMPLETED);
            progress.setMinedFarmBlock(false);
            hideBossBar(player);
            sendMessage(player, "messages.completed");
        } else {
            progress.setStep(nextStep);
            progress.setMinedFarmBlock(false);
            showBossBar(player, progress);
            sendMessage(player, "messages.step-complete");
            sendMessage(player, "messages.next-step");
        }

        savePlayer(player.getUniqueId(), progress);
        save();
    }

    private TutorialProgress getActiveProgress(Player player) {
        TutorialProgress progress = progressByPlayer.get(player.getUniqueId());
        if (progress == null || progress.getState() != TutorialState.ACTIVE) {
            return null;
        }
        return progress;
    }

    private void showBossBar(Player player, TutorialProgress progress) {
        BossBar bossBar = bossBars.computeIfAbsent(player.getUniqueId(), uuid ->
                Bukkit.createBossBar("", parseBarColor(), parseBarStyle()));
        bossBar.setTitle(colorize(resolveBossBarTitle(progress)));
        bossBar.setProgress(calculateProgress(progress));
        bossBar.addPlayer(player);
        bossBar.setVisible(true);
    }

    private void hideBossBar(Player player) {
        BossBar bossBar = bossBars.remove(player.getUniqueId());
        if (bossBar != null) {
            bossBar.removeAll();
        }
    }

    private double calculateProgress(TutorialProgress progress) {
        int total = TutorialStep.values().length;
        int index = progress.getStep().ordinal();
        double stepProgress = (index + 1D) / total;
        if (progress.getStep() == TutorialStep.BREAK_AND_SELL && progress.hasMinedFarmBlock()) {
            stepProgress += (1D / total) * 0.5D;
        }
        return Math.min(1D, Math.max(0D, stepProgress));
    }

    private String resolveBossBarTitle(TutorialProgress progress) {
        // base title from config per step
        String base;
        if (progress.getStep() == TutorialStep.BREAK_AND_SELL && progress.hasMinedFarmBlock()) {
            base = plugin.getConfig().getString("steps.break-and-sell-after-mine",
                    "&eGuide &8| &7Verkaufe deine Items mit &f/sell");
        } else {
            base = plugin.getConfig().getString(progress.getStep().getConfigPath(), "&eGuide");
        }

        // compact progress indicator
        int percent = (int) Math.round(calculateProgress(progress) * 100);
        String progressPart = " &8[&e" + percent + "%&8]";

        // prepend NovaCB prefix to the overlay for a unified look
        String prefix = "&7[&d&lNovaCB&7]";

        return prefix + " " + base + progressPart;
    }

    private void sendMessage(Player player, String path) {
        sendConfiguredMessage(player, path);
    }

    private boolean matches(String normalizedInput, String expected) {
        return normalizedInput.equals(expected) || normalizedInput.startsWith(expected + " ");
    }

    private String normalizeCommand(String commandLine) {
        String normalized = commandLine.trim();
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized.toLowerCase();
    }

    private String colorize(String message) {
        return ChatUtils.colorize(message);
    }

    private String withPrefix(String message) {
        String prefix = plugin.getConfig().getString("settings.message-prefix", "");
        if (prefix.isBlank()) {
            return message;
        }
        return prefix + " " + message;
    }

    private BarColor parseBarColor() {
        try {
            return BarColor.valueOf(plugin.getConfig().getString("bossbar.color", "BLUE").toUpperCase());
        } catch (IllegalArgumentException exception) {
            return BarColor.BLUE;
        }
    }

    private BarStyle parseBarStyle() {
        try {
            return BarStyle.valueOf(plugin.getConfig().getString("bossbar.style", "SOLID").toUpperCase());
        } catch (IllegalArgumentException exception) {
            return BarStyle.SOLID;
        }
    }

    private void savePlayer(UUID uuid, TutorialProgress progress) {
        String basePath = "players." + uuid;
        dataConfig.set(basePath + ".state", progress.getState().name());
        dataConfig.set(basePath + ".step", progress.getStep().name());
        dataConfig.set(basePath + ".mined-farm-block", progress.hasMinedFarmBlock());
    }

    private void save() {
        if (dataConfig == null || dataFile == null) {
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dataConfig.save(dataFile);
            } catch (IOException exception) {
                plugin.getLogger().warning("Could not save tutorial-data.yml: " + exception.getMessage());
            }
        });
    }
}
