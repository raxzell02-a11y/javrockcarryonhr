package id.my.javrocksmp.vanilla.backpack;

import id.my.javrocksmp.vanilla.JavRockVanillaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class BackpackManager implements Listener {

    private final JavRockVanillaPlugin plugin;
    private final Map<String, List<ItemStack>> storage = new HashMap<>();
    private final Map<UUID, String> openBackpacks = new HashMap<>();
    private File dataFile;

    public BackpackManager(JavRockVanillaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "backpacks.yml");
    }

    public ItemStack createBackpackItem() {
        String id = UUID.randomUUID().toString();
        ItemStack item = new ItemStack(Material.BUNDLE, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Traveler Backpack", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Equip in Chestplate/Offhand or right-click to open.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("1 Page Storage (9 slots)", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
        ));
        meta.setCustomModelData(plugin.getConfig().getInt("backpack.custom-model-data", 3001));
        meta.getPersistentDataContainer().set(plugin.getBackpackIdKey(), PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public void registerRecipe() {
        if (!plugin.getConfig().getBoolean("backpack.enabled", true)) return;
        NamespacedKey key = new NamespacedKey(plugin, "backpack_craft");
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, createBackpackItem());
        recipe.shape("LSL", "LCL", "LLL");
        recipe.setIngredient('L', Material.LEATHER);
        recipe.setIngredient('S', Material.STRING);
        recipe.setIngredient('C', Material.CHEST);
        Bukkit.addRecipe(recipe);
    }

    public void loadBackpacks() {
        storage.clear();
        if (!dataFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(dataFile);
        for (String id : cfg.getKeys(false)) {
            List<?> raw = cfg.getList(id);
            if (raw != null) {
                List<ItemStack> items = new ArrayList<>();
                for (Object o : raw) {
                    items.add(o instanceof ItemStack is ? is : null);
                }
                storage.put(id, items);
            }
        }
    }

    public void saveBackpacks() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<String, List<ItemStack>> entry : storage.entrySet()) {
            cfg.set(entry.getKey(), entry.getValue());
        }
        try {
            cfg.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed saving backpacks.yml: " + e.getMessage());
        }
    }

    public void openBackpack(Player player, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(plugin.getBackpackIdKey(), PersistentDataType.STRING);
        if (id == null) return;

        int rows = Math.max(1, Math.min(6, plugin.getConfig().getInt("backpack.rows", 1)));
        Inventory inv = Bukkit.createInventory(null, rows * 9, Component.text("Backpack", NamedTextColor.GOLD));
        List<ItemStack> saved = storage.getOrDefault(id, Collections.emptyList());
        for (int i = 0; i < Math.min(inv.getSize(), saved.size()); i++) {
            ItemStack s = saved.get(i);
            if (s != null && !s.getType().isAir()) {
                inv.setItem(i, s.clone());
            }
        }
        openBackpacks.put(player.getUniqueId(), id);
        player.openInventory(inv);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(plugin.getBackpackIdKey(), PersistentDataType.STRING)) return;
        event.setCancelled(true);
        openBackpack(event.getPlayer(), item);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        String id = openBackpacks.remove(player.getUniqueId());
        if (id == null) return;

        Inventory inv = event.getInventory();
        List<ItemStack> contents = new ArrayList<>(inv.getSize());
        for (int i = 0; i < inv.getSize(); i++) {
            contents.add(inv.getItem(i));
        }
        storage.put(id, contents);
        saveBackpacks();
    }
}
