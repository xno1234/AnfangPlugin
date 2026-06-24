package me.xNotSMP.anfangPlugin.sell;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.xNotSMP.anfangPlugin.AnfangPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import me.xNotSMP.anfangPlugin.ChatUtils;

public final class SellManager {
    private static final int INVENTORY_SIZE = 54;
    private static final int STORAGE_SIZE = 45;
    private static final int INFO_SLOT = 47;
    private static final int SELL_SLOT = 49;
    private static final int CLOSE_SLOT = 51;

    private final AnfangPlugin plugin;
    private final Map<Material, Double> specialPrices = new EnumMap<>(Material.class);
    private final DecimalFormat amountFormatter;
    private File priceFile;
    private YamlConfiguration priceConfig;

    public SellManager(AnfangPlugin plugin) {
        this.plugin = plugin;
        DecimalFormatSymbols commandSymbols = DecimalFormatSymbols.getInstance(Locale.US);
        amountFormatter = new DecimalFormat("0.00", commandSymbols);
        seedSpecialPrices();
    }

    public void load() {
        priceFile = new File(plugin.getDataFolder(), "sell-prices.yml");
        if (!priceFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                priceFile.createNewFile();
            } catch (IOException exception) {
                plugin.getLogger().warning("Konnte sell-prices.yml nicht erstellen: " + exception.getMessage());
            }
        }

        priceConfig = YamlConfiguration.loadConfiguration(priceFile);
        boolean changed = false;
        for (Material material : Material.values()) {
            if (!material.isItem() || material.isAir()) {
                continue;
            }

            String path = "prices." + material.name();
            if (!priceConfig.contains(path)) {
                priceConfig.set(path, defaultPrice(material));
                changed = true;
            }
        }

