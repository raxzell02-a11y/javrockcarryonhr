package id.my.javrocksmp.vanilla.waystone;

import id.my.javrocksmp.vanilla.JavRockVanillaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class WaystoneManager implements Listener {

    private final JavRockVanillaPlugin plugin;
    private final Map<String, Location> waystones = new LinkedHashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private File dataFile;

    public WaystoneManager(JavRockVanillaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "waystones.yml");
    }

    public ItemStack createWaystoneItem() {
        ItemStack item = new ItemStack(Material.LODESTONE, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Waystone", NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Place to register a teleport point.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Right-click to travel to other Waystones.", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false)
        ));
        int cmd = plugin.getConfig().getInt("waystones.custom-model-data", 2001);
        meta.setCustomModelData(cmd);
        meta.getPersistentDataContainer().set(plugin.getWaystoneKey(), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public void registerRecipes() {
        if (!plugin.getConfig().getBoolean("waystones.enabled", true)) return;
        NamespacedKey key = new NamespacedKey(plugin, "waystone_craft");
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, createWaystoneItem());
        recipe.shape("EAE", "OLO", "EDE");
        recipe.setIngredient('E', Material.ENDER_PEARL);
        recipe.setIngredient('A', Material.AMETHYST_SHARD);
        recipe.setIngredient('O', Material.OBSIDIAN);
        recipe.setIngredient('L', Material.LODESTONE);
        recipe.setIngredient('D', Material.DIAMOND);
        Bukkit.addRecipe(recipe);
    }

    public void loadWaystones() {
        waystones.clear();
        if (!dataFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(dataFile);
        for (String key : cfg.getKeys(false)) {
            Location loc = cfg.getLocation(key);
            if (loc != null && loc.getWorld() != null) {
                waystones.put(key, loc);
            }
        }
    }

    public void saveWaystones() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<String, Location> entry : waystones.entrySet()) {
            cfg.set(entry.getKey(), entry.getValue());
        }
        try {
            cfg.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed saving waystones.yml: " + e.getMessage());
        }
    }

    private String locKey(Location loc) {
        return loc.getWorld().getName() + "_" + loc.getBlockX() + "_" + loc.getBlockY() + "_" + loc.getBlockZ();
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        ItemStack hand = event.getItemInHand();
        if (!hand.hasItemMeta()) return;
        if (!hand.getItemMeta().getPersistentDataContainer().has(plugin.getWaystoneKey(), PersistentDataType.BYTE)) return;
        Location loc = event.getBlockPlaced().getLocation().add(0.5, 1.0, 0.5);
        waystones.put(locKey(event.getBlockPlaced().getLocation()), loc);
        saveWaystones();
        event.getPlayer().sendMessage("§dWaystone registered!");
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        String key = locKey(b.getLocation());
        if (waystones.remove(key) != null) {
            saveWaystones();
            event.getPlayer().sendMessage("§7Waystone removed.");
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        String key = locKey(event.getClickedBlock().getLocation());
        if (!waystones.containsKey(key)) return;
        event.setCancelled(true);
        openWaystoneMenu(event.getPlayer(), key);
    }

    private void openWaystoneMenu(Player player, String currentKey) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("Waystones", NamedTextColor.DARK_PURPLE));
        int slot = 0;
        for (Map.Entry<String, Location> entry : waystones.entrySet()) {
            if (slot >= 27) break;
            if (entry.getKey().equals(currentKey)) continue;
            Location loc = entry.getValue();
            ItemStack icon = new ItemStack(Material.ENDER_EYE);
            ItemMeta meta = icon.getItemMeta();
            meta.displayName(Component.text(loc.getWorld().getName() + " [" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + "]", NamedTextColor.AQUA)
                    .decoration(TextDecoration.ITALIC, false));
            icon.setItemMeta(meta);
            gui.setItem(slot++, icon);
        }
        player.openInventory(gui);
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().title().equals(Component.text("Waystones", NamedTextColor.DARK_PURPLE))) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() != Material.ENDER_EYE) return;

        long cdMs = plugin.getConfig().getLong("waystones.teleport-cooldown-seconds", 5) * 1000L;
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(player.getUniqueId()) && now - cooldowns.get(player.getUniqueId()) < cdMs) {
            player.sendMessage("§cWaystone is on cooldown!");
            return;
        }

        String raw = PlainTextComponentSerializer.plainText().serialize(clicked.getItemMeta().displayName());
        for (Location loc : waystones.values()) {
            String expected = loc.getWorld().getName() + " [" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + "]";
            if (raw.contains(expected)) {
                cooldowns.put(player.getUniqueId(), now);
                player.closeInventory();
                player.teleport(loc);
                player.playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                player.sendMessage("§bTeleported to Waystone!");
                return;
            }
        }
    }
}