        if (changed) {
            savePrices();
        }
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(player, INVENTORY_SIZE, colorize(plugin.getConfig().getString("sell.title", "&2Verkaufen")));
        inventory.setItem(INFO_SLOT, createInfoItem(0D, 0, 0));
        inventory.setItem(SELL_SLOT, createButton(Material.EMERALD, plugin.getConfig().getString("sell.buttons.sell.name", "&aAlles verkaufen"),
                plugin.getConfig().getStringList("sell.buttons.sell.lore")));
        inventory.setItem(CLOSE_SLOT, createButton(Material.BARRIER, plugin.getConfig().getString("sell.buttons.close.name", "&cSchließen"),
                plugin.getConfig().getStringList("sell.buttons.close.lore")));
        player.openInventory(inventory);
    }

    public boolean isSellView(String title) {
        return title.equals(colorize(plugin.getConfig().getString("sell.title", "&2Verkaufen")));
    }

    public void handleClick(InventoryClickEvent event) {
        if (!isSellView(event.getView().getTitle())) {
            return;
        }

        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        Inventory topInventory = event.getView().getTopInventory();
        int rawSlot = event.getRawSlot();
        if (rawSlot < topInventory.getSize()) {
            if (rawSlot >= STORAGE_SIZE) {
                event.setCancelled(true);
                if (rawSlot == SELL_SLOT && event.getWhoClicked() instanceof Player player) {
                    sellContents(player, topInventory);
                } else if (rawSlot == CLOSE_SLOT) {
                    event.getWhoClicked().closeInventory();
                }
                return;
            }

            scheduleInfoUpdate(topInventory);
            return;
        }

        if (event.isShiftClick()) {
            moveShiftClickedItem(event, topInventory);
            return;
        }
    }

    public void handleDrag(InventoryDragEvent event) {
        if (!isSellView(event.getView().getTitle())) {
            return;
        }

        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= STORAGE_SIZE && rawSlot < event.getView().getTopInventory().getSize()) {
                event.setCancelled(true);
                return;
            }
        }

        scheduleInfoUpdate(event.getView().getTopInventory());
    }

    public void handleClose(InventoryCloseEvent event) {
        if (!isSellView(event.getView().getTitle()) || !(event.getPlayer() instanceof Player player)) {
            return;
        }

        Inventory inventory = event.getInventory();
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack == null || itemStack.getType().isAir()) {
                continue;
            }

            inventory.setItem(slot, null);
            HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(itemStack);
            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }
    }

    private void moveShiftClickedItem(InventoryClickEvent event, Inventory topInventory) {
        ItemStack currentItem = event.getCurrentItem();
        if (currentItem == null || currentItem.getType().isAir()) {
            return;
        }

        event.setCancelled(true);
        ItemStack toMove = currentItem.clone();
        int originalAmount = toMove.getAmount();
        int remainingAmount = addToStorage(topInventory, toMove);
        int movedAmount = originalAmount - remainingAmount;
        if (movedAmount <= 0) {
            sendMessage((Player) event.getWhoClicked(), "messages.sell-gui-full");
            return;
        }

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null) {
            return;
        }

        if (remainingAmount <= 0) {
            event.getClickedInventory().setItem(event.getSlot(), null);
        } else {
            clickedItem.setAmount(remainingAmount);
            event.getClickedInventory().setItem(event.getSlot(), clickedItem);
        }

        scheduleInfoUpdate(topInventory);
    }

    private int addToStorage(Inventory inventory, ItemStack itemStack) {
        int remaining = itemStack.getAmount();
        for (int slot = 0; slot < STORAGE_SIZE && remaining > 0; slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (existing == null || existing.getType().isAir()) {
                ItemStack clone = itemStack.clone();
                clone.setAmount(Math.min(remaining, clone.getMaxStackSize()));
                inventory.setItem(slot, clone);
                remaining -= clone.getAmount();
                continue;
            }

            if (!existing.isSimilar(itemStack) || existing.getAmount() >= existing.getMaxStackSize()) {
                continue;
            }

            int space = existing.getMaxStackSize() - existing.getAmount();
            int moved = Math.min(space, remaining);
            existing.setAmount(existing.getAmount() + moved);
            remaining -= moved;
        }
        return remaining;
    }

    private void sellContents(Player player, Inventory inventory) {
        double total = 0D;
        int soldItems = 0;
        int unsellableItems = 0;

        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack == null || itemStack.getType().isAir()) {
                continue;
            }

            double unitPrice = getPrice(itemStack.getType());
            if (unitPrice <= 0D) {
                unsellableItems += itemStack.getAmount();
                continue;
            }

            total += unitPrice * itemStack.getAmount();
            soldItems += itemStack.getAmount();
            inventory.setItem(slot, null);
        }

        if (soldItems <= 0) {
            sendMessage(player, "messages.sell-empty");
            scheduleInfoUpdate(inventory);
            return;
        }

        executePayoutCommands(player, total);
        sendMessage(player, "messages.sell-success",
                "%amount%", formatDisplayAmount(total),
                "%items%", Integer.toString(soldItems));

        if (unsellableItems > 0) {
            sendMessage(player, "messages.sell-unsellable",
                    "%items%", Integer.toString(unsellableItems));
        }

        scheduleInfoUpdate(inventory);
    }

    private void executePayoutCommands(Player player, double total) {
        ConsoleCommandSender console = Bukkit.getConsoleSender();
        List<String> commands = plugin.getConfig().getStringList("sell.payout-commands");
        String amount = amountFormatter.format(total);
        for (String command : commands) {
            if (command.isBlank()) {
                continue;
            }

            String parsed = command
                    .replace("%player%", player.getName())
                    .replace("%amount%", amount);
            Bukkit.dispatchCommand(console, parsed.startsWith("/") ? parsed.substring(1) : parsed);
        }
    }

    private double getPrice(Material material) {
        if (priceConfig == null) {
            return 0D;
        }
        return Math.max(0D, priceConfig.getDouble("prices." + material.name(), 0D));
    }

    private void scheduleInfoUpdate(Inventory inventory) {
        Bukkit.getScheduler().runTask(plugin, () -> updateInfoItem(inventory));
    }

    private void updateInfoItem(Inventory inventory) {
        double total = 0D;
        int sellableItems = 0;
        int unsellableItems = 0;
        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack == null || itemStack.getType().isAir()) {
                continue;
            }

            double unitPrice = getPrice(itemStack.getType());
            if (unitPrice <= 0D) {
                unsellableItems += itemStack.getAmount();
                continue;
            }

            sellableItems += itemStack.getAmount();
            total += unitPrice * itemStack.getAmount();
        }

        inventory.setItem(INFO_SLOT, createInfoItem(total, sellableItems, unsellableItems));
    }

    private ItemStack createInfoItem(double total, int sellableItems, int unsellableItems) {
        List<String> lore = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList("sell.buttons.info.lore")) {
            lore.add(colorize(line
                    .replace("%amount%", formatDisplayAmount(total))
                    .replace("%sellable_items%", Integer.toString(sellableItems))
                    .replace("%unsellable_items%", Integer.toString(unsellableItems))));
        }
        return createButton(Material.PAPER, plugin.getConfig().getString("sell.buttons.info.name", "&eVerkaufsübersicht"), lore);
    }

    private ItemStack createButton(Material material, String name, List<String> loreLines) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return itemStack;
        }

        itemMeta.setDisplayName(colorize(name));
        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(colorize(line));
        }
        itemMeta.setLore(lore);
        itemMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    private void sendMessage(Player player, String path, String... replacements) {
        String message = plugin.getConfig().getString(path, "");
        if (message.isBlank()) {
            return;
        }

        for (int index = 0; index + 1 < replacements.length; index += 2) {
            message = message.replace(replacements[index], replacements[index + 1]);
        }
        player.sendMessage(colorize(withPrefix(message)));
    }

    private String formatDisplayAmount(double amount) {
        return amountFormatter.format(amount).replace('.', ',');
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

    private void savePrices() {
        if (priceConfig == null || priceFile == null) {
            return;
        }

        try {
            priceConfig.save(priceFile);
        } catch (IOException exception) {
            plugin.getLogger().warning("Konnte sell-prices.yml nicht speichern: " + exception.getMessage());
        }
    }

    private void seedSpecialPrices() {
        putSpecialPrice("DIRT", 1.25D);
        putSpecialPrice("GRASS_BLOCK", 1.35D);
        putSpecialPrice("STONE", 1.5D);
        putSpecialPrice("COBBLESTONE", 1.0D);
        putSpecialPrice("COAL", 3.5D);
        putSpecialPrice("IRON_INGOT", 12D);
        putSpecialPrice("COPPER_INGOT", 8D);
        putSpecialPrice("GOLD_INGOT", 20D);
        putSpecialPrice("REDSTONE", 4D);
        putSpecialPrice("LAPIS_LAZULI", 6D);
        putSpecialPrice("DIAMOND", 75D);
        putSpecialPrice("EMERALD", 60D);
        putSpecialPrice("NETHERITE_INGOT", 350D);
        putSpecialPrice("ANCIENT_DEBRIS", 150D);
        putSpecialPrice("QUARTZ", 5D);
        putSpecialPrice("AMETHYST_SHARD", 10D);
        putSpecialPrice("ELYTRA", 500D);
        putSpecialPrice("NETHER_STAR", 750D);
        putSpecialPrice("TOTEM_OF_UNDYING", 250D);
    }

    private void putSpecialPrice(String materialName, double price) {
        Material material = Material.matchMaterial(materialName);
        if (material != null) {
            specialPrices.put(material, price);
        }
    }

    private double defaultPrice(Material material) {
        Double exactPrice = specialPrices.get(material);
        if (exactPrice != null) {
            return exactPrice;
        }

        String name = material.name();

        if (name.endsWith("_ORE")) {
            if (name.contains("DIAMOND")) {
                return 80D;
            }
            if (name.contains("EMERALD")) {
                return 65D;
            }
            if (name.contains("GOLD")) {
                return 18D;
            }
            if (name.contains("IRON")) {
                return 10D;
            }
            if (name.contains("COPPER")) {
                return 7D;
            }
            if (name.contains("COAL")) {
                return 3D;
            }
            if (name.contains("REDSTONE")) {
                return 4D;
            }
            if (name.contains("LAPIS")) {
                return 5D;
            }
            return 6D;
        }

        if (name.contains("NETHERITE")) {
            return 200D;
        }
        if (name.contains("DIAMOND")) {
            return name.contains("BLOCK") ? 675D : 70D;
        }
        if (name.contains("EMERALD")) {
            return name.contains("BLOCK") ? 540D : 55D;
        }
        if (name.contains("GOLD")) {
            return name.contains("BLOCK") ? 180D : 18D;
        }
        if (name.contains("IRON")) {
            return name.contains("BLOCK") ? 108D : 10D;
        }
        if (name.contains("COPPER")) {
            return name.contains("BLOCK") ? 72D : 7D;
        }
        if (name.contains("REDSTONE")) {
            return name.contains("BLOCK") ? 36D : 4D;
        }
        if (name.contains("LAPIS")) {
            return name.contains("BLOCK") ? 54D : 6D;
        }
        if (name.contains("COAL")) {
            return name.contains("BLOCK") ? 28D : 3D;
        }
        if (name.contains("QUARTZ")) {
            return 5D;
        }
        if (name.contains("AMETHYST")) {
            return 9D;
        }
        if (name.contains("SHULKER_BOX")) {
            return 80D;
        }
        if (name.contains("BUNDLE")) {
            return 45D;
        }
        if (name.endsWith("_INGOT")) {
            return 10D;
        }
        if (name.endsWith("_NUGGET")) {
            return 1.2D;
        }
        if (name.endsWith("_BLOCK")) {
            return 8D;
        }
        if (name.endsWith("_LOG") || name.endsWith("_WOOD") || name.endsWith("_STEM") || name.endsWith("_HYPHAE")) {
            return 2.5D;
        }
        if (name.endsWith("_PLANKS")) {
            return 1.5D;
        }
        if (name.endsWith("_SLAB") || name.endsWith("_STAIRS")) {
            return 1.25D;
        }
        if (name.endsWith("_WOOL") || name.endsWith("_CARPET")) {
            return 2D;
        }
        if (name.endsWith("_GLASS") || name.endsWith("_GLASS_PANE")) {
            return 1.5D;
        }
        if (name.endsWith("_LEAVES") || name.endsWith("_SAPLING")) {
            return 1D;
        }
        if (name.endsWith("_DOOR") || name.endsWith("_TRAPDOOR") || name.endsWith("_FENCE_GATE")) {
            return 3D;
        }
        if (name.endsWith("_FENCE")) {
            return 2.5D;
        }
        if (name.endsWith("_BOAT") || name.endsWith("_CHEST_BOAT")) {
            return 12D;
        }
        if (name.endsWith("_MINECART")) {
            return 14D;
        }
        if (name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_PICKAXE")
                || name.endsWith("_SHOVEL") || name.endsWith("_HOE")) {
            return toolPrice(name);
        }
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS")) {
            return armorPrice(name);
        }
        if (name.endsWith("_HORSE_ARMOR")) {
            return 35D;
        }
        if (name.endsWith("_BOW") || name.endsWith("_CROSSBOW") || name.endsWith("_TRIDENT") || name.endsWith("_SHIELD")) {
            return 40D;
        }
        if (name.endsWith("_BUCKET")) {
            return 18D;
        }
        if (name.endsWith("_BED")) {
            return 12D;
        }
        if (name.endsWith("_BANNER")) {
            return 14D;
        }
        if (name.endsWith("_DYE")) {
            return 4D;
        }
        if (name.endsWith("_SEEDS") || name.contains("SAPLING")) {
            return 1D;
        }
        if (name.contains("POTATO") || name.contains("CARROT") || name.contains("BEETROOT")) {
            return 1.5D;
        }
        if (name.contains("WHEAT") || name.contains("HAY_BLOCK")) {
            return 2D;
        }
        if (name.contains("BEEF") || name.contains("PORK") || name.contains("CHICKEN") || name.contains("MUTTON")
                || name.contains("RABBIT") || name.contains("COD") || name.contains("SALMON")) {
            return 4D;
        }
        if (name.contains("APPLE") || name.contains("BREAD") || name.contains("COOKIE") || name.contains("CAKE")) {
            return 3D;
        }
        if (name.contains("POTION")) {
            return 18D;
        }
        if (name.contains("BOOK")) {
            return 6D;
        }
        if (name.contains("ENCHANT")) {
            return 30D;
        }
        if (name.contains("MUSIC_DISC")) {
            return 35D;
        }
        if (name.contains("SPAWN_EGG")) {
            return 45D;
        }
        if (name.contains("CORAL") || name.contains("SEA_PICKLE") || name.contains("KELP")) {
            return 3D;
        }
        if (name.contains("FLOWER") || name.contains("BUSH") || name.contains("TULIP") || name.contains("DAISY")
                || name.contains("ORCHID") || name.contains("ROSE")) {
            return 2D;
        }
        if (name.contains("CANDLE")) {
            return 4D;
        }
        if (name.contains("HEAD") || name.contains("SKULL")) {
            return 25D;
        }
        if (name.contains("DISC") || name.contains("TEMPLATE")) {
            return 50D;
        }
        if (name.contains("CHAINMAIL")) {
            return 28D;
        }
        return 2D;
    }

    private double toolPrice(String name) {
        if (name.startsWith("WOODEN_")) {
            return 6D;
        }
        if (name.startsWith("STONE_")) {
            return 10D;
        }
        if (name.startsWith("IRON_")) {
            return 22D;
        }
        if (name.startsWith("GOLDEN_")) {
            return 18D;
        }
        if (name.startsWith("DIAMOND_")) {
            return 80D;
        }
        if (name.startsWith("NETHERITE_")) {
            return 220D;
        }
        return 15D;
    }

    private double armorPrice(String name) {
        if (name.startsWith("LEATHER_")) {
            return 15D;
        }
        if (name.startsWith("CHAINMAIL_")) {
            return 28D;
        }
        if (name.startsWith("IRON_")) {
            return 40D;
        }
        if (name.startsWith("GOLDEN_")) {
            return 34D;
        }
        if (name.startsWith("DIAMOND_")) {
            return 110D;
        }
        if (name.startsWith("NETHERITE_")) {
            return 280D;
        }
        if (name.startsWith("TURTLE_")) {
            return 45D;
        }
        return 20D;
    }
}
